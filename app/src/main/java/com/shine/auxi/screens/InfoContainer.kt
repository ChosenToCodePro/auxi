package com.shine.auxi.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import com.shine.auxi.Anstate
import com.shine.auxi.BlockRole
import com.shine.auxi.VisualState
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.ui.theme.IsAuxiDarkTheme

val LocalInfoContainerActive = staticCompositionLocalOf { false }

/** Shared summary panel for difficulty and target information. */
@Composable
fun InfoContainer(
    state: Anstate,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val textColor = if (IsAuxiDarkTheme) Color.White else Color.Black
    val profile = LocalAdaptiveWindowProfile.current
    val portraitMargin = when {
        profile.isTabletPortrait -> profile.width * 0.1f
        profile.widthSizeClass == AdaptiveWindowSizeClass.COMPACT && profile.height > profile.width ->
            profile.width * 0.04f
        else -> 0.dp
    }
    Box(modifier.padding(horizontal = portraitMargin).clip(shape)) {
        LocalAuxiSkin.current.DrawBackground(
            state = VisualState(
                Role = BlockRole.INFOCONTAINER,
                ActiveIndex = 0,
                NumberState = state
            ),
            modifier = Modifier.matchParentSize()
        )
        CompositionLocalProvider(
            LocalContentColor provides textColor,
            LocalInfoContainerActive provides true
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = horizontalAlignment,
                verticalArrangement = verticalArrangement,
                content = content
            )
        }
    }
}
