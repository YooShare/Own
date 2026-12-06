package dev.own.migration;

import org.junit.Test;
import static org.junit.Assert.*;

public class LegacyNamesTest {
    @Test public void currentIdentityAndLegacyApplicationIdsAreExplicit() {
        assertEquals("h.Hchat", LegacyNames.LEGACY_NAMESPACE);
        assertEquals("h.Hchat.", LegacyNames.LEGACY_CLASS_PREFIX);
        assertEquals("dev.yoo", LegacyNames.PREVIOUS_NAMESPACE);
        assertEquals("dev.yoo.", LegacyNames.PREVIOUS_CLASS_PREFIX);
        assertEquals("dev.own", LegacyNames.CURRENT_NAMESPACE);
        assertEquals("dev.own.", LegacyNames.CURRENT_CLASS_PREFIX);
        assertEquals("h.Hchat.wx8078", LegacyNames.LEGACY_APPLICATION_ID);
        assertEquals("dev.yoo.wx8078", LegacyNames.PREVIOUS_PREVIOUS_APPLICATION_ID);
        assertEquals("dev.yoo.own", LegacyNames.PREVIOUS_APPLICATION_ID);
        assertEquals("dev.own", LegacyNames.CURRENT_APPLICATION_ID);
        assertEquals("Own", LegacyNames.CURRENT_NAME);
    }

    @Test public void storageAndPluginRootsRetainBothOldSources() {
        assertEquals("Hchat8078", LegacyNames.LEGACY_STORAGE_DIR_NAME);
        assertEquals("Yoo8078", LegacyNames.PREVIOUS_STORAGE_DIR_NAME);
        assertEquals("Own", LegacyNames.CURRENT_STORAGE_DIR_NAME);
        assertEquals("Yoo/脚本插件", LegacyNames.PREVIOUS_SCRIPT_PLUGIN_PATH);
        assertEquals("Hchat/脚本插件", LegacyNames.LEGACY_SCRIPT_PLUGIN_PATH);
        assertEquals("Own/脚本插件", LegacyNames.CURRENT_SCRIPT_PLUGIN_PATH);
        assertEquals("Yoo8078", LegacyNames.LEGACY_STORAGE_DIR_NAMES.get(0));
        assertEquals("Hchat8078", LegacyNames.LEGACY_STORAGE_DIR_NAMES.get(1));
        assertEquals("Yoo/脚本插件", LegacyNames.LEGACY_SCRIPT_PLUGIN_PATHS.get(0));
        assertEquals("Hchat/脚本插件", LegacyNames.LEGACY_SCRIPT_PLUGIN_PATHS.get(1));
    }

    @Test public void configNamesMapBothNamespacesToOwn() {
        String[][] names = {
                {"Yoo_global_config", "Own_global_config"},
                {"Hchat_global_config", "Own_global_config"},
                {"Yoo_feature_antirecall", "Own_feature_antirecall"},
                {"Hchat_feature_antirecall", "Own_feature_antirecall"},
                {"Yoo_auto_reply_config.kva", "Own_auto_reply_config.kva"},
                {"Hchat_auto_reply_config.kva", "Own_auto_reply_config.kva"},
                {"yoo_module_updates", "own_module_updates"},
                {"hchat_module_updates", "own_module_updates"}
        };
        for (String[] pair : names) assertEquals(pair[1], LegacyNames.toCurrentConfigName(pair[0]));
        assertEquals("Yoo_feature_antirecall",
                LegacyNames.toLegacyConfigName("Own_feature_antirecall"));
        assertEquals(java.util.Arrays.asList("Yoo_feature_antirecall", "Hchat_feature_antirecall"),
                LegacyNames.toLegacyConfigNames("Own_feature_antirecall"));
        assertEquals("Own_feature_", LegacyNames.CURRENT_FEATURE_CONFIG_PREFIX);
    }

    @Test public void unbrandedPreferencesRemainSameNameInOldRoots() {
        for (String name : new String[]{"settings", "dexkit_cache", "plugin_config", "my_Yoo_config"}) {
            assertEquals(java.util.Collections.singletonList(name), LegacyNames.toLegacyConfigNames(name));
        }
        try {
            LegacyNames.toLegacyConfigNames("settings").add("changed");
            fail("Expected immutable candidates");
        } catch (UnsupportedOperationException expected) { }
    }

    @Test public void exactFileNamesMapBothHistoricBrandsToOwn() {
        assertEquals("Own", LegacyNames.toCurrentFileName("Hchat"));
        assertEquals("Own", LegacyNames.toCurrentFileName("Yoo"));
        assertEquals("Own", LegacyNames.toCurrentFileName("Hchat8078"));
        assertEquals("Own", LegacyNames.toCurrentFileName("Yoo8078"));
        assertEquals("Own_global_config", LegacyNames.toCurrentFileName("Hchat_global_config"));
        assertEquals("Own_global_config", LegacyNames.toCurrentFileName("Yoo_global_config"));
        assertEquals("hchat-plugin-manifest.json", LegacyNames.LEGACY_PLUGIN_MANIFEST_FILE);
        assertEquals("yoo-plugin-manifest.json", LegacyNames.PREVIOUS_PLUGIN_MANIFEST_FILE);
        assertEquals("own-plugin-manifest.json", LegacyNames.CURRENT_PLUGIN_MANIFEST_FILE);
        assertEquals("hchat-script-plugins", LegacyNames.LEGACY_PLUGIN_EXPORT_FORMAT);
        assertEquals("yoo-script-plugins", LegacyNames.PREVIOUS_PLUGIN_EXPORT_FORMAT);
        assertEquals("own-script-plugins", LegacyNames.CURRENT_PLUGIN_EXPORT_FORMAT);
    }

    @Test public void unrelatedOrEmbeddedNamesStayByteExact() {
        for (String name : new String[]{"plugin.json", "my_Hchat_config", "my_Yoo_config",
                "not.h.Hchat.Class", "HchatCustomPlugin", "YooCustomPlugin", "", "hchatty_config"}) {
            assertEquals(name, LegacyNames.toLegacyConfigName(name));
            assertEquals(name, LegacyNames.toCurrentConfigName(name));
            assertEquals(name, LegacyNames.toLegacyFileName(name));
            assertEquals(name, LegacyNames.toCurrentFileName(name));
        }
    }

    @Test public void publishedFileMapIsImmutableAndReverseMapUsesCurrentPriority() {
        assertEquals("Own", LegacyNames.LEGACY_TO_CURRENT_FILE_NAMES.get("Hchat"));
        assertEquals("Own", LegacyNames.LEGACY_TO_CURRENT_FILE_NAMES.get("Yoo"));
        assertEquals("Yoo", LegacyNames.CURRENT_TO_LEGACY_FILE_NAMES.get("Own"));
        try {
            LegacyNames.LEGACY_TO_CURRENT_FILE_NAMES.put("another", "changed");
            fail("Expected immutable mapping");
        } catch (UnsupportedOperationException expected) {
            assertTrue(LegacyNames.LEGACY_TO_CURRENT_FILE_NAMES.size() >= 10);
        }
    }
}
