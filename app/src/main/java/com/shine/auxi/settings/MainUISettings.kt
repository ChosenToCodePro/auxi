package com.shine.auxi.settings
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shine.auxi.DevPlayGroundSettings
import com.shine.auxi.SoundProfiles
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinIconButtonColors
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.OnSecondaryContainerColor
import com.shine.auxi.ui.theme.OnSurfaceColor
import com.shine.auxi.ui.theme.OnSurfaceVariantColor
import com.shine.auxi.ui.theme.OutlineColor
import com.shine.auxi.ui.theme.SecCont
import com.shine.auxi.ui.theme.TextColor

data class MainSettingItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String
)
object SettingsItems {
    const val HOME = "settings_home"
    const val APPEARANCE = "settings_appearance"
    const val DARK_MODE = "settings_dark_mode"
    const val THEME = "settings_theme"
    const val INTERACTION = "settings_interaction"
    const val SUBMISSION_MODE = "settings_submission_mode"
    const val PAGER_LOCK = "settings_pager_lock"
    const val ACCESSIBILITY = "settings_accessibility"
    const val DEVELOPER = "settings_developer"
    const val MISCELLANEOUS = "settings_miscellaneous"
    const val ABOUT = "settings_about_auxiliary"
    val main = listOf(
        MainSettingItem(
            title = "Appearance",
            subtitle = "Theme, colors, and display",
            icon = Icons.Default.Palette,
            route = APPEARANCE
        ),
        MainSettingItem(
            title = "Interaction",
            subtitle = "Choose how to move through screens",
            icon = Icons.Outlined.TouchApp,
            route = INTERACTION
        ),
        MainSettingItem(
            title = "Accessibility",
            subtitle = "Adjust Motion",
            icon = Icons.Outlined.AccessibilityNew,
            route = ACCESSIBILITY
        ),
        MainSettingItem(
            title = "Developer Settings",
            subtitle = "Tools for testing screens",
            icon = Icons.Default.Code,
            route = DEVELOPER
        ),
        MainSettingItem(
            title = "Miscellaneous",
            subtitle = "Onboarding and other options",
            icon = Icons.Outlined.Settings,
            route = MISCELLANEOUS
        ),
        MainSettingItem(
            title = "About Auxiliary",
            subtitle = "About this app",
            icon = Icons.Default.Settings,
            route = ABOUT
        )
    )
}
@Composable
fun MainSettingsUI(
    settingsConfig: SettingsConfig,
    onClose: () -> Unit,
    onHomeChanged: (Boolean) -> Unit,
    developerOptionsRevealed: Boolean,
    onRevealDeveloperOptions: () -> Unit,
    isDemoMode: Boolean,
    onDemoModeChange: (Boolean) -> Unit,
    onOpenOnboarding: () -> Unit,
    modifier: Modifier = Modifier
){
    val settings by settingsConfig.current.collectAsState()
    val reduceMotion = LocalReduceMotion.current
    val navController = rememberNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    BoxWithConstraints(
        modifier = modifier.fillMaxSize().background(BackgroundColor)
    ) {
    val tabletLandscape = maxWidth >= 600.dp && maxWidth > maxHeight
    fun backFromSettingsPage() {
        if (tabletLandscape && navController.previousBackStackEntry == null) {
            onClose()
        } else {
            navController.popBackStack()
        }
    }
    LaunchedEffect(currentRoute, tabletLandscape) {
        if (currentRoute != null) {
            onHomeChanged(
                if (tabletLandscape) {
                    currentRoute !in setOf(
                        SettingsItems.THEME,
                        SettingsItems.DARK_MODE,
                        SettingsItems.SUBMISSION_MODE,
                        SettingsItems.PAGER_LOCK
                    )
                } else currentRoute == SettingsItems.HOME
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (tabletLandscape) {
            val visibleItems = SettingsItems.main.filter { item ->
                item.route != SettingsItems.DEVELOPER || developerOptionsRevealed
            }
            val selectedSection = when (currentRoute) {
                SettingsItems.THEME, SettingsItems.DARK_MODE -> SettingsItems.APPEARANCE
                SettingsItems.SUBMISSION_MODE, SettingsItems.PAGER_LOCK -> SettingsItems.INTERACTION
                else -> currentRoute
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OnSurfaceColor,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                visibleItems.forEachIndexed { index, item ->
                    val isSelected = selectedSection == item.route
                    val openItem = {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.startDestinationId) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                    if (item.route == SettingsItems.ABOUT) {
                        AboutAuxiliaryEntry(
                            shape = groupedSettingsShape(index, visibleItems.size),
                            selected = isSelected,
                            onClick = openItem
                        )
                    } else {
                        SettingsOptionCard(
                            icon = item.icon,
                            title = item.title,
                            subtitle = item.subtitle,
                            shape = groupedSettingsShape(index, visibleItems.size),
                            selected = isSelected,
                            onClick = openItem
                        )
                    }
                }
            }
        }
        NavHost(
        navController = navController,
        startDestination = if (tabletLandscape) SettingsItems.ACCESSIBILITY else SettingsItems.HOME,
        modifier = Modifier
            .weight(if (tabletLandscape) 2f else 1f)
            .fillMaxSize(),
        enterTransition = {
            slideInHorizontally(
                animationSpec = tween(
                    durationMillis = motionDuration(350, reduceMotion),
                    easing = motionEasing(reduceMotion)
                ),
                initialOffsetX = { it }
            ) + fadeIn(animationSpec = tween(
                durationMillis = motionDuration(200, reduceMotion),
                easing = motionEasing(reduceMotion)
            ))
        },
        exitTransition = {
            slideOutHorizontally(
                animationSpec = tween(
                    durationMillis = motionDuration(350, reduceMotion),
                    easing = motionEasing(reduceMotion)
                ),
                targetOffsetX = { -it / 3 }
            ) + fadeOut(animationSpec = tween(
                durationMillis = motionDuration(200, reduceMotion),
                easing = motionEasing(reduceMotion)
            ))
        },
        popEnterTransition = {
            slideInHorizontally(
                animationSpec = tween(
                    durationMillis = motionDuration(350, reduceMotion),
                    easing = motionEasing(reduceMotion)
                ),
                initialOffsetX = { -it / 3 }
            ) + fadeIn(animationSpec = tween(
                durationMillis = motionDuration(200, reduceMotion),
                easing = motionEasing(reduceMotion)
            ))
        },
        popExitTransition = {
            slideOutHorizontally(
                animationSpec = tween(
                    durationMillis = motionDuration(350, reduceMotion),
                    easing = motionEasing(reduceMotion)
                ),
                targetOffsetX = { it }
            ) + fadeOut(animationSpec = tween(
                durationMillis = motionDuration(200, reduceMotion),
                easing = motionEasing(reduceMotion)
            ))
        },
        predictivePopEnterTransition = { _ ->
            slideInHorizontally(
                animationSpec = tween(
                    durationMillis = motionDuration(350, reduceMotion),
                    easing = motionEasing(reduceMotion)
                ),
                initialOffsetX = { -it / 3 }
            ) + fadeIn(animationSpec = tween(
                durationMillis = motionDuration(200, reduceMotion),
                easing = motionEasing(reduceMotion)
            ))
        },
        predictivePopExitTransition = { _ ->
            slideOutHorizontally(
                animationSpec = tween(
                    durationMillis = motionDuration(350, reduceMotion),
                    easing = motionEasing(reduceMotion)
                ),
                targetOffsetX = { it }
            ) + fadeOut(animationSpec = tween(
                durationMillis = motionDuration(200, reduceMotion),
                easing = motionEasing(reduceMotion)
            ))
        }
    ) {
        composable(SettingsItems.HOME) {
            SettingsPageLayout(
                title = "Auxiliary Settings",
                onBack = onClose
            ) {
                val visibleItems = SettingsItems.main.filter { item ->
                    item.route != SettingsItems.DEVELOPER || developerOptionsRevealed
                }
                visibleItems.forEachIndexed { index, item ->
                    val openItem = { navController.navigate(item.route) }
                    if (item.route == SettingsItems.ABOUT) {
                        AboutAuxiliaryEntry(
                            shape = groupedSettingsShape(index, visibleItems.size),
                            onClick = openItem
                        )
                    } else {
                        SettingsOptionCard(
                            icon = item.icon,
                            title = item.title,
                            subtitle = item.subtitle,
                            shape = groupedSettingsShape(index, visibleItems.size),
                            onClick = openItem
                        )
                    }
                }
            }
        }
        composable(SettingsItems.ABOUT) {
            SettingsPageLayout(
                title = "About Auxiliary",
                onBack = { backFromSettingsPage() }
            ) {
                AboutAuxiliaryPage(
                    developerOptionsRevealed = developerOptionsRevealed,
                    onRevealDeveloperOptions = onRevealDeveloperOptions
                )
            }
        }
        composable(SettingsItems.APPEARANCE) {
            SettingsPageLayout(
                title = "Appearance",
                onBack = { backFromSettingsPage() }
            ) {
                AppearancePage(
                    settingsConfig = settingsConfig,
                    onOpenDarkMode = { navController.navigate(SettingsItems.DARK_MODE) },
                    onOpenTheme = { navController.navigate(SettingsItems.THEME) }
                )
            }
        }
        composable(SettingsItems.THEME) {
            SettingsPageLayout(
                title = "Theme",
                onBack = { backFromSettingsPage() }
            ) {
                ThemeSettingsPage(settingsConfig)
            }
        }
        composable(SettingsItems.DARK_MODE) {
            SettingsPageLayout(
                title = "Dark Mode",
                onBack = { backFromSettingsPage() }
            ) {
                DarkModePage(settingsConfig)
            }
        }
        composable(SettingsItems.ACCESSIBILITY) {
            SettingsPageLayout(
                title = "Accessibility",
                onBack = { backFromSettingsPage() }
            ) {
                AccessibilityPage(
                    settingsConfig = settingsConfig
                )
            }
        }
        composable(SettingsItems.INTERACTION) {
            SettingsPageLayout(
                title = "Interaction",
                onBack = { backFromSettingsPage() }
            ) {
                InteractionPage(
                    settingsConfig = settingsConfig,
                    onOpenSubmissionMode = {
                        navController.navigate(SettingsItems.SUBMISSION_MODE)
                    },
                    onOpenPagerLockSettings = {
                        navController.navigate(SettingsItems.PAGER_LOCK)
                    }
                )
            }
        }
        composable(SettingsItems.PAGER_LOCK) {
            SettingsPageLayout(
                title = "Long Press to Lock the pager",
                onBack = { backFromSettingsPage() }
            ) {
                PagerLockSettingsPage(settingsConfig = settingsConfig)
            }
        }
        composable(SettingsItems.SUBMISSION_MODE) {
            SettingsPageLayout(
                title = "Submit Action",
                onBack = { backFromSettingsPage() }
            ) {
                SubmissionModePage(settingsConfig = settingsConfig)
            }
        }
        composable(SettingsItems.DEVELOPER) {
            SettingsPageLayout(
                title = "Developer Settings",
                onBack = { backFromSettingsPage() }
            ) {
                DevPlayGroundSettings(
                    isDemoMode = isDemoMode,
                    onDemoModeChange = onDemoModeChange,
                    onboardingEveryRestart = settings.onboardingEveryRestart,
                    onOnboardingEveryRestartChange = { Enabled ->
                        settingsConfig.update { it.copy(onboardingEveryRestart = Enabled) }
                    },
                    toggleFormatInstead = settings.averageToggleFormatInstead,
                    onToggleFormatInsteadChange = { Enabled ->
                        settingsConfig.update { it.copy(averageToggleFormatInstead = Enabled) }
                    },
                    disableLogin = settings.disableLogin,
                    onDisableLoginChange = { Enabled ->
                        settingsConfig.update { it.copy(disableLogin = Enabled) }
                    }
                )
            }
        }
        composable(SettingsItems.MISCELLANEOUS) {
            SettingsPageLayout(
                title = "Miscellaneous",
                onBack = { backFromSettingsPage() }
            ) {
                MiscellaneousSettingsPage(
                    onOpenOnboarding = onOpenOnboarding
                )
            }
        }
    }
    }
}
}
@Composable
fun SettingsOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = "Open $title",
            modifier = Modifier.size(16.dp),
            tint = OnSurfaceVariantColor
        )
    }
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 4.dp,
                color = OutlineColor.copy(alpha = 0.5f),
                shape = shape
            ),
        shape = shape,
        color = if (selected) Color.Black.copy(alpha = 0.10f) else Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SecCont),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = OnSecondaryContainerColor
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextColor
                )
            }
            trailingContent()
        }
    }
}
fun groupedSettingsShape(index: Int, itemCount: Int): RoundedCornerShape {
    val firstOrLastRadius = 18.dp
    val innerRadius = 8.dp
    return when {
        itemCount <= 1 -> RoundedCornerShape(firstOrLastRadius)
        index <= 0 -> RoundedCornerShape(
            topStart = firstOrLastRadius,
            topEnd = firstOrLastRadius,
            bottomStart = innerRadius,
            bottomEnd = innerRadius
        )
        index >= itemCount - 1 -> RoundedCornerShape(
            topStart = innerRadius,
            topEnd = innerRadius,
            bottomStart = firstOrLastRadius,
            bottomEnd = firstOrLastRadius
        )
        else -> RoundedCornerShape(innerRadius)
    }
}
@Composable
fun SettingsPageLayout(
    title: String,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val playSoundProfile = LocalSoundProfilePlayer.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        IconButton(
            colors = SkinIconButtonColors(filled = false),
            onClick = { playSoundProfile(SoundProfiles.BUTTON); onBack() },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Go back",
                tint = OnSurfaceColor
            )
        }
        Spacer(modifier = Modifier.height(100.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = OnSurfaceColor
        )
        Spacer(modifier = Modifier.height(32.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}
