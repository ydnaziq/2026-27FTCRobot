package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

/** Low-speed encoder-based straight move for initial autonomous calibration. */
@Autonomous(name = "Encoder Park (Prototype)", group = "Autonomous")
public class EncoderParkAuto extends LinearOpMode {
    private static final String LEFT_MOTOR_NAME = "leftDrive";
    private static final String RIGHT_MOTOR_NAME = "rightDrive";

    // Starter bot base uses 90 mm wheels. This estimate assumes the documented
    // 18.9:1 UltraPlanetary reduction, 28 encoder counts per motor revolution,
    // and a 1:1 chain ratio. Calibrate COUNTS_PER_INCH on the assembled robot.
    private static final double WHEEL_DIAMETER_MM = 90.0;
    private static final double MOTOR_COUNTS_PER_REVOLUTION = 28.0;
    private static final double GEAR_REDUCTION = 18.9;
    private static final double MM_PER_INCH = 25.4;
    private static final double COUNTS_PER_INCH =
            MOTOR_COUNTS_PER_REVOLUTION * GEAR_REDUCTION
                    / (Math.PI * WHEEL_DIAMETER_MM / MM_PER_INCH);

    // A short calibration move, not yet a field-specific parking distance.
    private static final double DRIVE_DISTANCE_INCHES = 12.0;
    private static final double DRIVE_POWER = 0.20;
    private static final double MOVE_TIMEOUT_SECONDS = 4.0;

    // Encoder synchronization PID. Output is a power adjustment applied in
    // opposite directions to the two sides. Tune after observing encoder error.
    private static final double SYNC_KP = 0.0020;
    private static final double SYNC_KI = 0.00002;
    private static final double SYNC_KD = 0.00010;
    private static final double MAX_SYNC_CORRECTION = 0.10;
    private static final double MAX_INTEGRAL_ERROR_TICKS_SECONDS = 200.0;

    private static final DcMotor.Direction LEFT_DIRECTION = DcMotor.Direction.REVERSE;
    private static final DcMotor.Direction RIGHT_DIRECTION = DcMotor.Direction.FORWARD;
    // Forward motion was observed as negative left counts and positive right counts.
    private static final int LEFT_ENCODER_SIGN = -1;
    private static final int RIGHT_ENCODER_SIGN = 1;

    @Override
    public void runOpMode() throws InterruptedException {
        DcMotorEx leftDrive = hardwareMap.get(DcMotorEx.class, LEFT_MOTOR_NAME);
        DcMotorEx rightDrive = hardwareMap.get(DcMotorEx.class, RIGHT_MOTOR_NAME);

        try {
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
            leftDrive.setDirection(LEFT_DIRECTION);
            rightDrive.setDirection(RIGHT_DIRECTION);
            leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            leftDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            rightDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            leftDrive.setTargetPosition(0);
            rightDrive.setTargetPosition(0);
            leftDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            rightDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);

            int targetTicks = (int) Math.round(DRIVE_DISTANCE_INCHES * COUNTS_PER_INCH);
            telemetry.addLine("Encoder Park calibration prototype");
            telemetry.addData("Move", "%.1f in at %.0f%% power",
                    DRIVE_DISTANCE_INCHES, DRIVE_POWER * 100.0);
            telemetry.addData("Estimated counts/in", "%.1f", COUNTS_PER_INCH);
            telemetry.addData("Target counts", targetTicks);
            telemetry.addLine("Verify clear path and motor direction before START.");
            telemetry.update();

            waitForStart();
            if (opModeIsActive()) {
                int leftTargetTicks = LEFT_ENCODER_SIGN * targetTicks;
                int rightTargetTicks = RIGHT_ENCODER_SIGN * targetTicks;
                leftDrive.setTargetPosition(leftTargetTicks);
                rightDrive.setTargetPosition(rightTargetTicks);
                long deadline = System.nanoTime()
                        + (long) (MOVE_TIMEOUT_SECONDS * 1_000_000_000L);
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
                    double leftProgress = leftPosition * LEFT_ENCODER_SIGN;
                    double rightProgress = rightPosition * RIGHT_ENCODER_SIGN;
                    double error = leftProgress - rightProgress;
                    double leftRpm = leftDrive.getVelocity() * LEFT_ENCODER_SIGN
                            * 60.0 / MOTOR_COUNTS_PER_REVOLUTION;
                    double rightRpm = rightDrive.getVelocity() * RIGHT_ENCODER_SIGN
                            * 60.0 / MOTOR_COUNTS_PER_REVOLUTION;
                    integralError = clip(integralError + error * dt,
                            -MAX_INTEGRAL_ERROR_TICKS_SECONDS,
                            MAX_INTEGRAL_ERROR_TICKS_SECONDS);
                    double derivativeError = (error - previousError) / dt;
                    correction = clip(SYNC_KP * error + SYNC_KI * integralError
                                    + SYNC_KD * derivativeError,
                            -MAX_SYNC_CORRECTION, MAX_SYNC_CORRECTION);

                    // Positive error means the left side is ahead, so slow it
                    // and increase the right side's power to synchronize travel.
                    leftDrive.setPower(clip(DRIVE_POWER - correction, 0.0, 1.0));
                    rightDrive.setPower(clip(DRIVE_POWER + correction, 0.0, 1.0));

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
