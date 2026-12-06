package dev.own.compat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Exact contracts verified independently in the supplied 8.0.78, 8.0.80 and 8.0.81 APKs. */
public final class FinderDetailContract {
    private static final FinderDetailContract OLD = new FinderDetailContract(0);
    private static final FinderDetailContract CURRENT = new FinderDetailContract(1);
    private static final FinderDetailContract WX81 = new FinderDetailContract(2);
    public final boolean usesCgi;
    public final String requestClassName;
    public final String cacheVersion;
    public final String callbackName;
    public final String dispatchName;
    private final String[] constructorTypes;
    private final String[] callbackTypes;
    private final String dispatchReturnType;

    private FinderDetailContract(int contractSet) {
        boolean cgi = contractSet != 0;
        boolean wx81 = contractSet == 2;
        usesCgi = cgi;
        requestClassName = wx81 ? "tk2.h4" : cgi ? "th2.g4" : "js3.m";
        cacheVersion = wx81 ? "wx8081-cgi-v1" : cgi ? "wx8080-cgi-v3" : "wx8078-netscene-v3";
        callbackName = wx81 ? "F" : cgi ? "A" : "onGYNetEnd";
        dispatchName = wx81 ? "l" : cgi ? "k" : "";
        dispatchReturnType = wx81 ? "g56.g" : "f06.g";
        constructorTypes = wx81 ? new String[]{
                "long", "java.lang.String", "int", "int", "java.lang.String", "boolean",
                "com.tencent.mm.protobuf.g", "com.tencent.mm.plugin.finder.storage.zp0", "long",
                "java.lang.String", "boolean", "boolean", "java.lang.String", "ci5.t33", "int",
                "ci5.wb2", "boolean", "ci5.yr6", "com.tencent.mm.protobuf.g", "java.lang.String",
                "ci5.ke4", "java.lang.String", "int", "int", "java.lang.String", "java.lang.Integer",
                "com.tencent.mm.protobuf.g", "ci5.w53", "boolean", "java.lang.String", "ci5.bt2",
                "ci5.mt2", "int", "kotlin.jvm.internal.j"
        } : cgi ? new String[]{
                "long", "java.lang.String", "int", "int", "java.lang.String", "boolean",
                "com.tencent.mm.protobuf.g", "com.tencent.mm.plugin.finder.storage.yn0", "long",
                "java.lang.String", "boolean", "boolean", "java.lang.String", "gd5.z03", "int",
                "gd5.r92", "boolean", "gd5.ho6", "com.tencent.mm.protobuf.g", "java.lang.String",
                "gd5.bb4", "java.lang.String", "int", "int", "java.lang.String", "java.lang.Integer",
                "com.tencent.mm.protobuf.g", "gd5.c33", "boolean", "java.lang.String", "gd5.jq2",
                "gd5.rq2", "int", "kotlin.jvm.internal.j"
        } : new String[]{"long", "java.lang.String", "int", "int"};
        callbackTypes = cgi ? new String[]{"int", "int", "java.lang.String",
                "com.tencent.mm.protobuf.f", wx81 ? "com.tencent.mm.modelbase.o1" : "com.tencent.mm.modelbase.n1"}
                : new String[]{"int", "int", "int", "java.lang.String",
                "com.tencent.mm.network.y0", "[B"};
    }

    public static FinderDetailContract forHost(WeChatHostProfile profile) {
        if (profile == WeChatHostProfile.WX_8078) return OLD;
        if (profile == WeChatHostProfile.WX_8080) return CURRENT;
        if (profile == WeChatHostProfile.WX_8081) return WX81;
        return null;
    }

    public boolean matchesConstructor(Constructor<?> constructor) {
        return constructor != null && requestClassName.equals(constructor.getDeclaringClass().getName())
                && !Modifier.isAbstract(constructor.getDeclaringClass().getModifiers())
                && matchesTypes(constructor.getParameterTypes(), constructorTypes);
    }

    public boolean matchesCallback(Method method) {
        return method != null && requestClassName.equals(method.getDeclaringClass().getName())
                && callbackName.equals(method.getName()) && method.getReturnType() == void.class
                && !Modifier.isStatic(method.getModifiers()) && !Modifier.isAbstract(method.getModifiers())
                && matchesTypes(method.getParameterTypes(), callbackTypes);
    }

    public boolean matchesDispatch(Method method) {
        return usesCgi && method != null && requestClassName.equals(method.getDeclaringClass().getName())
                && dispatchName.equals(method.getName()) && method.getParameterTypes().length == 0
                && dispatchReturnType.equals(method.getReturnType().getName())
                && !Modifier.isStatic(method.getModifiers()) && !Modifier.isAbstract(method.getModifiers());
    }

    public Object[] arguments(long feedId, String nonce, int commentScene, int legacyRequestKey) {
        if (!usesCgi) return new Object[]{feedId, nonce, commentScene, legacyRequestKey};
        Object[] args = new Object[constructorTypes.length];
        for (int i = 0; i < args.length; i++) {
            switch (constructorTypes[i]) {
                case "boolean": args[i] = false; break;
                case "int": args[i] = 0; break;
                case "long": args[i] = 0L; break;
                default: args[i] = null;
            }
        }
        args[0] = feedId;
        args[1] = nonce;
        args[2] = commentScene;
        args[3] = 2;
        args[4] = "";
        args[5] = true;
        // Native callers: 8.0.80 xa1.r7.am / 8.0.81 com.tencent.mm.plugin.a8.Bm(J,String,int).
        // Both independently use this default-mask/null-context invocation.
        // Keep feedId/nonce/commentScene and native getIdScene=2; do not pass an identity hash here.
        args[13] = null;
        args[32] = -8256;
        return args;
    }

    public int errorTypeIndex() { return usesCgi ? 0 : 1; }
    public int errorCodeIndex() { return usesCgi ? 1 : 2; }
    public int responseIndex() { return usesCgi ? 3 : 4; }
    public int rawResponseIndex() { return usesCgi ? -1 : 5; }

    private static boolean matchesTypes(Class<?>[] actual, String[] expected) {
        if (actual.length != expected.length) return false;
        for (int i = 0; i < expected.length; i++) {
            if (!expected[i].equals(actual[i].getName())) return false;
        }
        return true;
    }
}
