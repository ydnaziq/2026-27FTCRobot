package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;

/** Two-motor arcade drive using gamepad 1 on the FTC Driver Station. */
@TeleOp(name = "Arcade Drive", group = "Drive")
public class ArcadeDrive extends LinearOpMode {
    // Every tuning value is read at INIT from /sdcard/FIRST/tuning/arcade_drive.json.
    // Edit that file and re-INIT to try new values; no rebuild needed.
    // The numbers below are only the defaults used when a key is missing from the file.
    private double maxDrivePower;
    private double mechanismPower;
    private double flywheelTargetRpm;
    private double flywheelCountsPerRevolution;
    private double flywheelStartDelaySeconds;
    private double triggerThreshold;
    private double stickDeadband;

    @Override
    public void runOpMode() throws InterruptedException {
        TuningConfig tuning = TuningConfig.load("arcade_drive");
        // Device names must match the robot configuration exactly (case-sensitive).
        String leftMotorName = tuning.getString("leftMotorName", "leftDrive");
        String rightMotorName = tuning.getString("rightMotorName", "rightDrive");
        String intakeMotorName = tuning.getString("intakeMotorName", "intakeMotor");
        String flywheelMotorName = tuning.getString("flywheelMotorName", "flywheel");
        String continuousServoName = tuning.getString("continuousServoName", "crServo");
        String pollenServoName = tuning.getString("pollenServoName", "pollenServo");

        // Start at half power. Increase toward 1.0 only after testing the drivetrain.
        maxDrivePower = tuning.getDouble("maxDrivePower", 0.50);
        mechanismPower = tuning.getDouble("mechanismPower", 0.80);
        // The flywheel holds a target speed using its encoder, so shots stay consistent
        // as the battery drains. 28 counts per revolution is a bare REV HD Hex motor;
        // multiply by the gear ratio if a gearbox is fitted.
        flywheelTargetRpm = tuning.getDouble("flywheelTargetRpm", 4000.0);
        flywheelCountsPerRevolution = tuning.getDouble("flywheelCountsPerRevolution", 28.0);
        flywheelStartDelaySeconds = tuning.getDouble("flywheelStartDelaySeconds", 0.5);
        triggerThreshold = tuning.getDouble("triggerThreshold", 0.50);
        stickDeadband = tuning.getDouble("stickDeadband", 0.05);

        // 0.5 is the midpoint of the servo range (90 degrees on a typical 180-degree servo).
        double pollenServoStartPosition = tuning.getDouble("pollenServoStartPosition", 0.50);
        double pollenServoUpPosition = tuning.getDouble("pollenServoUpPosition", 1.0);
        double pollenServoDownPosition = tuning.getDouble("pollenServoDownPosition", 0.0);
        
        // Starting directions for mirrored motors. Verify with the wheels off the floor.
        DcMotor.Direction leftDirection =
                tuning.getDirection("leftDirection", DcMotor.Direction.REVERSE);
        DcMotor.Direction rightDirection =
                tuning.getDirection("rightDirection", DcMotor.Direction.FORWARD);
        tuning.save();

        DcMotor leftDrive = hardwareMap.get(DcMotor.class, leftMotorName);
        DcMotor rightDrive = hardwareMap.get(DcMotor.class, rightMotorName);
        DcMotor intakeMotor = hardwareMap.get(DcMotor.class, intakeMotorName);
        DcMotorEx flywheel = hardwareMap.get(DcMotorEx.class, flywheelMotorName);
        CRServo crServo = hardwareMap.get(CRServo.class, continuousServoName);
        Servo pollenServo = hardwareMap.get(Servo.class, pollenServoName);

        try {
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
            intakeMotor.setPower(0.0);
            flywheel.setVelocity(0.0);
            crServo.setPower(0.0);
            pollenServo.setPosition(pollenServoStartPosition);
            leftDrive.setDirection(leftDirection);
            rightDrive.setDirection(rightDirection);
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
            double flywheelTargetTicksPerSecond =
                    flywheelTargetRpm * flywheelCountsPerRevolution / 60.0;

            telemetry.addLine("Ready: Arcade Drive");
            telemetry.addLine("Gamepad 1: left stick forward/back, right stick turn");
            telemetry.addData("Maximum power", "%.0f%%", maxDrivePower * 100.0);
            tuning.report(telemetry);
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
                leftPower = leftPower / denominator * maxDrivePower;
                rightPower = rightPower / denominator * maxDrivePower;

                leftDrive.setPower(leftPower);
                rightDrive.setPower(rightPower);

                // X toggles the intake and CR servo immediately and the flywheel after a short delay.
                boolean currentX = gamepad1.x;
                if (currentX && !previousX) {
                    mechanismsRunning = !mechanismsRunning;
                    if (mechanismsRunning) {
                        flywheelStartTimeNanos = System.nanoTime()
                                + (long) (flywheelStartDelaySeconds * 1_000_000_000L);
                    }
                }
                previousX = currentX;

                boolean flywheelReady = mechanismsRunning
                        && System.nanoTime() >= flywheelStartTimeNanos;
                // Keep the existing bumper controls alongside the X toggle.
                boolean intakeOn = mechanismsRunning || gamepad1.left_bumper;
                boolean flywheelOn = flywheelReady || gamepad1.right_bumper;
                intakeMotor.setPower(intakeOn ? mechanismPower : 0.0);
                flywheel.setVelocity(flywheelOn ? flywheelTargetTicksPerSecond : 0.0);
                double flywheelRpm = flywheel.getVelocity() * 60.0 / flywheelCountsPerRevolution;

                // Treat triggers as buttons above triggerThreshold. If both are pressed, use the stronger one.
                // A held trigger overrides the X toggle, so the left trigger can still reverse it.
                double rightTrigger = gamepad1.right_trigger;
                double leftTrigger = gamepad1.left_trigger;
                double crServoPower = mechanismsRunning ? mechanismPower : 0.0;
                if (rightTrigger > triggerThreshold || leftTrigger > triggerThreshold) {
                    if (rightTrigger > leftTrigger) {
                        crServoPower = mechanismPower;
                    } else if (leftTrigger > rightTrigger) {
                        crServoPower = -mechanismPower;
                    }
                }
                crServo.setPower(crServoPower);

                // Hold A to raise the pollen servo or B to lower it.
                if (gamepad1.a) {
                    pollenServo.setPosition(pollenServoUpPosition);
                } else if (gamepad1.b) {
                    pollenServo.setPosition(pollenServoDownPosition);
                }

                telemetry.addData("Left power", "%.2f", leftPower);
                telemetry.addData("Right power", "%.2f", rightPower);
                telemetry.addData("Intake / flywheel / CR servo", "%s / %s / %s",
                        mechanismsRunning ? "on" : "off",
                        flywheelReady ? "on" : (mechanismsRunning ? "delayed" : "off"),
                        mechanismsRunning ? "on" : "off");
                telemetry.addData("Flywheel RPM", "%.0f / %.0f",
                        flywheelRpm, flywheelOn ? flywheelTargetRpm : 0.0);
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
        if (Math.abs(value) <= stickDeadband) {
            return 0.0;
        }
        return Math.copySign((Math.abs(value) - stickDeadband)
                / (1.0 - stickDeadband), value);
    }
}
