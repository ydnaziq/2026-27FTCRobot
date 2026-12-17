package org.firstinspires.ftc.teamcode;

import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

/**
 * Team LEAVE + AUTO PARK auto using the drive encoders.
 *
 * Path: drive forward off the wall (LEAVE), turn 90 degrees toward the LOADING ZONE,
 * drive forward into it (PARK). Straight moves use RUN_TO_POSITION; the Control Hub
 * IMU keeps the robot straight and makes the turn.
 *
 * During INIT, press X on gamepad 1 for zone LEFT (start red A4 / blue F3) or B for
 * zone RIGHT (start red A6 / blue F1). It starts on LEFT.
 *
 * The public static fields can be changed from FTC Dashboard
 * (http://192.168.43.1:8080/dash); changes take effect at the next INIT.
 */
@Config
@Autonomous(name = "Encoder Park", group = "Autonomous", preselectTeleOp = "Arcade Drive")
public class EncoderParkAuto extends LinearOpMode {
    private static final double MM_PER_INCH = 25.4;     // 1 inch is exactly 25.4 mm
    private static final double HEADING_KP = 0.02;      // steering per degree of heading error
    private static final double MAX_STEER = 0.20;
    private static final double TURN_KP = 0.015;
    private static final double TURN_MAX_POWER = 0.30;
    private static final double TURN_MIN_POWER = 0.10;  // enough to keep the robot turning
    private static final double TURN_TOLERANCE_DEGREES = 2.0;
    private static final double TURN_TIMEOUT_SECONDS = 3.0;
    private static final long SETTLE_MS = 300;          // pause before and after the turn

    public static String LEFT_MOTOR_NAME = "leftDrive";
    public static String RIGHT_MOTOR_NAME = "rightDrive";
    // setDirection() reverses the encoder reading along with the power, so with
    // correct wiring both encoders count up when the robot drives forward.
    public static DcMotor.Direction LEFT_DIRECTION = DcMotor.Direction.REVERSE;
    public static DcMotor.Direction RIGHT_DIRECTION = DcMotor.Direction.FORWARD;

    // 90 mm wheels, 18.9:1 UltraPlanetary, 28 counts per motor revolution, 1:1 chain.
    public static double WHEEL_DIAMETER_MM = 90.0;
    public static double MOTOR_COUNTS_PER_REVOLUTION = 28.0;
    public static double GEAR_REDUCTION = 18.9;
    // Calibrate: multiply this by target / measured distance.
    public static double COUNTS_PER_INCH_CORRECTION = 1.0;

    // The path. Targets: 6-7 in gap to the wall after LEAVE, front of the robot
    // mid-zone after PARK (about 14-15 in). See TeamCode/AUTONOMOUS.md.
    public static double ZONE_LEFT_START_DELAY_SECONDS = 0.0;
    public static double ZONE_LEFT_LEAVE_INCHES = 6.5;
    public static double ZONE_LEFT_PARK_INCHES = 14.5;
    public static double ZONE_RIGHT_START_DELAY_SECONDS = 0.0;
    public static double ZONE_RIGHT_LEAVE_INCHES = 6.5;
    public static double ZONE_RIGHT_PARK_INCHES = 14.5;
    public static double DRIVE_POWER = 0.30;
    public static double MOVE_TIMEOUT_SECONDS = 4.0;

    private DcMotor leftDrive;
    private DcMotor rightDrive;
    private IMU imu;
    private double countsPerInch;

    @Override
    public void runOpMode() {
        leftDrive = hardwareMap.get(DcMotor.class, LEFT_MOTOR_NAME);
        rightDrive = hardwareMap.get(DcMotor.class, RIGHT_MOTOR_NAME);
        imu = hardwareMap.get(IMU.class, "imu");
        imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(
                BiobuzzParkBase.HUB_LOGO, BiobuzzParkBase.HUB_USB)));

        leftDrive.setDirection(LEFT_DIRECTION);
        rightDrive.setDirection(RIGHT_DIRECTION);
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        // Zero both encoders, then use plain power until a drive move starts.
        leftDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        rightDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        leftDrive.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        rightDrive.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        // Pick the zone during INIT: X = LEFT, B = RIGHT.
        boolean left = true;
        while (opModeInInit()) {
            if (gamepad1.x) left = true;
            if (gamepad1.b) left = false;
            telemetry.addLine("ZONE: " + (left ? "LEFT" : "RIGHT") + "   (X = LEFT, B = RIGHT)");
            telemetry.addLine("Start " + (left ? "red A4 / blue F3" : "red A6 / blue F1")
                    + ", back on the ALLIANCE wall, facing into the field.");
            telemetry.addData("Encoders (left / right)", "%d / %d",
                    leftDrive.getCurrentPosition(), rightDrive.getCurrentPosition());
            telemetry.addData("Heading (turn left by hand = goes up)", "%.1f", getHeading());
            telemetry.update();
        }
        imu.resetYaw();

        // Copy the values at START so a Dashboard change can't alter a run in progress.
        countsPerInch = MOTOR_COUNTS_PER_REVOLUTION * GEAR_REDUCTION
                / (Math.PI * WHEEL_DIAMETER_MM / MM_PER_INCH) * COUNTS_PER_INCH_CORRECTION;
        double startDelaySeconds =
                left ? ZONE_LEFT_START_DELAY_SECONDS : ZONE_RIGHT_START_DELAY_SECONDS;
        double leaveInches = left ? ZONE_LEFT_LEAVE_INCHES : ZONE_RIGHT_LEAVE_INCHES;
        double parkInches = left ? ZONE_LEFT_PARK_INCHES : ZONE_RIGHT_PARK_INCHES;
        double drivePower = DRIVE_POWER;
        // Positive heading = left (counter-clockwise).
        double parkHeading = left ? 90.0 : -90.0;

        try {
            sleep((long) (startDelaySeconds * 1000));
            driveInches(leaveInches, drivePower, 0.0);         // LEAVE
            sleep(SETTLE_MS);
            turnTo(parkHeading);
            sleep(SETTLE_MS);
            driveInches(parkInches, drivePower, parkHeading);  // PARK
        } finally {
            // G403: the robot must be motionless between AUTO and TELEOP.
            setDrivePowers(0.0, 0.0);
        }
    }

    /** Drives forward a distance using the encoders, steering with the IMU to hold a heading. */
    private void driveInches(double inches, double power, double heading) {
        // Each move is relative to where the wheels are now.
        int moveCounts = (int) Math.round(inches * countsPerInch);
        // Set the target first, then switch to RUN_TO_POSITION.
        leftDrive.setTargetPosition(leftDrive.getCurrentPosition() + moveCounts);
        rightDrive.setTargetPosition(rightDrive.getCurrentPosition() + moveCounts);
        leftDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);
        rightDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);

        ElapsedTime timer = new ElapsedTime();
        // Stop when EITHER wheel reaches its target (&&), or after the timeout.
        while (opModeIsActive() && timer.seconds() < MOVE_TIMEOUT_SECONDS
                && leftDrive.isBusy() && rightDrive.isBusy()) {
            double steer = clip(HEADING_KP * headingError(heading), -MAX_STEER, MAX_STEER);
            // Positive error means turn left: slow the left side, speed up the right.
            // In RUN_TO_POSITION the power is the top speed and must stay positive.
            setDrivePowers(power - steer, power + steer);
            telemetry.addData("Left / right counts", "%d / %d of %d",
                    leftDrive.getCurrentPosition(), rightDrive.getCurrentPosition(), moveCounts);
            telemetry.addData("Heading", "%.1f", getHeading());
            telemetry.update();
        }
        setDrivePowers(0.0, 0.0);
        // Back to plain power for the IMU turn.
        leftDrive.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        rightDrive.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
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
