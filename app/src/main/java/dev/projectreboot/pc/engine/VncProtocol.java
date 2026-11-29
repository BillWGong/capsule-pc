package dev.projectreboot.pc.engine;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Minimal RFB (VNC) 3.8 wire helpers used by the display client.
 * Pure Java so the protocol framing is unit tested on the JVM.
 */
public final class VncProtocol {

    public static final int SECURITY_NONE = 1;

    private VncProtocol() {
    }

    /** Client SetPixelFormat: 32bpp, depth 24, true colour, little endian, BGRA byte order. */
    public static byte[] setPixelFormat() {
        return new byte[]{
                0, 0, 0, 0,                 // message-type + padding
                32, 24, 0, 1,               // bpp, depth, big-endian, true-colour
                0, (byte) 255, 0, (byte) 255, // red max, green max
                0, (byte) 255,              // blue max
                16, 8, 0,                   // red shift, green shift, blue shift
                0, 0, 0                     // padding
        };
    }

    public static byte[] framebufferUpdateRequest(boolean incremental, int x, int y, int w, int h) {
        return new byte[]{
                3, (byte) (incremental ? 1 : 0),
                (byte) (x >> 8), (byte) x,
                (byte) (y >> 8), (byte) y,
                (byte) (w >> 8), (byte) w,
                (byte) (h >> 8), (byte) h
        };
    }

    public static byte[] pointerEvent(int buttonMask, int x, int y) {
        return new byte[]{
                5, (byte) buttonMask,
                (byte) (x >> 8), (byte) x,
                (byte) (y >> 8), (byte) y
        };
    }

    public static byte[] keyEvent(boolean down, int keysym) {
        return new byte[]{
                4, (byte) (down ? 1 : 0), 0, 0,
                (byte) (keysym >> 24), (byte) (keysym >> 16),
                (byte) (keysym >> 8), (byte) keysym
        };
    }

    /** Convert one little-endian BGRA pixel to an opaque ARGB int. */
    public static int pixelFromBgra(byte b, byte g, byte r, byte x) {
        return 0xFF000000 | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    public static void readFully(InputStream in, byte[] buf) throws IOException {
        int off = 0;
        while (off < buf.length) {
            int n = in.read(buf, off, buf.length - off);
            if (n < 0) throw new EOFException("unexpected end of stream");
            off += n;
        }
    }

    public static String readVersion(InputStream in) throws IOException {
        byte[] b = new byte[12];
        readFully(in, b);
        return new String(b, StandardCharsets.US_ASCII);
    }

    public static void readFully(InputStream in, byte[] buf, int off, int len) throws IOException {
        int read = 0;
        while (read < len) {
            int n = in.read(buf, off + read, len - read);
            if (n < 0) throw new EOFException("unexpected end of stream");
            read += n;
        }
    }
}
