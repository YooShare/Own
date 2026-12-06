package dev.own.ui.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.own.ui.SettingsActionButton
import dev.own.ui.SettingsSwitchRow
import dev.own.ui.settingsSurface

/** Source-compatible entry points for retained feature pages; design lives in dev.own.ui. */
@Composable
internal fun Modifier.ownGlassSurface(radius: Dp = 20.dp, frosted: Boolean = false, accent: Boolean = false): Modifier =
    settingsSurface(accent = accent, radius = radius)

@Composable
internal fun OwnGlassSwitchRow(checked: Boolean, title: String, summary: String, enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit) = SettingsSwitchRow(checked, title, summary, enabled, onCheckedChange)

@Composable
internal fun OwnGlassActionButton(text: String, modifier: Modifier, filled: Boolean, onClick: () -> Unit) =
    SettingsActionButton(text, modifier, filled, onClick)
