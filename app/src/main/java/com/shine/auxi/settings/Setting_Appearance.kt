package com.shine.auxi.settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.shine.auxi.ui.theme.OnSurfaceVariantColor
@Composable
fun AppearancePage(
    settingsConfig: SettingsConfig,
    onOpenDarkMode: () -> Unit,
    onOpenTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by settingsConfig.current.collectAsState()
    val DarkModeLabel = when (settings.darkMode) {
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
            Subtitle = if (settings.auxiTheme == "MaterialDesign") "Default" else settings.auxiTheme,
            OnClick = onOpenTheme,
            shape = groupedSettingsShape(0, 4)
        ) {
            Text(
                text = "›",
                style = MaterialTheme.typography.headlineSmall,
                color = OnSurfaceVariantColor
            )
        }
        AppearanceSettingRow(
            Icon = Icons.Default.DarkMode,
            Title = "Dark mode",
            Subtitle = DarkModeLabel,
            OnClick = onOpenDarkMode,
            shape = groupedSettingsShape(1, 4)
        ) {
            Text(
                text = "›",
                style = MaterialTheme.typography.headlineSmall,
                color = OnSurfaceVariantColor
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
fun DarkModePage(settingsConfig: SettingsConfig) {
    val Settings by settingsConfig.current.collectAsState()
    val Modes = listOf(
        DarkModeSetting.DARK,
        DarkModeSetting.LIGHT,
        DarkModeSetting.SYSTEM
    )
    val Labels = mapOf(
        DarkModeSetting.DARK to ("Dark" to "Use a dark appearance"),
        DarkModeSetting.LIGHT to ("Light" to "Use a light appearance"),
        DarkModeSetting.SYSTEM to ("System" to "Follow your device setting")
    )
    val ModeIcons = mapOf(
        DarkModeSetting.DARK to Icons.Default.DarkMode,
        DarkModeSetting.LIGHT to Icons.Default.LightMode,
        DarkModeSetting.SYSTEM to Icons.Default.SettingsBrightness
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
                    settingsConfig.update { it.copy(darkMode = Mode) }
                },
                shape = groupedSettingsShape(Index, Modes.size)
            ) {
                RadioButton(
                    selected = Settings.darkMode == Mode,
                    onClick = {
                        settingsConfig.update { it.copy(darkMode = Mode) }
                    }
                )
            }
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
