# Autonomous

## BIOBUZZ park autos

Two Driver Station entries, one for each side of the LOADING ZONE. Both score
**LEAVE (3)** and **AUTO PARK (5)**, which also count toward the SWARM ranking point.

| Driver Station name | File | Red start | Blue start | Turn |
| --- | --- | --- | --- | --- |
| Park: zone LEFT (A4/F3) | `BiobuzzParkZoneLeft.java` | A4 | F3 | 90° left |
| Park: zone RIGHT (A6/F1) | `BiobuzzParkZoneRight.java` | A6 | F1 | 90° right |

If something goes wrong during tuning, see [TROUBLESHOOTING_2026-12-15.md](TROUBLESHOOTING_2026-12-15.md).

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

### What to aim for

| Key | Measure | Target |
| --- | --- | --- |
| `…leaveSeconds` | Gap between the robot's back and the wall after the first drive | **6–7 in.** Safe range about 4–10 in. Under 4 in, a corner of an 18 in robot swings into the wall during the turn. Over 10 in, the robot's side ends up past the zone's 11 in depth and it can't park. |
| `…parkSeconds` | Where the front of the robot stops, measured along the wall | **Middle of the zone**, about 14–15 in of travel for an 18 in robot. The default 1.5 s probably goes further than that, so expect to lower it, likely to under 1 s. |
| `…startDelaySeconds` | Whether your alliance partner is in the way | Leave at 0 unless the robots collide. |
| `drivePower` | — | Leave at 0.30. Changing it means re-tuning every time above. |

To adjust a time: **new time = old time × target distance ÷ measured distance.**
For example, if 0.5 s gave a 9 in gap and you want 6 in: 0.5 × 6 ÷ 9 ≈ 0.33 s.

Zone LEFT and Zone RIGHT are tuned separately: change the `zoneLeft_` keys while
running Zone LEFT, and the `zoneRight_` keys while running Zone RIGHT.

### Editing the file

Connect to the Control Hub by USB, or join its Wi-Fi and run
`adb connect 192.168.43.1:5555`. Then:

```sh
adb pull /sdcard/FIRST/tuning/biobuzz_park.json
# edit biobuzz_park.json in any text editor
adb push biobuzz_park.json /sdcard/FIRST/tuning/biobuzz_park.json
```

Press INIT again on the Driver Station. No rebuild is needed. The file must stay
valid JSON (double quotes, no trailing comma). If it isn't, the Driver Station shows
a **Tuning problem** line and the code defaults are used.

### Tuning order

1. **Heading check.** During INIT, turn the robot left by hand. The `Heading` line
   must go **up**, by about 90 for a quarter turn. If it goes down or barely
   changes, see [Fixing the heading](#fixing-the-heading).
2. **Turn.** Set both `leaveSeconds` and `parkSeconds` to 0 and run. The robot should
   turn close to 90° in place. If it overshoots or wobbles, lower `TURN_KP` or
   `TURN_MAX_POWER`. If it stops short, raise `TURN_MIN_POWER` (code constants,
   rebuild needed).
3. **Leave.** Keep `parkSeconds` at 0. Run and measure the gap to the wall. Adjust
   `leaveSeconds` until it is 6–7 in.
4. **Park.** Mark a 23 × 11 in box against a wall with tape, with the start tile
   next to it. Set `parkSeconds` back and adjust it until the front of the robot
   ends around the middle of the box.
5. **Other zone.** Repeat steps 3–4 with the other entry.
6. **Battery check.** Run each entry about 5 times on a full battery and 5 times on
   a drained one (about 12.0 V on the Driver Station). Measure where the robot ends
   each time. If every run lands in the box with room to spare, it's ready. If the
   spread is too big for the zone, the straight drives need encoders or the distance
   sensor instead of timing.

During INIT, telemetry shows the battery voltage and heading. During the run it
shows the time and heading for each drive and the heading during the turn.

### How the heading works

The Control Hub has a built-in IMU (gyroscope). Pressing START sets the heading to
0°. Turning left makes it positive and turning right makes it negative.

- **Driving straight:** every loop, error = target heading − current heading, and
  steer = 0.02 × error (at most ±0.20). The left side gets `power − steer` and the
  right `power + steer`. If the robot drifts right to −5°, it runs 0.20 left and
  0.40 right until it is straight again.
- **Turning:** power = 0.015 × error, kept between 0.10 and 0.30, until the heading
  is within 2° of ±90°, or after 3 s.

The IMU only knows which way the robot points, not where it is. Distance comes only
from the timing.

### Fixing the heading

The IMU needs to know how the hub is mounted. Two constants at the top of
`BiobuzzParkBase.java` describe it, relative to the front of the robot:

```java
HUB_LOGO = UP;       // which way the REV logo on the hub faces
HUB_USB  = FORWARD;  // which way the USB ports face
```

Each is one of `UP`, `DOWN`, `LEFT`, `RIGHT`, `FORWARD`, `BACKWARD`, and the two must be
on different axes.

| Heading when you turn left by hand | Likely cause | Effect in the auto |
| --- | --- | --- |
| Goes **down** | Hub upside down, or the constants describe the wrong side | Steering pushes the wrong way and the turn spins away until it times out |
| **Barely changes** | Hub on its side, so the IMU measures tilt instead | No steering, and the turn spins until it times out |
| Jumps around | Hub loosely mounted | Wobbly steering |

To fix it: look at the hub, set the two constants to match, rebuild, deploy, and
repeat the check. Examples: flat with logo up and USB toward the back is `UP` /
`BACKWARD`. Upright on the robot's right side with logo facing outward and USB up is
`RIGHT` / `UP`. If unsure, copy the SDK sample `ConceptExploringIMUOrientation` into
TeamCode, try combinations with the gamepad, and use the pair that works. Encoder
Park uses the same constants, so one fix covers both.

### Old keys to delete

The code ignores these, but they still show on the Driver Station. Delete them from
`biobuzz_park.json` if they're there: `nominalVoltage`, `voltageFilter`,
`settleSeconds`, `turnDegrees`, `turnPower`, `minTurnPower`, `turnKp`,
`turnToleranceDegrees`, `turnTimeoutSeconds`, `headingKp`, `maxSteer`,
`hubLogoDirection`, `hubUsbDirection`, `imuName`.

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
Park and press START. Both wheels should spin forward, both encoder lines should
count **up** toward the target at about the same rate, and the move should end
`complete`, not `timed out`. (The IMU sees no turning while the robot is lifted, so
it doesn't steer.) If one side stays near 0, its encoder cable is unplugged or the
motor is on a different port than the configuration says. A side that counts down,
or never stops spinning, means its encoder and power wiring disagree. If the left counts down, check the left motor's power cable
for swapped polarity, then flip `leftDirection` in both `arcade_drive.json` and
`encoder_park.json`.

Older versions put `leftEncoderSign`, `rightEncoderSign`, `syncKp`, `syncKi`,
`syncKd`, `maxSyncCorrection` and `maxIntegralErrorTickSeconds` in
`encoder_park.json`. They are ignored now; delete them from the file on the robot to
avoid confusion.
