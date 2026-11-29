package dev.projectreboot.pc.util;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.UUID;

/** Copies a SAF-selected image into app-private storage while hashing it. */
public final class ImageImporter {

    public interface Listener {
        void onProgress(long copied, long total);

        void onDone(Result result);

        void onError(Exception e);
    }

    public static final class Result {
        public File file;
        public String displayName;
        public String format;
        public String sha256;
        public long size;
    }

    private ImageImporter() {
    }

    public static void importImage(Context c, Uri uri, String suggestedName, Listener listener) {
        new Thread(() -> {
            File out = null;
            try {
                String ext = extensionOf(suggestedName);
                out = new File(new File(c.getFilesDir(), "imports"),
                        "img-" + UUID.randomUUID().toString().substring(0, 8) + "." + ext);
                File parent = out.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();

                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                long total = -1;
                try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                    if (in == null) throw new IllegalStateException("cannot open input stream");
                    try (FileOutputStream fos = new FileOutputStream(out)) {
                        byte[] buf = new byte[1024 * 1024];
                        long copied = 0;
                        long lastReport = 0;
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            fos.write(buf, 0, n);
                            digest.update(buf, 0, n);
                            copied += n;
                            if (copied - lastReport > 2 * 1024 * 1024) {
                                lastReport = copied;
                                final long cc = copied;
                                listener.onProgress(cc, total);
                            }
                        }
                        listener.onProgress(copied, copied);
                    }
                }
                Result r = new Result();
                r.file = out;
                r.displayName = suggestedName;
                r.size = out.length();
                r.format = detectFormat(out, suggestedName);
                r.sha256 = hex(digest.digest());
                listener.onDone(r);
            } catch (Exception e) {
                if (out != null) {
                    //noinspection ResultOfMethodCallIgnored
                    out.delete();
                }
                listener.onError(e);
            }
        }, "image-import").start();
    }

    public static String detectFormat(File f, String name) {
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] magic = new byte[8];
            int n = in.read(magic);
            if (n >= 4 && magic[0] == 'Q' && magic[1] == 'F' && magic[2] == 'I' && (magic[3] & 0xFF) == 0xFB) {
                return "qcow2";
            }
            if (f.length() > 0x8006) {
                //noinspection ResultOfMethodCallIgnored
                in.getChannel().position(0x8001);
                byte[] iso = new byte[5];
                if (in.read(iso) == 5 && new String(iso, "US-ASCII").equals("CD001")) return "iso";
            }
        } catch (Exception ignored) {
        }
        String ext = extensionOf(name);
        if ("qcow2".equals(ext)) return "qcow2";
        if ("iso".equals(ext)) return "iso";
        if ("img".equals(ext) || "raw".equals(ext)) return "img";
        return "unknown";
    }

    public static String extensionOf(String name) {
        if (name == null) return "img";
        int i = name.lastIndexOf('.');
        if (i < 0 || i == name.length() - 1) return "img";
        String ext = name.substring(i + 1).toLowerCase(Locale.ROOT);
        if (ext.length() > 8) return "img";
        return ext;
    }

    public static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format(Locale.US, "%02x", x));
        return sb.toString();
    }
}
