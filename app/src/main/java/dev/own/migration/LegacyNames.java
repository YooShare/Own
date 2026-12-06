package dev.own.migration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Legacy identifiers exist only at read/import and plugin-compatibility boundaries. */
public final class LegacyNames {
    public static final String LEGACY_NAMESPACE = "h.Hchat";
    public static final String PREVIOUS_NAMESPACE = "dev.yoo";
    public static final String CURRENT_NAMESPACE = "dev.own";
    public static final String LEGACY_CLASS_PREFIX = LEGACY_NAMESPACE + ".";
    public static final String PREVIOUS_CLASS_PREFIX = PREVIOUS_NAMESPACE + ".";
    public static final String CURRENT_CLASS_PREFIX = CURRENT_NAMESPACE + ".";
    public static final String LEGACY_APPLICATION_ID = "h.Hchat.wx8078";
    public static final String PREVIOUS_APPLICATION_ID = "dev.yoo.own";
    public static final String PREVIOUS_PREVIOUS_APPLICATION_ID = "dev.yoo.wx8078";
    public static final String CURRENT_APPLICATION_ID = "dev.own";

    public static final String LEGACY_NAME = "Hchat";
    public static final String PREVIOUS_NAME = "Yoo";
    public static final String CURRENT_NAME = "Own";
    public static final String LEGACY_CONFIG_PREFIX = "Hchat_";
    public static final String PREVIOUS_CONFIG_PREFIX = "Yoo_";
    public static final String CURRENT_CONFIG_PREFIX = "Own_";
    public static final String LEGACY_LOWER_CONFIG_PREFIX = "hchat_";
    public static final String PREVIOUS_LOWER_CONFIG_PREFIX = "yoo_";
    public static final String CURRENT_LOWER_CONFIG_PREFIX = "own_";

    public static final String LEGACY_STORAGE_DIR_NAME = "Hchat8078";
    public static final String PREVIOUS_STORAGE_DIR_NAME = "Yoo8078";
    public static final String CURRENT_STORAGE_DIR_NAME = "Own";
    public static final List<String> LEGACY_STORAGE_DIR_NAMES = immutableList(
            PREVIOUS_STORAGE_DIR_NAME, LEGACY_STORAGE_DIR_NAME);
    public static final String LEGACY_MEDIA_DIR_NAME = LEGACY_NAME;
    public static final String PREVIOUS_MEDIA_DIR_NAME = PREVIOUS_NAME;
    public static final String CURRENT_MEDIA_DIR_NAME = CURRENT_NAME;
    public static final String SCRIPT_PLUGIN_DIR_NAME = "脚本插件";
    public static final String LEGACY_SCRIPT_PLUGIN_PATH = LEGACY_MEDIA_DIR_NAME + "/" + SCRIPT_PLUGIN_DIR_NAME;
    public static final String PREVIOUS_SCRIPT_PLUGIN_PATH = PREVIOUS_MEDIA_DIR_NAME + "/" + SCRIPT_PLUGIN_DIR_NAME;
    public static final String CURRENT_SCRIPT_PLUGIN_PATH = CURRENT_MEDIA_DIR_NAME + "/" + SCRIPT_PLUGIN_DIR_NAME;
    public static final List<String> LEGACY_SCRIPT_PLUGIN_PATHS = immutableList(
            PREVIOUS_SCRIPT_PLUGIN_PATH, LEGACY_SCRIPT_PLUGIN_PATH);

    public static final String LEGACY_GLOBAL_CONFIG = "Hchat_global_config";
    public static final String PREVIOUS_GLOBAL_CONFIG = "Yoo_global_config";
    public static final String CURRENT_GLOBAL_CONFIG = "Own_global_config";
    public static final String LEGACY_FEATURE_CONFIG_PREFIX = "Hchat_feature_";
    public static final String PREVIOUS_FEATURE_CONFIG_PREFIX = "Yoo_feature_";
    public static final String CURRENT_FEATURE_CONFIG_PREFIX = "Own_feature_";
    public static final String LEGACY_SCRIPT_PLUGIN_CONFIG = "Hchat_script_plugin_config";
    public static final String PREVIOUS_SCRIPT_PLUGIN_CONFIG = "Yoo_script_plugin_config";
    public static final String CURRENT_SCRIPT_PLUGIN_CONFIG = "Own_script_plugin_config";
    public static final String LEGACY_BACKUP_FORMAT = "HchatConfigBackup";
    public static final String PREVIOUS_BACKUP_FORMAT = "YooConfigBackup";
    public static final String CURRENT_BACKUP_FORMAT = "OwnConfigBackup";
    public static final String LEGACY_PLUGIN_EXPORT_FORMAT = "hchat-script-plugins";
    public static final String PREVIOUS_PLUGIN_EXPORT_FORMAT = "yoo-script-plugins";
    public static final String CURRENT_PLUGIN_EXPORT_FORMAT = "own-script-plugins";
    public static final String LEGACY_PLUGIN_MANIFEST_FILE = "hchat-plugin-manifest.json";
    public static final String PREVIOUS_PLUGIN_MANIFEST_FILE = "yoo-plugin-manifest.json";
    public static final String CURRENT_PLUGIN_MANIFEST_FILE = "own-plugin-manifest.json";

    /** Immutable exact file-name mappings; unknown names are never rewritten. */
    public static final Map<String, String> LEGACY_TO_CURRENT_FILE_NAMES;
    public static final Map<String, String> CURRENT_TO_LEGACY_FILE_NAMES;
    static {
        Map<String, String> names = new LinkedHashMap<>();
        names.put(PREVIOUS_NAME, CURRENT_NAME);
        names.put(LEGACY_NAME, CURRENT_NAME);
        names.put(PREVIOUS_STORAGE_DIR_NAME, CURRENT_STORAGE_DIR_NAME);
        names.put(LEGACY_STORAGE_DIR_NAME, CURRENT_STORAGE_DIR_NAME);
        names.put(PREVIOUS_GLOBAL_CONFIG, CURRENT_GLOBAL_CONFIG);
        names.put(LEGACY_GLOBAL_CONFIG, CURRENT_GLOBAL_CONFIG);
        names.put(PREVIOUS_SCRIPT_PLUGIN_CONFIG, CURRENT_SCRIPT_PLUGIN_CONFIG);
        names.put(LEGACY_SCRIPT_PLUGIN_CONFIG, CURRENT_SCRIPT_PLUGIN_CONFIG);
        names.put(PREVIOUS_BACKUP_FORMAT, CURRENT_BACKUP_FORMAT);
        names.put(LEGACY_BACKUP_FORMAT, CURRENT_BACKUP_FORMAT);
        names.put(PREVIOUS_PLUGIN_MANIFEST_FILE, CURRENT_PLUGIN_MANIFEST_FILE);
        names.put(LEGACY_PLUGIN_MANIFEST_FILE, CURRENT_PLUGIN_MANIFEST_FILE);
        LEGACY_TO_CURRENT_FILE_NAMES = Collections.unmodifiableMap(names);

        Map<String, String> reverse = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : names.entrySet()) {
            reverse.putIfAbsent(entry.getValue(), entry.getKey());
        }
        CURRENT_TO_LEGACY_FILE_NAMES = Collections.unmodifiableMap(reverse);
    }

    private LegacyNames() {}

    /** Return every old FastKV basename in priority order: Yoo, then Hchat. */
    public static List<String> toLegacyConfigNames(String currentName) {
        Objects.requireNonNull(currentName, "name");
        LinkedHashSet<String> result = new LinkedHashSet<>();
        String previous = configName(currentName, CURRENT_CONFIG_PREFIX, PREVIOUS_CONFIG_PREFIX,
                CURRENT_LOWER_CONFIG_PREFIX, PREVIOUS_LOWER_CONFIG_PREFIX);
        String legacy = configName(currentName, CURRENT_CONFIG_PREFIX, LEGACY_CONFIG_PREFIX,
                CURRENT_LOWER_CONFIG_PREFIX, LEGACY_LOWER_CONFIG_PREFIX);
        if (!previous.equals(currentName)) result.add(previous);
        if (!legacy.equals(currentName)) result.add(legacy);
        // Unbranded preferences keep the same basename under each historical root.
        if (result.isEmpty()) result.add(currentName);
        return Collections.unmodifiableList(new ArrayList<>(result));
    }

    /** Preferred old basename for APIs that can read only one source. */
    public static String toLegacyConfigName(String currentName) {
        List<String> names = toLegacyConfigNames(currentName);
        return names.isEmpty() ? Objects.requireNonNull(currentName, "name") : names.get(0);
    }

    public static String toCurrentConfigName(String legacyName) {
        Objects.requireNonNull(legacyName, "name");
        String current = configName(legacyName, PREVIOUS_CONFIG_PREFIX, CURRENT_CONFIG_PREFIX,
                PREVIOUS_LOWER_CONFIG_PREFIX, CURRENT_LOWER_CONFIG_PREFIX);
        return configName(current, LEGACY_CONFIG_PREFIX, CURRENT_CONFIG_PREFIX,
                LEGACY_LOWER_CONFIG_PREFIX, CURRENT_LOWER_CONFIG_PREFIX);
    }

    public static String toLegacyFileName(String currentName) {
        String mapped = CURRENT_TO_LEGACY_FILE_NAMES.get(Objects.requireNonNull(currentName));
        return mapped != null ? mapped : toLegacyConfigName(currentName);
    }

    public static String toCurrentFileName(String legacyName) {
        String mapped = LEGACY_TO_CURRENT_FILE_NAMES.get(Objects.requireNonNull(legacyName));
        return mapped != null ? mapped : toCurrentConfigName(legacyName);
    }

    private static List<String> immutableList(String first, String second) {
        List<String> result = new ArrayList<>();
        result.add(first);
        result.add(second);
        return Collections.unmodifiableList(result);
    }

    private static String configName(String value, String from, String to,
                                     String lowerFrom, String lowerTo) {
        Objects.requireNonNull(value, "name");
        if (value.startsWith(from)) return to + value.substring(from.length());
        if (value.startsWith(lowerFrom)) return lowerTo + value.substring(lowerFrom.length());
        return value;
    }
}
