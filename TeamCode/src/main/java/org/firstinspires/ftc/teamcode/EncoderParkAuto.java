package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;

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

    private static final DcMotor.Direction LEFT_DIRECTION = DcMotor.Direction.REVERSE;
    private static final DcMotor.Direction RIGHT_DIRECTION = DcMotor.Direction.FORWARD;

    @Override
    public void runOpMode() throws InterruptedException {
        DcMotor leftDrive = hardwareMap.get(DcMotor.class, LEFT_MOTOR_NAME);
        DcMotor rightDrive = hardwareMap.get(DcMotor.class, RIGHT_MOTOR_NAME);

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
                leftDrive.setTargetPosition(targetTicks);
                rightDrive.setTargetPosition(targetTicks);
                leftDrive.setPower(DRIVE_POWER);
                rightDrive.setPower(DRIVE_POWER);

                long deadline = System.nanoTime()
                        + (long) (MOVE_TIMEOUT_SECONDS * 1_000_000_000L);
                while (opModeIsActive()
                        && (leftDrive.isBusy() || rightDrive.isBusy())
                        && System.nanoTime() < deadline) {
                    telemetry.addData("Left encoder", "%d / %d",
                            leftDrive.getCurrentPosition(), targetTicks);
                    telemetry.addData("Right encoder", "%d / %d",
                            rightDrive.getCurrentPosition(), targetTicks);
                    telemetry.update();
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
}
