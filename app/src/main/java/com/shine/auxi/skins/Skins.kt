package com.shine.auxi.skins
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shine.auxi.Anstate
import com.shine.auxi.BlockRole
import com.shine.auxi.VisualState
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.ui.theme.Correct
import com.shine.auxi.ui.theme.JustWrong
import com.shine.auxi.ui.theme.PerchColor
import com.shine.auxi.ui.theme.Primary
import com.shine.auxi.ui.theme.PrimaryCont
import com.shine.auxi.ui.theme.SecCont
import com.shine.auxi.ui.theme.Secondary
import com.shine.auxi.ui.theme.Tertiary
interface AuxiTheme {
    val Name: String
    @Composable
    fun rememberWheelValueFeedback(): WheelValueFeedback
    @Composable
    fun DrawBackground(
        state: VisualState,
        modifier: Modifier
    )
}
data class WheelValueFeedback(
    val playSound: () -> Unit = {},
    val vibrate: () -> Unit = {}
)
object MaterialDesign: AuxiTheme {
    override val Name = "MaterialDesign"
    @Composable
    override fun rememberWheelValueFeedback(): WheelValueFeedback = rememberMaterialWheelValueFeedback()
    @Composable
    override fun DrawBackground(state: VisualState, modifier: Modifier) {
        val reduceMotion = LocalReduceMotion.current
        when (state.Role) {
            BlockRole.NUMBER, BlockRole.ANSWER -> {
                MaterialWheel(
                    Ticks = state.ActiveIndex,
                    modifier = modifier,
                    Rad = 8,
                    Color = Tertiary
                )
            }
            BlockRole.NLOCKED -> {
                MaterialWheel(
                    Ticks = state.ActiveIndex,
                    modifier = modifier,
                    Rad = 8,
                    Color = Secondary,
                )
            }
            BlockRole.OPERATION -> {
                val (Polygon, Rotation) = remember(state.Value) {
                    operationWheelShape(state.Value)
                }
                MaterialWheel(
                    Ticks = state.ActiveIndex,
                    modifier = modifier,
                    Rad = 6,
                    Color = Primary,
                    Polygon = Polygon,
                    PolygonRotationDegrees = Rotation
                )
            }
            BlockRole.OPLOCKED -> {
                val (Polygon, Rotation) = remember(state.Value) {
                    operationWheelShape(state.Value)
                }
                MaterialWheel(
                    Ticks = state.ActiveIndex,
                    modifier = modifier,
                    Rad = 6,
                    Color = Secondary,
                    Polygon = Polygon,
                    PolygonRotationDegrees = Rotation
                )
            }
            BlockRole.PRIMARYFOREGROUND -> {
                Box(
                    modifier = modifier,
                    contentAlignment = BiasAlignment(2.3f, 0f)
                ) {
                    MaterialWheel(
                        modifier = Modifier
                            .offset(y = (-60).dp)
                            .wrapContentSize(unbounded = true)
                            .size(300.dp),
                        Rad = 8,
                        Color = PrimaryCont,
                        Continuous = state.Spinning
                    )
                }
            }
            BlockRole.SECONDARYBACK -> {
                val ColorResponse = when (state.NumberState){
                    Anstate.VALID -> Correct
                    Anstate.PERCH -> PerchColor
                    Anstate.MATHERR -> JustWrong
                    Anstate.INVALID  -> JustWrong
                    Anstate.TRIVIAL -> SecCont
                }
                val FadeColors by animateColorAsState(
                    targetValue = ColorResponse,
                    animationSpec = tween(
                        durationMillis = motionDuration(500, reduceMotion),
                        delayMillis = motionDuration(1000, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    ),
                    label = "EquateBoxColorAnimation"
                )
                Box(modifier = modifier.background(FadeColors))
            }
            BlockRole.SCORE -> {
                MaterialWheel(
                    Ticks = state.ActiveIndex,
                    modifier = modifier,
                    Rad = 4,
                    Color = Primary
                )
            }
            BlockRole.APPBG -> {
                LavaBackground(
                    modifier = modifier,
                    state = state.NumberState
                )
            }
        }
    }
}
