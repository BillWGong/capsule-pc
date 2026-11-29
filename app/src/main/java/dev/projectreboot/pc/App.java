package dev.projectreboot.pc;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import android.app.Application;
import android.util.Log;

public class App extends Application {

    public static final String TAG = "CapsulePC";

    @Override
    public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                File dir = new File(getFilesDir(), "logs");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, "crash.log");
                StringWriter sw = new StringWriter();
                sw.write(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()));
                sw.write(" thread=");
                sw.write(t.getName());
                sw.write("\n");
                e.printStackTrace(new PrintWriter(sw));
                sw.write("\n\n");
                try (FileOutputStream out = new FileOutputStream(f, true)) {
                    out.write(sw.toString().getBytes(StandardCharsets.UTF_8));
                }
            } catch (Throwable ignored) {
                Log.w(TAG, "could not write crash log", ignored);
            }
            if (previous != null) previous.uncaughtException(t, e);
        });
    }
}
