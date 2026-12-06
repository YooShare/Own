package dev.own.hooks.items.messageaffix

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class MessageAffixSettingsProvider : SimpleFeatureSettingsProvider(
    MessageAffixFeature.ID,
    "发送文本格式",
    "自定义聊天文字消息的发送格式",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
