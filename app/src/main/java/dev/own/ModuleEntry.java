package dev.own;

import dev.own.compat.xposed.HostPackage;

/** Stable startup facade retained for integrations using the previous class name. */
public final class ModuleEntry {
    private final dev.own.runtime.HostRuntime delegate = new dev.own.runtime.HostRuntime();
    public void onPackageReady(HostPackage host) { delegate.onPackageReady(host); }
}
