package dev.own.hooks.items.autooriginal

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class AutoOriginalImageSettingsProvider : SimpleFeatureSettingsProvider(
    AutoOriginalImageFeature.ID,
    "自动勾选原图",
    "发送聊天图片时自动勾选原图",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
