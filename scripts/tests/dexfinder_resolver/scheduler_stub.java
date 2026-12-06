package dev.own.hooks.core;

import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;

public final class DexInstallScheduler {
    public enum Stage { BRIDGE }
    private static final Map<String, Callable<Boolean>> tasks = new ConcurrentHashMap<>();
    private static final java.util.Set<String> noMatch = ConcurrentHashMap.newKeySet();
    public static volatile boolean failFirst;
    private static boolean first = true;
    public static void scheduleTask(String key, String label, Stage stage, int priority, Callable<Boolean> task) {
        if (!noMatch.contains(key)) tasks.putIfAbsent(key, task);
    }
    public static void markNoMatch(String key) { noMatch.add(key); tasks.remove(key); }
    public static boolean isNoMatch(String key) { return noMatch.contains(key); }
    public static boolean shouldFail() { if (failFirst && first) { first = false; return true; } return false; }
    public static void runNext(String key) {
        Callable<Boolean> task = tasks.remove(key);
        if (task == null) return;
        boolean success;
        try { success = task.call(); } catch (Throwable failure) { success = false; }
        if (!success && !noMatch.contains(key)) tasks.put(key, task);
    }
    public static void reset() { tasks.clear(); noMatch.clear(); failFirst = false; first = true; }
}
