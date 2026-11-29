package dev.projectreboot.pc.data;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Append-only runtime log per VM, plus a crash log at the app level. */
public final class LogStore {

    private static final SimpleDateFormat TS = new SimpleDateFormat("HH:mm:ss", Locale.US);

    private LogStore() {
    }

    public static synchronized void append(File log, String line) {
        try {
            File parent = log.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            String stamped = "[" + TS.format(new Date()) + "] " + line + "\n";
            try (FileOutputStream out = new FileOutputStream(log, true)) {
                out.write(stamped.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
    }

    public static String read(File log) {
        if (log == null || !log.exists()) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                new FileInputStream(log), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
        } catch (Exception ignored) {
        }
        return sb.toString();
    }

    public static String tail(File log, int maxLines) {
        String all = read(log);
        if (all.isEmpty()) return "";
        String[] lines = all.split("\n");
        int start = Math.max(0, lines.length - maxLines);
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < lines.length; i++) sb.append(lines[i]).append('\n');
        return sb.toString();
    }

    public static synchronized void clear(File log) {
        if (log != null && log.exists()) {
            //noinspection ResultOfMethodCallIgnored
            log.delete();
        }
    }

    public static File crashLog(Context c) {
        return new File(new File(c.getFilesDir(), "logs"), "crash.log");
    }

    public static String readCrash(Context c) {
        return read(crashLog(c));
    }
}
