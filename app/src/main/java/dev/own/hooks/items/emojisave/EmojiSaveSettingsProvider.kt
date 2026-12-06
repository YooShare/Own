package dev.own.hooks.items.emojisave

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class EmojiSaveSettingsProvider : SimpleFeatureSettingsProvider(
    EmojiSaveFeature.ID,
    "保存表情",
    "长按聊天表情后保存原始文件到本地",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
