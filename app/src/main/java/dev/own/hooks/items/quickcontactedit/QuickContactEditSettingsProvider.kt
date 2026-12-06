package dev.own.hooks.items.quickcontactedit

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class QuickContactEditSettingsProvider : SimpleFeatureSettingsProvider(
    QuickContactEditFeature.ID,
    "快捷设置备注和标签",
    "长按好友或群聊会话、好友朋友圈头像快速修改备注和标签",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
