package dev.own.feature.antirecall

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class AntiRecallSettingsProvider : SimpleFeatureSettingsProvider(
    AntiRecallFeature.ID,
    "防撤回",
    "保留被撤回的消息",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
