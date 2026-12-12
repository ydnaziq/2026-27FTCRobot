package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

/** Low-speed encoder-based straight move for initial autonomous calibration. */
@Autonomous(name = "Encoder Park (Prototype)", group = "Autonomous")
public class EncoderParkAuto extends LinearOpMode {
    // Every tuning value is read at INIT from /sdcard/FIRST/tuning/encoder_park.json.
    // Edit that file and re-INIT to try new values; no rebuild needed.
    // The numbers below are only the defaults used when a key is missing from the file.
    private static final double MM_PER_INCH = 25.4;

    @Override
    public void runOpMode() throws InterruptedException {
        TuningConfig tuning = TuningConfig.load("encoder_park");
        String leftMotorName = tuning.getString("leftMotorName", "leftDrive");
        String rightMotorName = tuning.getString("rightMotorName", "rightDrive");

        // Starter bot base uses 90 mm wheels. This estimate assumes the documented
        // 18.9:1 UltraPlanetary reduction, 28 encoder counts per motor revolution,
        // and a 1:1 chain ratio.
        double wheelDiameterMm = tuning.getDouble("wheelDiameterMm", 90.0);
        double motorCountsPerRevolution = tuning.getDouble("motorCountsPerRevolution", 28.0);
        double gearReduction = tuning.getDouble("gearReduction", 18.9);

        // Calibrate on the assembled robot: multiply this by target / measured distance.
        double countsPerInchCorrection = tuning.getDouble("countsPerInchCorrection", 1.0);
        double countsPerInch = motorCountsPerRevolution * gearReduction
                / (Math.PI * wheelDiameterMm / MM_PER_INCH) * countsPerInchCorrection;

        // A short calibration move, not yet a field-specific parking distance.
        double driveDistanceInches = tuning.getDouble("driveDistanceInches", 12.0);
        double drivePower = tuning.getDouble("drivePower", 0.20);
        double moveTimeoutSeconds = tuning.getDouble("moveTimeoutSeconds", 4.0);

        // Encoder synchronization PID. Output is a power adjustment applied in
        // opposite directions to the two sides. Tune after observing encoder error.
        double syncKp = tuning.getDouble("syncKp", 0.0020);
        double syncKi = tuning.getDouble("syncKi", 0.00002);
        double syncKd = tuning.getDouble("syncKd", 0.00010);
        double maxSyncCorrection = tuning.getDouble("maxSyncCorrection", 0.10);
        double maxIntegralErrorTickSeconds =
                tuning.getDouble("maxIntegralErrorTickSeconds", 200.0);

        DcMotor.Direction leftDirection =
                tuning.getDirection("leftDirection", DcMotor.Direction.REVERSE);
        DcMotor.Direction rightDirection =
                tuning.getDirection("rightDirection", DcMotor.Direction.FORWARD)
                ;
        // Forward motion was observed as negative left counts and positive right counts.
        int leftEncoderSign = tuning.getInt("leftEncoderSign", -1);
        int rightEncoderSign = tuning.getInt("rightEncoderSign", 1);
        tuning.save();

        DcMotorEx leftDrive = hardwareMap.get(DcMotorEx.class, leftMotorName);
        DcMotorEx rightDrive = hardwareMap.get(DcMotorEx.class, rightMotorName);

        try {
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
            leftDrive.setDirection(leftDirection);
            rightDrive.setDirection(rightDirection);
            leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            leftDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            rightDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            leftDrive.setTargetPosition(0);
            rightDrive.setTargetPosition(0);
            leftDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            rightDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);

            int targetTicks = (int) Math.round(driveDistanceInches * countsPerInch);
            telemetry.addLine("Encoder Park calibration prototype");
            telemetry.addData("Move", "%.1f in at %.0f%% power",
                    driveDistanceInches, drivePower * 100.0);
            telemetry.addData("Estimated counts/in", "%.1f", countsPerInch);
            telemetry.addData("Target counts", targetTicks);
            telemetry.addLine("Verify clear path and motor direction before START.");
            tuning.report(telemetry);
            telemetry.update();

            waitForStart();
            if (opModeIsActive()) {
                int leftTargetTicks = leftEncoderSign * targetTicks;
                int rightTargetTicks = rightEncoderSign * targetTicks;

                leftDrive.setTargetPosition(leftTargetTicks);
                rightDrive.setTargetPosition(rightTargetTicks);

                long deadline = System.nanoTime()
                        + (long) (moveTimeoutSeconds * 1_000_000_000L);
                long previousTime = System.nanoTime();
                double integralError = 0.0;
                double previousError = 0.0;
                double correction = 0.0;
                while (opModeIsActive()
                        && (leftDrive.isBusy() || rightDrive.isBusy())
                        && System.nanoTime() < deadline) {
                    long now = System.nanoTime();
                    double dt = Math.max((now - previousTime) / 1_000_000_000.0, 0.001);

                    int leftPosition = leftDrive.getCurrentPosition();
                    int rightPosition = rightDrive.getCurrentPosition();

                    double leftProgress = leftPosition * leftEncoderSign;
                    double rightProgress = rightPosition * rightEncoderSign;

                    double error = leftProgress - rightProgress;

                    double leftRpm = leftDrive.getVelocity() * leftEncoderSign
                            * 60.0 / motorCountsPerRevolution;
                    double rightRpm = rightDrive.getVelocity() * rightEncoderSign
                            * 60.0 / motorCountsPerRevolution;

                    integralError = clip(integralError + error * dt,
                            -maxIntegralErrorTickSeconds,
                            maxIntegralErrorTickSeconds);

                    double derivativeError = (error - previousError) / dt;

                    correction = clip(syncKp * error + syncKi * integralError
                                    + syncKd * derivativeError,
                            -maxSyncCorrection, maxSyncCorrection);

                    // Positive error means the left side is ahead, so slow it
                    // and increase the right side's power to synchronize travel.
                    leftDrive.setPower(clip(drivePower - correction, 0.0, 1.0));
                    rightDrive.setPower(clip(drivePower + correction, 0.0, 1.0));

                    telemetry.addData("Left encoder", "%d / %d",
                            leftPosition, leftTargetTicks);
                    telemetry.addData("Right encoder", "%d / %d",
                            rightPosition, rightTargetTicks);
                    telemetry.addData("Encoder difference", "%.0f ticks", error);
                    telemetry.addData("PID correction", "%.3f power", correction);
                    telemetry.addData("Left motor RPM", "%.0f", leftRpm);
                    telemetry.addData("Right motor RPM", "%.0f", rightRpm);
                    telemetry.update();
                    previousTime = now;
                    previousError = error;
                    idle();
                }
                telemetry.addData("Move result", "%s",
                        leftDrive.isBusy() || rightDrive.isBusy() ? "timed out" : "complete");
            }
        } finally {
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
            leftDrive.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            rightDrive.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }

        telemetry.addLine("Motors stopped.");
        telemetry.update();
    }

    private static double clip(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
