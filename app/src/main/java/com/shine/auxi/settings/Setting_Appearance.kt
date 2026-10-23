package com.shine.auxi.settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
fun AppearancePage(
    settingsConfig: SettingsConfig,
    modifier: Modifier = Modifier
) {
    val settings by settingsConfig.current.collectAsState()
    val darkModeLabel = when (settings.darkMode) {
        DarkModeSetting.SYSTEM -> "System"
        DarkModeSetting.DARK -> "Dark"
        DarkModeSetting.LIGHT -> "Light"
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppearanceSettingRow(
            Icon = Icons.Default.Palette,
            Title = "Theme",
            Subtitle = settings.auxiTheme,
            OnClick = { }
        ) {
            Text(
                text = "›",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AppearanceSettingRow(
            Icon = Icons.Default.DarkMode,
            Title = "Dark mode",
            Subtitle = darkModeLabel,
            OnClick = {
                settingsConfig.update {
                    val nextMode = when (it.darkMode) {
                        DarkModeSetting.SYSTEM -> DarkModeSetting.DARK
                        DarkModeSetting.DARK -> DarkModeSetting.LIGHT
                        DarkModeSetting.LIGHT -> DarkModeSetting.SYSTEM
                    }
                    it.copy(darkMode = nextMode)
                }
            }
        ) {
            Text(
                text = "›",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AppearanceSettingRow(
            Icon = Icons.Default.Wallpaper,
            Title = "Material You",
            Subtitle = "Use dynamic system colors"
        ) {
            Switch(
                checked = settings.materialYou,
                onCheckedChange = { enabled ->
                    settingsConfig.update {
                        it.copy(materialYou = enabled)
                    }
                }
            )
        }
    }
}
@Composable
fun AppearanceSettingRow(
    Icon: ImageVector,
    Title: String,
    Subtitle: String,
    OnClick: (() -> Unit)? = null,
    TrailingContent: @Composable () -> Unit = {}
) {
    SettingsOptionCard(
        icon = Icon,
        title = Title,
        subtitle = Subtitle,
        modifier = Modifier,
        onClick = OnClick,
        trailingContent = TrailingContent
    )
}
