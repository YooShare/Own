package dev.own.compat;

import dev.own.utils.KavaReflector;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

/** Structural contracts paired with DEX anchors in HostFeatureLocator; no version/name guessing. */
public final class DynamicFeatureContracts {
    private DynamicFeatureContracts() {}

    public static boolean instanceMethod(Method method, Class<?> result, Class<?>... parameters) {
        return method != null && !Modifier.isStatic(method.getModifiers())
                && !Modifier.isAbstract(method.getModifiers()) && !method.getDeclaringClass().isInterface()
                && method.getReturnType() == result && java.util.Arrays.equals(method.getParameterTypes(), parameters);
    }

    public static <T> T unique(Collection<T> candidates) {
        LinkedHashSet<T> distinct = new LinkedHashSet<>(candidates);
        return distinct.size() == 1 ? distinct.iterator().next() : null;
    }

    public static boolean hasAncestor(Class<?> type, String name) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            if (current.getName().equals(name)) return true;
        }
        return false;
    }

    public static Field storedField(Class<?> type, String name, Class<?> expected) {
        Field field = KavaReflector.findFieldRecursive(type, name);
        return field != null && !Modifier.isStatic(field.getModifiers()) && field.getType() == expected ? field : null;
    }

    public static boolean messageClass(Class<?> type) {
        return storedField(type, "field_msgId", long.class) != null
                && storedField(type, "field_type", int.class) != null
                && storedField(type, "field_content", String.class) != null
                && storedField(type, "field_talker", String.class) != null;
    }

    public static boolean adapterBind(Method method) {
        if (method == null || method.getParameterTypes().length != 2) return false;
        Class<?>[] types = method.getParameterTypes();
        return instanceMethod(method, void.class, types[0], int.class)
                && hasAncestor(method.getDeclaringClass(), "com.tencent.mm.view.recyclerview.WxRecyclerAdapter")
                && overridesParent(method)
                && storedField(types[0], "itemView", android.view.View.class) != null;
    }

    public static boolean payloadBind(Method method, Method full) {
        if (!adapterBind(full) || method == null) return false;
        return instanceMethod(method, void.class, full.getParameterTypes()[0], int.class, List.class)
                && method.getDeclaringClass() != full.getDeclaringClass()
                && method.getDeclaringClass().isAssignableFrom(full.getDeclaringClass())
                && hasAncestor(method.getDeclaringClass(), "com.tencent.mm.view.recyclerview.WxRecyclerAdapter");
    }

    public static boolean adapterItem(Method method, Class<?> adapter) {
        return method != null && instanceMethod(method, method.getReturnType(), int.class)
                && method.getDeclaringClass() == adapter && messageClass(method.getReturnType());
    }

    public static boolean quote(Method method) {
        if (method == null || method.getParameterTypes().length != 3) return false;
        Class<?> extra = method.getParameterTypes()[2];
        return instanceMethod(method, void.class, String.class, long.class, extra)
                && method.getDeclaringClass().getName().equals("com.tencent.mm.pluginsdk.ui.chat.ChatFooter")
                && !extra.isPrimitive() && !extra.isArray() && !extra.getName().startsWith("java.")
                && namedGetter(extra, "getMd5", String.class) && namedGetter(extra, "getEndIndex", int.class);
    }

    public static boolean sns(Method method) {
        return instanceMethod(method, boolean.class) && Modifier.isPublic(method.getModifiers());
    }

    public static boolean emoji(Method method) {
        return method != null && method.getParameterTypes().length == 0 && method.getReturnType() == int.class
                && Modifier.isPublic(method.getModifiers()) && Modifier.isStatic(method.getModifiers())
                && !Modifier.isAbstract(method.getModifiers()) && !method.getDeclaringClass().isInterface();
    }

    public static boolean qbar(Method method) {
        if (method == null || method.getParameterTypes().length != 16) return false;
        Class<?>[] p = method.getParameterTypes();
        return instanceMethod(method, void.class, android.app.Activity.class, String.class, int.class, int.class,
                int.class, String.class, int.class, int.class, p[8], p[9], android.os.Bundle.class,
                boolean.class, int.class, boolean.class, p[14], p[15])
                && scanCallback(p[8])
                && p[9].isInterface() && p[9].getName().startsWith("com.tencent.mm.plugin.scanner.view.")
                && p[14].getName().equals("com.tencent.qbar.ScanIdentifyReportInfo")
                && hasAncestor(p[15], "com.tencent.mm.protobuf.f")
                && !p[15].isInterface() && !Modifier.isAbstract(p[15].getModifiers());
    }

    private static boolean namedGetter(Class<?> type, String name, Class<?> result) {
        Method method = KavaReflector.findMethodRecursive(type, name);
        return method != null && method.getReturnType() == result && !Modifier.isStatic(method.getModifiers());
    }

    private static boolean scanCallback(Class<?> type) {
        if (!type.isInterface()) return false;
        List<Method> candidates = new ArrayList<>();
        for (Method method : KavaReflector.declaredMethods(type)) {
            if (!Modifier.isStatic(method.getModifiers()) && method.getReturnType() == void.class
                    && java.util.Arrays.equals(method.getParameterTypes(), new Class<?>[]{int.class, android.os.Bundle.class})) {
                candidates.add(method);
            }
        }
        return unique(candidates) != null;
    }

    public static boolean overridesParent(Method method) {
        if (method == null) return false;
        for (Class<?> parent = method.getDeclaringClass().getSuperclass(); parent != null; parent = parent.getSuperclass()) {
            Method base = KavaReflector.findDeclaredMethod(parent, method.getName(), method.getParameterTypes());
            if (base != null && !Modifier.isStatic(base.getModifiers()) && base.getReturnType() == method.getReturnType()) return true;
        }
        return false;
    }
}
