package dev.own.hooks.items.moments

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class MomentsAutoRefreshSettingsProvider : SimpleFeatureSettingsProvider(
    MomentsAutoRefreshFeature.ID,
    "朋友圈自动刷新",
    "按设定间隔获取新的朋友圈内容",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
