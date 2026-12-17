package org.firstinspires.ftc.teamcode;

import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;

/**
 * Two-motor arcade drive using gamepad 1 on the FTC Driver Station.
 *
 * The public static fields below can be changed live from FTC Dashboard
 * (http://192.168.43.1:8080/dash on the Control Hub Wi-Fi). Device names and
 * directions take effect at the next INIT; the rest take effect immediately.
 * Dashboard changes are lost when the robot app restarts: copy good values here.
 */
@Config
@TeleOp(name = "Arcade Drive", group = "Drive")
public class ArcadeDrive extends LinearOpMode {
    // Device names must match the robot configuration exactly (case-sensitive).
    // DriveTestAuto uses the drive motor names and directions from here too.
    public static String LEFT_MOTOR_NAME = "leftDrive";
    public static String RIGHT_MOTOR_NAME = "rightDrive";
    public static String INTAKE_MOTOR_NAME = "intakeMotor";
    public static String FLYWHEEL_MOTOR_NAME = "flywheel";
    public static String CONTINUOUS_SERVO_NAME = "crServo";
    public static String POLLEN_SERVO_NAME = "pollenServo";

    // Starting directions for mirrored motors. Verify with the wheels off the floor.
    public static DcMotor.Direction LEFT_DIRECTION = DcMotor.Direction.REVERSE;
    public static DcMotor.Direction RIGHT_DIRECTION = DcMotor.Direction.FORWARD;

    // Start at half power. Increase toward 1.0 only after testing the drivetrain.
    public static double MAX_DRIVE_POWER = 0.50;
    public static double MECHANISM_POWER = 0.80;
    // The flywheel holds a target speed using its encoder, so shots stay consistent
    // as the battery drains. 28 counts per revolution is a bare REV HD Hex motor;
    // multiply by the gear ratio if a gearbox is fitted.
    public static double FLYWHEEL_TARGET_RPM = 4000.0;
    public static double FLYWHEEL_COUNTS_PER_REVOLUTION = 28.0;
    public static double FLYWHEEL_START_DELAY_SECONDS = 0.5;
    public static double TRIGGER_THRESHOLD = 0.50;
    public static double STICK_DEADBAND = 0.05;

    // 0.5 is the midpoint of the servo range (90 degrees on a typical 180-degree servo).
    public static double POLLEN_SERVO_START_POSITION = 0.50;
    public static double POLLEN_SERVO_UP_POSITION = 1.0;
    public static double POLLEN_SERVO_DOWN_POSITION = 0.0;

    @Override
    public void runOpMode() throws InterruptedException {
        DcMotor leftDrive = hardwareMap.get(DcMotor.class, LEFT_MOTOR_NAME);
        DcMotor rightDrive = hardwareMap.get(DcMotor.class, RIGHT_MOTOR_NAME);
        DcMotor intakeMotor = hardwareMap.get(DcMotor.class, INTAKE_MOTOR_NAME);
        DcMotorEx flywheel = hardwareMap.get(DcMotorEx.class, FLYWHEEL_MOTOR_NAME);
        CRServo crServo = hardwareMap.get(CRServo.class, CONTINUOUS_SERVO_NAME);
        Servo pollenServo = hardwareMap.get(Servo.class, POLLEN_SERVO_NAME);

        try {
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
            intakeMotor.setPower(0.0);
            flywheel.setVelocity(0.0);
            crServo.setPower(0.0);
            pollenServo.setPosition(POLLEN_SERVO_START_POSITION);
            leftDrive.setDirection(LEFT_DIRECTION);
            rightDrive.setDirection(RIGHT_DIRECTION);
            leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

            // REV HD Hex + stacked 5:1 and 4:1 UltraPlanetary cartridges:
            // nominal 20:1 (actual about 18.9:1). Power control needs no gear math.
            leftDrive.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            rightDrive.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            intakeMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            // Velocity control needs the flywheel's encoder cable plugged in.
            flywheel.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            telemetry.addLine("Ready: Arcade Drive");
            telemetry.addLine("Gamepad 1: left stick forward/back, right stick turn");
            telemetry.addData("Maximum power", "%.0f%%", MAX_DRIVE_POWER * 100.0);
            telemetry.addLine("Tune at http://192.168.43.1:8080/dash");
            telemetry.update();

            waitForStart();

            boolean mechanismsRunning = false;
            boolean previousX = false;
            long flywheelStartTimeNanos = 0L;

            while (opModeIsActive()) {
                // Gamepad Y is negative when pushed forward; negate it here.
                double forward = applyDeadband(-gamepad1.left_stick_y);
                double turn = applyDeadband(gamepad1.right_stick_x);

                double leftPower = forward + turn;
                double rightPower = forward - turn;

                // Scale both sides together to preserve steering at full stick.
                double denominator = Math.max(1.0,
                        Math.max(Math.abs(leftPower), Math.abs(rightPower)));
                leftPower = leftPower / denominator * MAX_DRIVE_POWER;
                rightPower = rightPower / denominator * MAX_DRIVE_POWER;

                leftDrive.setPower(leftPower);
                rightDrive.setPower(rightPower);

                // X toggles the intake and CR servo immediately and the flywheel after a short delay.
                boolean currentX = gamepad1.x;
                if (currentX && !previousX) {
                    mechanismsRunning = !mechanismsRunning;
                    if (mechanismsRunning) {
                        flywheelStartTimeNanos = System.nanoTime()
                                + (long) (FLYWHEEL_START_DELAY_SECONDS * 1_000_000_000L);
                    }
                }
                previousX = currentX;

                boolean flywheelReady = mechanismsRunning
                        && System.nanoTime() >= flywheelStartTimeNanos;
                // Keep the existing bumper controls alongside the X toggle.
                boolean intakeOn = mechanismsRunning || gamepad1.left_bumper;
                boolean flywheelOn = flywheelReady || gamepad1.right_bumper;
                intakeMotor.setPower(intakeOn ? MECHANISM_POWER : 0.0);
                double flywheelTargetTicksPerSecond =
                        FLYWHEEL_TARGET_RPM * FLYWHEEL_COUNTS_PER_REVOLUTION / 60.0;
                flywheel.setVelocity(flywheelOn ? flywheelTargetTicksPerSecond : 0.0);
                double flywheelRpm =
                        flywheel.getVelocity() * 60.0 / FLYWHEEL_COUNTS_PER_REVOLUTION;

                // Treat triggers as buttons above TRIGGER_THRESHOLD. If both are pressed, use the stronger one.
                // A held trigger overrides the X toggle, so the left trigger can still reverse it.
                double rightTrigger = gamepad1.right_trigger;
                double leftTrigger = gamepad1.left_trigger;
                double crServoPower = mechanismsRunning ? MECHANISM_POWER : 0.0;
                if (rightTrigger > TRIGGER_THRESHOLD || leftTrigger > TRIGGER_THRESHOLD) {
                    if (rightTrigger > leftTrigger) {
                        crServoPower = MECHANISM_POWER;
                    } else if (leftTrigger > rightTrigger) {
                        crServoPower = -MECHANISM_POWER;
                    }
                }
                crServo.setPower(crServoPower);

                // Hold A to raise the pollen servo or B to lower it.
                if (gamepad1.a) {
                    pollenServo.setPosition(POLLEN_SERVO_UP_POSITION);
                } else if (gamepad1.b) {
                    pollenServo.setPosition(POLLEN_SERVO_DOWN_POSITION);
                }

                telemetry.addData("Left power", "%.2f", leftPower);
                telemetry.addData("Right power", "%.2f", rightPower);
                telemetry.addData("Intake / flywheel / CR servo", "%s / %s / %s",
                        mechanismsRunning ? "on" : "off",
                        flywheelReady ? "on" : (mechanismsRunning ? "delayed" : "off"),
                        mechanismsRunning ? "on" : "off");
                telemetry.addData("Flywheel RPM", "%.0f / %.0f",
                        flywheelRpm, flywheelOn ? FLYWHEEL_TARGET_RPM : 0.0);
                telemetry.update();
                idle();
            }
        } finally {
            // Stop on Driver Station STOP, interruption, or an OpMode error.
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
            intakeMotor.setPower(0.0);
            flywheel.setPower(0.0);
            crServo.setPower(0.0);
        }
    }

    private double applyDeadband(double value) {
        if (Math.abs(value) <= STICK_DEADBAND) {
            return 0.0;
        }
        return Math.copySign((Math.abs(value) - STICK_DEADBAND)
                / (1.0 - STICK_DEADBAND), value);
    }
}
