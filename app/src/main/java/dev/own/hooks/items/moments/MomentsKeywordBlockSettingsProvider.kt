package dev.own.hooks.items.moments

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class MomentsKeywordBlockSettingsProvider : SimpleFeatureSettingsProvider(
    MomentsKeywordBlockFeature.ID,
    "朋友圈关键词屏蔽",
    "隐藏正文命中关键词的朋友圈",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
