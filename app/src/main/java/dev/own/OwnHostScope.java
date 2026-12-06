package dev.own;

/** Exact processes shared by the verified 8.0.78/3180 and 8.0.80/3220 manifests. */
public final class OwnHostScope {
    private OwnHostScope() {}

    public static boolean isAppBrandProcess(String processName) {
        if (processName == null) return false;
        for (int index = 0; index <= 4; index++) {
            if (("com.tencent.mm:appbrand" + index).equals(processName)) return true;
        }
        return false;
    }

    public static boolean isSupportedProcess(String processName) {
        return "com.tencent.mm".equals(processName) || isAppBrandProcess(processName);
    }
}
