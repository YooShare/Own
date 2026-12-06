package dev.own.hooks.items.quickread

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class QuickMarkReadSettingsProvider : SimpleFeatureSettingsProvider(
    QuickMarkReadFeature.ID,
    "快捷已读",
    "拖拽未读角标或加号菜单一键已读",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
