package dev.projectreboot.pc.engine;

import android.content.Context;
import android.os.Build;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Locates the packaged QEMU engine. Android 10+ only allows executing native
 * libraries from the app's nativeLibraryDir, so the engine must be packaged as
 * lib/<abi>/libqemu-system-x86_64.so. No engine binary is fabricated here.
 */
public final class EngineManager {

    public static final String ENGINE_LIB = "libqemu-system-x86_64.so";

    public static final class Status {
        public final boolean available;
        public final String path;
        public final List<String> checked = new ArrayList<>();
        public final String abi;
        public final String detail;

        Status(boolean available, String path, String abi, String detail) {
            this.available = available;
            this.path = path;
            this.abi = abi;
            this.detail = detail;
        }
    }

    private EngineManager() {
    }

    public static Status probe(Context c) {
        try {
            EngineAssets.ensure(c);
        } catch (Exception ignored) {
        }
        String abi = Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "unknown";
        List<String> candidates = new ArrayList<>();
        candidates.add(new File(c.getApplicationInfo().nativeLibraryDir, ENGINE_LIB).getAbsolutePath());
        candidates.add(new File(new File(c.getFilesDir(), "engine"), ENGINE_LIB).getAbsolutePath());
        candidates.add(new File(new File(c.getFilesDir(), "engine"), "qemu-system-x86_64").getAbsolutePath());

        Status s = new Status(false, null, abi, "");
        for (String p : candidates) {
            s.checked.add(p);
            File f = new File(p);
            if (f.isFile() && f.canExecute()) {
                return new Status(true, p, abi, "engine executable found");
            }
        }
        return s;
    }

    public static String describe(Status s, Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append("device ABI: ").append(s.abi).append('\n');
        sb.append("engine available: ").append(s.available).append('\n');
        sb.append("checked paths:\n");
        for (String p : s.checked) sb.append("  ").append(p).append('\n');
        if (!s.available) {
            sb.append("reason: app package contains no executable QEMU native library\n");
        }
        return sb.toString();
    }
}
