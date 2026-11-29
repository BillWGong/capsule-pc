package dev.projectreboot.pc.engine;

import android.graphics.Bitmap;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.Handler;
import android.os.Looper;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Minimal RFB 3.8 client for QEMU's unix VNC socket. Renders raw/copyrect
 * framebuffer updates into a Bitmap and forwards real pointer/key events.
 */
public final class VncClient {

    public interface Listener {
        void onFrame(Bitmap bitmap, int width, int height);

        void onConnected(int width, int height);

        void onError(String message);

        void onClosed();
    }

    private LocalSocket socket;
    private InputStream in;
    private OutputStream out;
    private volatile boolean running;
    private Thread thread;
    private Bitmap bitmap;
    private final Object sendLock = new Object();
    private final Object bitmapLock = new Object();
    private final Handler main = new Handler(Looper.getMainLooper());
    private Listener listener;
    private long lastPublish;

    public void connect(final String socketPath, Listener l) throws IOException {
        listener = l;
        socket = new LocalSocket();
        socket.connect(new LocalSocketAddress(socketPath, LocalSocketAddress.Namespace.FILESYSTEM));
        socket.setSoTimeout(8000);
        in = socket.getInputStream();
        out = socket.getOutputStream();

        String version = VncProtocol.readVersion(in);
        if (!version.startsWith("RFB ")) throw new IOException("not an RFB server: " + version);
        send("RFB 003.008\n".getBytes(StandardCharsets.US_ASCII));

        int count = in.read();
        if (count <= 0) throw new IOException("invalid security type count");
        byte[] types = new byte[count];
        VncProtocol.readFully(in, types);
        boolean none = false;
        for (byte t : types) if ((t & 0xFF) == VncProtocol.SECURITY_NONE) none = true;
        if (!none) throw new IOException("VNC server requires authentication");
        send(new byte[]{VncProtocol.SECURITY_NONE});

        byte[] result = new byte[4];
        VncProtocol.readFully(in, result);
        int ok = ((result[0] & 0xFF) << 24) | ((result[1] & 0xFF) << 16)
                | ((result[2] & 0xFF) << 8) | (result[3] & 0xFF);
        if (ok != 0) throw new IOException("VNC security handshake rejected");

        send(new byte[]{1}); // shared session

        byte[] head = new byte[4];
        VncProtocol.readFully(in, head);
        int width = ((head[0] & 0xFF) << 8) | (head[1] & 0xFF);
        int height = ((head[2] & 0xFF) << 8) | (head[3] & 0xFF);
        byte[] pf = new byte[16];
        VncProtocol.readFully(in, pf);
        byte[] nameLen = new byte[4];
        VncProtocol.readFully(in, nameLen);
        int n = ((nameLen[0] & 0xFF) << 24) | ((nameLen[1] & 0xFF) << 16)
                | ((nameLen[2] & 0xFF) << 8) | (nameLen[3] & 0xFF);
        if (n > 0 && n < 4096) VncProtocol.readFully(in, new byte[n]);

        synchronized (bitmapLock) {
            bitmap = Bitmap.createBitmap(Math.max(1, width), Math.max(1, height), Bitmap.Config.ARGB_8888);
        }
        send(VncProtocol.setPixelFormat());
        byte[] enc = new byte[]{
                2, 0, 0, 3,
                0, 0, 0, 0,       // Raw
                0, 0, 0, 1,       // CopyRect
                (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, 0x21 // DesktopSize (-223)
        };
        send(enc);
        send(VncProtocol.framebufferUpdateRequest(false, 0, 0, width, height));
        socket.setSoTimeout(0);
        running = true;
        final int fw = width;
        final int fh = height;
        main.post(() -> listener.onConnected(fw, fh));

        thread = new Thread(this::readLoop, "vnc-reader");
        thread.start();
    }

    private void readLoop() {
        try {
            while (running) {
                int type = in.read();
                if (type < 0) break;
                if (type == 0) { // FramebufferUpdate
                    in.read(); // padding
                    int n = readU16();
                    for (int i = 0; i < n; i++) {
                        int x = readU16();
                        int y = readU16();
                        int w = readU16();
                        int h = readU16();
                        int encoding = readS32();
                        if (encoding == 0) {
                            applyRaw(x, y, w, h);
                        } else if (encoding == 1) {
                            applyCopyRect(x, y, w, h);
                        } else if (encoding == -223) {
                            resize(w, h);
                        } else {
                            throw new IOException("unsupported VNC encoding " + encoding);
                        }
                    }
                    publishFrame();
                    synchronized (bitmapLock) {
                        if (bitmap != null) {
                            send(VncProtocol.framebufferUpdateRequest(true, 0, 0,
                                    bitmap.getWidth(), bitmap.getHeight()));
                        }
                    }
                } else if (type == 2) {
                    // bell
                } else if (type == 3) {
                    byte[] pad = new byte[3];
                    VncProtocol.readFully(in, pad);
                    int len = readS32();
                    if (len > 0) VncProtocol.readFully(in, new byte[len]);
                } else {
                    // Unknown server message: stop rather than desynchronise.
                    break;
                }
            }
        } catch (EOFException ignored) {
        } catch (Exception e) {
            if (running) {
                main.post(() -> listener.onError(e.getMessage() == null ? "display error" : e.getMessage()));
            }
        } finally {
            running = false;
            closeQuietly();
            main.post(() -> listener.onClosed());
        }
    }

    private void applyRaw(int x, int y, int w, int h) throws IOException {
        byte[] data = new byte[w * h * 4];
        VncProtocol.readFully(in, data);
        int[] pixels = new int[w * h];
        int p = 0;
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = VncProtocol.pixelFromBgra(data[p], data[p + 1], data[p + 2], data[p + 3]);
            p += 4;
        }
        synchronized (bitmapLock) {
            if (bitmap == null) return;
            int bw = bitmap.getWidth();
            int bh = bitmap.getHeight();
            if (x + w > bw || y + h > bh) return;
            bitmap.setPixels(pixels, 0, w, x, y, w, h);
        }
    }

    private void applyCopyRect(int x, int y, int w, int h) throws IOException {
        int sx = readU16();
        int sy = readU16();
        synchronized (bitmapLock) {
            if (bitmap == null) return;
            int[] src = new int[w * h];
            bitmap.getPixels(src, 0, w, sx, sy, w, h);
            bitmap.setPixels(src, 0, w, x, y, w, h);
        }
    }

    private void resize(int w, int h) {
        synchronized (bitmapLock) {
            bitmap = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
        }
        main.post(() -> listener.onConnected(w, h));
    }

    private void publishFrame() {
        long now = System.currentTimeMillis();
        if (now - lastPublish < 40) return;
        lastPublish = now;
        synchronized (bitmapLock) {
            if (bitmap == null) return;
            final Bitmap b = bitmap;
            final int w = b.getWidth();
            final int h = b.getHeight();
            main.post(() -> listener.onFrame(b, w, h));
        }
    }

    public void pointer(int mask, int x, int y) {
        send(VncProtocol.pointerEvent(mask, x, y));
    }

    public void key(boolean down, int keysym) {
        send(VncProtocol.keyEvent(down, keysym));
    }

    private void send(byte[] data) {
        synchronized (sendLock) {
            if (out == null) return;
            try {
                out.write(data);
                out.flush();
            } catch (IOException ignored) {
            }
        }
    }

    private int readU16() throws IOException {
        int a = in.read();
        int b = in.read();
        if (a < 0 || b < 0) throw new EOFException();
        return (a << 8) | b;
    }

    private int readS32() throws IOException {
        byte[] b = new byte[4];
        VncProtocol.readFully(in, b);
        return ((b[0] & 0xFF) << 24) | ((b[1] & 0xFF) << 16)
                | ((b[2] & 0xFF) << 8) | (b[3] & 0xFF);
    }

    public void close() {
        running = false;
        closeQuietly();
    }

    private void closeQuietly() {
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        }
        socket = null;
        out = null;
        in = null;
    }
}
