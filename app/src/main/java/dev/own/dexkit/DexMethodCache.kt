package dev.own.dexkit

import android.content.Context
import android.content.SharedPreferences
import dev.own.hooks.api.runtime.WeChatVersionApi
import dev.own.preferences.OwnStorage
import dev.own.utils.KavaReflector
import org.luckypray.dexkit.wrap.DexMethod
import java.lang.reflect.Constructor
import java.lang.reflect.Method

object DexMethodCache {
    private const val CACHE_KEY = "cache.key"

    fun prefs(context: Context, name: String): SharedPreferences = OwnStorage.preferences(context, name)

    fun runtimeKey(context: Context, classLoader: ClassLoader): String =
        WeChatVersionApi.buildCacheKey(context, classLoader)

    fun load(prefs: SharedPreferences, runtimeKey: String, classLoader: ClassLoader, name: String): Method? =
        descriptor(prefs, runtimeKey, name)?.let { resolveMethod(it, classLoader) }

    /** Only identical package, patch, format and feature schemas can cross a process boundary.
     * No Method/Class instance is shared: resolve and validate against this process's loader.
     * Existing FastKV readers have their existing refresh semantics; this is not live IPC.
     */
    fun loadCrossProcess(prefs: SharedPreferences, runtimeKey: String, classLoader: ClassLoader, name: String): Method? =
        load(prefs, runtimeKey, classLoader, name)

    fun save(prefs: SharedPreferences, runtimeKey: String, name: String, method: Method?) {
        if (method != null) saveDescriptor(prefs, runtimeKey, name, method.toDexDescriptor())
    }

    fun loadConstructor(prefs: SharedPreferences, runtimeKey: String, classLoader: ClassLoader, name: String): Constructor<*>? {
        val descriptor = descriptor(prefs, runtimeKey, name) ?: return null
        return runCatching {
            DexMethod(descriptor).getConstructorInstance(classLoader).takeIf {
                it.toDexDescriptor() == descriptor &&
                    it.declaringClass === KavaReflector.loadClass(it.declaringClass.name, classLoader)
            }
        }.getOrNull()
    }

    fun saveConstructor(prefs: SharedPreferences, runtimeKey: String, name: String, constructor: Constructor<*>?) {
        if (constructor != null) saveDescriptor(prefs, runtimeKey, name, constructor.toDexDescriptor())
    }

    fun loadList(prefs: SharedPreferences, runtimeKey: String, classLoader: ClassLoader, name: String): List<Method> {
        val descriptors = descriptor(prefs, runtimeKey, name) ?: return emptyList()
        val result = ArrayList<Method>()
        for (item in descriptors.split('\n')) {
            // A partially restored list is not evidence of a complete locator result.
            val method = resolveMethod(item, classLoader) ?: return emptyList()
            result.add(method)
        }
        return result
    }

    fun loadListCrossProcess(prefs: SharedPreferences, runtimeKey: String, classLoader: ClassLoader, name: String): List<Method> =
        loadList(prefs, runtimeKey, classLoader, name)

    fun saveList(prefs: SharedPreferences, runtimeKey: String, name: String, methods: List<Method>) {
        if (methods.isEmpty()) return
        saveDescriptor(prefs, runtimeKey, name, methods.map { it.toDexDescriptor() }.distinct().joinToString("\n"))
    }

    fun clear(prefs: SharedPreferences, runtimeKey: String, name: String) {
        if (!DexCacheIdentity.isValid(runtimeKey)) return
        runCatching {
            synchronized(prefs) {
                val editor = prefs.edit()
                if (!DexCacheIdentity.sameRuntime(prefs.getString(CACHE_KEY, ""), runtimeKey)) {
                    editor.clear().putString(CACHE_KEY, runtimeKey)
                }
                editor.remove(name).commit()
            }
        }
    }

    private fun descriptor(prefs: SharedPreferences, runtimeKey: String, name: String): String? = runCatching {
        // Read key and value from one snapshot. A rejected read must not erase another process's cache.
        val snapshot = prefs.all
        if (!DexCacheIdentity.sameRuntime(snapshot[CACHE_KEY] as? String, runtimeKey)) null
        else (snapshot[name] as? String)?.takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun saveDescriptor(prefs: SharedPreferences, runtimeKey: String, name: String, value: String) {
        if (!DexCacheIdentity.isValid(runtimeKey)) return
        runCatching {
            synchronized(prefs) {
                val editor = prefs.edit()
                if (!DexCacheIdentity.sameRuntime(prefs.getString(CACHE_KEY, ""), runtimeKey)) editor.clear()
                // Publish the identity and descriptor together, with persistence complete before returning.
                editor.putString(CACHE_KEY, runtimeKey).putString(name, value).commit()
            }
        }
    }

    private fun resolveMethod(descriptor: String, classLoader: ClassLoader): Method? = runCatching {
        DexMethod(descriptor).getMethodInstance(classLoader).takeIf {
            it.toDexDescriptor() == descriptor &&
                it.declaringClass === KavaReflector.loadClass(it.declaringClass.name, classLoader)
        }
    }.getOrNull()

    private fun Method.toDexDescriptor(): String = buildString {
        append('L')
        append(declaringClass.name.replace('.', '/'))
        append(";->")
        append(name)
        append('(')
        parameterTypes.forEach { append(it.toDexType()) }
        append(')')
        append(returnType.toDexType())
    }

    private fun Constructor<*>.toDexDescriptor(): String = buildString {
        append('L')
        append(declaringClass.name.replace('.', '/'))
        append(";-><init>(")
        parameterTypes.forEach { append(it.toDexType()) }
        append(")V")
    }

    private fun Class<*>.toDexType(): String {
        if (isPrimitive) return when (this) {
            java.lang.Void.TYPE -> "V"
            java.lang.Boolean.TYPE -> "Z"
            java.lang.Byte.TYPE -> "B"
            java.lang.Character.TYPE -> "C"
            java.lang.Short.TYPE -> "S"
            java.lang.Integer.TYPE -> "I"
            java.lang.Long.TYPE -> "J"
            java.lang.Float.TYPE -> "F"
            java.lang.Double.TYPE -> "D"
            else -> "V"
        }
        if (isArray) return name.replace('.', '/')
        return "L${name.replace('.', '/')};"
    }
}
