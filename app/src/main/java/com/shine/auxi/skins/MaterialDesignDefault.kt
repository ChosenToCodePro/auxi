package com.shine.auxi.skins
import android.view.SoundEffectConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.shine.auxi.Anstate
import com.shine.auxi.BlockRole
import com.shine.auxi.Interpolation
import com.shine.auxi.VisualState
import com.shine.auxi.ui.theme.SecCont
@Composable
fun rememberMaterialWheelValueFeedback(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    return remember(haptic, view) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            view.playSoundEffect(SoundEffectConstants.CLICK)
        }
    }
}
@Composable
fun MaterialWheel(
    modifier: Modifier = Modifier,
    Ticks: Int = 0,
    Rad: Int,
    Color: androidx.compose.ui.graphics.Color,
    Continuous: Boolean = false
) {
    val FlowerShape = flowerShape(Rad)
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(Continuous, Ticks) {
        if (Continuous) {
            while (true) {
                rotation.animateTo(
                    targetValue = rotation.value + 360f,
                    animationSpec = tween(
                        durationMillis = 8000,
                        easing = Interpolation
                    )
                )
            }
        } else {
            val requestedAngle = Ticks * 20f
            val shortestDelta =
                ((requestedAngle - rotation.value + 540f) % 360f) - 180f

            rotation.animateTo(
                targetValue = rotation.value + shortestDelta,
                animationSpec = tween(
                    durationMillis = 150,
                    easing = Interpolation
                )
            )
        }
    }
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotation.value }
            .background(color = Color, shape = FlowerShape)
    )
}
@Composable
fun flowerShape(
    rad: Int
): Shape {
    return remember (rad){
        RoundedPolygonShape(
            RoundedPolygon.star(
                numVerticesPerRadius = rad,
                innerRadius = 0.7f,
                rounding = CornerRounding(0.2f)
            )
        )
    }
}
class RoundedPolygonShape(private val polygon: RoundedPolygon) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val Path = polygon.toPath().asComposePath()
        val Matrix = Matrix().apply {
            reset()
            scale(size.width / 2f, size.height / 2f)
            translate(1f, 1f)
        }
        Path.transform(Matrix)
        return Outline.Generic(Path)
    }
}
@Composable
fun BlockBackground(
    modifier: Modifier = Modifier,
    Theme: AuxiTheme = MaterialDesign,
    InMotion: Boolean = false,
    State: Anstate = Anstate.INVALID
) {
    Box(
        modifier = modifier
            .width(350.dp)
            .height(130.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(SecCont),
        contentAlignment = Alignment.TopStart
    ) {
        Theme.DrawBackground(
            state = VisualState(
                Role = BlockRole.SECONDARYBACK,
                ActiveIndex = 0,
                Spinning = InMotion,
                NumberState = State
            ),
            modifier = modifier.matchParentSize()
        )
        Theme.DrawBackground(
            state = VisualState(
                Role = BlockRole.PRIMARYFOREGROUND,
                ActiveIndex = 0,
                Spinning = InMotion
            ),
            modifier = modifier.matchParentSize()
        )
    }
}