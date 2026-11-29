package dev.projectreboot.pc.engine;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** In-process runtime state for UI. Not persisted: a killed process is simply not running. */
public final class RuntimeState {
    private static final Set<String> RUNNING = ConcurrentHashMap.newKeySet();

    private RuntimeState() {
    }

    public static void setRunning(String vmId, boolean running) {
        if (running) RUNNING.add(vmId);
        else RUNNING.remove(vmId);
    }

    public static boolean isRunning(String vmId) {
        return RUNNING.contains(vmId);
    }

    public static String runningId() {
        return RUNNING.isEmpty() ? null : RUNNING.iterator().next();
    }
}
