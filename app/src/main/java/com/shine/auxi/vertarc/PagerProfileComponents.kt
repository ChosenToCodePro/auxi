package com.shine.auxi

import com.shine.auxi.skins.SkinButtonColors
import com.shine.auxi.skins.SkinButtonVariant
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.LocalSoundProfilePlayer

@Composable
internal fun ProfileAnimatedSection(
    Visible: Boolean,
    Content: @Composable () -> Unit
) {
    val ReduceMotion = LocalReduceMotion.current
    AnimatedVisibility(
        visible = Visible,
        enter = fadeIn(
            tween(motionDuration(220, ReduceMotion), easing = motionEasing(ReduceMotion))
        ) + expandVertically(
            tween(motionDuration(280, ReduceMotion), easing = motionEasing(ReduceMotion))
        ),
        exit = fadeOut(
            tween(motionDuration(140, ReduceMotion), easing = motionEasing(ReduceMotion))
        ) + shrinkVertically(
            tween(motionDuration(200, ReduceMotion), easing = motionEasing(ReduceMotion))
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Content()
        }
    }
}

@Composable
internal fun LegacyProfileMorphButton(
    modifier: Modifier = Modifier,
    Label: String,
    OnClick: () -> Unit,
    Outlined: Boolean,
    Enabled: Boolean = true,
    PressedNeighborOffset: androidx.compose.ui.unit.Dp = 0.dp,
    PressedNeighborOffsetY: androidx.compose.ui.unit.Dp = 0.dp,
    ButtonShape: androidx.compose.ui.graphics.Shape? = null,
    MorphShape: Boolean = true,
    OnPressedChange: (Boolean) -> Unit = {}
) {
    val ReduceMotion = LocalReduceMotion.current
    val InteractionSource = remember { MutableInteractionSource() }
    val IsPressed by InteractionSource.collectIsPressedAsState()
    val CornerPercent by animateIntAsState(
        targetValue = if (MorphShape && IsPressed) 26 else 50,
        animationSpec = tween(
            durationMillis = motionDuration(150, ReduceMotion),
            easing = motionEasing(ReduceMotion)
        ),
        label = "ProfileButtonShape"
    )
    val PressScale by animateFloatAsState(
        targetValue = if (MorphShape && IsPressed) 0.96f else 1f,
        animationSpec = tween(
            durationMillis = motionDuration(110, ReduceMotion),
            easing = motionEasing(ReduceMotion)
        ),
        label = "ProfileButtonPress"
    )
    val NeighborOffset by animateDpAsState(
        targetValue = PressedNeighborOffset,
        animationSpec = tween(
            durationMillis = motionDuration(110, ReduceMotion),
            easing = motionEasing(ReduceMotion)
        ),
        label = "ProfileButtonNeighborPush"
    )
    val NeighborOffsetY by animateDpAsState(
        targetValue = PressedNeighborOffsetY,
        animationSpec = tween(
            durationMillis = motionDuration(110, ReduceMotion),
            easing = motionEasing(ReduceMotion)
        ),
        label = "ProfileButtonNeighborPushVertical"
    )
    LaunchedEffect(IsPressed) {
        OnPressedChange(IsPressed)
    }
    val AnimatedButtonModifier = modifier.graphicsLayer {
        scaleX = PressScale
        scaleY = PressScale
        translationY = NeighborOffsetY.toPx() +
            if (MorphShape && IsPressed) 1.dp.toPx() else 0f
        translationX = NeighborOffset.toPx()
    }
    val EffectiveShape = ButtonShape ?: RoundedCornerShape(percent = CornerPercent)
    if (Outlined) {
        OutlinedButton(
            colors = SkinButtonColors(SkinButtonVariant.OUTLINED),
            onClick = OnClick,
            enabled = Enabled,
            modifier = AnimatedButtonModifier,
            shape = EffectiveShape,
            interactionSource = InteractionSource
        ) {
            Text(Label)
        }
    } else {
        Button(
            colors = SkinButtonColors(),
            onClick = OnClick,
            enabled = Enabled,
            modifier = AnimatedButtonModifier,
            shape = EffectiveShape,
            interactionSource = InteractionSource
        ) {
            Text(Label)
        }
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
internal fun ProfileMorphButton(
    modifier: Modifier = Modifier,
    Label: String,
    OnClick: () -> Unit,
    Outlined: Boolean,
    Enabled: Boolean = true,
    PressedNeighborOffset: androidx.compose.ui.unit.Dp = 0.dp,
    PressedNeighborOffsetY: androidx.compose.ui.unit.Dp = 0.dp,
    ButtonShape: androidx.compose.ui.graphics.Shape? = null,
    MorphShape: Boolean = true,
    OnPressedChange: (Boolean) -> Unit = {}
) {
    val playSound = LocalSoundProfilePlayer.current
    val ReduceMotion = LocalReduceMotion.current
    val InteractionSource = remember { MutableInteractionSource() }
    val IsPressed by InteractionSource.collectIsPressedAsState()
    val NeighborOffset by animateDpAsState(
        targetValue = PressedNeighborOffset,
        animationSpec = tween(
            durationMillis = motionDuration(110, ReduceMotion),
            easing = motionEasing(ReduceMotion)
        ),
        label = "ProfileButtonNeighborPush"
    )
    val NeighborOffsetY by animateDpAsState(
        targetValue = PressedNeighborOffsetY,
        animationSpec = tween(
            durationMillis = motionDuration(110, ReduceMotion),
            easing = motionEasing(ReduceMotion)
        ),
        label = "ProfileButtonNeighborPushVertical"
    )
    LaunchedEffect(IsPressed) { OnPressedChange(IsPressed) }
    val ButtonModifier = modifier.graphicsLayer {
        translationX = NeighborOffset.toPx()
        translationY = NeighborOffsetY.toPx()
    }
    val ButtonShapes = ButtonDefaults.shapes(shape = ButtonShape)
    if (Outlined) {
        OutlinedButton(
            colors = SkinButtonColors(SkinButtonVariant.OUTLINED),
            onClick = { playSound(SoundProfiles.BUTTON); OnClick() },
            enabled = Enabled,
            modifier = ButtonModifier,
            shapes = ButtonShapes,
            interactionSource = InteractionSource
        ) { Text(Label) }
    } else {
        Button(
            colors = SkinButtonColors(),
            onClick = { playSound(SoundProfiles.BUTTON); OnClick() },
            enabled = Enabled,
            modifier = ButtonModifier,
            shapes = ButtonShapes,
            interactionSource = InteractionSource
        ) { Text(Label) }
    }
}

@Composable
internal fun ProfileStat(
    label: String,
    value: Float,
    icon: Painter
) {
    Card(
        shape = RoundedCornerShape(16.dp)
    ) {
        Row{
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .padding(2.dp)
            )
            Column(
                    modifier = Modifier.padding(5.dp),
            horizontalAlignment = Alignment.Start
            ) {
                Text(text = value.toString(), style = MaterialTheme.typography.titleLarge)
                Text(text = label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
