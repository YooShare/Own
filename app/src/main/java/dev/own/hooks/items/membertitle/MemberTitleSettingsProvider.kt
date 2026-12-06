package dev.own.hooks.items.membertitle

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class MemberTitleSettingsProvider : SimpleFeatureSettingsProvider(
    MemberTitleFeature.ID,
    "群员头衔",
    "在群聊昵称左侧显示群主、管理员、群员或自定义头衔",
    FeatureSettingsProvider.CATEGORY_ENTERTAINMENT
)
