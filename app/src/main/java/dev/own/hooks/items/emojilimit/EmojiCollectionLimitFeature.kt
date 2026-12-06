package dev.own.hooks.items.emojilimit

import dev.own.compat.xposed.XC_MethodHook
import dev.own.dexkit.HostFeatureLocator
import dev.own.hooks.core.BaseFeature
import dev.own.hooks.core.DexInstallScheduler
import dev.own.hooks.core.FeatureContext
import dev.own.hooks.core.HookRegistry
import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class EmojiCollectionLimitFeature : BaseFeature() {
    override fun featureId() = ID
    override fun name() = "扩展表情收藏上限"

    override fun onFeatureInit(context: FeatureContext) {
        registerSettingsProvider(object : SimpleFeatureSettingsProvider(
            ID, name(), "将本机收藏上限提高到 5000", FeatureSettingsProvider.CATEGORY_PRACTICAL
        ) {})
    }

    override fun onFeatureInstall(context: FeatureContext) {
        // Install a verified hook so the switch can take effect during this process.
        DexInstallScheduler.schedule(ID, name()) { installLimitHook(context) }
    }

    private fun installLimitHook(context: FeatureContext): Boolean {
        val method = HostFeatureLocator.emoji(context) ?: return false
        val config = context.configStore()
        checkNotNull(HookRegistry.get().hook(method, object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (config.getBoolean(ID, KEY_ENABLED, DEFAULT_ENABLED)) param.result = EXPANDED_LIMIT
            }
        })) { "收藏上限Hook没有返回句柄" }
        return true
    }

    companion object {
        const val ID = "emoji_collection_limit"
        const val KEY_ENABLED = "enabled"
        const val DEFAULT_ENABLED = false
        private const val EXPANDED_LIMIT = 5000
    }
}
