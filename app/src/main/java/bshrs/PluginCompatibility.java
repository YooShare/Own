package bshrs;

import java.io.File;

/** Compatibility at the script/Java boundary, never an on-disk source/DEX rewrite. */
public final class PluginCompatibility {
    private PluginCompatibility() {}

    /** Only module-owned names and the classic callback types implemented by this module. */
    public static String className(String name) {
        if (name == null) return null;
        if (name.startsWith("[")) {
            int component = name.lastIndexOf('[') + 1;
            if (component < name.length() && name.charAt(component) == 'L' && name.endsWith(";")) {
                return name.substring(0, component + 1)
                        + className(name.substring(component + 1, name.length() - 1)) + ";";
            }
            return name;
        }
        if (name.endsWith("[]")) return className(name.substring(0, name.length() - 2)) + "[]";
        String current;
        if (name.startsWith("h.Hchat.")) current = "dev.own." + name.substring(8);
        else if (name.startsWith("dev.wxenh.")) current = "dev.own." + name.substring(10);
        else if (name.startsWith("dev.yoo.")) current = "dev.own." + name.substring(8);
        else {
            String prefix = "de.robv.android.xposed.";
            if (!name.startsWith(prefix)) return name;
            String suffix = name.substring(prefix.length());
            String[] owned = {"XC_MethodHook", "XC_MethodReplacement", "XposedBridge",
                    "XposedHelpers", "callbacks.XCallback"};
            for (String type : owned) {
                if (suffix.equals(type) || suffix.startsWith(type + "$") || suffix.startsWith(type + ".")) {
                    return "dev.own.compat.xposed." + suffix;
                }
            }
            return name;
        }
        if (current.startsWith("dev.own.hooks.items.hchatextra.")) {
            current = "dev.own.hooks.items.ownextra."
                    + current.substring("dev.own.hooks.items.hchatextra.".length());
        } else if (current.startsWith("dev.own.hooks.items.yooextra.")) {
            current = "dev.own.hooks.items.ownextra."
                    + current.substring("dev.own.hooks.items.yooextra.".length());
        }

        // Exact old module-owned type tokens only; never rewrite arbitrary user classes.
        String[] old = {
                "HchatStorage", "YooStorage", "HchatMediaDownloader", "YooMediaDownloader",
                "HchatExtraSettings", "YooExtraSettings", "HchatExtraFeature", "YooExtraFeature",
                "HchatExtraCacheKey", "YooExtraCacheKey", "HchatAgentIconDrawable", "YooAgentIconDrawable",
                "WxEnhModule", "YooModule", "WxEnhHostScope", "YooHostScope", "YooIdentity",
                "YooTheme", "YooThemeKt", "YooNamespacePreprocess",
                "WxEnhTheme", "WxEnhThemeKt", "WxEnhSettingsHome", "WxEnhSettingsTheme",
                "WxEnhUiOwnerLifecycle", "WxEnhLocalPluginPolicy", "WxEnhLocalPluginFiles",
                "WxEnhLocalPluginPage", "WxEnhLocalPluginRoute", "WxEnhLocalPluginEditor",
                "WxEnhGlassPageScaffold", "WxEnhGlassSwitchRow", "WxEnhGlassActionButton",
                "WxEnhGlassKt", "WxEnhGlassScaffoldKt", "WxEnhLocalPluginPageKt", "WxEnhPageActionsKt",
                "YooConfigBackup", "HchatConfigBackup", "WxEnhConfigBackup"
        };
        String[] replacement = {
                "OwnStorage", "OwnStorage", "OwnMediaDownloader", "OwnMediaDownloader",
                "OwnExtraSettings", "OwnExtraSettings", "OwnExtraFeature", "OwnExtraFeature",
                "OwnExtraCacheKey", "OwnExtraCacheKey", "OwnAgentIconDrawable", "OwnAgentIconDrawable",
                "OwnModule", "OwnModule", "OwnHostScope", "OwnHostScope", "OwnIdentity",
                "OwnTheme", "OwnThemeKt", "OwnNamespacePreprocess",
                "OwnTheme", "OwnThemeKt", "OwnSettingsHome", "OwnSettingsTheme",
                "OwnUiOwnerLifecycle", "OwnLocalPluginPolicy", "OwnLocalPluginFiles",
                "OwnLocalPluginPage", "OwnLocalPluginRoute", "OwnLocalPluginEditor",
                "OwnGlassPageScaffold", "OwnGlassSwitchRow", "OwnGlassActionButton",
                "OwnGlassKt", "OwnGlassScaffoldKt", "OwnLocalPluginPageKt", "OwnPageActionsKt",
                "OwnConfigBackup", "OwnConfigBackup", "OwnConfigBackup"
        };
        for (int i = 0; i < old.length; i++) {
            String marker = "." + old[i];
            int index = current.indexOf(marker);
            if (index < 0) continue;
            int next = index + marker.length();
            if (next == current.length() || current.charAt(next) == '$' || current.charAt(next) == '.') {
                current = current.substring(0, index + 1) + replacement[i] + current.substring(next);
            }
        }
        return current;
    }

    /** Keep real Strings as Strings; only missing instance methods/properties get File semantics. */
    static File fileReceiver(Object target) {
        if (!(target instanceof String)) return null;
        String path = (String) target;
        if (path.indexOf('\0') >= 0 || path.isEmpty()) return null;
        File file = new File(path);
        return file.isAbsolute() ? file : null;
    }

    /** Rewrite only a class-name argument passed to known reflection entrypoints. */
    static Object[] reflectionArguments(Class<?> type, Object target, String name, Object[] args) {
        if (args.length == 0 || !(args[0] instanceof String)) return args;
        boolean lookup = (type == Class.class && "forName".equals(name))
                || (target instanceof ClassLoader && "loadClass".equals(name))
                || ("dev.own.utils.KavaReflector".equals(type.getName()) && "loadClass".equals(name))
                || ("dev.own.compat.xposed.XposedHelpers".equals(type.getName())
                    && ("findClass".equals(name) || "findClassIfExists".equals(name)
                        || "findAndHookMethod".equals(name) || "findAndHookConstructor".equals(name)));
        if (!lookup) return args;
        String original = (String) args[0];
        String mapped = className(original);
        if (original.equals(mapped)) return args;
        Object[] copy = args.clone();
        copy[0] = mapped;
        return copy;
    }
}
