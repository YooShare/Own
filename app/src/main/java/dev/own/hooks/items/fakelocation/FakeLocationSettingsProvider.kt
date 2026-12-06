package dev.own.hooks.items.fakelocation

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class FakeLocationSettingsProvider : SimpleFeatureSettingsProvider(
    FakeLocationFeature.ID,
    "虚拟定位",
    "将微信获取到的位置固定为预设经纬度",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
