package com.shine.auxi.settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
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
            OnClick = { },
            shape = groupedSettingsShape(0, 4)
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
            },
            shape = groupedSettingsShape(1, 4)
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
            Subtitle = "Use dynamic system colors",
            shape = groupedSettingsShape(2, 4)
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
        AppearanceSettingRow(
            Icon = Icons.Default.TextFields,
            Title = "Use system font",
            Subtitle = "Use the default font provided by your device",
            shape = groupedSettingsShape(3, 4)
        ) {
            Switch(
                checked = settings.useSystemFont,
                onCheckedChange = { enabled ->
                    settingsConfig.update {
                        it.copy(useSystemFont = enabled)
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
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    TrailingContent: @Composable () -> Unit = {}
) {
    SettingsOptionCard(
        icon = Icon,
        title = Title,
        subtitle = Subtitle,
        modifier = Modifier,
        shape = shape,
        onClick = OnClick,
        trailingContent = TrailingContent
    )
}
