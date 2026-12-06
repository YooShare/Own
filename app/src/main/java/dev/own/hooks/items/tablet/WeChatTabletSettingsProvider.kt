package dev.own.hooks.items.tablet

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class WeChatTabletSettingsProvider : SimpleFeatureSettingsProvider(
    WeChatTabletFeature.ID,
    "平板模式",
    "伪装平板登录微信",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
