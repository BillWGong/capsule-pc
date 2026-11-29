package dev.projectreboot.pc.engine;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Minimal QMP client over a unix socket. Used only for local lifecycle control. */
public final class QmpClient {

    private LocalSocket socket;
    private InputStream in;
    private OutputStream out;

    public synchronized boolean connect(String path) {
        try {
            socket = new LocalSocket();
            socket.connect(new LocalSocketAddress(path, LocalSocketAddress.Namespace.FILESYSTEM));
            socket.setSoTimeout(1500);
            in = socket.getInputStream();
            out = socket.getOutputStream();
            // Greeting
            while (true) {
                String line = readLine();
                if (line == null) return false;
                if (line.contains("\"QMP\"")) break;
            }
            execute("qmp_capabilities");
            return true;
        } catch (Exception e) {
            close();
            return false;
        }
    }

    public synchronized String execute(String command) {
        if (out == null) return null;
        try {
            String json = "{\"execute\":\"" + command + "\"}";
            out.write(json.getBytes(StandardCharsets.UTF_8));
            out.write('\n');
            out.flush();
            while (true) {
                String line = readLine();
                if (line == null) return null;
                if (line.contains("\"return\"") || line.contains("\"error\"")) return line;
            }
        } catch (Exception e) {
            return null;
        }
    }

    public void quit() {
        execute("quit");
    }

    private String readLine() throws IOException {
        StringBuilder sb = new StringBuilder();
        int b;
        while ((b = in.read()) >= 0) {
            if (b == '\n') return sb.toString();
            if (b != '\r') sb.append((char) b);
            if (sb.length() > 8192) break;
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    public synchronized void close() {
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        }
        socket = null;
        in = null;
        out = null;
    }
}
