package dev.projectreboot.pc.data;

import java.util.UUID;

/** Plain data model. Kept free of Android imports so it can be unit tested on the JVM. */
public class Vm {
    public String id;
    public String name;
    public String osId;
    public String guestArch;
    public String cpuModel;
    public int cores;
    public int ramMb;
    public int diskGb;
    public String diskFile;
    public String imageFile;
    public String imageName;
    public String imageFormat;
    public String imageSha256;
    public long imageSize;
    public String bootOrder;
    public String display;
    public String network;
    public String engineId;
    public long createdAt;
    public long lastStartedAt;
    public int lastExitCode;
    public boolean verified;

    public Vm() {
        id = UUID.randomUUID().toString();
        createdAt = System.currentTimeMillis();
        diskFile = "disk.raw";
        engineId = "qemu";
        display = "std";
        network = "none";
        bootOrder = "cdrom";
    }

    public Vm copy() {
        Vm v = new Vm();
        v.id = id;
        v.name = name;
        v.osId = osId;
        v.guestArch = guestArch;
        v.cpuModel = cpuModel;
        v.cores = cores;
        v.ramMb = ramMb;
        v.diskGb = diskGb;
        v.diskFile = diskFile;
        v.imageFile = imageFile;
        v.imageName = imageName;
        v.imageFormat = imageFormat;
        v.imageSha256 = imageSha256;
        v.imageSize = imageSize;
        v.bootOrder = bootOrder;
        v.display = display;
        v.network = network;
        v.engineId = engineId;
        v.createdAt = createdAt;
        v.lastStartedAt = lastStartedAt;
        v.lastExitCode = lastExitCode;
        v.verified = verified;
        return v;
    }
}
