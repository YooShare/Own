package dev.own.hooks.items.moments

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class MomentsContactFilterSettingsProvider : SimpleFeatureSettingsProvider(
    MomentsContactFilterFeature.ID,
    "朋友圈过滤",
    "按好友范围过滤朋友圈内容",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
