package dev.own.hooks.items.realtail

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class RealNameTailSettingsProvider : SimpleFeatureSettingsProvider(
    RealNameTailFeature.ID,
    "实名尾字",
    "群聊里自动补查并显示实名尾字",
    FeatureSettingsProvider.CATEGORY_ENTERTAINMENT
)
