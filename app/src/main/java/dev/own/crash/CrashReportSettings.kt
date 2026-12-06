package dev.own.crash

import android.content.Context
import dev.own.preferences.OwnStorage

object CrashReportSettings {
    const val PREFS_NAME = "Own_crash_report_config"
    const val KEY_ENABLE = "crash_report_enable"
    const val DEFAULT_ENABLE = false

    @JvmStatic
    fun isEnabled(context: Context): Boolean {
        return OwnStorage.preferences(context, PREFS_NAME)
            .getBoolean(KEY_ENABLE, DEFAULT_ENABLE)
    }
}
