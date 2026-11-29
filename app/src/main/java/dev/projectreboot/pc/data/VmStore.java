package dev.projectreboot.pc.data;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** JSON-backed VM store in app-private storage. No database dependency required. */
public final class VmStore {

    private final Context context;
    private final File file;

    public VmStore(Context c) {
        context = c.getApplicationContext();
        File dir = new File(context.getFilesDir(), "vms");
        if (!dir.exists()) dir.mkdirs();
        file = new File(dir, "machines.json");
    }

    public synchronized List<Vm> list() {
        List<Vm> out = new ArrayList<>();
        if (!file.exists()) return out;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) out.add(fromJson(arr.getJSONObject(i)));
        } catch (Exception e) {
            File bad = new File(file.getParentFile(), "machines.corrupt.json");
            //noinspection ResultOfMethodCallIgnored
            file.renameTo(bad);
        }
        return out;
    }

    public synchronized Vm find(String id) {
        for (Vm v : list()) if (v.id.equals(id)) return v;
        return null;
    }

    public synchronized void save(Vm vm) {
        List<Vm> all = list();
        boolean replaced = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id.equals(vm.id)) {
                all.set(i, vm);
                replaced = true;
                break;
            }
        }
        if (!replaced) all.add(vm);
        write(all);
    }

    public synchronized void delete(String id) {
        List<Vm> all = list();
        all.removeIf(v -> v.id.equals(id));
        write(all);
        deleteRecursive(new File(new File(context.getFilesDir(), "vms"), id));
    }

    private void write(List<Vm> all) {
        JSONArray arr = new JSONArray();
        for (Vm v : all) arr.put(toJson(v));
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(arr.toString(2).getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
    }

    public File vmDir(Vm vm) {
        File d = new File(new File(context.getFilesDir(), "vms"), vm.id);
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public File diskFile(Vm vm) {
        return new File(vmDir(vm), vm.diskFile == null ? "disk.raw" : vm.diskFile);
    }

    public File imageFile(Vm vm) {
        if (vm.imageFile == null || vm.imageFile.isEmpty()) return null;
        return new File(vmDir(vm), vm.imageFile);
    }

    public File logFile(Vm vm) {
        return new File(vmDir(vm), "qemu.log");
    }

    public static void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) for (File c : children) deleteRecursive(c);
        }
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }

    private static JSONObject toJson(Vm v) {
        JSONObject o = new JSONObject();
        try {
            o.put("id", v.id);
            o.put("name", v.name);
            o.put("osId", v.osId);
            o.put("guestArch", v.guestArch);
            o.put("cpuModel", v.cpuModel);
            o.put("cores", v.cores);
            o.put("ramMb", v.ramMb);
            o.put("diskGb", v.diskGb);
            o.put("diskFile", v.diskFile);
            o.put("imageFile", v.imageFile == null ? "" : v.imageFile);
            o.put("imageName", v.imageName == null ? "" : v.imageName);
            o.put("imageFormat", v.imageFormat == null ? "" : v.imageFormat);
            o.put("imageSha256", v.imageSha256 == null ? "" : v.imageSha256);
            o.put("imageSize", v.imageSize);
            o.put("bootOrder", v.bootOrder);
            o.put("display", v.display);
            o.put("network", v.network);
            o.put("engineId", v.engineId);
            o.put("createdAt", v.createdAt);
            o.put("lastStartedAt", v.lastStartedAt);
            o.put("lastExitCode", v.lastExitCode);
            o.put("verified", v.verified);
        } catch (JSONException ignored) {
        }
        return o;
    }

    private static Vm fromJson(JSONObject o) {
        Vm v = new Vm();
        v.id = o.optString("id", v.id);
        v.name = o.optString("name", "Machine");
        v.osId = o.optString("osId", "xp");
        v.guestArch = o.optString("guestArch", "x86");
        v.cpuModel = o.optString("cpuModel", "qemu32");
        v.cores = o.optInt("cores", 1);
        v.ramMb = o.optInt("ramMb", 512);
        v.diskGb = o.optInt("diskGb", 4);
        v.diskFile = o.optString("diskFile", "disk.raw");
        v.imageFile = o.optString("imageFile", "");
        v.imageName = o.optString("imageName", "");
        v.imageFormat = o.optString("imageFormat", "");
        v.imageSha256 = o.optString("imageSha256", "");
        v.imageSize = o.optLong("imageSize", 0);
        v.bootOrder = o.optString("bootOrder", "cdrom");
        v.display = o.optString("display", "std");
        v.network = o.optString("network", "none");
        v.engineId = o.optString("engineId", "qemu");
        v.createdAt = o.optLong("createdAt", System.currentTimeMillis());
        v.lastStartedAt = o.optLong("lastStartedAt", 0);
        v.lastExitCode = o.optInt("lastExitCode", 0);
        v.verified = o.optBoolean("verified", false);
        if (v.id == null || v.id.isEmpty()) v.id = java.util.UUID.randomUUID().toString();
        return v;
    }
}
