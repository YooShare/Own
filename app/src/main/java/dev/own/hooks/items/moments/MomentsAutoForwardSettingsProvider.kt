package dev.own.hooks.items.moments

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class MomentsAutoForwardSettingsProvider : SimpleFeatureSettingsProvider(
    MomentsAutoForwardFeature.ID,
    "朋友圈自动转发",
    "按好友和内容规则静默转发朋友圈",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
