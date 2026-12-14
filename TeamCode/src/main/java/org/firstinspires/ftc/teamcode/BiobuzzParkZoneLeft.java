package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

/** Start red A4 / blue F3, back on the ALLIANCE wall. LOADING ZONE on the left. */
@Autonomous(name = "Park: zone LEFT (A4/F3)", group = "Autonomous",
        preselectTeleOp = "Arcade Drive")
public class BiobuzzParkZoneLeft extends BiobuzzParkBase {
    @Override
    protected boolean zoneOnLeft() {
        return true;
    }
}
