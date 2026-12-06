package cacheisolation

import android.os.Handler
import dev.own.dexkit.DexCacheIdentity
import dev.own.dexkit.DexMethodCache
import dev.own.hooks.api.core.WechatApiFeature
import dev.own.hooks.api.core.WeChatApis
import dev.own.hooks.api.runtime.WeChatVersionApi
import dev.own.hooks.core.*
import fixture.Trace
import java.io.File
import java.net.URLClassLoader
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private val loader = FeatureContext::class.java.classLoader
private val key = "com.tencent.mm|8.0.81|3220|671109433|base|patch-a|123456|own-dex-v2|feature-v1"
private fun checkThat(value: Boolean, message: String) { check(value) { message } }
private fun idle() {
    val field = DexInstallScheduler::class.java.getDeclaredField("executor").apply { isAccessible = true }
    val executor = field.get(DexInstallScheduler) as ThreadPoolExecutor
    repeat(3) { executor.submit {}.get(5, TimeUnit.SECONDS) }
}
private fun reset() {
    DexInstallScheduler.cancelAll(); HookRegistry.get().unhookAll(); Handler.pending.clear()
    val field = DexInstallScheduler::class.java.getDeclaredField("readyLevel").apply { isAccessible = true }
    (field.get(DexInstallScheduler) as AtomicInteger).set(0)
    Trace.calls.clear(); Trace.failures.clear()
}

fun main(args: Array<String>) {
    if (args.firstOrNull() == "write") {
        val prefs = MemoryPrefs(File(args[1]))
        DexMethodCache.save(prefs, key, "method", fixture.NativeOwner::class.java.getMethod("value", String::class.java))
        checkThat(prefs.commits == 1, "descriptor and key must commit together")
        println("PASS writer JVM committed descriptor and identity")
        return
    }
    if (args.firstOrNull() == "read") {
        val prefs = MemoryPrefs(File(args[1]))
        checkThat(DexMethodCache.loadCrossProcess(prefs, key, loader, "method") != null, "fresh JVM restores descriptor")
        checkThat(DexMethodCache.loadCrossProcess(prefs, key.replace("patch-a", "patch-b"), loader, "method") == null, "cross-process patch mismatch")
        println("PASS reader JVM reused same identity and rejected different patch")
        return
    }
    identityAndLoader()
    featureIsolation()
    schedulerIsolation()
    warmupIsolation()
    println("PASS cache/isolation contracts (identity, loader, feature failures, bounded retries, generation, warmup)")
}

private fun identityAndLoader() {
    checkThat(DexCacheIdentity.sameRuntime(key, key), "same persistent identity")
    for (index in 0..8) {
        val fields = key.split('|').toMutableList(); fields[index] += "changed"
        checkThat(!DexCacheIdentity.sameRuntime(key, fields.joinToString("|")), "field $index must invalidate")
    }
    checkThat(!DexCacheIdentity.sameRuntime(key.replace("own-dex-v2", "stable"), key), "legacy stable identity rejected")
    checkThat(!DexCacheIdentity.sameRuntime("broken", "broken"), "malformed identical keys rejected")
    val prefs = MemoryPrefs()
    val method = fixture.NativeOwner::class.java.getMethod("value", String::class.java)
    DexMethodCache.save(prefs, key, "method", method)
    val classRoot = File(System.getProperty("fixture.classes")).toURI().toURL()
    URLClassLoader(arrayOf(classRoot), null).use { first ->
        URLClassLoader(arrayOf(classRoot), null).use { second ->
            val a = DexMethodCache.load(prefs, key, first, "method")!!
            val b = DexMethodCache.loadCrossProcess(prefs, key, second, "method")!!
            checkThat(a.declaringClass.classLoader === first && b.declaringClass.classLoader === second, "resolve with current loader")
            checkThat(a.declaringClass !== b.declaringClass, "no cached Method leaks across loaders")
        }
    }
    val unavailable = object : ClassLoader(null) {}
    checkThat(DexMethodCache.load(prefs, key, unavailable, "method") == null, "missing owner fails closed")
    prefs.edit().putString("method", "Lfixture/NativeOwner;->value(Ljava/lang/String;)J").commit()
    checkThat(DexMethodCache.load(prefs, key, loader, "method") == null, "cached return type revalidated")
    DexMethodCache.saveConstructor(prefs, key, "ctor", fixture.NativeOwner::class.java.getConstructor())
    checkThat(DexMethodCache.loadConstructor(prefs, key, loader, "ctor") != null, "constructor restored")
    DexMethodCache.saveList(prefs, key, "list", listOf(method))
    prefs.edit().putString("list", "Lfixture/NativeOwner;->value(Ljava/lang/String;)I\nLfixture/Missing;->none()V").commit()
    checkThat(DexMethodCache.loadList(prefs, key, loader, "list").isEmpty(), "invalid member rejects partial list")
    val apk = File.createTempFile("own-fixture-apk", ".bin")
    try {
        System.setProperty("fixture.apk", apk.absolutePath)
        val first = WeChatVersionApi.build(android.content.Context(), loader)
        fun patchLoader(patch: String) = object : ClassLoader(loader) {
            override fun toString() = "PathClassLoader[/data/user/0/com.tencent.mm/tinker/patch-$patch/dex/classes.dex]"
        }
        val patchA = WeChatVersionApi.build(android.content.Context(), patchLoader("a"))
        val patchB = WeChatVersionApi.build(android.content.Context(), patchLoader("b"))
        checkThat(patchA.patchId == "patch-a" && patchB.patchId == "patch-b", "patch identity follows loaded dex path")
        checkThat(patchA.cacheKey != patchB.cacheKey && first.cacheKey != patchA.cacheKey, "base and loaded patches remain isolated")
        URLClassLoader(emptyArray(), loader).use { other ->
            val second = WeChatVersionApi.build(android.content.Context(), other)
            checkThat(first.cacheKey == second.cacheKey, "loader hash must not invalidate persistent key")
            checkThat(first.classLoaderHash != second.classLoaderHash, "diagnostic loader identity distinguishes instances")
        }
    } finally { apk.delete() }
    println("PASS strict package/schema keys and current-loader descriptor validation")
}

private fun featureIsolation() {
    reset()
    val calls = ArrayList<String>()
    fun feature(id: String, failure: String? = null) = object : Feature {
        override fun featureId(): String { if (failure == "id" && calls.contains("config")) error("id"); return id }
        override fun onInit(context: FeatureContext) { calls.add("$id:init"); if (failure == "init") error("init") }
        override fun isEnabled(context: FeatureContext): Boolean { if (failure == "enabled") error("enabled"); return true }
        override fun install(context: FeatureContext) { calls.add("$id:install"); if (failure == "install") error("install") }
        override fun onConfigChanged(context: FeatureContext, key: String?) { calls.add("$id:config"); if (failure == "config") error("config") }
    }
    val good = feature("B")
    val manager = FeatureManager().register(feature("initA", "init")).register(feature("installA", "install"))
        .register(feature("closed", "enabled")).register(feature("configA", "config")).register(good).register(good)
    val context = FeatureContext()
    manager.installAll(context)
    manager.notifyConfigChanged(context, null, "test")
    checkThat("B:install" in calls && "B:config" in calls, "A failures must not block B")
    checkThat("closed:install" !in calls, "enabled failure is closed")
    manager.installAll(context)
    checkThat(calls.count { it == "B:install" } == 1, "no duplicate successful feature installation")
    val brokenId = feature("badId", "id")
    val manager2 = FeatureManager().register(brokenId).register(good)
    manager2.installAll(context); calls.add("config")
    manager2.notifyConfigChanged(context, "B", "test")
    checkThat(calls.count { it == "B:config" } == 2, "featureId exception cannot abort config dispatch")
    manager.destroyAll(context); manager2.destroyAll(context)
    println("PASS onInit/install/config isolation, enabled fail-closed and deduplication")
}

private fun schedulerIsolation() {
    reset(); DexInstallScheduler.markDexBridgeReady()
    var stopped = 0
    DexInstallScheduler.schedule("absent") { stopped++; DexInstallScheduler.markNoMatch("absent"); false }
    idle(); repeat(3) { DexInstallScheduler.schedule("absent") { stopped++; false } }; idle()
    checkThat(stopped == 1 && Handler.pending.isEmpty(), "no-match stops retries and explicit reschedule")
    var successful = 0
    repeat(3) { DexInstallScheduler.schedule("once") { successful++; true } }; idle()
    checkThat(successful == 1, "installed task is not repeated")
    var attempts = 0
    DexInstallScheduler.schedule("transient") { ++attempts; attempts >= 2 }; idle()
    checkThat(Handler.pending.size == 1, "dependency retry is scheduled once")
    DexInstallScheduler.markDexBridgeReady(); idle()
    checkThat(attempts == 1, "ready replay cannot bypass retry delay")
    Handler.pending.poll().run(); idle()
    checkThat(attempts == 2 && Handler.pending.isEmpty(), "transient dependency retry can succeed")
    var exhausted = 0
    DexInstallScheduler.schedule("bounded") { exhausted++; false }; idle()
    repeat(6) { Handler.pending.poll().run(); idle() }
    DexInstallScheduler.schedule("bounded") { exhausted++; false }; idle()
    checkThat(exhausted == 7 && Handler.pending.isEmpty(), "six retries cannot be rearmed indefinitely")
    val started = CountDownLatch(1); val release = CountDownLatch(1)
    DexInstallScheduler.schedule("cancelled") {
        started.countDown(); checkThat(release.await(5, TimeUnit.SECONDS), "release blocked installer")
        DexInstallScheduler.markDexWarmupReady()
        HookRegistry.get().hook(fixture.NativeOwner::class.java.getMethod("other"), object : dev.own.compat.xposed.XC_MethodHook() {})
        true
    }
    checkThat(started.await(5, TimeUnit.SECONDS), "installer started")
    DexInstallScheduler.cancelAll(); HookRegistry.get().unhookAll(); release.countDown(); idle()
    checkThat(HookRegistry.get().size() == 0 && Handler.pending.isEmpty(), "cancelled generation cannot hook or retry")
    var newGeneration = 0
    DexInstallScheduler.schedule("cancelled") { newGeneration++; true }; idle()
    checkThat(newGeneration == 1, "new generation can install same key")
    var warmup = 0
    DexInstallScheduler.schedule("old-ready", stage = DexInstallScheduler.Stage.WARMUP) { warmup++; true }; idle()
    checkThat(warmup == 0, "old generation cannot advance scan barrier")
    reset()
    println("PASS scheduler no-match, finite retries, cancellation and generation isolation")
}

private fun warmupIsolation() {
    reset()
    Trace.failures.add("network"); Trace.failures.add("snsInteraction")
    val context = FeatureContext()
    WechatApiFeature().install(context)
    checkThat(WeChatApis.inited, "early API failure must not prevent shared API publication")
    DexInstallScheduler.markDexBridgeReady(); idle()
    for (name in listOf("resolveAll", "snsCachedPosts", "snsPostObserver", "messageEvent", "chatPage")) {
        checkThat(Trace.calls.contains(name), "warmup failure must not skip $name")
    }
    checkThat(context.bus.events.any { it is dev.own.event.Events.DexReady }, "ready means scan ended despite individual failures")
    checkThat(Trace.calls.count { it == "muteLocator" } == 0, "completed zero-match locator is not scanned again")
    checkThat(Handler.pending.isEmpty(), "permanent missing mute locator is terminal")
    reset()
    println("PASS real WechatApiFeature independent early/warmup API installation")
}
