package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

/**
 * Shared BIOBUZZ LEAVE + AUTO PARK path. BiobuzzParkZoneLeft and BiobuzzParkZoneRight
 * are the two Driver Station entries. See TeamCode/AUTONOMOUS.md for setup.
 *
 * Path: drive forward off the wall (LEAVE), turn 90 degrees toward the LOADING ZONE,
 * drive forward into it (PARK). Straight moves are timed with battery-compensated
 * power; the Control Hub IMU keeps the robot straight and makes the turn.
 */
public abstract class BiobuzzParkBase extends LinearOpMode {
    /** True when the LOADING ZONE is on the robot's left at the start. */
    protected abstract boolean zoneOnLeft();

    // How the Control Hub is mounted. During INIT, turning the robot left by hand
    // must make the displayed heading go UP; if not, fix these and rebuild.
    // EncoderParkAuto uses these too.
    static final RevHubOrientationOnRobot.LogoFacingDirection HUB_LOGO =
            RevHubOrientationOnRobot.LogoFacingDirection.UP;
    static final RevHubOrientationOnRobot.UsbFacingDirection HUB_USB =
            RevHubOrientationOnRobot.UsbFacingDirection.FORWARD;

    private static final double NOMINAL_VOLTAGE = 12.0; // power is scaled by this / battery
    private static final double HEADING_KP = 0.02;      // steering while driving straight
    private static final double MAX_STEER = 0.20;
    private static final double TURN_KP = 0.015;
    private static final double TURN_MAX_POWER = 0.30;
    private static final double TURN_MIN_POWER = 0.10;  // enough to keep the robot turning
    private static final double TURN_TOLERANCE_DEGREES = 2.0;
    private static final double TURN_TIMEOUT_SECONDS = 3.0;
    private static final long SETTLE_MS = 300;          // pause before and after the turn

    private DcMotor leftDrive;
    private DcMotor rightDrive;
    private IMU imu;

    @Override
    public void runOpMode() {
        boolean left = zoneOnLeft();
        String prefix = left ? "zoneLeft_" : "zoneRight_";

        // Values to tune at the field, from /sdcard/FIRST/tuning/biobuzz_park.json.
        TuningConfig tuning = TuningConfig.load("biobuzz_park");
        String leftMotorName = tuning.getString("leftMotorName", "leftDrive");
        String rightMotorName = tuning.getString("rightMotorName", "rightDrive");
        DcMotor.Direction leftDirection =
                tuning.getDirection("leftDirection", DcMotor.Direction.REVERSE);
        DcMotor.Direction rightDirection =
                tuning.getDirection("rightDirection", DcMotor.Direction.FORWARD);
        double startDelaySeconds = tuning.getDouble(prefix + "startDelaySeconds", 0.0);
        double leaveSeconds = tuning.getDouble(prefix + "leaveSeconds", 0.5);
        double parkSeconds = tuning.getDouble(prefix + "parkSeconds", 1.5);
        double drivePower = tuning.getDouble("drivePower", 0.30);
        tuning.save();

        leftDrive = hardwareMap.get(DcMotor.class, leftMotorName);
        rightDrive = hardwareMap.get(DcMotor.class, rightMotorName);
        leftDrive.setDirection(leftDirection);
        rightDrive.setDirection(rightDirection);
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        leftDrive.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        rightDrive.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        imu = hardwareMap.get(IMU.class, "imu");
        imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(HUB_LOGO, HUB_USB)));

        // Positive heading = left (counter-clockwise).
        double parkHeading = left ? 90.0 : -90.0;
        while (opModeInInit()) {
            telemetry.addLine("PARK: ZONE ON " + (left ? "LEFT" : "RIGHT"));
            telemetry.addLine("Start " + (left ? "red A4 / blue F3" : "red A6 / blue F1")
                    + ", back on the ALLIANCE wall, facing into the field.");
            telemetry.addData("Battery", "%.2f V", readVoltage());
            telemetry.addData("Heading (turn left by hand = goes up)", "%.1f", getHeading());
            tuning.report(telemetry);
            telemetry.update();
        }
        imu.resetYaw();

        try {
            sleep((long) (startDelaySeconds * 1000));
            driveTimed(leaveSeconds, drivePower, 0.0);         // LEAVE
            sleep(SETTLE_MS);
            turnTo(parkHeading);
            sleep(SETTLE_MS);
            driveTimed(parkSeconds, drivePower, parkHeading);  // PARK
        } finally {
            // G403: the robot must be motionless between AUTO and TELEOP.
            setDrivePowers(0.0, 0.0);
        }
    }

    /** Drives for a set time at battery-compensated power, steering to hold a heading. */
    private void driveTimed(double seconds, double power, double heading) {
        double compensated = power * NOMINAL_VOLTAGE / readVoltage();
        ElapsedTime timer = new ElapsedTime();
        while (opModeIsActive() && timer.seconds() < seconds) {
            double steer = clip(HEADING_KP * headingError(heading), -MAX_STEER, MAX_STEER);
            // Positive error means turn left: slow the left side, speed up the right.
            setDrivePowers(compensated - steer, compensated + steer);
            telemetry.addData("Drive", "%.2f / %.2f s, heading %.1f",
                    timer.seconds(), seconds, getHeading());
            telemetry.update();
        }
        setDrivePowers(0.0, 0.0);
    }

    /** Turns in place to a heading (degrees, left positive) using the IMU. */
    private void turnTo(double heading) {
        ElapsedTime timer = new ElapsedTime();
        while (opModeIsActive() && timer.seconds() < TURN_TIMEOUT_SECONDS) {
            double error = headingError(heading);
            if (Math.abs(error) <= TURN_TOLERANCE_DEGREES) break;
            double power = clip(TURN_KP * error, -TURN_MAX_POWER, TURN_MAX_POWER);
            if (Math.abs(power) < TURN_MIN_POWER) power = Math.copySign(TURN_MIN_POWER, error);
            setDrivePowers(-power, power); // positive power turns left
            telemetry.addData("Turn", "heading %.1f, target %.1f", getHeading(), heading);
            telemetry.update();
        }
        setDrivePowers(0.0, 0.0);
    }

    /** Sets both sides, scaling them down together if either would pass full power. */
    private void setDrivePowers(double leftPower, double rightPower) {
        double max = Math.max(1.0, Math.max(Math.abs(leftPower), Math.abs(rightPower)));
        leftDrive.setPower(leftPower / max);
        rightDrive.setPower(rightPower / max);
    }

    /** Lowest hub battery voltage, or NOMINAL_VOLTAGE (no compensation) if unreadable. */
    private double readVoltage() {
        double lowest = Double.POSITIVE_INFINITY;
        for (VoltageSensor sensor : hardwareMap.voltageSensor) {
            double volts = sensor.getVoltage();
            if (volts > 0.0) lowest = Math.min(lowest, volts);
        }
        return Double.isInfinite(lowest) ? NOMINAL_VOLTAGE : lowest;
    }

    private double getHeading() {
        return imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
    }

    /** Degrees to turn to reach heading, from -180 to 180 (positive = left). */
    private double headingError(double heading) {
        double error = heading - getHeading();
        while (error > 180.0) error -= 360.0;
        while (error <= -180.0) error += 360.0;
        return error;
    }

    private static double clip(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
