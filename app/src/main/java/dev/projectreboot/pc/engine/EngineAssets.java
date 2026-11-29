package dev.projectreboot.pc.engine;

import android.content.Context;
import android.content.res.AssetManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Extracts SeaBIOS/VGA ROMs and QEMU keymaps from assets into app-private storage. */
public final class EngineAssets {

    private static final String[] FILES = {
            "bios-256k.bin", "bios.bin", "vgabios-stdvga.bin", "kvmvapic.bin"
    };

    private EngineAssets() {
    }

    public static File ensure(Context c) {
        File dir = new File(c.getFilesDir(), "engine");
        if (!dir.exists()) dir.mkdirs();
        AssetManager am = c.getAssets();
        for (String name : FILES) {
            copy(am, "engine/" + name, new File(dir, name));
        }
        File keymaps = new File(dir, "keymaps");
        if (!keymaps.exists()) keymaps.mkdirs();
        try {
            String[] names = am.list("engine/keymaps");
            if (names != null) {
                for (String name : names) {
                    copy(am, "engine/keymaps/" + name, new File(keymaps, name));
                }
            }
        } catch (Exception e) {
            android.util.Log.w("CapsulePC", "keymaps failed", e);
        }
        return dir;
    }

    private static void copy(AssetManager am, String asset, File out) {
        try (InputStream in = am.open(asset)) {
            int available = in.available();
            if (out.exists() && out.length() == available && available > 0) return;
            try (FileOutputStream fos = new FileOutputStream(out)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            }
            android.util.Log.i("CapsulePC", "engine asset: " + out.getName() + " " + out.length());
        } catch (Exception e) {
            android.util.Log.w("CapsulePC", "asset failed: " + asset + " " + e);
        }
    }
}
