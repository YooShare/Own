package dev.own.hooks.items.miniprogramvideoad

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class SkipMiniProgramVideoAdsSettingsProvider : SimpleFeatureSettingsProvider(
    SkipMiniProgramVideoAdsFeature.ID,
    "跳过小程序视频广告",
    "自动跳过小程序视频广告",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
