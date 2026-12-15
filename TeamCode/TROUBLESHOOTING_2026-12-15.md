# Park auto tuning day: Tuesday 15 December 2026

Troubleshooting for tuning **Park: zone LEFT (A4/F3)** and **Park: zone RIGHT (A6/F1)**.
The full instructions are in [AUTONOMOUS.md](AUTONOMOUS.md); this page is for when
something goes wrong.

## Before starting

- [ ] Latest `master` built and deployed to the Control Hub (both park entries show
      in the Autonomous list).
- [ ] Battery charged, plus a drained one (about 12.0 V) for the battery check.
- [ ] 23 × 11 in box taped against a wall, start tile marked next to it.
- [ ] Tape measure, laptop with `adb`, a box or blocks to lift the robot.
- [ ] Old keys deleted from `biobuzz_park.json` (list in
      [AUTONOMOUS.md](AUTONOMOUS.md#old-keys-to-delete)).
- [ ] Heading check passes: turn the robot left by hand during INIT, `Heading` goes up.

## Symptoms

### The opmode won't INIT, or crashes right away

| Message or sign | Cause | Fix |
| --- | --- | --- |
| "Unable to find a hardware device with name …" | A name in the JSON or code doesn't match the robot configuration | Compare `leftMotorName` / `rightMotorName` in `biobuzz_park.json` with Configure Robot. The IMU must be named `imu`. Names are case-sensitive. |
| **Tuning problem** line on the Driver Station | The JSON file isn't valid (missing quote, trailing comma) | Fix the file and re-INIT. Until then the code defaults are used. |
| The park entries aren't in the list | The new app isn't on the hub | Rebuild and deploy from Android Studio. |

### The heading is wrong

| What you see | Cause | Fix |
| --- | --- | --- |
| Heading goes **down** when turned left | Hub mounting constants are wrong (hub upside down or facing another way) | Set `HUB_LOGO` / `HUB_USB` in `BiobuzzParkBase.java` to match the hub, rebuild. See [Fixing the heading](AUTONOMOUS.md#fixing-the-heading). |
| Heading **barely changes** | Hub is on its side and the constants say flat | Same fix. |
| Heading jumps around | Hub is loose | Mount it firmly. |

### The turn goes wrong

| What you see | Cause | Fix |
| --- | --- | --- |
| Spins the wrong way, or keeps spinning for 3 s | Heading is wrong | Do the heading check first. |
| Turns much more or less than 90° | Heading reads too little or too much, usually mounting | Heading check; a quarter turn by hand should read about 90. |
| Overshoots and wobbles back | Turning too hard | Lower `TURN_KP` or `TURN_MAX_POWER` in `BiobuzzParkBase.java`. |
| Stops a few degrees short and sits there | Too little power near the end | Raise `TURN_MIN_POWER`. |
| A corner scrapes the wall while turning | Leave gap is under about 4 in | Raise `…leaveSeconds`. |

### The robot drives the wrong way or curves

| What you see | Cause | Fix |
| --- | --- | --- |
| Drives backward | Both motor directions reversed | Swap `leftDirection` and `rightDirection` in `biobuzz_park.json`, and check they match `arcade_drive.json`. |
| Spins in place instead of driving | One direction is wrong | Flip that side's direction. Check with Arcade Drive first, which uses the same settings. |
| Curves steadily even though the heading looks right | Shouldn't happen if the IMU works: steering corrects drift | Check the heading reading during the run. If it stays near the target while the robot visibly curves, the hub is loose or mounted wrong. |
| Pulls right a bit, then corrects | Normal | The IMU is fixing your drivetrain's pull to the right. |

### Distance is wrong

| What you see | Cause | Fix |
| --- | --- | --- |
| Gap after leave isn't 6–7 in | `…leaveSeconds` not tuned yet | new = old × target ÷ measured. |
| Front of the robot isn't mid-zone | `…parkSeconds` not tuned yet | Same formula. Expect it to end up under 1 s. |
| Changed a value but nothing happened | Edited the wrong key, or didn't re-INIT | Use `zoneLeft_…` keys for Zone LEFT, `zoneRight_…` for Zone RIGHT. Push the file, then press INIT again. |
| Zone LEFT hits the rear wall | `zoneLeft_parkSeconds` far too long | Lower it. Touching a wall at the end of AUTO also loses LEAVE. |
| Same settings, different distances each run | Battery, floor, or wheel slip | Note the battery voltage each run (shown during INIT). If the spread is bigger than the zone allows, the straight drives need encoders or the distance sensor. |

### The robot doesn't move at all

- Is the battery above about 12 V? Check the Driver Station.
- Did you press START after INIT?
- Are `leaveSeconds` and `parkSeconds` both 0 from the turn test?
- Does Arcade Drive move the robot? If not, it's wiring or configuration, not the auto.

## Run log

Record every run. Measure the gap from the wall after leave and where the front of
the robot stops relative to the zone (negative = short, positive = past its start).

| # | Entry (L/R) | Battery V | leaveSeconds | Gap (in) | parkSeconds | Front vs zone (in) | In zone? | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 |  |  |  |  |  |  |  |  |
| 2 |  |  |  |  |  |  |  |  |
| 3 |  |  |  |  |  |  |  |  |
| 4 |  |  |  |  |  |  |  |  |
| 5 |  |  |  |  |  |  |  |  |
| 6 |  |  |  |  |  |  |  |  |
| 7 |  |  |  |  |  |  |  |  |
| 8 |  |  |  |  |  |  |  |  |
| 9 |  |  |  |  |  |  |  |  |
| 10 |  |  |  |  |  |  |  |  |

## Final values

Copy these into the team notebook once both zones pass the battery check.

| Key | Value |
| --- | --- |
| `zoneLeft_leaveSeconds` |  |
| `zoneLeft_parkSeconds` |  |
| `zoneRight_leaveSeconds` |  |
| `zoneRight_parkSeconds` |  |
| `HUB_LOGO` / `HUB_USB` (if changed) |  |
