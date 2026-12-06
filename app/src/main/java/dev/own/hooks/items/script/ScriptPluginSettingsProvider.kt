package dev.own.hooks.items.script

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class ScriptPluginSettingsProvider : SimpleFeatureSettingsProvider(
    ScriptPluginFeature.ID,
    "本地插件",
    "导入、启停、编辑与管理本地脚本",
    FeatureSettingsProvider.CATEGORY_ENHANCE
)
