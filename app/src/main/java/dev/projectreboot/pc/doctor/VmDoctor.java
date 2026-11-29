package dev.projectreboot.pc.doctor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Local, rule-based VM Doctor. No network, no LLM. Rules match real QEMU output
 * and are ordered from most specific to most generic.
 */
public final class VmDoctor {

    private VmDoctor() {
    }

    public static List<Diagnosis> diagnose(String log, boolean engineMissing,
                                           boolean imageExists, int exitCode) {
        List<Diagnosis> out = new ArrayList<>();
        if (engineMissing) {
            out.add(new Diagnosis("engine_missing", ""));
            return out;
        }
        String text = log == null ? "" : log;
        String lower = text.toLowerCase(Locale.ROOT);
        Map<String, String> found = new LinkedHashMap<>();

        check(found, text, lower, "image", "could not open", "no such file", "failed to open");
        check(found, text, lower, "storage", "no space left", "disk full");
        check(found, text, lower, "memory", "cannot allocate memory", "out of memory",
                "cannot set up guest memory", "not enough memory");
        check(found, text, lower, "permission", "permission denied", "operation not permitted");
        check(found, text, lower, "format", "unknown image format", "unsupported format",
                "could not open backing file", "invalid format", "not a supported disk image");
        check(found, text, lower, "boot", "no bootable device", "boot failed", "not a bootable disk",
                "no bootable medium");
        check(found, text, lower, "locked", "failed to get write lock", "already used by another process");
        check(found, text, lower, "abi", "illegal instruction", "cannot execute", "exec format error",
                "wrong architecture");
        check(found, text, lower, "engine", "qemu: could not load", "failed to initialize",
                "could not initialize", "qemu-system-x86_64: not found");

        if (!imageExists && found.containsKey("image")) {
            out.add(new Diagnosis("image_not_found", found.get("image")));
        } else if (found.containsKey("image")) {
            out.add(new Diagnosis("permission", found.get("image")));
        }
        if (found.containsKey("storage")) out.add(new Diagnosis("low_storage", found.get("storage")));
        if (found.containsKey("memory")) out.add(new Diagnosis("low_memory", found.get("memory")));
        if (found.containsKey("permission") && !found.containsKey("image")) {
            out.add(new Diagnosis("permission", found.get("permission")));
        }
        if (found.containsKey("format")) out.add(new Diagnosis("format", found.get("format")));
        if (found.containsKey("boot")) out.add(new Diagnosis("boot_device", found.get("boot")));
        if (found.containsKey("locked")) out.add(new Diagnosis("locked", found.get("locked")));
        if (found.containsKey("abi")) out.add(new Diagnosis("abi", found.get("abi")));
        if (found.containsKey("engine") && out.isEmpty()) {
            out.add(new Diagnosis("engine_failed", found.get("engine")));
        }
        if (out.isEmpty() && exitCode != 0) {
            String line = lastErrorLine(text);
            out.add(new Diagnosis("crashed", line));
        }
        if (out.isEmpty() && lower.contains("error")) {
            out.add(new Diagnosis("unknown", lastErrorLine(text)));
        }
        return out;
    }

    private static void check(Map<String, String> found, String original, String lower,
                              String code, String... needles) {
        if (found.containsKey(code)) return;
        for (String n : needles) {
            int i = lower.indexOf(n);
            if (i >= 0) {
                found.put(code, lineAt(original, i));
                return;
            }
        }
    }

    private static String lineAt(String text, int index) {
        int start = text.lastIndexOf('\n', index);
        int end = text.indexOf('\n', index);
        if (start < 0) start = 0;
        if (end < 0) end = text.length();
        String line = text.substring(start, end).trim();
        return line.length() > 300 ? line.substring(0, 300) : line;
    }

    private static String lastErrorLine(String text) {
        String[] lines = text.split("\n");
        for (int i = lines.length - 1; i >= 0; i--) {
            String l = lines[i].trim();
            if (!l.isEmpty() && !l.startsWith("[")) return l.length() > 300 ? l.substring(0, 300) : l;
        }
        return "";
    }
}
