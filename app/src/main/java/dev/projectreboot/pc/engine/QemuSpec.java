package dev.projectreboot.pc.engine;

/** Everything needed to build a QEMU argument vector. Paths are absolute on the device. */
public final class QemuSpec {
    public String vmName;
    public String cpuModel;
    public int cores;
    public int ramMb;
    public String diskPath;
    public String imagePath;
    public String imageFormat;
    public String bootOrder;
    public String vncSocket;
    public String qmpSocket;
    public String biosDir;
    public String display;
    public String network;
}
