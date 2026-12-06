package dev.own.dexkit

import android.os.Looper
import dev.own.compat.DynamicFeatureContracts as Contracts
import dev.own.hooks.core.DexInstallScheduler
import dev.own.hooks.core.FeatureContext
import dev.own.utils.HLog
import dev.own.utils.KavaReflector
import org.luckypray.dexkit.query.FindMethod
import org.luckypray.dexkit.query.matchers.MethodMatcher
import org.luckypray.dexkit.result.MethodData
import java.lang.reflect.Method

/** Feature-local discovery. Invoke on the shared installer lane; callbacks only use resolved members. */
object HostFeatureLocator {
    private const val SCHEMA = "own_dynamic_features_v1"
    private const val ADAPTER = "MicroMsg.ChattingDataAdapterV3"

    fun adapterBind(context: FeatureContext): Method? = locate(context, "adapter_bind", "swipe_quote",
        Contracts::adapterBind) {
        query(context, MethodMatcher().usingStrings(listOf(ADAPTER, "_onBindViewHolder[", "msgInfo")))
            .filter { data ->
                val method = method(context, data) ?: return@filter false
                Contracts.adapterBind(method) && data.invokes.any { call ->
                    call.name == method.name && call.paramTypeNames == data.paramTypeNames &&
                        call.returnTypeName == "void" && call.declaredClassName != method.declaringClass.name &&
                        KavaReflector.loadClass(call.declaredClassName, context.hostClassLoader())
                            ?.isAssignableFrom(method.declaringClass) == true
                }
            }
    }

    fun payloadBind(context: FeatureContext, full: Method): Method? = locate(context, "payload_bind", "swipe_quote",
        { Contracts.payloadBind(it, full) }) {
        query(context, MethodMatcher().usingEqStrings("holder", "payloads"))
    }

    fun adapterItem(context: FeatureContext, full: Method): Method? = locate(context, "adapter_item", "swipe_quote",
        { Contracts.adapterItem(it, full.declaringClass) }) {
        val bridge = KavaReflector.findDeclaredMethod(full.declaringClass, "getItem", Int::class.javaPrimitiveType!!)
            ?.takeIf { Contracts.instanceMethod(it, Any::class.java, Int::class.javaPrimitiveType!!) }
            ?: return@locate emptyList()
        context.dexKitBridge().getMethodData(bridge)?.invokes.orEmpty().filter { it.isMethod }
    }

    fun quote(context: FeatureContext): Method? = locate(context, "quote", "swipe_quote", Contracts::quote) {
        query(context, MethodMatcher().usingStrings("invalid quote msg id")).filter { data ->
            data.invokes.any { call ->
                call.paramTypeNames == listOf("java.lang.String", "long") &&
                    KavaReflector.loadClass(call.returnTypeName, context.hostClassLoader())
                        ?.let(Contracts::messageClass) == true
            }
        }
    }

    fun snsRouter(context: FeatureContext): Method? = locate(context, "sns_router", "sns_anti_recall:router", Contracts::sns) {
        query(context, MethodMatcher().usingEqStrings("enableFlutterSNSPage", "com.tencent.mm.plugin.sns.router.SnsRouter"))
            .filter { data ->
                // 78's inlined f/i callers also invoke their own h() gate; the router does not.
                // Use set-safe call relationships: DexKit may deduplicate repeated invoke targets.
                val calls = data.invokes
                calls.any { call ->
                    call.declaredClassName == "com.tencent.mm.plugin.sns.ui.monitor.SnsMethodCalculate" &&
                        call.name == "markStartTimeMs" && call.paramTypeNames == listOf("java.lang.String", "java.lang.String") &&
                        call.returnTypeName == "void"
                } && calls.none { call ->
                    call.declaredClassName == data.declaredClassName && call.paramTypeNames.isEmpty() &&
                        call.returnTypeName == "boolean"
                }
            }
    }

    fun qbar(context: FeatureContext): Method? = locate(context, "qbar", "fake_scan_camera", Contracts::qbar) {
        query(context, MethodMatcher().usingEqStrings("MicroMsg.QBarStringHandler", "key_offline_scan_show_tips"))
    }

    fun emoji(context: FeatureContext): Method? = locate(context, "emoji", "emoji_collection_limit", Contracts::emoji) {
        query(context, MethodMatcher().usingEqStrings("CustomEmojiMaxSize"))
    }

    private fun locate(
        context: FeatureContext,
        key: String,
        installKey: String,
        valid: (Method) -> Boolean,
        search: () -> List<MethodData>
    ): Method? {
        if (Looper.myLooper() == Looper.getMainLooper()) return null
        val prefs = DexMethodCache.prefs(context.hostContext(), "Own_dynamic_feature_methods")
        val runtime = DexMethodCache.runtimeKey(context.hostContext(), context.hostClassLoader())
            .takeIf { it.isNotBlank() }?.let { "$it|$SCHEMA" } ?: return null
        DexMethodCache.load(prefs, runtime, context.hostClassLoader(), key)?.takeIf(valid)?.let { return it }
        return try {
            val candidates = search().mapNotNull { method(context, it) }.filter(valid).distinct()
            val result = Contracts.unique(candidates)
            if (result != null) DexMethodCache.save(prefs, runtime, key, result)
            else {
                DexMethodCache.clear(prefs, runtime, key)
                DexInstallScheduler.markNoMatch(installKey)
                HLog.e("[Own:DynamicFeature] $key 没有唯一合同，跳过该项: candidates=${candidates.size}")
            }
            result
        } catch (error: Throwable) {
            // A bridge/loader failure is transient; the shared scheduler owns finite retries.
            HLog.e("[Own:DynamicFeature] $key 定位失败", error)
            null
        }
    }

    internal fun query(context: FeatureContext, matcher: MethodMatcher): List<MethodData> {
        check(Looper.myLooper() != Looper.getMainLooper()) { "DEX query on main thread" }
        return context.dexKitBridge().findMethod(FindMethod().matcher(matcher))
    }

    internal fun method(context: FeatureContext, data: MethodData): Method? =
        if (!data.isMethod) null else data.getMethodInstance(context.hostClassLoader())
}
