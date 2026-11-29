package dev.projectreboot.pc.passport;

import android.content.Context;
import android.os.Build;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

import dev.projectreboot.pc.data.SystemCatalog;
import dev.projectreboot.pc.data.Vm;

/**
 * Shareable machine profile. Deliberately contains no filesystem paths, no
 * personal files and no image data. Import creates a blank machine only.
 */
public final class Passport {

    public static final String SCHEMA = "capsule-passport/1";
    public static final String LEGACY_SCHEMA = "reboot-passport/1";

    private Passport() {
    }

    public static String toJson(Context c, Vm vm) {
        JSONObject root = new JSONObject();
        try {
            root.put("schema", SCHEMA);
            root.put("exportedAt", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US)
                    .format(new Date()));
            JSONObject m = new JSONObject();
            m.put("name", vm.name);
            m.put("osId", vm.osId);
            m.put("guestArch", vm.guestArch);
            m.put("cpuModel", vm.cpuModel);
            m.put("cores", vm.cores);
            m.put("ramMb", vm.ramMb);
            m.put("diskGb", vm.diskGb);
            m.put("display", vm.display);
            m.put("network", vm.network);
            m.put("engineId", vm.engineId);
            m.put("engineVersion", "0.1.0-alpha (engine not bundled)");
            root.put("machine", m);
            if (vm.imageFile != null && !vm.imageFile.isEmpty()) {
                JSONObject img = new JSONObject();
                img.put("format", vm.imageFormat);
                img.put("sha256", vm.imageSha256);
                img.put("sizeBytes", vm.imageSize);
                root.put("image", img);
            }
            JSONObject dev = new JSONObject();
            dev.put("model", Build.MANUFACTURER + " " + Build.MODEL);
            dev.put("android", Build.VERSION.RELEASE);
            dev.put("abi", Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "unknown");
            root.put("device", dev);
            root.put("verified", false);
            root.put("knownIssues", new org.json.JSONArray());
            root.put("generator", "Capsule PC 0.1.0-alpha");
        } catch (JSONException ignored) {
        }
        return root.toString();
    }

    /** Returns null when the document is not a valid passport. */
    public static Vm fromJson(String json) {
        try {
            JSONObject root = new JSONObject(json);
            String schema = root.optString("schema");
            if (!SCHEMA.equals(schema) && !LEGACY_SCHEMA.equals(schema)) return null;
            JSONObject m = root.optJSONObject("machine");
            if (m == null) return null;
            String osId = m.optString("osId", "xp");
            SystemCatalog.Os os = SystemCatalog.byId(osId);
            Vm vm = new Vm();
            vm.id = UUID.randomUUID().toString();
            String name = m.optString("name", SystemCatalog.label(osId)).replaceAll("[\\p{Cntrl}]", "");
            if (name.length() > 64) name = name.substring(0, 64);
            vm.name = name;
            vm.osId = os.id;
            vm.guestArch = os.arch;
            vm.cpuModel = os.cpuModel;
            vm.cores = clamp(m.optInt("cores", os.recCores), 1, 8);
            vm.ramMb = clamp(m.optInt("ramMb", os.recRamMb), 128, 8192);
            vm.diskGb = clamp(m.optInt("diskGb", os.recDiskGb), 1, 256);
            vm.display = "std";
            vm.network = "none";
            vm.engineId = "qemu";
            vm.bootOrder = "disk";
            vm.createdAt = System.currentTimeMillis();
            vm.verified = false;
            vm.imageFile = "";
            vm.imageName = "";
            vm.imageFormat = "";
            vm.imageSha256 = "";
            vm.imageSize = 0;
            return vm;
        } catch (Exception e) {
            return null;
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
