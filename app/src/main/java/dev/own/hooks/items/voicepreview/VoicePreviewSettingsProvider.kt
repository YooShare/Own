package dev.own.hooks.items.voicepreview

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class VoicePreviewSettingsProvider : SimpleFeatureSettingsProvider(
    VoicePreviewFeature.ID,
    "语音消息预览",
    "长按聊天语音查看时长并播放",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
