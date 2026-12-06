package dev.own.hooks.items.quoteclear

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class QuoteDeleteClearSettingsProvider : SimpleFeatureSettingsProvider(
    QuoteDeleteClearFeature.ID,
    "删除键清引用",
    "输入框为空时按删除键取消引用消息",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
