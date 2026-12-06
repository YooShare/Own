package dev.own.hooks.items.profileid

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class ProfileIdSettingsProvider : SimpleFeatureSettingsProvider(
    ProfileIdFeature.ID,
    "资料页显示ID",
    "在好友和群聊资料页显示可复制的微信 ID",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
