package dev.projectreboot.pc.smart;

/** Real host resources used by SmartVM. Plain Java for testability. */
public final class HostProfile {
    public final int cores;
    public final long totalRamMb;
    public final long availRamMb;
    public final long freeStorageBytes;
    public final String androidRelease;
    public final String abi;
    public final String deviceModel;
    public final String soc;

    public HostProfile(int cores, long totalRamMb, long availRamMb, long freeStorageBytes,
                       String androidRelease, String abi, String deviceModel, String soc) {
        this.cores = cores;
        this.totalRamMb = totalRamMb;
        this.availRamMb = availRamMb;
        this.freeStorageBytes = freeStorageBytes;
        this.androidRelease = androidRelease;
        this.abi = abi;
        this.deviceModel = deviceModel;
        this.soc = soc;
    }

    public boolean isArm64() {
        return abi != null && abi.startsWith("arm64");
    }
}
