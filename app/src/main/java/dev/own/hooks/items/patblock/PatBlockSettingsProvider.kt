package dev.own.hooks.items.patblock

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class PatBlockSettingsProvider : SimpleFeatureSettingsProvider(
    PatBlockFeature.ID,
    "禁止拍一拍",
    "双击聊天头像时不发送拍一拍",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
