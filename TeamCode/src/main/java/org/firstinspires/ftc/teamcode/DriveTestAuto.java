package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.util.ElapsedTime;

/**
 * Timed drive test that needs no gamepad.
 * Drives forward, turns right, drives backward, then stops.
 *
 * Uses the same configuration names and motor directions as ArcadeDrive:
 * "left_drive" and "right_drive".
 */
@Autonomous(name = "Drive Test (no gamepad)", group = "Test")
public class DriveTestAuto extends LinearOpMode {

    private static final double POWER = 0.4;

    private DcMotor leftDrive;
    private DcMotor rightDrive;
    private final ElapsedTime timer = new ElapsedTime();

    @Override
    public void runOpMode() {
        leftDrive = hardwareMap.get(DcMotor.class, "leftDrive");
        rightDrive = hardwareMap.get(DcMotor.class, "rightDrive");

        // Keep these the same as ArcadeDrive so both op modes agree on "forward".
        leftDrive.setDirection(DcMotorSimple.Direction.REVERSE);
        rightDrive.setDirection(DcMotorSimple.Direction.FORWARD);

        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        telemetry.addData("Status", "Initialized - press Start");
        telemetry.update();

        waitForStart();

        drive("Forward", POWER, POWER, 2.0);
        drive("Pause", 0, 0, 0.5);
        drive("Turn right", POWER, -POWER, 1.0);
        drive("Pause", 0, 0, 0.5);
        drive("Backward", -POWER, -POWER, 2.0);

        leftDrive.setPower(0);
        rightDrive.setPower(0);
        telemetry.addData("Status", "Done");
        telemetry.update();
    }

    /** Runs both motors at the given powers for a number of seconds, or until Stop is pressed. */
    private void drive(String step, double leftPower, double rightPower, double seconds) {
        if (!opModeIsActive()) return;

        leftDrive.setPower(leftPower);
        rightDrive.setPower(rightPower);
        timer.reset();

        while (opModeIsActive() && timer.seconds() < seconds) {
            telemetry.addData("Step", step);
            telemetry.addData("Time", "%.1f / %.1f s", timer.seconds(), seconds);
            telemetry.addData("Left / Right power", "%.2f / %.2f", leftPower, rightPower);
            telemetry.update();
        }

        leftDrive.setPower(0);
        rightDrive.setPower(0);
    }
}
