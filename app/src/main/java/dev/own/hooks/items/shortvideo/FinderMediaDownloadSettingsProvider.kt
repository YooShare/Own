package dev.own.hooks.items.shortvideo

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class FinderMediaDownloadSettingsProvider : SimpleFeatureSettingsProvider(
    FinderMediaDownloadFeature.ID,
    "视频号媒体下载",
    "在视频号分享菜单增加复制链接和下载入口",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
