package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

/**
 * Shared BIOBUZZ LEAVE + AUTO PARK path (3 + 5 points). Not an OpMode by itself:
 * BiobuzzParkZoneLeft and BiobuzzParkZoneRight are the two Driver Station entries.
 *
 * The field is point-symmetric, so red and blue use the same path. The robot starts
 * with its back against its ALLIANCE wall, facing into the field:
 *   Zone LEFT:  red tile A4 / blue tile F3. The LOADING ZONE is on the robot's left.
 *   Zone RIGHT: red tile A6 / blue tile F1. The LOADING ZONE is on the robot's right.
 *
 * Path: drive forward off the wall (LEAVE), turn 90 degrees toward the LOADING ZONE,
 * drive forward into it (PARK).
 *
 * No drive encoders are used. Straight moves are timed, with power scaled by battery
 * voltage so a full and a tired battery travel about the same distance. The Control
 * Hub's IMU keeps the robot driving straight and makes the turn.
 */
public abstract class BiobuzzParkBase extends LinearOpMode {
    /** True when the LOADING ZONE is on the robot's left at the start. */
    protected abstract boolean zoneOnLeft();

    private DcMotor leftDrive;
    private DcMotor rightDrive;
    private IMU imu;

    private double nominalVoltage;
    private double voltageFilter;
    private double filteredVoltage;
    private double headingKp;
    private double maxSteer;

    @Override
    public void runOpMode() throws InterruptedException {
        boolean left = zoneOnLeft();
        // Keys that differ between the two paths start with "zoneLeft_" or "zoneRight_".
        String prefix = left ? "zoneLeft_" : "zoneRight_";

        // Every value is read at INIT from /sdcard/FIRST/tuning/biobuzz_park.json.
        // Edit that file and re-INIT to try new values; no rebuild needed.
        TuningConfig tuning = TuningConfig.load("biobuzz_park");
        String leftMotorName = tuning.getString("leftMotorName", "leftDrive");
        String rightMotorName = tuning.getString("rightMotorName", "rightDrive");
        String imuName = tuning.getString("imuName", "imu");
        DcMotor.Direction leftDirection =
                tuning.getDirection("leftDirection", DcMotor.Direction.REVERSE);
        DcMotor.Direction rightDirection =
                tuning.getDirection("rightDirection", DcMotor.Direction.FORWARD);

        // Battery compensation: power is multiplied by nominalVoltage / measured voltage,
        // so tune the times with any battery and they should hold for other batteries.
        nominalVoltage = tuning.getDouble("nominalVoltage", 12.0);
        // 0..1: how much each new voltage reading counts. Smaller = smoother.
        voltageFilter = tuning.getDouble("voltageFilter", 0.1);

        // Timed legs. These defaults are rough guesses: tune them on the carpet.
        double startDelaySeconds = tuning.getDouble(prefix + "startDelaySeconds", 0.0);
        double leaveSeconds = tuning.getDouble(prefix + "leaveSeconds", 0.5);
        double parkSeconds = tuning.getDouble(prefix + "parkSeconds", 1.5);
        double drivePower = tuning.getDouble("drivePower", 0.30);
        double settleSeconds = tuning.getDouble("settleSeconds", 0.3);

        // IMU heading hold while driving and the turn itself.
        headingKp = tuning.getDouble("headingKp", 0.02);
        maxSteer = tuning.getDouble("maxSteer", 0.20);
        double turnDegrees = Math.abs(tuning.getDouble("turnDegrees", 90.0));
        double turnPower = tuning.getDouble("turnPower", 0.30);
        double minTurnPower = tuning.getDouble("minTurnPower", 0.10);
        double turnKp = tuning.getDouble("turnKp", 0.015);
        double turnToleranceDegrees = tuning.getDouble("turnToleranceDegrees", 2.0);
        double turnTimeoutSeconds = tuning.getDouble("turnTimeoutSeconds", 3.0);

        // How the Control Hub is mounted. Check during INIT: turning the robot left
        // by hand must make the displayed heading go UP.
        String logoText = tuning.getString("hubLogoDirection", "UP");
        String usbText = tuning.getString("hubUsbDirection", "FORWARD");
        tuning.save();

        RevHubOrientationOnRobot hubOrientation;
        try {
            hubOrientation = new RevHubOrientationOnRobot(
                    RevHubOrientationOnRobot.LogoFacingDirection.valueOf(
                            logoText.trim().toUpperCase()),
                    RevHubOrientationOnRobot.UsbFacingDirection.valueOf(
                            usbText.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            // Unknown word, or an impossible pair such as logo UP and USB UP.
            telemetry.addLine("hubLogoDirection / hubUsbDirection are not a valid pair. "
                    + "Use UP, DOWN, FORWARD, BACKWARD, LEFT or RIGHT, on different axes. "
                    + "Fix the JSON and re-INIT.");
            telemetry.update();
            waitForStart();
            return;
        }

        leftDrive = hardwareMap.get(DcMotor.class, leftMotorName);
        rightDrive = hardwareMap.get(DcMotor.class, rightMotorName);
        imu = hardwareMap.get(IMU.class, imuName);
        imu.initialize(new IMU.Parameters(hubOrientation));

        // Positive = left (counter-clockwise), matching the IMU's yaw.
        double parkHeading = left ? turnDegrees : -turnDegrees;
        String where = left ? "red A4 / blue F3" : "red A6 / blue F1";
        String turnWord = left ? "LEFT" : "RIGHT";

        try {
            leftDrive.setDirection(leftDirection);
            rightDrive.setDirection(rightDirection);
            leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            leftDrive.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            rightDrive.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);

            filteredVoltage = readVoltage();
            while (opModeInInit()) {
                filteredVoltage = readVoltage();
                telemetry.addLine("PARK: ZONE ON " + turnWord);
                telemetry.addLine("Start: " + where + ", back against the ALLIANCE wall,");
                telemetry.addLine("facing into the field. Turns " + turnWord + ".");
                telemetry.addData("Battery", "%.2f V (power x %.2f)",
                        filteredVoltage, compensation());
                telemetry.addData("Heading (turn left by hand = goes up)", "%.1f deg",
                        getHeading());
                telemetry.addData("Path", "forward %.2f s, turn %.0f deg, forward %.2f s",
                        leaveSeconds, parkHeading, parkSeconds);
                tuning.report(telemetry);
                telemetry.update();
                idle();
            }
            imu.resetYaw();

            if (startDelaySeconds > 0.0) {
                sleep((long) (startDelaySeconds * 1000.0));
            }

            // 1. LEAVE: drive straight off the wall, holding heading 0.
            driveTimed("Leave", leaveSeconds, drivePower, 0.0);
            pause(settleSeconds);
            // 2. Turn to face along the wall toward the LOADING ZONE.
            turnTo(parkHeading, turnPower, minTurnPower, turnKp, turnToleranceDegrees,
                    turnTimeoutSeconds);
            pause(settleSeconds);
            // 3. PARK: drive along the wall into the LOADING ZONE.
            driveTimed("Park", parkSeconds, drivePower, parkHeading);

            telemetry.addLine("Done: parked. Robot holds still until TELEOP.");
            telemetry.update();
        } finally {
            // G403: the robot must be motionless between AUTO and TELEOP.
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
        }
    }

    /** Drives for a set time at battery-compensated power, steering to hold a heading. */
    private void driveTimed(String step, double seconds, double power, double targetHeading) {
        if (!opModeIsActive() || seconds <= 0.0) return;

        ElapsedTime timer = new ElapsedTime();
        while (opModeIsActive() && timer.seconds() < seconds) {
            filteredVoltage = readVoltage();
            double headingError = normalize(targetHeading - getHeading());
            double steer = clip(headingKp * headingError, -maxSteer, maxSteer);
            // Positive error means the robot must turn left: slow left, speed up right.
            setDrivePowers((power - steer) * compensation(), (power + steer) * compensation());

            telemetry.addData("Step", step);
            telemetry.addData("Time", "%.2f / %.2f s", timer.seconds(), seconds);
            telemetry.addData("Heading", "%.1f (target %.1f)", getHeading(), targetHeading);
            telemetry.addData("Battery", "%.2f V (power x %.2f)",
                    filteredVoltage, compensation());
            telemetry.update();
            idle();
        }
        setDrivePowers(0.0, 0.0);
    }

    /** Turns in place to an absolute heading (degrees, left positive) using the IMU. */
    private void turnTo(double targetHeading, double maxPower, double minPower, double kp,
                        double toleranceDegrees, double timeoutSeconds) {
        if (!opModeIsActive()) return;

        ElapsedTime timer = new ElapsedTime();
        int settledLoops = 0;
        while (opModeIsActive() && timer.seconds() < timeoutSeconds && settledLoops < 5) {
            filteredVoltage = readVoltage();
            double error = normalize(targetHeading - getHeading());
            if (Math.abs(error) <= toleranceDegrees) {
                settledLoops++;
                setDrivePowers(0.0, 0.0);
            } else {
                settledLoops = 0;
                double power = clip(kp * error, -maxPower, maxPower);
                if (Math.abs(power) < minPower) power = Math.copySign(minPower, error);
                power *= compensation();
                // Positive power turns left: left side backward, right side forward.
                setDrivePowers(-power, power);
            }

            telemetry.addData("Step", "Turn");
            telemetry.addData("Heading", "%.1f (target %.1f)", getHeading(), targetHeading);
            telemetry.update();
            idle();
        }
        setDrivePowers(0.0, 0.0);
    }

    private void pause(double seconds) {
        if (opModeIsActive() && seconds > 0.0) {
            sleep((long) (seconds * 1000.0));
        }
    }

    /** Sets both sides, scaling them down together if either would go past full power. */
    private void setDrivePowers(double leftPower, double rightPower) {
        double max = Math.max(1.0, Math.max(Math.abs(leftPower), Math.abs(rightPower)));
        leftDrive.setPower(leftPower / max);
        rightDrive.setPower(rightPower / max);
    }

    /** Power multiplier for the current battery voltage, or 1.0 if it cannot be read. */
    private double compensation() {
        if (filteredVoltage <= 0.0) return 1.0;
        return nominalVoltage / filteredVoltage;
    }

    /** Lowest valid hub voltage, smoothed. Returns the previous value if none is valid. */
    private double readVoltage() {
        double lowest = Double.POSITIVE_INFINITY;
        for (VoltageSensor sensor : hardwareMap.voltageSensor) {
            double volts = sensor.getVoltage();
            if (volts > 0.0) lowest = Math.min(lowest, volts);
        }
        if (Double.isInfinite(lowest)) return filteredVoltage;
        if (filteredVoltage <= 0.0) return lowest;
        return filteredVoltage + voltageFilter * (lowest - filteredVoltage);
    }

    private double getHeading() {
        return imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
    }

    private static double normalize(double degrees) {
        while (degrees > 180.0) degrees -= 360.0;
        while (degrees <= -180.0) degrees += 360.0;
        return degrees;
    }

    private static double clip(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
