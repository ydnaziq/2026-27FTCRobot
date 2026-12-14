package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

/**
 * Low-speed encoder move for checking the drive encoders and calibrating counts per
 * inch. The Control Hub IMU keeps the robot straight. Not a match autonomous.
 */
@Autonomous(name = "Encoder Park (Prototype)", group = "Autonomous")
public class EncoderParkAuto extends LinearOpMode {
    private static final double MM_PER_INCH = 25.4;
    private static final double HEADING_KP = 0.02; // steering per degree of heading error
    private static final double MAX_STEER = 0.10;

    @Override
    public void runOpMode() {
        // Every tuning value is read at INIT from /sdcard/FIRST/tuning/encoder_park.json.
        TuningConfig tuning = TuningConfig.load("encoder_park");
        String leftMotorName = tuning.getString("leftMotorName", "leftDrive");
        String rightMotorName = tuning.getString("rightMotorName", "rightDrive");
        // setDirection() reverses the encoder reading along with the power, so with
        // correct wiring both encoders count up when the robot drives forward.
        DcMotor.Direction leftDirection =
                tuning.getDirection("leftDirection", DcMotor.Direction.REVERSE);
        DcMotor.Direction rightDirection =
                tuning.getDirection("rightDirection", DcMotor.Direction.FORWARD);

        // 90 mm wheels, 18.9:1 UltraPlanetary, 28 counts per motor revolution, 1:1 chain.
        double wheelDiameterMm = tuning.getDouble("wheelDiameterMm", 90.0);
        double motorCountsPerRevolution = tuning.getDouble("motorCountsPerRevolution", 28.0);
        double gearReduction = tuning.getDouble("gearReduction", 18.9);
        // Calibrate: multiply this by target / measured distance.
        double countsPerInchCorrection = tuning.getDouble("countsPerInchCorrection", 1.0);
        double driveDistanceInches = tuning.getDouble("driveDistanceInches", 12.0);
        double drivePower = tuning.getDouble("drivePower", 0.20);
        double moveTimeoutSeconds = tuning.getDouble("moveTimeoutSeconds", 4.0);
        tuning.save();

        double countsPerInch = motorCountsPerRevolution * gearReduction
                / (Math.PI * wheelDiameterMm / MM_PER_INCH) * countsPerInchCorrection;
        int targetTicks = (int) Math.round(driveDistanceInches * countsPerInch);

        DcMotor leftDrive = hardwareMap.get(DcMotor.class, leftMotorName);
        DcMotor rightDrive = hardwareMap.get(DcMotor.class, rightMotorName);
        IMU imu = hardwareMap.get(IMU.class, "imu");
        imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(
                BiobuzzParkBase.HUB_LOGO, BiobuzzParkBase.HUB_USB)));

        leftDrive.setDirection(leftDirection);
        rightDrive.setDirection(rightDirection);
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        leftDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        rightDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);

        telemetry.addLine("Encoder Park calibration");
        telemetry.addData("Move", "%.1f in at %.0f%% power",
                driveDistanceInches, drivePower * 100.0);
        telemetry.addData("Counts/in", "%.1f, target %d counts", countsPerInch, targetTicks);
        telemetry.addLine("Verify clear path and motor direction before START.");
        tuning.report(telemetry);
        telemetry.update();

        waitForStart();
        imu.resetYaw();

        try {
            leftDrive.setTargetPosition(targetTicks);
            rightDrive.setTargetPosition(targetTicks);
            leftDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            rightDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);

            ElapsedTime timer = new ElapsedTime();
            while (opModeIsActive() && timer.seconds() < moveTimeoutSeconds
                    && (leftDrive.isBusy() || rightDrive.isBusy())) {
                double heading = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
                // Hold heading 0. Positive heading means the robot turned left,
                // so speed up the left side and slow the right side.
                double steer = Math.max(-MAX_STEER, Math.min(MAX_STEER, HEADING_KP * heading));
                leftDrive.setPower(drivePower + steer);
                rightDrive.setPower(drivePower - steer);

                telemetry.addData("Left encoder", "%d / %d",
                        leftDrive.getCurrentPosition(), targetTicks);
                telemetry.addData("Right encoder", "%d / %d",
                        rightDrive.getCurrentPosition(), targetTicks);
                telemetry.addData("Heading", "%.1f deg (steer %.3f)", heading, steer);
                telemetry.update();
            }
            telemetry.addData("Move result",
                    leftDrive.isBusy() || rightDrive.isBusy() ? "timed out" : "complete");
        } finally {
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
            leftDrive.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            rightDrive.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }
        telemetry.addLine("Motors stopped.");
        telemetry.update();
    }
}
