package dev.own.preferences

import android.content.Context
import android.content.SharedPreferences
import dev.own.migration.LegacyNames
import dev.own.utils.HLog
import io.fastkv.FastKV
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap

/** New writes use Own. Existing host-private preferences are imported by value, never raw KV files. */
object OwnStorage {
    private const val TAG = "[Own:Storage]"
    private const val MIGRATED = "__own_legacy_prefs_migrated_v1"
    private val cache = ConcurrentHashMap<String, SharedPreferences>()
    private val migrationLock = Any()

    @JvmStatic
    fun preferences(context: Context, name: String): SharedPreferences {
        val appContext = context.applicationContext ?: context
        // Old plugin callers share the current basename/cache; unbranded names stay literal.
        val currentName = LegacyNames.toCurrentConfigName(name)
        val key = cacheKey(appContext, currentName)
        cache[key]?.let { return it }
        synchronized(cache) {
            return cache[key] ?: create(appContext, currentName).also { cache[key] = it }
        }
    }

    @JvmStatic
    fun reopenIfFilesMissing(context: Context, name: String): SharedPreferences {
        val appContext = context.applicationContext ?: context
        val currentName = LegacyNames.toCurrentConfigName(name)
        val dir = storageDir(appContext)
        if (hasBackingFile(dir, currentName)) return preferences(appContext, currentName)
        val key = cacheKey(appContext, currentName)
        synchronized(cache) {
            if (hasBackingFile(dir, currentName)) return preferences(appContext, currentName)
            val stale = cache.remove(key)
            if (stale is FastKV) runCatching { stale.close() }
                .onFailure { HLog.e("$TAG 关闭失效配置失败: $currentName", it) }
            // Explicit reopen after deletion remains a reset: never reimport a completed migration.
            return create(appContext, currentName, allowMigration = false).also { cache[key] = it }
        }
    }

    private fun create(context: Context, name: String, allowMigration: Boolean = true): SharedPreferences {
        val dir = storageDir(context)
        val preferences = FastKV.Builder(dir.absolutePath, name).build()
        if (allowMigration) importLegacyPreferences(context, dir, name, preferences)
        return preferences
    }

    private fun cacheKey(context: Context, name: String): String = "${context.packageName}:$name"
    private fun hasBackingFile(dir: File, name: String): Boolean =
        arrayOf(".kva", ".kvb", ".kvc").any { File(dir, name + it).isFile }

    @JvmStatic
    fun storageDir(context: Context): File {
        val base = runCatching { context.dataDir }.getOrElse { context.filesDir }
        val dir = File(base, LegacyNames.CURRENT_STORAGE_DIR_NAME)
        if (!dir.isDirectory && !dir.mkdirs()) HLog.e("$TAG 创建目录失败: ${dir.absolutePath}")
        return dir
    }

    /**
     * Host context keeps the same dataDir across module IDs. Import both historical roots
     * without changing them; the previous Yoo tree wins over the older Hchat tree.
     */
    private fun importLegacyPreferences(context: Context, target: File, name: String, current: SharedPreferences) {
        if (current.getBoolean(MIGRATED, false)) return
        synchronized(migrationLock) {
            if (current.getBoolean(MIGRATED, false)) return
            val base = runCatching { context.dataDir }.getOrElse { context.filesDir }
            val legacyNames = LegacyNames.toLegacyConfigNames(name)
            val sources = buildList {
                for (rootName in LegacyNames.LEGACY_STORAGE_DIR_NAMES) {
                    val oldRoot = File(base, rootName)
                    if (!oldRoot.isDirectory) continue
                    for (oldName in legacyNames) {
                        if (hasBackingFile(oldRoot, oldName)) add(oldRoot to oldName)
                    }
                }
            }
            if (sources.isEmpty()) return
            try {
                require(target.canonicalFile.parentFile == base.canonicalFile)
                for ((oldRoot, _) in sources) {
                    require(oldRoot.canonicalFile.parentFile == base.canonicalFile)
                }
                RandomAccessFile(File(target, ".legacy-preferences.lock"), "rw").use { lockFile ->
                    lockFile.channel.lock().use {
                        if (!current.getBoolean(MIGRATED, false)) {
                            val editor = current.edit()
                            val importedKeys = HashSet<String>()
                            for ((oldRoot, oldName) in sources) {
                                val legacy = FastKV.Builder(oldRoot.absolutePath, oldName).build()
                                for ((key, value) in legacy.all) {
                                    if (key == MIGRATED || key == "__yoo_legacy_prefs_migrated_v1"
                                        || key == "__hchat_legacy_prefs_migrated_v1"
                                        || current.contains(key) || !importedKeys.add(key)
                                    ) continue
                                    when (value) {
                                        is Boolean -> editor.putBoolean(key, value)
                                        is Int -> editor.putInt(key, value)
                                        is Long -> editor.putLong(key, value)
                                        is Float -> editor.putFloat(key, value)
                                        is String -> editor.putString(key, value)
                                        is Set<*> -> if (value.all { it is String }) {
                                            @Suppress("UNCHECKED_CAST")
                                            editor.putStringSet(key, value.toSet() as Set<String>)
                                        }
                                    }
                                }
                            }
                            if (!editor.putBoolean(MIGRATED, true).commit()) {
                                // A testable/low-level editor may update memory before disk commit fails.
                                // Restore the live marker before returning so a later access can retry.
                                runCatching { current.edit().remove(MIGRATED).commit() }
                                throw IllegalStateException("旧配置导入写入失败")
                            }
                            // Keep all old KV files untouched; FastKV may share a process cache.
                        }
                    }
                }
            } catch (failure: Throwable) {
                HLog.e("$TAG 旧配置承接失败，原配置保留: $name", failure)
            }
        }
    }
}
