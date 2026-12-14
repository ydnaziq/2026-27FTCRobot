# Autonomous

## BIOBUZZ park autos

Two Driver Station entries, one for each side of the LOADING ZONE. Both score
**LEAVE (3)** and **AUTO PARK (5)**, which also count toward the SWARM ranking point.

| Driver Station name | File | Red start | Blue start | Turn |
| --- | --- | --- | --- | --- |
| Park: zone LEFT (A4/F3) | `BiobuzzParkZoneLeft.java` | A4 | F3 | 90° left |
| Park: zone RIGHT (A6/F1) | `BiobuzzParkZoneRight.java` | A6 | F1 | 90° right |

The shared path is in `BiobuzzParkBase.java`. Both entries queue **Arcade Drive**
for TELEOP automatically.

### Rules this is based on (Competition Manual TU13)

- AUTO is 30 seconds with no driver input (G401).
- **LEAVE:** at the end of AUTO the robot is not touching *any* perimeter wall.
- **PARK:** at the end of AUTO the robot is at least partly in its own LOADING ZONE,
  a taped box about 23 in along the alliance wall and 11 in deep. Red's is tile A5,
  blue's is tile F2.
- **Start (G304):** fully on your own side (red columns A–C, blue D–F), touching
  the wall, *not* in the LOADING ZONE, inside an 18 in cube, touching exactly
  4 preloaded POLLEN, and motionless after INIT.
- Don't go onto the opponent's side in AUTO (G402, MAJOR FOUL). This path stays
  next to your own alliance wall, about 4 ft from the center line.
- No moving between AUTO and TELEOP (G403). The code stops the motors when it finishes.

### Setting up the robot

1. Back of the robot against **your ALLIANCE wall** (the wall your drive team stands
   behind), facing into the field.
2. Zone LEFT: put it in the tile **next to** the LOADING ZONE, toward the middle
   of the wall (red A4, blue F3).
   Zone RIGHT: put it in the corner tile on the **other** side of the LOADING
   ZONE (red A6, blue F1).
3. The field is point-symmetric, so red and blue use the same entry. When the
   robot faces into the field, the LOADING ZONE is on the side the entry name says.
4. Place the 4 preloaded POLLEN touching the robot.
5. Select the entry and press INIT. Check that the top line of telemetry
   (`PARK: ZONE ON LEFT` or `RIGHT`) matches where the robot is.

If both robots on your alliance run a park auto, one uses Zone LEFT and the other
Zone RIGHT so they come into the zone from opposite ends. Use `startDelaySeconds`
if they still get in each other's way.

### What the robot does

1. Waits `startDelaySeconds`.
2. **Leave:** drives forward for `leaveSeconds`, holding heading 0° with the IMU.
3. Turns 90° toward the LOADING ZONE using the IMU.
4. **Park:** drives forward for `parkSeconds`, holding the new heading.
5. Stops and holds still.

The drive motors' encoders are **not** used. Straight moves are timed, with power
multiplied by `NOMINAL_VOLTAGE` (12.0) ÷ battery voltage, so that a full and a tired
battery cover about the same distance. That compensation is approximate. Voltage
sag, speeding up and slowing down, and the floor surface still cause some variation,
so measure it (see below) instead of trusting it.

### Overshooting

There's no penalty for overshooting your own LOADING ZONE, but it costs points:

- If no part of the robot ends in the zone, PARK is lost (5 points).
- **Zone LEFT:** a big overshoot runs into the rear wall. Touching a wall at the end
  of AUTO also loses LEAVE, so all 8 points.
- **Zone RIGHT:** an overshoot keeps going along your wall toward the audience. Only
  PARK is lost.

Tune so the front of the robot ends around the **middle** of the zone. Short is
safer than long.

## Tuning the park autos

All values are in `/sdcard/FIRST/tuning/biobuzz_park.json` (see [TUNING.md](TUNING.md)).
Values that differ between the two entries start with `zoneLeft_` or `zoneRight_`.

| Key | Default | What it does |
| --- | --- | --- |
| `zoneLeft_leaveSeconds`, `zoneRight_leaveSeconds` | 0.5 | Time driving off the wall |
| `zoneLeft_parkSeconds`, `zoneRight_parkSeconds` | 1.5 | Time driving into the zone |
| `zoneLeft_startDelaySeconds`, `zoneRight_startDelaySeconds` | 0.0 | Wait before moving |
| `drivePower` | 0.30 | Power for the straight moves, before battery compensation |
| `leftMotorName`, `rightMotorName` | leftDrive, rightDrive | Configuration names |
| `leftDirection`, `rightDirection` | REVERSE, FORWARD | Same as Arcade Drive |

Everything else is a constant at the top of `BiobuzzParkBase.java`. You'll set those
once, and changing them needs a rebuild:

| Constant | Value | What it does |
| --- | --- | --- |
| `HUB_LOGO`, `HUB_USB` | UP, FORWARD | How the Control Hub is mounted (Encoder Park uses these too) |
| `NOMINAL_VOLTAGE` | 12.0 | Power is multiplied by this ÷ battery voltage |
| `HEADING_KP`, `MAX_STEER` | 0.02, 0.20 | How hard it steers to drive straight |
| `TURN_KP`, `TURN_MAX_POWER`, `TURN_MIN_POWER` | 0.015, 0.30, 0.10 | Turn speed and how hard it corrects |
| `TURN_TOLERANCE_DEGREES`, `TURN_TIMEOUT_SECONDS` | 2.0, 3.0 | When the turn counts as done |
| `SETTLE_MS` | 300 | Pause before and after the turn |

The IMU must be named `imu` in the robot configuration (the Control Hub's default).

The leave and park defaults are guesses. Expect to change them.

### Tuning order

1. **IMU direction.** During INIT, turn the robot left by hand. The `Heading` line
   must go **up**. If it goes down or barely changes, change `HUB_LOGO` (which way
   the REV logo faces) and `HUB_USB` (which way the USB ports face) in
   `BiobuzzParkBase.java` and rebuild.
2. **Turn.** Set both `leaveSeconds` and `parkSeconds` to 0, run, and check the robot
   turns close to 90°. If it overshoots or wobbles, lower `TURN_KP` or
   `TURN_MAX_POWER`. If it stops short, raise `TURN_MIN_POWER`.
3. **Leave.** Set `leaveSeconds` so the robot clearly gets off the wall: about
   4–6 in of gap. With an 18 in robot, the gap has to stay under 11 in or the
   robot can't reach the zone afterwards.
4. **Park.** Mark a 23 × 11 in box against a wall with tape. Adjust `parkSeconds`
   until the front of the robot ends around the middle of the box.
5. **Battery check.** Run each entry about 5 times on a full battery and 5 times on
   a drained one (about 12.0 V on the Driver Station). Measure where the robot ends
   each time. If every run lands in the zone with room to spare, it's ready. If not,
   see the encoder option below.

During INIT, telemetry shows the battery voltage and heading. During the run it
shows the time and heading for each drive and the heading during the turn.

## Encoder Park (calibration tool)

`EncoderParkAuto.java` (**Encoder Park (Prototype)**) drives a short straight move
with `RUN_TO_POSITION`, steering with the Control Hub IMU to stay straight. It isn't a
match auto. Use it to check the drive encoders and calibrate counts per inch, in
`/sdcard/FIRST/tuning/encoder_park.json`.

Known problems from the last test:

- The left encoder counted negative and the **right encoder stayed near zero**.
  The code used to work around the negative left count with an encoder sign
  setting (`leftEncoderSign = -1`). That made the hub drive the left wheel
  backward, or run away if the wiring is reversed, so it has been removed. Both
  sides now target positive counts, as the SDK expects. A
  right encoder reading zero usually means its cable isn't plugged into the
  encoder port next to that motor's power port, or the motor is on a different
  port than the configuration says.
- The robot went about 160 cm for a 12 in target and drifted about 150 cm right.
  With one encoder dead, `RUN_TO_POSITION` never finishes on that side, so this
  run doesn't say anything about the real counts per inch.

To check the encoders: lift the robot so the wheels are off the floor, run Encoder
Park, and push each side forward by hand. Both encoder lines should change, and
should move the same amount for the same wheel travel. Both must count **up** when
the wheel turns forward. If the left counts down, check the left motor's power cable
for swapped polarity, then flip `leftDirection` in both `arcade_drive.json` and
`encoder_park.json`.

Older versions put `leftEncoderSign`, `rightEncoderSign`, `syncKp`, `syncKi`,
`syncKd`, `maxSyncCorrection` and `maxIntegralErrorTickSeconds` in
`encoder_park.json`. They are ignored now; delete them from the file on the robot to
avoid confusion. Likewise, `biobuzz_park.json` may still hold `nominalVoltage`,
`voltageFilter`, `settleSeconds`, `turn…`, `heading…`, `maxSteer`, `hub…` and
`imuName` from before those became constants.
