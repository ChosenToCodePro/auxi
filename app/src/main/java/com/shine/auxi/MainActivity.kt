package com.shine.auxi
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.shine.auxi.screens.ExpressionBlock
import com.shine.auxi.settings.DarkModeSetting
import com.shine.auxi.settings.SettingsConfig
import com.shine.auxi.settings.SettingsOrdination
import com.shine.auxi.ui.theme.AuxiTheme
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            val scope = rememberCoroutineScope()
            val context = LocalContext.current
            val settingsConfig = remember { SettingsConfig(context, scope) }
            val ordination = remember {
                SettingsOrdination(
                    settingsConfig = settingsConfig,
                    scope = scope
                )
            }
            LaunchedEffect(ordination) {
                ordination.start()
            }
            val settings by ordination.activeSettings.collectAsState()
            val useDarkTheme = when (settings.darkMode) {
                DarkModeSetting.SYSTEM -> isSystemInDarkTheme()
                DarkModeSetting.LIGHT -> false
                DarkModeSetting.DARK -> true
            }
            AuxiTheme(
                darkTheme = useDarkTheme,
                dynamicColor = settings.materialYou,
                useSystemFont = settings.useSystemFont
            ) {
                MainAppScreen(settingsConfig)
            }
        }
    }
}
@Preview(
    name = "Light Mode",
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = false, showSystemUi = false
)
@Composable
fun BlockPreview(){
    AuxiTheme{
        ExpressionBlock()
    }
}
