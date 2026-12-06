package dev.own.hooks.items.protobuf

import dev.own.ui.FeatureSettingsProvider
import dev.own.ui.SimpleFeatureSettingsProvider

class ProtobufPacketSettingsProvider : SimpleFeatureSettingsProvider(
    ProtobufPacketFeature.ID,
    "Protobuf",
    "抓包和自定义发包",
    FeatureSettingsProvider.CATEGORY_ENTERTAINMENT
)
