package dev.own.hooks.items.hometextcolor

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class HomeTextColorSettingsProvider : SimpleFeatureSettingsProvider(
    HomeTextColorFeature.ID,
    "首页文字颜色",
    "自定义微信首页四个页签的标题和副标题颜色",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
