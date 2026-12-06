package dev.own.hooks.items.legacychatinput

import android.content.Context
import android.content.SharedPreferences
import dev.own.preferences.OwnStorage

object LegacyChatInputSettings {
    const val PREFS_NAME = "Own_legacy_chat_input_config"
    const val KEY_ENABLE = "legacy_chat_input_enable"
    const val DEFAULT_ENABLE = false

    fun preferences(context: Context): SharedPreferences =
        OwnStorage.preferences(context, PREFS_NAME)
}
