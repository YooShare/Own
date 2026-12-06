package dev.own.dexkit

/** Persistent package/patch identity, independent of a process's ClassLoader instance. */
object DexCacheIdentity {
    const val FORMAT = "own-dex-v2"

    @JvmStatic
    fun sameRuntime(cachedKey: String?, runtimeKey: String?): Boolean {
        if (!isValid(cachedKey) || !isValid(runtimeKey)) return false
        // Includes the format and every feature schema appended by the caller.
        // Never discard a suffix: the old "stable" key silently ignored schema changes.
        return cachedKey == runtimeKey
    }

    @JvmStatic
    fun isValid(key: String?): Boolean {
        if (key.isNullOrBlank()) return false
        val parts = key.split('|')
        return parts.size >= 8 && parts[7] == FORMAT && parts[0].isNotBlank() &&
            parts[1].isNotBlank() && (parts[2].toLongOrNull() ?: 0L) > 0L &&
            (parts[6].toLongOrNull() ?: 0L) > 0L
    }
}
