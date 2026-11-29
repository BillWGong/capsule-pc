package dev.projectreboot.pc.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the real QEMU command line. Kept free of Android imports so the exact
 * argument set is unit tested. Display and control channels stay on unix sockets
 * inside app-private storage; the guest network is disabled by default.
 */
public final class QemuCommand {

    private QemuCommand() {
    }

    public static List<String> build(QemuSpec s) {
        List<String> a = new ArrayList<>();
        a.add("-name");
        a.add(s.vmName == null ? "capsule-pc" : s.vmName);
        a.add("-machine");
        a.add("pc");
        a.add("-accel");
        a.add("tcg,thread=multi");
        a.add("-cpu");
        a.add(s.cpuModel == null ? "max" : s.cpuModel);
        a.add("-smp");
        a.add(String.valueOf(Math.max(1, s.cores)));
        a.add("-m");
        a.add(String.valueOf(Math.max(128, s.ramMb)));
        a.add("-rtc");
        a.add("base=localtime");

        a.add("-drive");
        a.add("file=" + s.diskPath + ",format=raw,if=ide,index=0");

        boolean optical = false;
        if (s.imagePath != null && !s.imagePath.isEmpty()) {
            String fmt = s.imageFormat == null ? "raw" : s.imageFormat;
            if ("iso".equals(fmt)) {
                a.add("-cdrom");
                a.add(s.imagePath);
                optical = true;
            } else {
                a.add("-drive");
                a.add("file=" + s.imagePath + ",format=" + ("qcow2".equals(fmt) ? "qcow2" : "raw")
                        + ",if=ide,index=1,readonly=on");
            }
        }

        String order = s.bootOrder;
        if (order == null || order.isEmpty()) {
            order = optical ? "cdrom" : "disk";
        }
        a.add("-boot");
        a.add("cdrom".equals(order) ? "order=d" : "order=c");

        a.add("-vga");
        a.add("std");
        a.add("-display");
        a.add("none");
        if (s.vncSocket != null && !s.vncSocket.isEmpty()) {
            a.add("-vnc");
            a.add("unix:" + s.vncSocket);
        }
        if (s.qmpSocket != null && !s.qmpSocket.isEmpty()) {
            a.add("-qmp");
            a.add("unix:" + s.qmpSocket + ",server=on,wait=off");
        }
        a.add("-monitor");
        a.add("none");
        a.add("-usb");
        a.add("-device");
        a.add("usb-tablet");
        a.add("-net");
        a.add("none");
        if (s.biosDir != null && !s.biosDir.isEmpty()) {
            a.add("-L");
            a.add(s.biosDir);
        }
        return a;
    }
}
