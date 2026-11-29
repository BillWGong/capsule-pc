package dev.projectreboot.pc.smart;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.StatFs;

import dev.projectreboot.pc.data.SystemCatalog;

import java.io.File;

/** Reads real host resources and runs the pure SmartVM rules. */
public final class SmartVm {

    private SmartVm() {
    }

    public static HostProfile host(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        long total = 0;
        long avail = 0;
        if (am != null) {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            total = mi.totalMem / (1024L * 1024L);
            avail = mi.availMem / (1024L * 1024L);
        }
        long free = 0;
        try {
            StatFs st = new StatFs(c.getFilesDir().getAbsolutePath());
            free = st.getAvailableBytes();
        } catch (Exception ignored) {
        }
        String abi = Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "unknown";
        String model = Build.MANUFACTURER + " " + Build.MODEL;
        String soc = Build.VERSION.SDK_INT >= 31 ? Build.SOC_MODEL : Build.HARDWARE;
        return new HostProfile(Runtime.getRuntime().availableProcessors(), total, avail, free,
                Build.VERSION.RELEASE, abi, model.trim(), soc);
    }

    public static SmvRules.Result recommend(Context c, String osId) {
        SystemCatalog.Os os = SystemCatalog.byId(osId);
        return SmvRules.recommend(os, host(c));
    }

    public static long freeBytes(Context c) {
        try {
            StatFs st = new StatFs(c.getFilesDir().getAbsolutePath());
            return st.getAvailableBytes();
        } catch (Exception e) {
            return new File(c.getFilesDir().getAbsolutePath()).getUsableSpace();
        }
    }
}
