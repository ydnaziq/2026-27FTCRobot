# Tuning with FTC Dashboard

Tuning values (powers, servo positions, distances and times, directions, device
names) are `public static` fields at the top of each OpMode, in classes marked
`@Config`. [FTC Dashboard](https://acmerobotics.github.io/ftc-dashboard/) shows
them in a browser, and you can change them while the robot runs.

| Dashboard group | OpMode |
| --- | --- |
| `ArcadeDrive` | Arcade Drive. Drive Test uses its motor names and directions too |
| `EncoderParkAuto` | Encoder Park (team auto; X/B picks the zone during INIT) |
| `BiobuzzParkBase` | Park: zone LEFT and Park: zone RIGHT (`ZONE_LEFT_…` / `ZONE_RIGHT_…`) |

## Opening the dashboard

1. Connect the laptop to the Control Hub's Wi-Fi. The password is in the Driver
   Station under **Program and Manage**.
2. Open `http://192.168.43.1:8080/dash` in a browser.
3. Open the **Configuration** panel, change a value, and save it.

## When a change takes effect

- **Arcade Drive:** powers, the flywheel RPM, the trigger threshold, the deadband
  and the pollen servo up/down positions apply immediately, even while driving.
  Device names, directions and the pollen start position apply at the next INIT.
- **Encoder Park and the park autos:** at the next INIT. Values are copied when the
  run starts, so a change can't alter a move that's already running.

## Keeping good values

Dashboard changes live only in the robot app's memory. They are lost when the robot
app restarts or you deploy new code. Once a value works, copy it into the field's
default in the `.java` file and redeploy.

## Deploying code

Build and run **TeamCode** from Android Studio. Over Wi-Fi, connect the laptop to the
Control Hub's network and run `adb connect 192.168.43.1:5555` first.

## Older JSON files

Earlier versions read values from `/sdcard/FIRST/tuning/*.json`. The code no longer
reads these files. If any values were tuned in them, copy those values into the
Java defaults.
