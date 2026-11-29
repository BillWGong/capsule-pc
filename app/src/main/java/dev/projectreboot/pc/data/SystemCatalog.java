package dev.projectreboot.pc.data;

import java.util.ArrayList;
import java.util.List;

/**
 * System presets. These are configuration presets, not compatibility claims.
 * No preset has been boot-verified on a real device in this build.
 */
public final class SystemCatalog {

    public static final class Os {
        public final String id;
        public final String arch;
        public final String cpuModel;
        public final int recCores;
        public final int maxCores;
        public final int minRamMb;
        public final int recRamMb;
        public final int minDiskGb;
        public final int recDiskGb;
        public final int displayWidth;
        public final int displayHeight;
        public final boolean verified;

        Os(String id, String arch, String cpuModel, int recCores, int maxCores,
           int minRamMb, int recRamMb, int minDiskGb, int recDiskGb,
           int displayWidth, int displayHeight, boolean verified) {
            this.id = id;
            this.arch = arch;
            this.cpuModel = cpuModel;
            this.recCores = recCores;
            this.maxCores = maxCores;
            this.minRamMb = minRamMb;
            this.recRamMb = recRamMb;
            this.minDiskGb = minDiskGb;
            this.recDiskGb = recDiskGb;
            this.displayWidth = displayWidth;
            this.displayHeight = displayHeight;
            this.verified = verified;
        }
    }

    public static final Os XP = new Os(
            "xp", "x86", "qemu32", 1, 2, 128, 512, 2, 4, 1024, 768, false);

    public static final Os WIN7 = new Os(
            "win7", "x86_64", "max", 2, 2, 1024, 1536, 8, 16, 1280, 800, false);

    public static final Os WIN10 = new Os(
            "win10", "x86_64", "max", 2, 4, 2048, 3072, 20, 32, 1280, 800, false);

    public static final Os LINUX = new Os(
            "linux", "x86_64", "max", 2, 4, 1024, 2048, 8, 16, 1280, 800, false);

    private SystemCatalog() {
    }

    public static List<Os> all() {
        List<Os> list = new ArrayList<>();
        list.add(XP);
        list.add(WIN7);
        list.add(WIN10);
        return list;
    }

    public static Os byId(String id) {
        if (WIN7.id.equals(id)) return WIN7;
        if (WIN10.id.equals(id)) return WIN10;
        if (LINUX.id.equals(id)) return LINUX;
        return XP;
    }

    public static String label(String id) {
        if ("win7".equals(id)) return "Windows 7";
        if ("win10".equals(id)) return "Windows 10";
        if ("linux".equals(id)) return "Linux";
        return "Windows XP";
    }

    public static String badge(String id) {
        if ("win7".equals(id)) return "7";
        if ("win10".equals(id)) return "10";
        if ("linux".equals(id)) return "LX";
        return "XP";
    }

    public static int badgeColor(String id) {
        if ("win7".equals(id)) return 0xFF2F6FD0;
        if ("win10".equals(id)) return 0xFF0078D4;
        if ("linux".equals(id)) return 0xFF8A6D1F;
        return 0xFF2F6FD0;
    }
}
