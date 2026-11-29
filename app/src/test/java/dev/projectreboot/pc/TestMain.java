package dev.projectreboot.pc;

import dev.projectreboot.pc.data.SystemCatalog;
import dev.projectreboot.pc.doctor.Diagnosis;
import dev.projectreboot.pc.doctor.VmDoctor;
import dev.projectreboot.pc.engine.QemuCommand;
import dev.projectreboot.pc.engine.QemuSpec;
import dev.projectreboot.pc.engine.VncProtocol;
import dev.projectreboot.pc.smart.HostProfile;
import dev.projectreboot.pc.smart.Recommendation;
import dev.projectreboot.pc.smart.SmvRules;
import dev.projectreboot.pc.util.Format;

import java.util.List;

/** Plain JVM test harness. Runs in build.sh with no Android runtime. */
public final class TestMain {

    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        testSmartVmDesktop();
        testSmartVmLowEnd();
        testSmartVmStorageFloor();
        testSmartVmWindows7();
        testQemuCommand();
        testQemuImageAttach();
        testQemuNoMedia();
        testDoctor();
        testDoctorPermission();
        testDoctorMultiple();
        testDoctorCleanLog();
        testVncWire();
        testFormat();
        System.out.println("TESTS: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static void testSmartVmDesktop() {
        HostProfile host = new HostProfile(8, 12288, 9000, 64L * SmvRules.GB, "17", "arm64-v8a",
                "REDMI Turbo 4 Pro", "SM8735");
        SmvRules.Result xp = SmvRules.recommend(SystemCatalog.XP, host);
        eq("xp cores", 1, xp.cores);
        eq("xp ram", 512, xp.ramMb);
        eq("xp disk", 4, xp.diskGb);
        eq("xp arm64 warning", 0, xp.warnings.size());

        SmvRules.Result win10 = SmvRules.recommend(SystemCatalog.WIN10, host);
        eq("win10 cores", 4, win10.cores);
        eq("win10 ram", 3072, win10.ramMb);
        eq("win10 disk", 32, win10.diskGb);
        eq("win10 cpu", "max", win10.cpuModel);
        eq("win10 explanations", 4, win10.recommendations.size());
    }

    private static void testSmartVmLowEnd() {
        HostProfile host = new HostProfile(4, 3072, 2200, 10L * SmvRules.GB, "13", "arm64-v8a",
                "Low end", "unknown");
        SmvRules.Result r = SmvRules.recommend(SystemCatalog.WIN10, host);
        eq("low cores", 2, r.cores);
        eq("low ram", 1024, r.ramMb);
        eq("low disk", 20, r.diskGb);
        isTrue("low mem warning", hasWarning(r, "warn_mem"));
        isTrue("low storage warning", hasWarning(r, "warn_storage"));
    }

    private static void testSmartVmStorageFloor() {
        HostProfile host = new HostProfile(4, 8192, 4096, 3L * SmvRules.GB, "14", "arm64-v8a",
                "Tiny storage", "unknown");
        SmvRules.Result r = SmvRules.recommend(SystemCatalog.XP, host);
        eq("tiny disk floor", 2, r.diskGb);
        isTrue("tiny storage warning", hasWarning(r, "warn_storage"));
    }

    private static void testSmartVmWindows7() {
        HostProfile host = new HostProfile(8, 12288, 9000, 64L * SmvRules.GB, "17", "arm64-v8a",
                "REDMI Turbo 4 Pro", "SM8735");
        SmvRules.Result r = SmvRules.recommend(SystemCatalog.WIN7, host);
        eq("win7 cores", 2, r.cores);
        eq("win7 ram", 1536, r.ramMb);
        eq("win7 disk", 16, r.diskGb);
        eq("win7 cpu", "max", r.cpuModel);
    }

    private static void testQemuCommand() {
        QemuSpec s = new QemuSpec();
        s.vmName = "Test XP";
        s.cpuModel = "qemu32";
        s.cores = 1;
        s.ramMb = 512;
        s.diskPath = "/data/user/0/dev.projectreboot.pc/files/vms/a/disk.raw";
        s.imagePath = "/data/user/0/dev.projectreboot.pc/files/vms/a/image.iso";
        s.imageFormat = "iso";
        s.bootOrder = "cdrom";
        s.vncSocket = "/data/user/0/dev.projectreboot.pc/files/run/a.vnc";
        s.qmpSocket = "/data/user/0/dev.projectreboot.pc/files/run/a.qmp";
        List<String> cmd = QemuCommand.build(s);
        String joined = String.join(" ", cmd);
        isTrue("qemu cpu", joined.contains("-cpu qemu32"));
        isTrue("qemu ram", joined.contains("-m 512"));
        isTrue("qemu smp", joined.contains("-smp 1"));
        isTrue("qemu cdrom", joined.contains("-cdrom " + s.imagePath));
        isTrue("qemu boot d", joined.contains("-boot order=d"));
        isTrue("qemu vnc unix", joined.contains("-vnc unix:" + s.vncSocket));
        isTrue("qemu qmp unix", joined.contains("-qmp unix:" + s.qmpSocket));
        isTrue("qemu no net", joined.contains("-net none"));
        isTrue("qemu tablet", joined.contains("usb-tablet"));
        isTrue("qemu tcg", joined.contains("tcg,thread=multi"));
    }

    private static void testQemuImageAttach() {
        QemuSpec s = new QemuSpec();
        s.vmName = "Win7";
        s.cpuModel = "max";
        s.cores = 2;
        s.ramMb = 1536;
        s.diskPath = "/tmp/d.raw";
        s.imagePath = "/tmp/i.qcow2";
        s.imageFormat = "qcow2";
        s.bootOrder = "disk";
        List<String> cmd = QemuCommand.build(s);
        String joined = String.join(" ", cmd);
        isTrue("qcow2 attach", joined.contains("format=qcow2"));
        isTrue("qcow2 readonly", joined.contains("readonly=on"));
        isTrue("boot c", joined.contains("-boot order=c"));
        isTrue("no cdrom", !joined.contains("-cdrom"));
    }

    private static void testQemuNoMedia() {
        QemuSpec s = new QemuSpec();
        s.vmName = "XP blank";
        s.cpuModel = "qemu32";
        s.cores = 1;
        s.ramMb = 512;
        s.diskPath = "/tmp/disk.raw";
        s.bootOrder = "disk";
        List<String> cmd = QemuCommand.build(s);
        String joined = String.join(" ", cmd);
        isTrue("no media cdrom", !joined.contains("-cdrom"));
        isTrue("no media boot c", joined.contains("-boot order=c"));
        isTrue("blank drive raw", joined.contains("format=raw,if=ide,index=0"));
    }

    private static void testDoctor() {
        List<Diagnosis> d1 = VmDoctor.diagnose(
                "qemu: could not open disk image /x/image.iso: No such file or directory",
                false, false, 1);
        eq("doctor missing image", "image_not_found", d1.get(0).code);

        List<Diagnosis> d2 = VmDoctor.diagnose("write error: No space left on device", false, true, 1);
        eq("doctor storage", "low_storage", d2.get(0).code);

        List<Diagnosis> d3 = VmDoctor.diagnose("qemu: cannot set up guest memory 'pc.ram'", false, true, 1);
        eq("doctor memory", "low_memory", d3.get(0).code);

        List<Diagnosis> d4 = VmDoctor.diagnose("No bootable device.", false, true, 1);
        eq("doctor boot", "boot_device", d4.get(0).code);

        List<Diagnosis> d5 = VmDoctor.diagnose("", true, true, 0);
        eq("doctor engine missing", "engine_missing", d5.get(0).code);

        List<Diagnosis> d6 = VmDoctor.diagnose("", false, true, 1);
        eq("doctor crash", "crashed", d6.get(0).code);
    }

    private static void testDoctorPermission() {
        List<Diagnosis> d = VmDoctor.diagnose(
                "qemu: could not open disk image /x/disk.raw: Permission denied",
                false, true, 1);
        eq("doctor permission", "permission", d.get(0).code);
        isTrue("doctor evidence kept", d.get(0).evidence.contains("Permission denied"));
    }

    private static void testDoctorMultiple() {
        List<Diagnosis> d = VmDoctor.diagnose(
                "qemu: cannot set up guest memory\nwrite error: No space left on device",
                false, true, 1);
        eq("doctor multi count", 2, d.size());
        eq("doctor multi storage", "low_storage", d.get(0).code);
        eq("doctor multi memory", "low_memory", d.get(1).code);
    }

    private static void testDoctorCleanLog() {
        List<Diagnosis> d = VmDoctor.diagnose(
                "Booting from Hard Disk...\nSeaBIOS (version 1.16.0)\n", false, true, 0);
        eq("doctor clean", 0, d.size());
    }

    private static void testVncWire() {
        byte[] pf = VncProtocol.setPixelFormat();
        eq("vnc pf len", 20, pf.length);
        eq("vnc pf bpp", 32, pf[4] & 0xFF);
        eq("vnc pf depth", 24, pf[5] & 0xFF);
        eq("vnc pf red shift", 16, pf[14] & 0xFF);
        eq("vnc pf blue shift", 0, pf[16] & 0xFF);
        eq("vnc pf rgb order", 0xFF112233, VncProtocol.pixelFromBgra(
                (byte) 0x33, (byte) 0x22, (byte) 0x11, (byte) 0x00));
        byte[] req = VncProtocol.framebufferUpdateRequest(true, 1, 2, 0x0102, 0x0304);
        eq("vnc fb req", 10, req.length);
        eq("vnc fb type", 3, req[0] & 0xFF);
        eq("vnc fb inc", 1, req[1] & 0xFF);
        byte[] key = VncProtocol.keyEvent(true, 0xFFE1);
        eq("vnc key len", 8, key.length);
        eq("vnc key down", 1, key[1] & 0xFF);
        eq("vnc key sym", 0xE1, key[7] & 0xFF);
        eq("vnc key sym hi", 0xFF, key[6] & 0xFF);
    }

    private static void testFormat() {
        eq("fmt 512", "512 B", Format.bytes(512));
        eq("fmt 1.5G", "1.5 GB", Format.bytes((long) (1.5 * 1024 * 1024 * 1024)));
        eq("fmt duration", "2:05", Format.duration(125));
        eq("fmt duration h", "1:00:00", Format.duration(3600));
    }

    private static boolean hasWarning(SmvRules.Result r, String code) {
        for (Recommendation w : r.warnings) if (code.equals(w.code)) return true;
        return false;
    }

    private static void eq(String name, Object expected, Object actual) {
        if (expected == null ? actual == null : expected.equals(actual)) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL " + name + ": expected=" + expected + " actual=" + actual);
        }
    }

    private static void isTrue(String name, boolean value) {
        if (value) passed++;
        else {
            failed++;
            System.out.println("FAIL " + name);
        }
    }
}
