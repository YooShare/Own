package dev.own.hooks.items.script

import dev.own.media.AudioTransformBridge

class ScriptAudioBridge internal constructor(
    bridge: ScriptPluginBridge
) : AudioTransformBridge({ message -> bridge.log(message) })
