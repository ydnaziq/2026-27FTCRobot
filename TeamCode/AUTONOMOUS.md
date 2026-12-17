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
Zone RIGHT so they come into the zone from opposite ends. Use `…START_DELAY_SECONDS`
if they still get in each other's way.

### What the robot does

1. Waits `…START_DELAY_SECONDS`.
2. **Leave:** drives forward `…LEAVE_INCHES`, holding heading 0° with the IMU.
3. Turns 90° toward the LOADING ZONE using the IMU.
4. **Park:** drives forward `…PARK_INCHES`, holding the new heading.
5. Stops and holds still.

Straight moves use the drive motors' encoders in `RUN_TO_POSITION`: the distance is
converted to encoder counts (`COUNTS_PER_INCH`, about 47.5) and each move stops when
**either** wheel reaches its target, or after `MOVE_TIMEOUT_SECONDS` (4 s). Battery
level doesn't change the distance. **Both encoders must work**: check them with
Encoder Park first (see [Encoder Park](#encoder-park-team-auto)). Wheel slip
still causes some variation, so measure it (see below).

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

These are the `public static` fields at the top of `BiobuzzParkBase.java`. Change
them in FTC Dashboard under `BiobuzzParkBase` (see [TUNING.md](TUNING.md)), then re-INIT.
Values that differ between the two entries start with `ZONE_LEFT_` or `ZONE_RIGHT_`.

| Field | Default | What it does |
| --- | --- | --- |
| `ZONE_LEFT_LEAVE_INCHES`, `ZONE_RIGHT_LEAVE_INCHES` | 6.5 | Distance driven off the wall |
| `ZONE_LEFT_PARK_INCHES`, `ZONE_RIGHT_PARK_INCHES` | 14.5 | Distance driven into the zone |
| `ZONE_LEFT_START_DELAY_SECONDS`, `ZONE_RIGHT_START_DELAY_SECONDS` | 0.0 | Wait before moving |
| `DRIVE_POWER` | 0.30 | Top power for the straight moves |
| `LEFT_MOTOR_NAME`, `RIGHT_MOTOR_NAME` | leftDrive, rightDrive | Configuration names |
| `LEFT_DIRECTION`, `RIGHT_DIRECTION` | REVERSE, FORWARD | Same as Arcade Drive |

Everything else is a `private static final` constant in the same file. You'll set
those once, and changing them needs a rebuild:

| Constant | Value | What it does |
| --- | --- | --- |
| `HUB_LOGO`, `HUB_USB` | UP, FORWARD | How the Control Hub is mounted (Encoder Park uses these too) |
| `COUNTS_PER_INCH` | about 47.5 | 28 counts × 18.9 gearbox ÷ (π × 90 mm wheel). Multiply by Encoder Park's `COUNTS_PER_INCH_CORRECTION` once calibrated |
| `MOVE_TIMEOUT_SECONDS` | 4.0 | Safety stop for each straight move |
| `HEADING_KP`, `MAX_STEER` | 0.02, 0.20 | How hard it steers to drive straight |
| `TURN_KP`, `TURN_MAX_POWER`, `TURN_MIN_POWER` | 0.015, 0.30, 0.10 | Turn speed and how hard it corrects |
| `TURN_TOLERANCE_DEGREES`, `TURN_TIMEOUT_SECONDS` | 2.0, 3.0 | When the turn counts as done |
| `SETTLE_MS` | 300 | Pause before and after the turn |

The IMU must be named `imu` in the robot configuration (the Control Hub's default).

The leave and park defaults are the targets below. Expect small changes.

### What to aim for

| Field | Measure | Target |
| --- | --- | --- |
| `…LEAVE_INCHES` | Gap between the robot's back and the wall after the first drive | **6–7 in.** Safe range about 4–10 in. Under 4 in, a corner of an 18 in robot swings into the wall during the turn. Over 10 in, the robot's side ends up past the zone's 11 in depth and it can't park. |
| `…PARK_INCHES` | Where the front of the robot stops, measured along the wall | **Middle of the zone**, about 14–15 in of travel for an 18 in robot. |
| `…START_DELAY_SECONDS` | Whether your alliance partner is in the way | Leave at 0 unless the robots collide. |
| `DRIVE_POWER` | — | Leave at 0.30. Faster means more wheel slip. |

To adjust: change the inches by how far off it was. If every move is off by the
same percentage, calibrate `COUNTS_PER_INCH` with Encoder Park instead.

Zone LEFT and Zone RIGHT are tuned separately: change the `ZONE_LEFT_` fields while
running Zone LEFT, and the `ZONE_RIGHT_` fields while running Zone RIGHT.

### Changing the values

Join the Control Hub's Wi-Fi, open `http://192.168.43.1:8080/dash`, change the value
under `BiobuzzParkBase`, and press INIT again. Dashboard changes are lost when the
robot app restarts, so copy the final values into `BiobuzzParkBase.java` and deploy.

### Tuning order

1. **Heading check.** During INIT, turn the robot left by hand. The `Heading` line
   must go **up**, by about 90 for a quarter turn. If it goes down or barely
   changes, see [Fixing the heading](#fixing-the-heading).
2. **Turn.** Set both `…LEAVE_INCHES` and `…PARK_INCHES` to 0 and run. The robot should
   turn close to 90° in place. If it overshoots or wobbles, lower `TURN_KP` or
   `TURN_MAX_POWER`. If it stops short, raise `TURN_MIN_POWER` (code constants,
   rebuild needed).
3. **Leave.** Keep `…PARK_INCHES` at 0. Run and measure the gap to the wall. Adjust
   `…LEAVE_INCHES` until it is 6–7 in.
4. **Park.** Mark a 23 × 11 in box against a wall with tape, with the start tile
   next to it. Set `…PARK_INCHES` back and adjust it until the front of the robot
   ends around the middle of the box.
5. **Other zone.** Repeat steps 3–4 with the other entry.
6. **Battery check.** Run each entry about 5 times on a full battery and 5 times on
   a drained one (about 12.0 V on the Driver Station). Measure where the robot ends
   each time. If every run lands in the box with room to spare, it's ready. With
   encoders the battery should make little difference; if it does, look for wheel
   slip or an encoder that isn't counting.

During INIT, telemetry shows both encoder counts and the heading. During the run it
shows the left and right counts against the target for each drive, and the heading.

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

## Encoder Park (team auto)

`EncoderParkAuto.java` (**Encoder Park**) is the team's match auto. It runs the same
LEAVE → turn 90° → PARK path as the BIOBUZZ park autos, with the same encoder
`driveInches` moves, but from **one** Driver Station entry:

- During INIT, press **X** on gamepad 1 for zone LEFT (red A4 / blue F3) or **B** for
  zone RIGHT (red A6 / blue F1). It starts on LEFT. The top telemetry line shows
  `ZONE: LEFT` or `ZONE: RIGHT`; check it before START.
- Its fields are at the top of `EncoderParkAuto.java` (FTC Dashboard group
  `EncoderParkAuto`): the same `ZONE_…_LEAVE_INCHES`, `ZONE_…_PARK_INCHES`,
  `ZONE_…_START_DELAY_SECONDS`, `DRIVE_POWER` (0.30) and `MOVE_TIMEOUT_SECONDS` as
  above, plus the wheel size, gearbox and `COUNTS_PER_INCH_CORRECTION`. They are
  separate from `BiobuzzParkBase`'s, so tune the one you'll run in matches.
- Tune it with the same targets and order as the park autos above.

To calibrate counts per inch: set `…PARK_INCHES` to 0 and `…LEAVE_INCHES` to 24, run,
and measure how far the robot drove before turning. Multiply
`COUNTS_PER_INCH_CORRECTION` by 24 ÷ measured. Put the same factor into
`BiobuzzParkBase`'s `COUNTS_PER_INCH` if you use those autos too.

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
Park and press START. Both wheels should spin forward, and both `Left / right counts`
should count **up** toward the target at about the same rate and stop there. (The IMU
sees no turning while the robot is lifted, so it doesn't steer, and the turn just
spins the wheels until its 3 s timeout. Press STOP after the first move.) If one side stays near 0, its encoder cable is unplugged or the
motor is on a different port than the configuration says. A side that counts down,
or never stops spinning, means its encoder and power wiring disagree. If the left counts down, check the left motor's power cable
for swapped polarity, then flip `LEFT_DIRECTION` in `ArcadeDrive`, `EncoderParkAuto`
and `BiobuzzParkBase`.
