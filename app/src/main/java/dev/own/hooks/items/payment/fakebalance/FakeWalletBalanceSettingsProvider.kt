package dev.own.hooks.items.payment.fakebalance

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class FakeWalletBalanceSettingsProvider : SimpleFeatureSettingsProvider(
    FakeWalletBalanceFeature.ID,
    "伪造零钱",
    "自定义零钱、零钱通和经营账户显示",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
