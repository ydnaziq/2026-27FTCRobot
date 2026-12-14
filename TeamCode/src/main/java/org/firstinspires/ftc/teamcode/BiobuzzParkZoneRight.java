package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

/** Start red A6 / blue F1, back on the ALLIANCE wall. LOADING ZONE on the right. */
@Autonomous(name = "Park: zone RIGHT (A6/F1)", group = "Autonomous",
        preselectTeleOp = "Arcade Drive")
public class BiobuzzParkZoneRight extends BiobuzzParkBase {
    @Override
    protected boolean zoneOnLeft() {
        return false;
    }
}
