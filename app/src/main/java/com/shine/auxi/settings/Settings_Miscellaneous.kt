package com.shine.auxi.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
@Composable
fun MiscellaneousSettingsPage(
    onOpenOnboarding: () -> Unit
) {
    SettingsOptionCard(
        icon = Icons.Default.Settings,
        title = "Open Onboarding",
        subtitle = "View the welcome screen again",
        shape = groupedSettingsShape(0, 1),
        onClick = onOpenOnboarding
    )
}
