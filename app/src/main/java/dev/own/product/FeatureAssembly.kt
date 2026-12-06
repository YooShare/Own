package dev.own.product

import dev.own.hooks.api.core.WechatApiFeature
import dev.own.hooks.core.FeatureManager
import dev.own.feature.antirecall.AntiRecallFeature
import dev.own.feature.scan.FakeScanCameraFeature
import dev.own.feature.input.InputHintFeature
import dev.own.hooks.items.moments.RemoveMomentsAdsFeature
import dev.own.hooks.items.moments.SnsAntiRecallFeature
import dev.own.feature.music.QQMusicOrderFeature
import dev.own.feature.terminate.QuickTerminateFeature
import dev.own.hooks.items.scheduledtask.ScheduledTaskFeature
import dev.own.hooks.items.script.ScriptPluginFeature
import dev.own.hooks.items.settings.SettingsFeature
import dev.own.feature.gesture.SwipeQuoteFeature
import dev.own.hooks.items.typingreport.TypingReportBlockFeature
import dev.own.hooks.items.callmedialimit.CallMediaLimitFeature
import dev.own.hooks.items.emojisave.EmojiSaveFeature
import dev.own.hooks.items.profileid.ProfileIdFeature

/** Product assembly is separate from compatibility APIs and retained host adapters. */
object FeatureAssembly {
    @JvmStatic
    fun create(): FeatureManager = FeatureManager()
        .register(SettingsFeature())
        .register(WechatApiFeature())
        .register(AntiRecallFeature())
        .register(QQMusicOrderFeature())
        .register(SnsAntiRecallFeature())
        .register(ScheduledTaskFeature())
        .register(QuickTerminateFeature())
        .register(ScriptPluginFeature())
        .register(SwipeQuoteFeature())
        .register(RemoveMomentsAdsFeature())
        .register(InputHintFeature())
        .register(FakeScanCameraFeature())
        .register(TypingReportBlockFeature())
        .register(CallMediaLimitFeature())
        .register(EmojiSaveFeature())
        .register(ProfileIdFeature())
}
