package dev.own.hooks.items.miniprogrambaselib

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class FakeMiniProgramBaseLibSettingsProvider : SimpleFeatureSettingsProvider(
    FakeMiniProgramBaseLibFeature.ID,
    "兼容低版本小程序",
    "伪装启动基础库版本并阻止官方升级页",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
