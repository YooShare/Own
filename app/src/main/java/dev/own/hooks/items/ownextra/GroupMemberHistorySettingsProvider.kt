package dev.own.hooks.items.ownextra

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class GroupMemberHistorySettingsProvider : SimpleFeatureSettingsProvider(
    FEATURE_ID,
    "历史发言记录",
    "在群成员资料页查看历史发言记录",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
) {
    companion object {
        const val FEATURE_ID = "own_group_member_history"
    }
}
