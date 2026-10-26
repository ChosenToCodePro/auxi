package com.shine.auxi.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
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
        icon = Icons.Outlined.AccessibilityNew,
        title = "Reduce motion",
        subtitle = "Reduce animated movement and transitions throughout Auxiliary.",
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
