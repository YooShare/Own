package dev.own.hooks.items.autooriginal

import android.content.Context
import dev.own.preferences.OwnStorage

object AutoOriginalImageSettings {
    const val PREFS_NAME = "Own_auto_original_image_config"
    const val KEY_ENABLE = "auto_original_image_enable"
    const val DEFAULT_ENABLE = false

    fun preferences(context: Context) = OwnStorage.preferences(context, PREFS_NAME)
}
