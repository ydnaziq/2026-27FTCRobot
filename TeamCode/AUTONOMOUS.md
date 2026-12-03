# Autonomous Development

## Current prototype

`src/main/java/org/firstinspires/ftc/teamcode/EncoderParkAuto.java` adds the
**Encoder Park (Prototype)** autonomous. It commands a 12-inch straight move at
20% power using `RUN_TO_POSITION`, then stops both drive motors. The 12-inch move
is intended for initial calibration; it is not yet a field-specific parking
route or a complete BIOBUZZ scoring strategy.

The initial encoder estimate assumes 90 mm wheels, REV HD Hex motors with the
18.9:1 UltraPlanetary reduction used by `ArcadeDrive`, 28 encoder counts per
motor revolution, and 1:1 chain reduction. These assumptions produce about
47.8 encoder counts per inch. Measure actual travel and adjust
`COUNTS_PER_INCH` before relying on the distance. Verify encoder counts and
forward direction with the robot safely raised before a floor test. Start in a
clear area at low speed and keep the Driver Station STOP control available.

## Calibration and route measurements

- Confirm both configured drive motors report encoder counts.
- Run the 12-inch move on the practice surface and measure actual distance.
- Adjust `COUNTS_PER_INCH` by multiplying its current value by
  `target distance / measured distance`.
- Repeat the calibration in both starting orientations if the robot consistently
  veers; the current code does not correct heading.
- Record the exact starting tile, orientation, and intended parking location
  before setting the final autonomous distance or adding turns.

The prototype has a four-second motion timeout and reports encoder progress on
the Driver Station. It stops the motors on STOP or timeout.
