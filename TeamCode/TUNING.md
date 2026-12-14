# Tuning without rebuilding

`ArcadeDrive`, `EncoderParkAuto`, `DriveTestAuto` and the BIOBUZZ park autos read their tuning values (powers, servo
positions, distances and times, directions, device names) from JSON files on the Robot
Controller each time you press **INIT**. Change a value, re-INIT, and it takes
effect. No Android Studio build or redeploy.

| OpMode | File on the robot |
| --- | --- |
| Arcade Drive, Drive Test (names and directions only) | `/sdcard/FIRST/tuning/arcade_drive.json` |
| Encoder Park (Prototype) | `/sdcard/FIRST/tuning/encoder_park.json` |
| Park: zone LEFT / zone RIGHT (shared file) | `/sdcard/FIRST/tuning/biobuzz_park.json` |

## First run

You don't need to make the files yourself. The first time you INIT an OpMode,
it writes its file with the default values from the code. The Driver Station
shows the file path and every value in use.

## Editing the values

With the laptop connected to the Control Hub (USB or its Wi-Fi), pull the
file, edit it, and push it back:

```sh
adb pull /sdcard/FIRST/tuning/arcade_drive.json
# edit arcade_drive.json in any text editor
adb push arcade_drive.json /sdcard/FIRST/tuning/arcade_drive.json
```

Then press INIT again on the Driver Station. Over Wi-Fi, first run
`adb connect 192.168.43.1:5555`.

## Rules

- The file has to be valid JSON: double quotes around keys, no trailing comma,
  no comments. If it can't be read, the OpMode uses the defaults in code,
  shows a **Tuning problem** line on the Driver Station, and doesn't touch
  your file.
- Directions are `"FORWARD"` or `"REVERSE"`.
- If you delete a key, the default from the code is used and the key is added
  back to the file at the next INIT.
- The defaults in the Java code only apply when a key is missing. Once a file
  exists, changing a default in code does **not** change the robot. Edit the
  file, or delete the file so it is rewritten from the code.
