package com.shine.auxi
import android.content.res.Configuration
import android.content.pm.ActivityInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.remote.NetworkStatus
import com.shine.auxi.screens.TargetScreenM
import com.shine.auxi.settings.DarkModeSetting
import com.shine.auxi.settings.SettingsConfig
import com.shine.auxi.settings.SettingsOrdination
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinRegistry
import com.shine.auxi.skins.SkinSoundEngine
import com.shine.auxi.ui.theme.AuxiTheme
import com.shine.auxi.ui.theme.auxiTypography
import com.shine.auxi.vertarc.MainAppScreen
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = if (
            resources.configuration.smallestScreenWidthDp >= 600
        ) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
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
        window.isNavigationBarContrastEnforced = true
        setContent {
            DisposableEffect(Unit) {
                val connectivity = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
                NetworkStatus.refresh(this@MainActivity)
                val callback = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        NetworkStatus.refresh(this@MainActivity)
                    }
                    override fun onLost(network: Network) {
                        NetworkStatus.refresh(this@MainActivity)
                    }
                    override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                        NetworkStatus.update(capabilities)
                    }
                }
                connectivity.registerDefaultNetworkCallback(callback)
                onDispose { runCatching { connectivity.unregisterNetworkCallback(callback) } }
            }
            val scope = rememberCoroutineScope()
            val context = LocalContext.current
            val settingsConfig = remember { SettingsConfig(context, scope) }
            val ordination = remember {
                SettingsOrdination(
                    settingsConfig = settingsConfig,
                    scope = scope
                )
            }
            LaunchedEffect(ordination) { ordination.start() }
            val settings by ordination.activeSettings.collectAsState()
            val activeSkin = remember(settings.auxiTheme) { SkinRegistry.resolve(settings.auxiTheme) }
            val soundEngine = remember(activeSkin) {
                SkinSoundEngine(activeSkin, context)
            }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(soundEngine, lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> soundEngine.setForeground(true)
                        Lifecycle.Event.ON_STOP -> soundEngine.setForeground(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                soundEngine.setForeground(
                    lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                )
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    soundEngine.release()
                }
            }
            SideEffect { soundEngine.setEnabled(settings.soundEnabled) }
            val useDarkTheme = when (settings.darkMode) {
                DarkModeSetting.SYSTEM -> isSystemInDarkTheme()
                DarkModeSetting.LIGHT -> false
                DarkModeSetting.DARK -> true
            }
            AuxiTheme(
                darkTheme = useDarkTheme,
                dynamicColor = settings.materialYou,
                useSystemFont = settings.useSystemFont,
                typography = activeSkin.typography(auxiTypography(settings.useSystemFont)),
                fontScaleMultiplier = activeSkin.fontScaleMultiplier
            ) {
                CompositionLocalProvider(
                    LocalAuxiSkin provides activeSkin,
                    LocalSoundProfilePlayer provides soundEngine::play
                ) {
                    MainAppScreen(settingsConfig)
                }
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
        val Profile = remember { TargetScreenM(ShowLavaLamp = false) }
        val Prepared = remember(Profile) {
            Profile.prepareTargetScreenMAssessment(id = 0L)
        }
        val Session = remember(Prepared) { AssessmentSession(Prepared) }
        Profile.Content(
            Prepared = Prepared,
            Session = Session,
            onEarnPoints = { _, _ -> }
        )
    }
}
