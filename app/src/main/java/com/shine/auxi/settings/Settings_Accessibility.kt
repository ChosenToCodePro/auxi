package com.shine.auxi.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
@Composable
fun AccessibilityPage(
    settingsConfig: SettingsConfig
) {
    val settings by settingsConfig.current.collectAsState()
    SettingsOptionCard(
        icon = Icons.Outlined.Audiotrack,
        title = "Sound",
        subtitle = "Play sounds provided by the active theme.",
        shape = groupedSettingsShape(0, 3),
        onClick = {
            settingsConfig.update {
                it.copy(soundEnabled = !it.soundEnabled)
            }
        },
        trailingContent = {
            Switch(
                checked = settings.soundEnabled,
                onCheckedChange = { enabled ->
                    settingsConfig.update {
                        it.copy(soundEnabled = enabled)
                    }
                }
            )
        }
    )
    SettingsOptionCard(
        icon = Icons.Outlined.Vibration,
        title = "Vibration",
        subtitle = "Use haptic feedback while interacting with number wheels.",
        shape = groupedSettingsShape(1, 3),
        onClick = {
            settingsConfig.update {
                it.copy(vibrationEnabled = !it.vibrationEnabled)
            }
        },
        trailingContent = {
            Switch(
                checked = settings.vibrationEnabled,
                onCheckedChange = { enabled ->
                    settingsConfig.update {
                        it.copy(vibrationEnabled = enabled)
                    }
                }
            )
        }
    )
    SettingsOptionCard(
        icon = Icons.Outlined.AccessibilityNew,
        title = "Reduce motion",
        subtitle = "Reduce animated movement and transitions throughout Auxiliary.",
        shape = groupedSettingsShape(2, 3),
        onClick = {
            settingsConfig.update {
                it.copy(reduceMotion = !it.reduceMotion)
            }
        },
        trailingContent = {
            Switch(
                checked = settings.reduceMotion,
                onCheckedChange = { enabled ->
                    settingsConfig.update {
                        it.copy(reduceMotion = enabled)
                    }
                }
            )
        }
    )
}
