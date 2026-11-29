package dev.projectreboot.pc.smart;

import dev.projectreboot.pc.data.SystemCatalog;

import java.util.ArrayList;
import java.util.List;

/**
 * SmartVM rules. Every number is derived from real host resources with a reserve
 * for Android. The recommended values can always be overridden by the user.
 */
public final class SmvRules {

    public static final long GB = 1024L * 1024L * 1024L;

    public static final class Result {
        public final int cores;
        public final int ramMb;
        public final int diskGb;
        public final String cpuModel;
        public final String arch;
        public final List<Recommendation> recommendations = new ArrayList<>();
        public final List<Recommendation> warnings = new ArrayList<>();

        Result(int cores, int ramMb, int diskGb, String cpuModel, String arch) {
            this.cores = cores;
            this.ramMb = ramMb;
            this.diskGb = diskGb;
            this.cpuModel = cpuModel;
            this.arch = arch;
        }
    }

    private SmvRules() {
    }

    public static Result recommend(SystemCatalog.Os os, HostProfile host) {
        int cores = Math.max(1, Math.min(os.maxCores, Math.max(1, host.cores / 2)));
        if (os == SystemCatalog.XP) {
            cores = 1;
        }

        long freeGb = host.freeStorageBytes / GB;
        long ramBudget = host.availRamMb - 1024L;
        int ram = os.recRamMb;
        if (ramBudget < ram) {
            long fromBudget = (ramBudget / 256L) * 256L;
            ram = (int) Math.max(512, Math.min(fromBudget, os.recRamMb));
        }
        ram = Math.max(256, (ram / 128) * 128);

        int disk = os.recDiskGb;
        String reasonDisk = "reason_disk";
        if (freeGb < os.minDiskGb + 2) {
            disk = os.minDiskGb;
            reasonDisk = "reason_disk";
        } else if (freeGb < os.recDiskGb + 2) {
            disk = (int) Math.max(os.minDiskGb, freeGb - 2);
        }

        Result r = new Result(cores, ram, disk, os.cpuModel, os.arch);
        r.recommendations.add(new Recommendation("cores", cores, "unit_cores", "reason_cores"));
        r.recommendations.add(new Recommendation("ram", ram, "unit_mb", "reason_ram"));
        r.recommendations.add(new Recommendation("disk", disk, "unit_gb", reasonDisk));
        r.recommendations.add(new Recommendation("cpu", 0, "", "reason_cpu"));

        if (host.availRamMb < os.minRamMb + 1024L) {
            r.warnings.add(new Recommendation("warn_mem", 0, "", "warn_low_mem"));
        }
        if (freeGb < os.minDiskGb + 2L) {
            r.warnings.add(new Recommendation("warn_storage", 0, "", "warn_low_storage",
                    "warn_low_storage", os.minDiskGb + 2));
        }
        if (!host.isArm64()) {
            r.warnings.add(new Recommendation("warn_abi", 0, "", "warn_unsupported_abi"));
        }
        return r;
    }
}
