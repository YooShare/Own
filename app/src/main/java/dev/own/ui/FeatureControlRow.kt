package dev.own.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.*
import dev.own.product.FeatureCatalog
import dev.own.hooks.items.antirecall.AntiRecallSettings
import dev.own.hooks.items.callmedialimit.CallMediaLimitSettings
import dev.own.hooks.items.emojisave.EmojiSaveSettings
import dev.own.hooks.items.profileid.ProfileIdSettings
import dev.own.hooks.items.typingreport.TypingReportBlockSettings
import dev.own.hooks.items.fakescancamera.FakeScanCameraSettings
import dev.own.hooks.items.inputhint.InputHintSettings
import dev.own.hooks.items.moments.RemoveMomentsAdsSettings
import dev.own.hooks.items.musicorder.QQMusicOrderSettings
import dev.own.hooks.items.moments.SnsAntiRecallSettings
import dev.own.hooks.items.quickterminate.QuickTerminateSettings
import dev.own.hooks.items.swipequote.SwipeQuoteSettings
import dev.own.hooks.items.scheduledtask.ScheduledTaskSettings
import dev.own.hooks.items.script.ScriptPluginSettings
import dev.own.preferences.OwnStorage
import dev.own.ui.FeatureSettingsProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class TogglePreference(
    val file: String,
    val key: String,
    val default: Boolean,
    val observedKeys: Set<String> = setOf(key),
    val readValue: ((SharedPreferences) -> Boolean)? = null
) {
    fun value(preferences: SharedPreferences): Boolean =
        readValue?.invoke(preferences) ?: preferences.getBoolean(key, default)
}

private val toggles = mapOf(
    FeatureCatalog.ANTI_RECALL to TogglePreference(AntiRecallSettings.PREFS_NAME, AntiRecallSettings.KEY_ENABLE, AntiRecallSettings.DEFAULT_ENABLE),
    FeatureCatalog.GESTURES to TogglePreference(
        SwipeQuoteSettings.PREFS_NAME,
        SwipeQuoteSettings.KEY_HOME_ENABLE,
        SwipeQuoteSettings.DEFAULT_HOME_ENABLE,
        observedKeys = setOf(
            SwipeQuoteSettings.KEY_HOME_ENABLE,
            SwipeQuoteSettings.KEY_ENABLE,
            SwipeQuoteSettings.KEY_REPEAT_ENABLE,
            SwipeQuoteSettings.KEY_REPEAT_MENU_ENABLE
        ),
        readValue = SwipeQuoteSettings::homeEnabled
    ),
    FeatureCatalog.SNS_ANTI_RECALL to TogglePreference(
        SnsAntiRecallSettings.PREFS_NAME,
        SnsAntiRecallSettings.KEY_HOME_ENABLE,
        SnsAntiRecallSettings.DEFAULT_HOME_ENABLE,
        observedKeys = setOf(
            SnsAntiRecallSettings.KEY_HOME_ENABLE,
            SnsAntiRecallSettings.KEY_ENABLE,
            SnsAntiRecallSettings.KEY_COMMENT_ENABLE
        ),
        readValue = SnsAntiRecallSettings::homeEnabled
    ),
    FeatureCatalog.MUSIC to TogglePreference(QQMusicOrderSettings.PREFS_NAME, QQMusicOrderSettings.KEY_ENABLE, QQMusicOrderSettings.DEFAULT_ENABLE),
    FeatureCatalog.SCHEDULE to TogglePreference(ScheduledTaskSettings.PREFS_NAME, ScheduledTaskSettings.KEY_ENABLE, ScheduledTaskSettings.DEFAULT_ENABLE),
    FeatureCatalog.TERMINATE to TogglePreference(QuickTerminateSettings.PREFS_NAME, QuickTerminateSettings.KEY_ENABLE, QuickTerminateSettings.DEFAULT_ENABLE),
    FeatureCatalog.LOCAL_PLUGINS to TogglePreference(ScriptPluginSettings.PREFS_NAME, ScriptPluginSettings.KEY_ENABLE, ScriptPluginSettings.DEFAULT_ENABLE),
    FeatureCatalog.MOMENTS_ADS to TogglePreference(RemoveMomentsAdsSettings.PREFS_NAME, RemoveMomentsAdsSettings.KEY_ENABLE, RemoveMomentsAdsSettings.DEFAULT_ENABLE),
    FeatureCatalog.INPUT_HINT to TogglePreference(InputHintSettings.PREFS_NAME, InputHintSettings.KEY_ENABLE, InputHintSettings.DEFAULT_ENABLE),
    FeatureCatalog.SCAN_CAMERA to TogglePreference(FakeScanCameraSettings.PREFS_NAME, FakeScanCameraSettings.KEY_ENABLE, FakeScanCameraSettings.DEFAULT_ENABLE),
    FeatureCatalog.TYPING_REPORT_BLOCK to TogglePreference(TypingReportBlockSettings.PREFS_NAME, TypingReportBlockSettings.KEY_ENABLE, TypingReportBlockSettings.DEFAULT_ENABLE),
    FeatureCatalog.EMOJI_SAVE to TogglePreference(EmojiSaveSettings.PREFS_NAME, EmojiSaveSettings.KEY_ENABLE, EmojiSaveSettings.DEFAULT_ENABLE),
    FeatureCatalog.CALL_MEDIA_LIMIT to TogglePreference(CallMediaLimitSettings.PREFS_NAME, CallMediaLimitSettings.KEY_ENABLE, CallMediaLimitSettings.DEFAULT_ENABLE),
    FeatureCatalog.PROFILE_ID to TogglePreference(ProfileIdSettings.PREFS_NAME, ProfileIdSettings.KEY_ENABLE, ProfileIdSettings.DEFAULT_ENABLE)
)

/** Home switches reuse legacy masters or preserve existing children behind new feature gates. */
@Composable
internal fun FeatureControlRow(context: Context, provider: FeatureSettingsProvider, onOpen: () -> Unit) {
    val featureId = provider.featureId()
    val appContext = context.applicationContext ?: context
    val scope = rememberCoroutineScope()
    var busy by remember(featureId) { mutableStateOf(false) }
    val spec = toggles[featureId]
    val preferences = remember(context, spec) { spec?.let { OwnStorage.preferences(context, it.file) } }
    var checked by remember(preferences, spec) {
        mutableStateOf(spec != null && preferences?.let(spec::value) == true)
    }
    DisposableEffect(preferences, spec) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (spec != null && (key == null || key in spec.observedKeys)) checked = spec.value(prefs)
        }
        preferences?.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences?.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val onToggle: (Boolean) -> Unit = { next ->
        if (spec != null && preferences != null && !busy) {
            if (featureId == FeatureCatalog.LOCAL_PLUGINS) {
                busy = true
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                dev.own.hooks.items.script.ScriptPluginRuntime.setGlobalEnabled(appContext, next).getOrThrow()
                            }
                        }
                        checked = spec.value(preferences)
                        result.exceptionOrNull()?.let { error ->
                            android.widget.Toast.makeText(appContext, "切换失败: ${error.message}", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    } finally { busy = false }
                }
            } else {
                checked = next
                preferences.edit().putBoolean(spec.key, next).apply()
                if (featureId == FeatureCatalog.SCHEDULE) {
                    dev.own.hooks.items.scheduledtask.ScheduledTaskRuntimeCoordinator.reload()
                }
            }
        }
    }
    val hasDetails = FeatureUiPolicy.hasDetails(featureId)
    HomeFeatureRow(
        checked = checked,
        title = provider.title(),
        summary = provider.subtitle(),
        enabled = !busy,
        detailHint = FeatureUiPolicy.detailHint(featureId),
        onOpen = if (hasDetails) onOpen else null,
        onCheckedChange = onToggle
    )
}
