package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.DcMotorSimple;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Tuning values read from a JSON file on the Robot Controller, so changing a
 * number only needs the file to be edited and the OpMode re-INITed, not a rebuild.
 *
 * Files live in /sdcard/FIRST/tuning/NAME.json. Each getter takes the value from
 * the file, or uses the default given in code when the key is missing. After
 * reading every value, call {@link #save()}: it creates the file, or adds any
 * missing keys to it, while keeping the values already in the file.
 *
 * If the file cannot be parsed, all defaults are used, the file is left alone,
 * and the error is shown on the Driver Station.
 */
public class TuningConfig {
    public static final File FOLDER = new File(AppUtil.FIRST_FOLDER, "tuning");

    private final File file;
    private final JSONObject values;
    private final List<String> problems = new ArrayList<>();
    private boolean fileReadable = true;
    private boolean addedKeys = false;

    private TuningConfig(String name) {
        file = new File(FOLDER, name + ".json");
        values = read();
    }

    /** Opens the tuning file with the given name (without ".json"). */
    public static TuningConfig load(String name) {
        return new TuningConfig(name);
    }

    private JSONObject read() {
        if (!file.exists()) {
            return new JSONObject();
        }
        try {
            return new JSONObject(readText(file));
        } catch (IOException | JSONException e) {
            fileReadable = false;
            problems.add("Could not read " + file.getName() + ", using code defaults: "
                    + e.getMessage());
            return new JSONObject();
        }
    }

    private static String readText(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = in.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    public double getDouble(String key, double defaultValue) {
        if (!values.has(key)) {
            put(key, defaultValue);
            return defaultValue;
        }
        try {
            return values.getDouble(key);
        } catch (JSONException e) {
            problems.add(key + " is not a number, using " + defaultValue);
            return defaultValue;
        }
    }

    public int getInt(String key, int defaultValue) {
        if (!values.has(key)) {
            put(key, defaultValue);
            return defaultValue;
        }
        try {
            return values.getInt(key);
        } catch (JSONException e) {
            problems.add(key + " is not a whole number, using " + defaultValue);
            return defaultValue;
        }
    }

    public String getString(String key, String defaultValue) {
        if (!values.has(key)) {
            put(key, defaultValue);
            return defaultValue;
        }
        return values.optString(key, defaultValue);
    }

    /** Reads "FORWARD" or "REVERSE" (any case). */
    public DcMotorSimple.Direction getDirection(String key, DcMotorSimple.Direction defaultValue) {
        String text = getString(key, defaultValue.name());
        try {
            return DcMotorSimple.Direction.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            problems.add(key + " must be FORWARD or REVERSE, using " + defaultValue.name());
            return defaultValue;
        }
    }

    private void put(String key, Object value) {
        try {
            values.put(key, value);
            addedKeys = true;
        } catch (JSONException e) {
            problems.add("Could not store default for " + key);
        }
    }

    /** Creates the file, or adds keys that were missing. Never overwrites a file it could not parse. */
    public void save() {
        if (!fileReadable || (!addedKeys && file.exists())) {
            return;
        }
        if (!FOLDER.isDirectory() && !FOLDER.mkdirs()) {
            problems.add("Could not create folder " + FOLDER.getPath());
            return;
        }
        try (Writer out = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            out.write(values.toString(2));
            out.write('\n');
        } catch (IOException | JSONException e) {
            problems.add("Could not write " + file.getName() + ": " + e.getMessage());
        }
    }

    /** Shows the file path, any problems, and every value in use. */
    public void report(Telemetry telemetry) {
        telemetry.addData("Tuning file", file.getPath());
        for (String problem : problems) {
            telemetry.addData("Tuning problem", problem);
        }
        try {
            telemetry.addLine(values.toString(1));
        } catch (JSONException ignored) {
            // Values are always valid JSON; nothing useful to show if not.
        }
    }
}
