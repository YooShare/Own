package dev.own.ui

import android.content.Context
import androidx.compose.runtime.Composable
import dev.own.product.FeatureCatalog
import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.miuix.AntiRecallMiuixPage
import dev.own.ui.miuix.InputHintMiuixPage
import dev.own.ui.miuix.QQMusicOrderMiuixPage
import dev.own.ui.miuix.ScheduledTaskMiuixPage
import dev.own.ui.miuix.SnsAntiRecallMiuixPage
import dev.own.ui.miuix.SwipeQuoteMiuixPage
import dev.own.ui.miuix.UnsupportedFeaturePage
import dev.own.ui.miuix.OwnLocalPluginPage

/** Only shipped features have navigation roots; excluded legacy screens can be removed by R8. */
@Composable
internal fun FeatureScreen(context: Context, provider: FeatureSettingsProvider, onBack: () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalSettingsNavigateBack provides onBack) {
    when (provider.featureId()) {
        FeatureCatalog.ANTI_RECALL -> AntiRecallMiuixPage(context, provider, onBack)
        FeatureCatalog.SNS_ANTI_RECALL -> SnsAntiRecallMiuixPage(context, provider, onBack)
        FeatureCatalog.MUSIC -> QQMusicOrderMiuixPage(context, provider, onBack)
        FeatureCatalog.SCHEDULE -> ScheduledTaskMiuixPage(context, provider, onBack)
        FeatureCatalog.LOCAL_PLUGINS -> OwnLocalPluginPage(context, provider, onBack)
        FeatureCatalog.GESTURES -> SwipeQuoteMiuixPage(context, provider, onBack)
        FeatureCatalog.INPUT_HINT -> InputHintMiuixPage(context, provider, onBack)
        else -> UnsupportedFeaturePage(provider, onBack)
    }
    }
}
