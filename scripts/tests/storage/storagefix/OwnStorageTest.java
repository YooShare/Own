package storagefix;

import android.content.SharedPreferences;
import dev.own.migration.LegacyNames;
import dev.own.preferences.OwnStorage;
import dev.own.utils.HLog;
import io.fastkv.FastKV;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

/** Tests the real Kotlin importer, replacing only Context/SharedPreferences/FastKV/log IO. */
public class OwnStorageTest {
    private static final String NAME = "Own_global_config";
    private static final String OLD_NAME = "Hchat_global_config";
    private static final String MIGRATED = "__own_legacy_prefs_migrated_v1";
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Before public void resetBoundaries() { FastKV.reset(); HLog.reset(); }
    private FixtureContext context(String label) throws IOException {
        File data = temporary.newFolder(label);
        File files = new File(data, "files");
        assertTrue(files.mkdir());
        return new FixtureContext("storagefixture." + label + "." + temporary.getRoot().getName(), data, files);
    }
    private File oldRoot(FixtureContext context) { return new File(context.getDataDir(), "Hchat8078"); }
    private File currentRoot(FixtureContext context) { return new File(context.getDataDir(), "Own"); }
    private Map<String, Object> eightValues() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("bool", true);
        values.put("int", 42);
        values.put("long", 9_000_000_123L);
        values.put("float", 1.25f);
        values.put("string", "中文😀\r\nHchat");
        values.put("set", new LinkedHashSet<>(Arrays.asList("资源甲", "emoji😀")));
        values.put("empty-string", "");
        values.put("empty-set", Collections.emptySet());
        return values;
    }
    private Map<String, byte[]> snapshot(File root) throws IOException {
        Map<String, byte[]> result = new LinkedHashMap<>();
        try (Stream<Path> paths = Files.walk(root.toPath())) {
            for (Path file : paths.filter(Files::isRegularFile).collect(Collectors.toList())) {
                result.put(root.toPath().relativize(file).toString(), Files.readAllBytes(file));
            }
        }
        return result;
    }
    private void unchanged(Map<String, byte[]> expected, File root) throws IOException {
        Map<String, byte[]> actual = snapshot(root);
        assertEquals(expected.keySet(), actual.keySet());
        expected.forEach((name, bytes) -> assertArrayEquals(name, bytes, actual.get(name)));
    }
    private void sourceNeverEdited(FastKV.Store source) {
        assertEquals(0, source.editCalls);
        assertEquals(0, source.commitCalls);
        assertEquals(0, source.applyCalls);
        assertEquals(0, source.closeCalls);
    }
    private void loggedFailure() {
        assertFalse("Production failure must reach HLog", HLog.failures.isEmpty());
        assertTrue(HLog.messages.stream().anyMatch(message -> message.contains("旧配置承接失败")));
    }

    @Test public void legacyAndCurrentNamesShareOneCanonicalStoreAndImportBothSources() throws Exception {
        String[] names = {"Yoo_global_config", "Hchat_global_config", "Own_global_config"};
        for (int index = 0; index < names.length; index++) {
            FixtureContext host = context("alias-" + index);
            File yooRoot = new File(host.getDataDir(), "Yoo8078");
            Map<String, Object> oldest = new LinkedHashMap<>();
            oldest.put("winner", "hchat");
            oldest.put("old-only", 81);
            FastKV.Store hchat = FastKV.seed(oldRoot(host), OLD_NAME, oldest);
            FastKV.Store yoo = FastKV.seed(yooRoot, "Yoo_global_config",
                    Collections.singletonMap("winner", "yoo"));
            Map<String, byte[]> hchatFiles = snapshot(oldRoot(host));
            Map<String, byte[]> yooFiles = snapshot(yooRoot);
            SharedPreferences first = OwnStorage.preferences(host, names[index]);
            assertEquals("yoo", first.getString("winner", null));
            assertEquals(81, first.getInt("old-only", 0));
            int builds = FastKV.builds.size();
            for (String name : names) assertSame(first, OwnStorage.preferences(host, name));
            assertEquals(builds, FastKV.builds.size());
            assertTrue(first.edit().putString("shared-write", "visible").commit());
            assertEquals("visible", FastKV.record(currentRoot(host), NAME).persistedSnapshot().get("shared-write"));
            assertNull(FastKV.record(currentRoot(host), "Yoo_global_config"));
            assertNull(FastKV.record(currentRoot(host), OLD_NAME));
            sourceNeverEdited(hchat);
            sourceNeverEdited(yoo);
            unchanged(hchatFiles, oldRoot(host));
            unchanged(yooFiles, yooRoot);
        }
    }

    @Test public void lowerCaseAliasesShareStoreAndUnbrandedNamesRemainLiteral() throws Exception {
        FixtureContext host = context("lower-alias");
        FastKV.seed(new File(host.getDataDir(), "Yoo8078"), "yoo_module_updates",
                Collections.singletonMap("version", 100));
        SharedPreferences first = OwnStorage.preferences(host, "hchat_module_updates");
        assertEquals(100, first.getInt("version", 0));
        for (String name : new String[]{"own_module_updates", "yoo_module_updates", "hchat_module_updates"}) {
            assertSame(first, OwnStorage.preferences(host, name));
            assertSame(first, OwnStorage.reopenIfFilesMissing(host, name));
        }
        assertNotNull(FastKV.record(currentRoot(host), "own_module_updates"));
        assertNull(FastKV.record(currentRoot(host), "yoo_module_updates"));
        assertNull(FastKV.record(currentRoot(host), "hchat_module_updates"));
        for (String name : new String[]{"settings", "my_Yoo_config", "Yooish_config", "user_Hchat_config"}) {
            FastKV.seed(oldRoot(host), name, Collections.singletonMap("original-name", name));
            SharedPreferences literal = OwnStorage.preferences(host, name);
            assertEquals(name, literal.getString("original-name", null));
            assertSame(literal, OwnStorage.reopenIfFilesMissing(host, name));
            assertNotNull(FastKV.record(currentRoot(host), name));
        }
    }

    @Test public void aliasReopenUsesCanonicalBackingAndResetsAllAliasesAfterDeletion() throws Exception {
        String[] names = {"Yoo_global_config", "Hchat_global_config", "Own_global_config"};
        for (int index = 0; index < names.length; index++) {
            FixtureContext host = context("reopen-alias-" + index);
            FastKV.Store source = FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
            Map<String, byte[]> sourceFiles = snapshot(oldRoot(host));
            SharedPreferences initial = OwnStorage.preferences(host, NAME);
            FastKV.Store initialStore = FastKV.record(currentRoot(host), NAME);
            assertSame(initial, OwnStorage.reopenIfFilesMissing(host, names[index]));
            assertEquals(0, initialStore.closeCalls);
            FastKV.deleteBacking(currentRoot(host), NAME);
            SharedPreferences reopened = OwnStorage.reopenIfFilesMissing(host, names[index]);
            assertNotSame(initial, reopened);
            assertEquals(1, initialStore.closeCalls);
            assertTrue(reopened.getAll().isEmpty());
            for (String name : names) {
                assertSame(reopened, OwnStorage.preferences(host, name));
                assertSame(reopened, OwnStorage.reopenIfFilesMissing(host, name));
            }
            assertEquals(1, source.allReads);
            sourceNeverEdited(source);
            unchanged(sourceFiles, oldRoot(host));
            assertNull(FastKV.record(currentRoot(host), "Yoo_global_config"));
            assertNull(FastKV.record(currentRoot(host), OLD_NAME));
        }
    }

    @Test public void sameNamePreferencesImportBothRootsWithCurrentThenYooThenHchatPriority() throws Exception {
        FixtureContext host = context("same-name");
        String name = "dexkit_cache";
        Map<String, Object> oldest = new LinkedHashMap<>();
        oldest.put("shared", "hchat");
        oldest.put("old-only", 7);
        oldest.put("__hchat_legacy_prefs_migrated_v1", true);
        FastKV.Store hchat = FastKV.seed(oldRoot(host), name, oldest);
        Map<String, Object> previous = new LinkedHashMap<>();
        previous.put("shared", "yoo");
        previous.put("current-wins", true);
        previous.put("previous-only", "preserved");
        previous.put("__yoo_legacy_prefs_migrated_v1", true);
        File yooRoot = new File(host.getDataDir(), "Yoo8078");
        FastKV.Store yoo = FastKV.seed(yooRoot, name, previous);
        FastKV.seed(currentRoot(host), name, Collections.singletonMap("current-wins", false));
        Map<String, byte[]> hchatFiles = snapshot(oldRoot(host));
        Map<String, byte[]> yooFiles = snapshot(yooRoot);
        SharedPreferences imported = OwnStorage.preferences(host, name);
        assertEquals("yoo", imported.getString("shared", null));
        assertFalse(imported.getBoolean("current-wins", true));
        assertEquals(7, imported.getInt("old-only", 0));
        assertEquals("preserved", imported.getString("previous-only", null));
        assertTrue(imported.getBoolean(MIGRATED, false));
        assertFalse(imported.contains("__yoo_legacy_prefs_migrated_v1"));
        assertFalse(imported.contains("__hchat_legacy_prefs_migrated_v1"));
        assertEquals(yooRoot, FastKV.builds.get(1).directory);
        assertEquals(oldRoot(host), FastKV.builds.get(2).directory);
        sourceNeverEdited(yoo);
        sourceNeverEdited(hchat);
        unchanged(hchatFiles, oldRoot(host));
        unchanged(yooFiles, yooRoot);
    }

    @Test public void brandedPreferencesUseYooValueAndHchatMissingKey() throws Exception {
        FixtureContext host = context("branded");
        Map<String, Object> oldest = new LinkedHashMap<>();
        oldest.put("winner", "hchat");
        oldest.put("missing", 81);
        FastKV.seed(oldRoot(host), OLD_NAME, oldest);
        FastKV.seed(new File(host.getDataDir(), "Yoo8078"), "Yoo_global_config",
                Collections.singletonMap("winner", "yoo"));
        SharedPreferences imported = OwnStorage.preferences(host, NAME);
        assertEquals("yoo", imported.getString("winner", null));
        assertEquals(81, imported.getInt("missing", 0));
        assertEquals("Yoo_global_config", FastKV.builds.get(1).name);
        assertEquals(OLD_NAME, FastKV.builds.get(2).name);
    }

    @Test public void storageDirectoryUsesCurrentNameAndDataDirFallback() throws Exception {
        FixtureContext host = context("host");
        assertEquals(new File(host.getDataDir(), "Own"), OwnStorage.storageDir(host));
        assertTrue(OwnStorage.storageDir(host).isDirectory());
        FixtureContext fallback = context("fallback");
        fallback.failDataDir = true;
        assertEquals(new File(fallback.getFilesDir(), "Own"), OwnStorage.storageDir(fallback));
        assertTrue(OwnStorage.storageDir(fallback).isDirectory());
    }

    @Test public void opensExactLegacyRootAndMappedPrefsNameWhileWritingCurrentName() throws Exception {
        FixtureContext host = context("host");
        FastKV.Store source = FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
        SharedPreferences imported = OwnStorage.preferences(host, NAME);
        assertEquals(2, FastKV.builds.size());
        assertEquals(currentRoot(host), FastKV.builds.get(0).directory);
        assertEquals(NAME, FastKV.builds.get(0).name);
        assertEquals(oldRoot(host), FastKV.builds.get(1).directory);
        assertEquals(OLD_NAME, FastKV.builds.get(1).name);
        assertTrue(imported.edit().putString("new-key", "new-value").commit());
        assertEquals("new-value", FastKV.record(currentRoot(host), NAME).persistedSnapshot().get("new-key"));
        assertFalse(source.memorySnapshot().containsKey("new-key"));
        sourceNeverEdited(source);
        FastKV.seed(oldRoot(host), "hchat_module_updates", Collections.singletonMap("version", 140));
        assertEquals(140, OwnStorage.preferences(host, "own_module_updates").getInt("version", 0));
        assertEquals("hchat_module_updates", FastKV.builds.get(3).name);
    }

    @Test public void importsAllEightTypedValuesWithoutDroppingAKey() throws Exception {
        FixtureContext host = context("host");
        Map<String, Object> values = eightValues();
        FastKV.seed(oldRoot(host), OLD_NAME, values);
        SharedPreferences imported = OwnStorage.preferences(host, NAME);
        assertTrue(imported.getBoolean("bool", false));
        assertEquals(42, imported.getInt("int", 0));
        assertEquals(9_000_000_123L, imported.getLong("long", 0));
        assertEquals(1.25f, imported.getFloat("float", 0), 0.0f);
        assertEquals(values.get("string"), imported.getString("string", null));
        assertEquals(values.get("set"), imported.getStringSet("set", null));
        assertEquals("", imported.getString("empty-string", null));
        assertEquals(Collections.emptySet(), imported.getStringSet("empty-set", null));
        Map<String, ?> all = imported.getAll();
        assertEquals(9, all.size());
        values.forEach((key, value) -> {
            assertTrue(key, all.containsKey(key));
            if (value instanceof Set<?>) assertTrue(key, all.get(key) instanceof Set<?>);
            else assertEquals(key, value.getClass(), all.get(key).getClass());
            assertEquals(key, value, all.get(key));
        });
    }

    @Test public void leavesSourceAllAndEveryBackingFileUnchanged() throws Exception {
        FixtureContext host = context("host");
        FastKV.Store source = FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
        Map<String, Object> before = source.memorySnapshot();
        Map<String, byte[]> files = snapshot(oldRoot(host));
        SharedPreferences imported = OwnStorage.preferences(host, NAME);
        assertTrue(imported.edit().putStringSet("set", Collections.singleton("new target set")).commit());
        assertEquals(before, source.memorySnapshot());
        assertEquals(before, source.persistedSnapshot());
        assertEquals(1, source.allReads);
        sourceNeverEdited(source);
        unchanged(files, oldRoot(host));
    }

    @Test public void existingNewValuesWinIncludingFalseZeroAndEmptyValues() throws Exception {
        FixtureContext host = context("host");
        FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
        Map<String, Object> newer = new LinkedHashMap<>();
        newer.put("bool", false);
        newer.put("int", 0);
        newer.put("string", "");
        newer.put("set", Collections.emptySet());
        newer.put("new-only", "new data");
        FastKV.seed(currentRoot(host), NAME, newer);
        SharedPreferences imported = OwnStorage.preferences(host, NAME);
        newer.forEach((name, value) -> assertEquals(name, value, imported.getAll().get(name)));
        assertEquals(9_000_000_123L, imported.getLong("long", 0));
        assertEquals(10, imported.getAll().size());
    }

    @Test public void successfulMigrationPersistsCompletionAndCacheDoesNotReimport() throws Exception {
        FixtureContext host = context("host");
        FastKV.Store source = FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
        SharedPreferences first = OwnStorage.preferences(host, NAME);
        FastKV.Store target = FastKV.record(currentRoot(host), NAME);
        assertEquals(Boolean.TRUE, target.persistedSnapshot().get(MIGRATED));
        assertTrue(target.commitCalls > 0);
        assertTrue(target.commitBatches.stream().anyMatch(batch -> Boolean.TRUE.equals(batch.get(MIGRATED))));
        int commits = target.commitCalls;
        assertSame(first, OwnStorage.preferences(host, NAME));
        assertEquals(commits, target.commitCalls);
        assertEquals(1, source.allReads);
        assertTrue(HLog.failures.toString(), HLog.failures.isEmpty());
    }

    @Test public void existingCompletionMarkerSkipsLegacyOpenAndAnyEditor() throws Exception {
        FixtureContext host = context("host");
        FastKV.Store source = FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
        Map<String, Object> complete = new LinkedHashMap<>();
        complete.put(MIGRATED, true);
        complete.put("new-only", "retained");
        FastKV.Store target = FastKV.seed(currentRoot(host), NAME, complete);
        SharedPreferences result = OwnStorage.preferences(host, NAME);
        assertEquals(complete, result.getAll());
        assertEquals(1, FastKV.builds.size());
        assertEquals(0, source.allReads);
        assertEquals(0, target.editCalls);
        sourceNeverEdited(source);
    }

    @Test public void missingLegacyBackingFilesSkipsImportWithoutCompletionMarker() throws Exception {
        FixtureContext host = context("host");
        FastKV.Store source = FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
        FastKV.deleteBacking(oldRoot(host), OLD_NAME);
        SharedPreferences current = OwnStorage.preferences(host, NAME);
        assertFalse(current.contains(MIGRATED));
        assertTrue(current.getAll().isEmpty());
        assertEquals(1, FastKV.builds.size());
        assertEquals(0, source.allReads);
        sourceNeverEdited(source);
    }

    @Test public void sourceReadFailureLogsAndDoesNotMarkComplete() throws Exception {
        FixtureContext host = context("host");
        FastKV.Store source = FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
        Map<String, byte[]> files = snapshot(oldRoot(host));
        source.failNextReadAll = true;
        SharedPreferences current = OwnStorage.preferences(host, NAME);
        loggedFailure();
        assertFalse(current.getBoolean(MIGRATED, false));
        assertFalse(FastKV.record(currentRoot(host), NAME).persistedSnapshot().containsKey(MIGRATED));
        assertEquals(0, FastKV.record(currentRoot(host), NAME).commitCalls);
        sourceNeverEdited(source);
        unchanged(files, oldRoot(host));
    }

    @Test public void commitFailureLogsAndDoesNotExposeCompletedMigration() throws Exception {
        FixtureContext host = context("host");
        FastKV.Store source = FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
        Map<String, byte[]> files = snapshot(oldRoot(host));
        FastKV.Store target = FastKV.seed(currentRoot(host), NAME, Collections.emptyMap());
        // This legal boundary failure applies memory first, then reports failed disk persistence.
        target.failNextCommitAfterMemory = true;
        SharedPreferences current = OwnStorage.preferences(host, NAME);
        loggedFailure();
        assertFalse("Failed commit exposed a completed migration in live preferences",
                current.getBoolean(MIGRATED, false));
        assertNotEquals(Boolean.TRUE, target.persistedSnapshot().get(MIGRATED));
        sourceNeverEdited(source);
        unchanged(files, oldRoot(host));
    }

    @Test public void explicitReopenAfterDeletionResetsWithoutRestoringLegacyAgain() throws Exception {
        FixtureContext host = context("host");
        FastKV.Store source = FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
        Map<String, byte[]> files = snapshot(oldRoot(host));
        SharedPreferences initial = OwnStorage.preferences(host, NAME);
        FastKV.Store initialStore = FastKV.record(currentRoot(host), NAME);
        assertTrue(initial.getBoolean(MIGRATED, false));
        FastKV.deleteBacking(currentRoot(host), NAME);
        SharedPreferences reopened = OwnStorage.reopenIfFilesMissing(host, NAME);
        assertNotSame(initial, reopened);
        assertEquals(1, initialStore.closeCalls);
        assertTrue(reopened.getAll().isEmpty());
        assertFalse(reopened.getBoolean(MIGRATED, false));
        assertSame(reopened, OwnStorage.preferences(host, NAME));
        assertEquals(1, source.allReads);
        assertEquals(3, FastKV.builds.size());
        assertEquals(currentRoot(host), FastKV.builds.get(2).directory);
        assertEquals(NAME, FastKV.builds.get(2).name);
        sourceNeverEdited(source);
        unchanged(files, oldRoot(host));
    }

    @Test public void applicationHostDataDirAndNewModulePrivateDirStayIsolated() throws Exception {
        FixtureContext host = context("host");
        FastKV.Store source = FastKV.seed(oldRoot(host), OLD_NAME, eightValues());
        Map<String, byte[]> files = snapshot(oldRoot(host));
        FixtureContext activity = context("activity");
        activity.application = host;
        SharedPreferences hostPreferences = OwnStorage.preferences(activity, NAME);
        assertTrue(hostPreferences.getBoolean("bool", false));
        FixtureContext sameHost = new FixtureContext(host.getPackageName(), host.getDataDir(), host.getFilesDir());
        assertSame(hostPreferences, OwnStorage.preferences(sameHost, NAME));
        FixtureContext moduleBase = context("module");
        FixtureContext module = new FixtureContext(LegacyNames.CURRENT_APPLICATION_ID,
                moduleBase.getDataDir(), moduleBase.getFilesDir());
        SharedPreferences modulePreferences = OwnStorage.preferences(module, NAME);
        assertTrue(modulePreferences.getAll().isEmpty());
        assertFalse(modulePreferences.getBoolean("bool", false));
        assertTrue(modulePreferences.edit().putString("module-only", "isolated").commit());
        assertFalse(hostPreferences.contains("module-only"));
        assertNotEquals(OwnStorage.storageDir(host), OwnStorage.storageDir(module));
        assertFalse(new File(module.getDataDir(), "Hchat8078").exists());
        assertEquals(1, source.allReads);
        sourceNeverEdited(source);
        unchanged(files, oldRoot(host));
    }
}
