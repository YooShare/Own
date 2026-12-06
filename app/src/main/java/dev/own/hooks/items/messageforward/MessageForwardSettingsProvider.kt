package dev.own.hooks.items.messageforward

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class MessageForwardSettingsProvider : SimpleFeatureSettingsProvider(
    MessageForwardFeature.ID,
    "转发",
    "从消息、收藏和朋友圈菜单使用转发功能",
    FeatureSettingsProvider.CATEGORY_ENHANCE
)
