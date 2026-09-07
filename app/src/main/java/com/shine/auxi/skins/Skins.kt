package com.shine.auxi.skins

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.shine.auxi.Anstate
import com.shine.auxi.AuxiTheme
import com.shine.auxi.BlockRole
import com.shine.auxi.VisualState
import com.shine.auxi.ui.theme.Correct
import com.shine.auxi.ui.theme.JustWrong
import com.shine.auxi.ui.theme.OnBackgroundColor
import com.shine.auxi.ui.theme.PerchColor
import com.shine.auxi.ui.theme.PrimaryContainer
import com.shine.auxi.ui.theme.SecondaryContainer

object MaterialDesign: AuxiTheme {
    override val Name = "MaterialDesign"
    @Composable
    override fun DrawBackground(state: VisualState, modifier: Modifier) {
        when (state.role) {
            BlockRole.NUMBER, BlockRole.ANSWER -> {
                MaterialWheel(
                    Ticks = state.activeIndex,
                    modifier = modifier,
                    Rad = 8,
                    Color = OnBackgroundColor
                )
            }
            BlockRole.OPERATION -> {
                MaterialWheel(
                    Ticks = state.activeIndex,
                    modifier = Modifier.size(50.dp),
                    Rad = 6,
                    Color = OnBackgroundColor
                )
            }
            BlockRole.BACKDROP -> {
                Box(
                    modifier = modifier,
                    contentAlignment = BiasAlignment(2.3f, 0f)
                ) {
                    MaterialWheel(
                        modifier = Modifier
                            .offset(y = (-60).dp)
                            .wrapContentSize(unbounded = true)
                            .size(300.dp),
                        Rad = 10,
                        Color = PrimaryContainer,
                        Continuous = state.Spinning
                    )
                }
            }
            BlockRole.EQUATEBOX -> {
                val ColorResponse = when (state.gameState){
                    Anstate.VALID -> Correct
                    Anstate.PERCH -> PerchColor
                    Anstate.MATHERR -> JustWrong
                    Anstate.INVALID  -> JustWrong
                    Anstate.TRIVIAL -> SecondaryContainer
                }
                val FadeColors by animateColorAsState(
                    targetValue = ColorResponse,
                    animationSpec = tween(
                        durationMillis = 500,
                        delayMillis = 800,
                        easing = FastOutSlowInEasing
                    ),
                    label = "EquateBoxColorAnimation"
                )
                Box(
                    modifier = modifier.background(FadeColors)
                )
            }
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
    val InfiniteSpin = rememberInfiniteTransition(label = "ContinousSpin")
    val continuousAngle by InfiniteSpin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ContinuousAngle"
    )
    val targetAngle = Ticks * -10f
    val FlowerShape = FlowerShape(Rad)
    val TickSpin by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = tween(
            durationMillis = 150,
            easing = CubicBezierEasing(0.2f, 0.9f, 0f, 1f)
        ),
        label = "WheelRotation"
    )
    val FRotation = if (Continuous) continuousAngle else TickSpin
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = FRotation }
            .background(color = Color, shape = FlowerShape)
    )
}
@Composable
fun FlowerShape(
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
            .background(SecondaryContainer),
        contentAlignment = Alignment.TopStart
    ) {
        Theme.DrawBackground(
            state = VisualState(
                role = BlockRole.EQUATEBOX,
                activeIndex = 0,
                Spinning = InMotion,
                gameState = State
            ),
            modifier = modifier.matchParentSize()
        )
        Theme.DrawBackground(
            state = VisualState(
                role = BlockRole.BACKDROP,
                activeIndex = 0,
                Spinning = InMotion
            ),
            modifier = modifier.matchParentSize()
        )
    }
}