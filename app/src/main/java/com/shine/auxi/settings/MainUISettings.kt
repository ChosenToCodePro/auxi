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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.SecCont

data class MainSettingItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String
)
object SettingsItems {
    const val HOME = "settings_home"
    const val APPEARANCE = "settings_appearance"
    const val ACCESSIBILITY = "settings_accessibility"
    val main = listOf(
        MainSettingItem(
            title = "Appearance",
            subtitle = "Theme, colors, and display",
            icon = Icons.Default.Palette,
            route = APPEARANCE
        ),
        MainSettingItem(
            title = "Accessibility",
            subtitle = "Adjust Motion",
            icon = Icons.Default.AccessibilityNew,
            route = ACCESSIBILITY
        )
    )
}
@Composable
fun MainSettingsUI(
    settingsConfig: SettingsConfig,
    onClose: () -> Unit,
    onHomeChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
){
    val reduceMotion = LocalReduceMotion.current
    val navController = rememberNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    LaunchedEffect(currentRoute) {
        if (currentRoute != null) {
            onHomeChanged(currentRoute == SettingsItems.HOME)
        }
    }
    NavHost(
        navController = navController,
        startDestination = SettingsItems.HOME,
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .windowInsetsPadding(WindowInsets.safeDrawing),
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
                SettingsItems.main.forEachIndexed { index, item ->
                    SettingsOptionCard(
                        icon = item.icon,
                        title = item.title,
                        subtitle = item.subtitle,
                        shape = groupedSettingsShape(index, SettingsItems.main.size),
                        onClick = {
                            navController.navigate(item.route)
                        }
                    )
                }
            }
        }
        composable(SettingsItems.APPEARANCE) {
            SettingsPageLayout(
                title = "Appearance",
                onBack = { navController.popBackStack() }
            ) {
                AppearancePage(settingsConfig = settingsConfig)
            }
        }
        composable(SettingsItems.ACCESSIBILITY) {
            SettingsPageLayout(
                title = "Accessibility",
                onBack = { navController.popBackStack() }
            ) {
                AccessibilityPage(
                    settingsConfig = settingsConfig
                )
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
    trailingContent: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = "Open $title",
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 4.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = shape
            ),
        shape = shape,
        color = Color.Transparent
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
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .padding(horizontal = 24.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Go back",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(100.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(32.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}