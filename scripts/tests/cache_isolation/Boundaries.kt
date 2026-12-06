package cacheisolation

import android.content.SharedPreferences
import java.io.File
import java.util.Properties

/** Persistence-shaped boundary, not a replacement FastKV implementation. */
class MemoryPrefs(private val file: File? = null) : SharedPreferences {
    private val values = HashMap<String, Any>()
    var commits = 0
    init { if (file?.isFile == true) file.inputStream().use { input ->
        Properties().apply { load(input) }.forEach { key, value -> values[key as String] = value }
    } }
    override fun getAll(): Map<String, *> = synchronized(this) { HashMap(values) }
    override fun getString(key: String, fallback: String?): String? = values[key] as? String ?: fallback
    override fun getStringSet(key: String, fallback: Set<String>?): Set<String>? = fallback
    override fun getInt(key: String, fallback: Int) = values[key] as? Int ?: fallback
    override fun getLong(key: String, fallback: Long) = values[key] as? Long ?: fallback
    override fun getFloat(key: String, fallback: Float) = values[key] as? Float ?: fallback
    override fun getBoolean(key: String, fallback: Boolean) = values[key] as? Boolean ?: fallback
    override fun contains(key: String) = values.containsKey(key)
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        val updates = HashMap<String, Any?>(); var clear = false
        override fun putString(key: String, value: String?) = apply { updates[key] = value }
        override fun putStringSet(key: String, value: Set<String>?) = apply { updates[key] = value }
        override fun putInt(key: String, value: Int) = apply { updates[key] = value }
        override fun putLong(key: String, value: Long) = apply { updates[key] = value }
        override fun putFloat(key: String, value: Float) = apply { updates[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { updates[key] = value }
        override fun remove(key: String) = apply { updates[key] = null }
        override fun clear() = apply { clear = true }
        override fun apply() { commit() }
        override fun commit(): Boolean = synchronized(this@MemoryPrefs) {
            commits++
            if (clear) values.clear()
            updates.forEach { (key, value) -> if (value == null) values.remove(key) else values[key] = value }
            file?.outputStream()?.use { output -> Properties().apply {
                this@MemoryPrefs.values.forEach { (key, value) -> setProperty(key, value.toString()) }
            }.store(output, "fixture") }
            true
        }
    }
}
