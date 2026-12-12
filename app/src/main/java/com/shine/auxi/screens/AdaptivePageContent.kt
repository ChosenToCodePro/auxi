package com.shine.auxi.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Window space available to the current screen, rather than the physical device category. */
enum class AdaptiveWindowSizeClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

/** Intended scope for a screen or a screen-specific change. */
enum class AdaptiveContentProfile {
    PhonesOnly,
    TabletLandscape,
    TabletPortrait,
    Universal,
    ThemeOnly,
    RegardlessTheme
}

data class AdaptiveWindowProfile(
    val widthSizeClass: AdaptiveWindowSizeClass,
    val heightSizeClass: AdaptiveWindowSizeClass,
    val width: Dp,
    val height: Dp
) {
    /** True when there is room to consider a large-screen layout. */
    val isLargeScreen: Boolean
        get() = widthSizeClass != AdaptiveWindowSizeClass.COMPACT

    val isTabletLandscape: Boolean
        get() = widthSizeClass != AdaptiveWindowSizeClass.COMPACT && width > height

    val isTabletPortrait: Boolean
        get() = widthSizeClass != AdaptiveWindowSizeClass.COMPACT && width <= height

    /** Whether a screen/change profile applies to this available window. */
    fun supports(profile: AdaptiveContentProfile): Boolean = when (profile) {
        AdaptiveContentProfile.PhonesOnly -> widthSizeClass == AdaptiveWindowSizeClass.COMPACT
        AdaptiveContentProfile.TabletLandscape -> isTabletLandscape
        AdaptiveContentProfile.TabletPortrait -> isTabletPortrait
        AdaptiveContentProfile.Universal,
        AdaptiveContentProfile.ThemeOnly,
        AdaptiveContentProfile.RegardlessTheme -> true
    }
}

val LocalAdaptiveWindowProfile = staticCompositionLocalOf {
    AdaptiveWindowProfile(
        widthSizeClass = AdaptiveWindowSizeClass.COMPACT,
        heightSizeClass = AdaptiveWindowSizeClass.COMPACT,
        width = 0.dp,
        height = 0.dp
    )
}

val LocalRightHandedLayout = staticCompositionLocalOf { true }

@Composable
fun HandednessSwapLayout(
    modifier: Modifier = Modifier,
    rightHanded: Boolean,
    content: @Composable (Boolean) -> Unit
) {
    AnimatedContent(
        targetState = rightHanded,
        modifier = modifier,
        transitionSpec = {
            val enteringFrom = if (targetState) -1 else 1
            val leavingTo = -enteringFrom
            slideInHorizontally(tween(300)) { it * enteringFrom / 5 } + fadeIn(tween(240)) togetherWith
                slideOutHorizontally(tween(300)) { it * leavingTo / 5 } + fadeOut(tween(180))
        },
        label = "handednessLayoutSwap"
    ) { state -> content(state) }
}

@Composable
fun AdaptiveTitleStyle(): TextStyle {
    val profile = LocalAdaptiveWindowProfile.current
    return when {
        profile.widthSizeClass == AdaptiveWindowSizeClass.COMPACT && profile.height > profile.width ->
            MaterialTheme.typography.headlineMedium
        profile.isTabletPortrait -> MaterialTheme.typography.displaySmall
        else -> MaterialTheme.typography.displaySmall
    }
}

private fun classifyWidth(size: Dp): AdaptiveWindowSizeClass = when {
    size < 600.dp -> AdaptiveWindowSizeClass.COMPACT
    size < 840.dp -> AdaptiveWindowSizeClass.MEDIUM
    else -> AdaptiveWindowSizeClass.EXPANDED
}

private fun classifyHeight(size: Dp): AdaptiveWindowSizeClass = when {
    size < 480.dp -> AdaptiveWindowSizeClass.COMPACT
    size < 900.dp -> AdaptiveWindowSizeClass.MEDIUM
    else -> AdaptiveWindowSizeClass.EXPANDED
}

/**
 * Keeps foreground content at the full available width while leaving the screen
 * background full bleed. Always draw the background as a sibling before content.
 */
@Composable
fun AdaptivePageContent(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val profile = AdaptiveWindowProfile(
            widthSizeClass = classifyWidth(maxWidth),
            heightSizeClass = classifyHeight(maxHeight),
            width = maxWidth,
            height = maxHeight
        )
        CompositionLocalProvider(LocalAdaptiveWindowProfile provides profile) {
            Box(Modifier.fillMaxSize(), contentAlignment = contentAlignment, content = content)
        }
    }
}

/** Scales fixed-size activity content and its touch targets to the available pane width. */
@Composable
fun FitContentToWidth(
    baseWidth: Dp,
    baseHeight: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        val usableWidth = (maxWidth - 24.dp).coerceAtLeast(32.dp)
        val scale = (usableWidth / baseWidth).coerceAtMost(1f)
        Box(
            modifier = Modifier
                .width(baseWidth * scale)
                .height(baseHeight * scale),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .requiredSize(baseWidth, baseHeight)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}
