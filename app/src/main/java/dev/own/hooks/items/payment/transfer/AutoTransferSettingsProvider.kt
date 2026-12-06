package dev.own.hooks.items.payment.transfer

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class AutoTransferSettingsProvider : SimpleFeatureSettingsProvider(
    AutoTransferFeature.ID,
    "自动收款",
    "自动领取微信转账",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
