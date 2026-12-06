package bshrs;

import org.junit.Test;
import static org.junit.Assert.*;

/** Pure name/argument contracts; no native library, plugin or Android process executes. */
public final class PluginCompatibilityTest {
    @Test public void allHistoricNamespacesAndExactTypesMapToOwn() {
        String[][] types = {
                {"preferences.YooStorage", "preferences.OwnStorage"},
                {"preferences.HchatStorage", "preferences.OwnStorage"},
                {"utils.YooMediaDownloader", "utils.OwnMediaDownloader"},
                {"hooks.api.ui.YooAgentIconDrawable", "hooks.api.ui.OwnAgentIconDrawable"},
                {"hooks.items.yooextra.YooExtraSettings", "hooks.items.ownextra.OwnExtraSettings"},
                {"hooks.items.hchatextra.HchatExtraFeature", "hooks.items.ownextra.OwnExtraFeature"},
                {"hooks.items.yooextra.YooExtraCacheKey", "hooks.items.ownextra.OwnExtraCacheKey"},
                {"product.YooIdentity", "product.OwnIdentity"},
                {"runtime.WxEnhModule", "runtime.OwnModule"},
                {"runtime.YooModule", "runtime.OwnModule"},
                {"WxEnhHostScope", "OwnHostScope"},
                {"YooHostScope", "OwnHostScope"},
                {"ui.YooTheme", "ui.OwnTheme"},
                {"ui.YooThemeKt", "ui.OwnThemeKt"},
                {"ui.WxEnhTheme", "ui.OwnTheme"},
                {"ui.WxEnhThemeKt", "ui.OwnThemeKt"},
                {"ui.WxEnhSettingsHome", "ui.OwnSettingsHome"},
                {"ui.miuix.WxEnhSettingsTheme", "ui.miuix.OwnSettingsTheme"},
                {"ui.miuix.WxEnhUiOwnerLifecycle", "ui.miuix.OwnUiOwnerLifecycle"},
                {"hooks.items.script.WxEnhLocalPluginPolicy", "hooks.items.script.OwnLocalPluginPolicy"},
                {"hooks.items.script.WxEnhLocalPluginFiles", "hooks.items.script.OwnLocalPluginFiles"},
                {"ui.miuix.WxEnhLocalPluginPage", "ui.miuix.OwnLocalPluginPage"},
                {"ui.miuix.WxEnhLocalPluginRoute", "ui.miuix.OwnLocalPluginRoute"},
                {"ui.miuix.WxEnhLocalPluginEditor", "ui.miuix.OwnLocalPluginEditor"},
                {"ui.miuix.WxEnhGlassPageScaffold", "ui.miuix.OwnGlassPageScaffold"},
                {"ui.miuix.WxEnhGlassSwitchRow", "ui.miuix.OwnGlassSwitchRow"},
                {"ui.miuix.WxEnhGlassActionButton", "ui.miuix.OwnGlassActionButton"},
                {"ui.miuix.WxEnhGlassKt", "ui.miuix.OwnGlassKt"},
                {"ui.miuix.WxEnhGlassScaffoldKt", "ui.miuix.OwnGlassScaffoldKt"},
                {"ui.miuix.WxEnhLocalPluginPageKt", "ui.miuix.OwnLocalPluginPageKt"},
                {"ui.miuix.WxEnhPageActionsKt", "ui.miuix.OwnPageActionsKt"},
                {"ui.miuix.WxEnhConfigBackup", "ui.miuix.OwnConfigBackup"},
                {"ui.miuix.YooConfigBackup", "ui.miuix.OwnConfigBackup"},
                {"hooks.items.script.engine.preprocess.YooNamespacePreprocess",
                 "hooks.items.script.engine.preprocess.OwnNamespacePreprocess"}
        };
        for (String namespace : new String[]{"dev.yoo.", "h.Hchat.", "dev.wxenh."}) {
            for (String[] pair : types) {
                String expected = "dev.own." + pair[1];
                assertEquals(namespace + pair[0], expected, PluginCompatibility.className(namespace + pair[0]));
                assertEquals(expected, PluginCompatibility.className(expected));
            }
        }
    }

    @Test public void arraysAndNestedOwnedTypesKeepTheirStructure() {
        assertEquals("[[Ldev.own.preferences.OwnStorage$Nested;",
                PluginCompatibility.className("[[Ldev.yoo.preferences.YooStorage$Nested;"));
        assertEquals("dev.own.ui.miuix.OwnLocalPluginRoute.Editor[][]",
                PluginCompatibility.className("dev.wxenh.ui.miuix.WxEnhLocalPluginRoute.Editor[][]"));
        assertEquals("[[I", PluginCompatibility.className("[[I"));
        assertNull(PluginCompatibility.className(null));
    }

    @Test public void unrelatedNamesAndSimilarSubstringsAreNeverRenamed() {
        for (String name : new String[]{"user.plugin.YooStorage", "other.dev.yoo.YooStorage",
                "dev.yooish.YooStorage", "dev.wxenhance.WxEnhTheme", "user.WxEnhModule"}) {
            assertEquals(name, PluginCompatibility.className(name));
        }
        for (String suffix : new String[]{"MyYooStorage", "YooStorageExtra", "YooUserPlugin",
                "WxEnhThemeExtra", "MyWxEnhLocalPluginPage", "WxEnhUserUi"}) {
            assertEquals("dev.own.user." + suffix,
                    PluginCompatibility.className("dev.yoo.user." + suffix));
        }
    }

    @Test public void classicFacadeAliasesRemainExactAndUnknownOwnersStayOriginal() {
        for (String owner : new String[]{"XC_MethodHook", "XC_MethodReplacement", "XposedBridge",
                "XposedHelpers", "callbacks.XCallback"}) {
            assertEquals("dev.own.compat.xposed." + owner + "$Nested",
                    PluginCompatibility.className("de.robv.android.xposed." + owner + "$Nested"));
        }
        assertEquals("de.robv.android.xposed.XC_MethodHookExtra",
                PluginCompatibility.className("de.robv.android.xposed.XC_MethodHookExtra"));
    }

    @Test public void onlyRecognizedReflectionArgumentsAreCopiedAndMapped() {
        Object[] original = {"dev.yoo.preferences.YooStorage", false, getClass().getClassLoader()};
        Object[] mapped = PluginCompatibility.reflectionArguments(Class.class, null, "forName", original);
        assertNotSame(original, mapped);
        assertEquals("dev.own.preferences.OwnStorage", mapped[0]);
        assertEquals("dev.yoo.preferences.YooStorage", original[0]);
        assertSame(original[2], mapped[2]);
        assertSame(original, PluginCompatibility.reflectionArguments(String.class, null, "valueOf", original));
        assertSame(original, PluginCompatibility.reflectionArguments(Class.class, null, "getName", original));
    }
}
