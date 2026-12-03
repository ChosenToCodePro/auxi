package com.shine.auxi.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun InteractionPage(
    settingsConfig: SettingsConfig,
    onOpenSubmissionMode: () -> Unit,
    onOpenPagerLockSettings: () -> Unit
) {
    val Settings by settingsConfig.current.collectAsState()
    val SubmissionModeLabel = when (Settings.submissionInteractionMode) {
        SubmissionInteractionMode.DOUBLE_TAP -> "Double Tap"
        SubmissionInteractionMode.SUBMIT_BUTTON -> "Submit Button"
        SubmissionInteractionMode.BOTH -> "Use Both"
    }

    SettingsOptionCard(
        icon = Icons.Outlined.TouchApp,
        title = "Submit action",
        subtitle = SubmissionModeLabel,
        shape = groupedSettingsShape(index = 0, itemCount = 6),
        onClick = onOpenSubmissionMode
    )
    SettingsOptionCard(
        icon = Icons.Outlined.TouchApp,
        title = "Long Press to Lock the pager",
        subtitle = "Hold anywhere to temporarily lock page swipes.",
        shape = groupedSettingsShape(index = 1, itemCount = 6),
        onClick = onOpenPagerLockSettings
    )
    SettingsOptionCard(
        icon = Icons.Outlined.Swipe,
        title = "Horizontal pager",
        subtitle = "Turn on to swipe left and right between problem screens. By default, swipe up and down.",
        shape = groupedSettingsShape(index = 2, itemCount = 6),
        onClick = {
            settingsConfig.update {
                it.copy(HorizontalPagerEnabled = !it.HorizontalPagerEnabled)
            }
        },
        trailingContent = {
            Switch(
                checked = Settings.HorizontalPagerEnabled,
                onCheckedChange = { Enabled ->
                    settingsConfig.update {
                        it.copy(HorizontalPagerEnabled = Enabled)
                    }
                }
            )
        }
    )
    SettingsOptionCard(
        icon = Icons.Outlined.Swipe,
        title = "Pull down to refresh",
        subtitle = "Swipe down to reload the deck in either pager orientation.",
        shape = groupedSettingsShape(index = 3, itemCount = 6),
        onClick = {
            settingsConfig.update {
                it.copy(pullToRefreshEnabled = !it.pullToRefreshEnabled)
            }
        },
        trailingContent = {
            Switch(
                checked = Settings.pullToRefreshEnabled,
                onCheckedChange = { Enabled ->
                    settingsConfig.update { it.copy(pullToRefreshEnabled = Enabled) }
                }
            )
        }
    )
    SettingsOptionCard(
        icon = Icons.Outlined.TouchApp,
        title = "Reduce System Back gesture hitbox over pager",
        subtitle = "Reserve edge swipes for paging while the pager is visible. This only covers 20% of the center to prevent gestures. Developer Limitation.",
        shape = groupedSettingsShape(index = 4, itemCount = 6),
        onClick = {
            settingsConfig.update {
                it.copy(DisablePagerBackGesture = !it.DisablePagerBackGesture)
            }
        },
        trailingContent = {
            Switch(
                checked = Settings.DisablePagerBackGesture,
                onCheckedChange = { Disabled ->
                    settingsConfig.update {
                        it.copy(DisablePagerBackGesture = Disabled)
                    }
                }
            )
        }
    )
    SettingsOptionCard(
        icon = Icons.Outlined.Home,
        title = "Refresh with Home button",
        subtitle = "Refresh the deck when you return to the first page with the Home button.",
        shape = groupedSettingsShape(index = 5, itemCount = 6),
        onClick = {
            settingsConfig.update {
                it.copy(HomeButtonRefreshEnabled = !it.HomeButtonRefreshEnabled)
            }
        },
        trailingContent = {
            Switch(
                checked = Settings.HomeButtonRefreshEnabled,
                onCheckedChange = { Enabled ->
                    settingsConfig.update {
                        it.copy(HomeButtonRefreshEnabled = Enabled)
                    }
                }
            )
        }
    )
}

@Composable
fun PagerLockSettingsPage(settingsConfig: SettingsConfig) {
    val Settings by settingsConfig.current.collectAsState()
    AppearanceSettingRow(
        Icon = Icons.Outlined.TouchApp,
        Title = "Turn on Long Press to Lock Pager",
        Subtitle = "Touch and hold the screen to lock page swipes.",
        OnClick = {
            settingsConfig.update {
                it.copy(longPressPagerLockEnabled = !it.longPressPagerLockEnabled)
            }
        },
        shape = groupedSettingsShape(0, 3)
    ) {
        Switch(
            checked = Settings.longPressPagerLockEnabled,
            onCheckedChange = { Enabled ->
                settingsConfig.update { it.copy(longPressPagerLockEnabled = Enabled) }
            }
        )
    }
    AppearanceSettingRow(
        Icon = Icons.Outlined.TouchApp,
        Title = "Auto Unlock upon doing submit",
        Subtitle = "Turning this off will need you to long press to unlock again.",
        OnClick = if (Settings.longPressPagerLockEnabled) {
            {
                settingsConfig.update {
                    it.copy(autoUnlockPagerOnSubmit = !it.autoUnlockPagerOnSubmit)
                }
            }
        } else null,
        shape = groupedSettingsShape(1, 3)
    ) {
        Switch(
            checked = Settings.autoUnlockPagerOnSubmit,
            enabled = Settings.longPressPagerLockEnabled,
            onCheckedChange = { Enabled ->
                settingsConfig.update { it.copy(autoUnlockPagerOnSubmit = Enabled) }
            }
        )
    }
    AppearanceSettingRow(
        Icon = Icons.Outlined.TouchApp,
        Title = "Auto Lock the Pager",
        Subtitle = "Turning this off will require manual long press to lock the pager.",
        OnClick = if (Settings.longPressPagerLockEnabled) {
            {
                settingsConfig.update { it.copy(autoLockPager = !it.autoLockPager) }
            }
        } else null,
        shape = groupedSettingsShape(2, 3)
    ) {
        Switch(
            checked = Settings.autoLockPager,
            enabled = Settings.longPressPagerLockEnabled,
            onCheckedChange = { enabled ->
                settingsConfig.update { it.copy(autoLockPager = enabled) }
            }
        )
    }
}

@Composable
fun SubmissionModePage(settingsConfig: SettingsConfig) {
    val Settings by settingsConfig.current.collectAsState()
    val Modes = listOf(
        SubmissionInteractionMode.DOUBLE_TAP,
        SubmissionInteractionMode.SUBMIT_BUTTON,
        SubmissionInteractionMode.BOTH
    )
    val Labels = mapOf(
        SubmissionInteractionMode.DOUBLE_TAP to
            ("Double Tap" to "Double tap the screen to submit; hide the Submit button."),
        SubmissionInteractionMode.SUBMIT_BUTTON to
            ("Submit Button" to "Submit using the button below the screen."),
        SubmissionInteractionMode.BOTH to
            ("Use Both" to "Show the Submit button and allow double tap to submit.")
    )
    val ModeIcons = mapOf(
        SubmissionInteractionMode.DOUBLE_TAP to Icons.Default.AdsClick,
        SubmissionInteractionMode.SUBMIT_BUTTON to Icons.Default.SmartButton,
        SubmissionInteractionMode.BOTH to Icons.Default.TouchApp
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Modes.forEachIndexed { Index, Mode ->
            val (Title, Subtitle) = Labels.getValue(Mode)
            AppearanceSettingRow(
                Icon = ModeIcons.getValue(Mode),
                Title = Title,
                Subtitle = Subtitle,
                OnClick = {
                    settingsConfig.update { it.copy(submissionInteractionMode = Mode) }
                },
                shape = groupedSettingsShape(Index, Modes.size)
            ) {
                RadioButton(
                    selected = Settings.submissionInteractionMode == Mode,
                    onClick = {
                        settingsConfig.update { it.copy(submissionInteractionMode = Mode) }
                    }
                )
            }
        }
    }
}
