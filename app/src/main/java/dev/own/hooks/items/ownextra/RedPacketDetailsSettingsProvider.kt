package dev.own.hooks.items.ownextra

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class RedPacketDetailsSettingsProvider : SimpleFeatureSettingsProvider(
    FEATURE_ID,
    "红包显示详情",
    "红包详情页显示金额、个数和领取时间",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
) {
    companion object {
        const val FEATURE_ID = "own_red_packet_details"
    }
}
