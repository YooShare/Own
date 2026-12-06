package dev.own.hooks.items.grouplabel

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class QuickGroupChatLabelSettingsProvider : SimpleFeatureSettingsProvider(
    QuickGroupChatLabelFeature.ID,
    "快捷设置群聊标签",
    "长按群聊会话快速设置模块群聊标签",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
