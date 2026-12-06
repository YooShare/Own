package dev.own.compat;

/** Host identity gate; capability discovery, not a version allow-list, decides feature support. */
public final class HostLoadPolicy {
    private HostLoadPolicy() {}

    public static boolean hasVersionIdentity(String name, long code) {
        return name != null && !name.trim().isEmpty() && code > 0L;
    }
}
