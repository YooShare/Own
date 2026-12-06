package dev.own.hooks.items.scheduledtask

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class ScheduledTaskSettingsProvider : SimpleFeatureSettingsProvider(
    ScheduledTaskFeature.ID,
    "定时任务",
    "按计划执行聊天发送或发布朋友圈，支持多时刻与重复计划",
    FeatureSettingsProvider.CATEGORY_ENHANCE
)
