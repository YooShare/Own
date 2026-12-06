package dev.own.hooks.items.emojilimit

import dev.own.compat.xposed.XC_MethodHook
import dev.own.dexkit.DexMethodCache
import dev.own.hooks.api.core.WeChatApis
import dev.own.hooks.core.BaseFeature
import dev.own.hooks.core.DexInstallScheduler
import dev.own.hooks.core.FeatureContext
import dev.own.hooks.core.HookRegistry
import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider
import org.luckypray.dexkit.query.FindMethod
import org.luckypray.dexkit.query.matchers.MethodMatcher
import java.lang.reflect.Method
import java.lang.reflect.Modifier

class EmojiCollectionLimitFeature : BaseFeature() {
    override fun featureId() = ID
    override fun name() = "扩展表情收藏上限"

    override fun onFeatureInit(context: FeatureContext) {
        registerSettingsProvider(object : SimpleFeatureSettingsProvider(
            ID, name(), "将本机收藏上限提高到 5000", FeatureSettingsProvider.CATEGORY_PRACTICAL
        ) {})
    }

    override fun onFeatureInstall(context: FeatureContext) {
        val version = WeChatApis.version()?.current() ?: return
        if (version.packageName != "com.tencent.mm" || version.versionCode != 3220L ||
            version.versionName !in setOf("8.0.80", "8.0.81")
        ) return

        // Install the hook on supported hosts so the switch can take effect during this process.
        DexInstallScheduler.schedule(ID, name()) { installLimitHook(context) }
    }

    private fun installLimitHook(context: FeatureContext): Boolean {
        val host = context.hostContext()
        val loader = context.hostClassLoader()
        val hostVersion = WeChatApis.version()?.current() ?: return false
        val limitClass = if (hostVersion.versionName == "8.0.81") "cs.b0" else "tr.a0"
        val limitMethod = "a"
        val prefs = DexMethodCache.prefs(host, "Own_emoji_collection_limit_method_cache")
        val runtimeKey = DexMethodCache.runtimeKey(host, loader)
        val isTargetGetter: (Method) -> Boolean = { isLimitGetter(it, limitClass, limitMethod) }
        val cached = DexMethodCache.load(prefs, runtimeKey, loader, CACHE_METHOD)?.takeIf(isTargetGetter)
        // APK evidence: 8.0.80 tr.a0.a()I and 8.0.81 cs.b0.a()I both own the
        // exact CustomEmojiMaxSize string and are public static no-arg int getters.
        val method = cached ?: context.dexKitBridge().findMethod(
            FindMethod().matcher(
                MethodMatcher().declaredClass(limitClass).name(limitMethod).paramCount(0)
                    .returnType("int").usingEqStrings("CustomEmojiMaxSize")
            )
        ).singleOrNull()?.getMethodInstance(loader)?.takeIf(isTargetGetter)
        if (method == null) {
            DexMethodCache.clear(prefs, runtimeKey, CACHE_METHOD)
            logError("未匹配收藏上限方法 tr.a0.a()I，跳过 Hook", null)
            return false
        }

        val config = context.configStore()
        HookRegistry.get().hook(method, object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (config.getBoolean(ID, KEY_ENABLED, DEFAULT_ENABLED)) param.result = EXPANDED_LIMIT
            }
        })
        if (cached == null) DexMethodCache.save(prefs, runtimeKey, CACHE_METHOD, method)
        return true
    }

    private fun isLimitGetter(method: Method, className: String, methodName: String): Boolean =
        method.declaringClass.name == className && method.name == methodName && method.parameterCount == 0 &&
            method.returnType == Int::class.javaPrimitiveType && Modifier.isPublic(method.modifiers) &&
            Modifier.isStatic(method.modifiers)

    companion object {
        const val ID = "emoji_collection_limit"
        const val KEY_ENABLED = "enabled"
        const val DEFAULT_ENABLED = false
        private const val EXPANDED_LIMIT = 5000
        private const val CACHE_METHOD = "limit_getter_v1"
    }
}
