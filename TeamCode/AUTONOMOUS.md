# Autonomous Development

## Current prototype

`src/main/java/org/firstinspires/ftc/teamcode/EncoderParkAuto.java` adds the
**Encoder Park (Prototype)** autonomous. It commands a 12-inch straight move at
20% base power using `RUN_TO_POSITION`, then stops both drive motors. A software
PID loop compares the two encoder positions and adjusts left/right power to keep
their travel synchronized. The 12-inch move
is intended for initial calibration; it is not yet a field-specific parking
route or a complete BIOBUZZ scoring strategy.

The initial encoder estimate assumes 90 mm wheels, REV HD Hex motors with the
18.9:1 UltraPlanetary reduction used by `ArcadeDrive`, 28 encoder counts per
motor revolution, and 1:1 chain reduction. This gives about 47.8 theoretical
counts per inch. The first test reportedly moved about 160 cm for a 12-inch
target, but the code has a four-second timeout; confirm whether telemetry said
`complete` or `timed out` before using that run to recalibrate distance. The same
test reported about 150 cm of rightward drift, so verify encoder balance and
heading before relying on the distance. Start in a clear area at low speed and
keep the Driver Station STOP control available.

The reported telemetry showed the left encoder moving negative while the right
encoder stayed near zero. The OpMode now targets negative left counts and
positive right counts, and compares normalized forward progress for its PID.
Confirm both encoders advance with the robot safely raised before attempting
another floor run.

## Calibration and route measurements

- Confirm both configured drive motors report encoder counts.
- Run the 12-inch move on the practice surface and measure actual forward and
  lateral displacement from the robot center.
- Adjust `countsPerInchCorrection` in `/sdcard/FIRST/tuning/encoder_park.json`
  by multiplying its current value by `target distance / measured distance`.
  All values in this list live in that file; see [TUNING.md](TUNING.md).
- Use the encoder difference telemetry to see whether the PID is balancing the
  sides. Tune `syncKp`, `syncKi`, and `syncKd` in `encoder_park.json` if needed.
- If the encoder difference stays near zero but the robot still veers, the cause
  is likely wheel traction, alignment, or unequal effective wheel size. Encoder
  synchronization alone cannot correct that; heading feedback from an IMU is
  needed for closed-loop heading correction.
- Record the exact starting tile, orientation, and intended parking location
  before setting the final autonomous distance or adding turns.

The prototype has a four-second motion timeout and reports encoder progress,
side-to-side encoder difference, PID correction, and forward-positive motor RPM
for both sides on the Driver Station. RPM is calculated from encoder velocity
and the 28-count motor encoder resolution. It stops the motors on STOP or timeout.
Initial PID gains are conservative starting values and need practice-field tuning.
