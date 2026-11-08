package com.shine.auxi.skins
import android.graphics.RuntimeShader
import android.os.Build
import android.view.SoundEffectConstants
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.shine.auxi.Anstate
import com.shine.auxi.SmoothColorEasing
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.screens.LocalPageBackgroundTopInset
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.ui.theme.Correct
import com.shine.auxi.ui.theme.JustWrong
import com.shine.auxi.ui.theme.PerchColor
import com.shine.auxi.ui.theme.SecCont
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
@Composable
fun rememberMaterialWheelValueFeedback(): WheelValueFeedback {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    return remember(haptic, view) {
        WheelValueFeedback(
            playSound = { view.playSoundEffect(SoundEffectConstants.CLICK) },
            vibrate = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        )
    }
}
@Composable
fun MaterialWheel(
    modifier: Modifier = Modifier,
    Ticks: Int = 0,
    Rad: Int,
    Color: androidx.compose.ui.graphics.Color,
    Continuous: Boolean = false,
    Polygon: RoundedPolygon? = null,
    PolygonRotationDegrees: Float = 0f
) {
    val reduceMotion = LocalReduceMotion.current
    val targetPolygon = Polygon ?: remember(Rad) {
        RoundedPolygon.star(
            numVerticesPerRadius = Rad,
            innerRadius = 0.7f,
            rounding = CornerRounding(0.2f)
        )
    }
    val rotation = remember { Animatable(0f) }
    val shapeProgress = remember { Animatable(1f) }
    var displayedPolygon by remember { mutableStateOf(targetPolygon) }
    var previousRotationPolygon by remember { mutableStateOf(targetPolygon) }
    var activeMorph by remember { mutableStateOf(Morph(targetPolygon, targetPolygon)) }
    LaunchedEffect(targetPolygon, reduceMotion) {
        if (displayedPolygon != targetPolygon) {
            activeMorph = Morph(displayedPolygon, targetPolygon)
            shapeProgress.snapTo(0f)
            shapeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motionDuration(500, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
            displayedPolygon = targetPolygon
        }
    }
    LaunchedEffect(Continuous, Ticks, targetPolygon, reduceMotion) {
        if (Continuous) {
            if (!reduceMotion) {
                while (true) {
                    rotation.animateTo(
                        targetValue = rotation.value + 360f,
                        animationSpec = tween(
                            durationMillis = motionDuration(8000, false),
                            easing = motionEasing(false)
                        )
                    )
                }
            }
        } else {
            val shapeChanged = previousRotationPolygon != targetPolygon
            previousRotationPolygon = targetPolygon
            val requestedAngle = Ticks * 5f + PolygonRotationDegrees
            val currentAngle = ((rotation.value % 360f) + 360f) % 360f
            val targetAngle = ((requestedAngle % 360f) + 360f) % 360f
            val clockwiseDelta = ((targetAngle - currentAngle + 360f) % 360f) +
                if (shapeChanged) 40f else 0f
            rotation.animateTo(
                targetValue = rotation.value + clockwiseDelta,
                animationSpec = tween(
                    delayMillis = 15,
                    durationMillis = motionDuration(
                        if (shapeChanged) 250 else 150,
                        reduceMotion
                    ),
                    easing = motionEasing(reduceMotion)
                )
            )
        }
    }
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotation.value }
            .drawWithCache {
                val path = activeMorph.toPath(progress = shapeProgress.value).asComposePath()
                val matrix = Matrix().apply {
                    reset()
                    scale(size.width / 2f, size.height / 2f)
                    translate(1f, 1f)
                }
                path.transform(matrix)
                onDrawBehind { drawPath(path = path, color = Color) }
            }
    )
}
@Composable
fun BlockBackground(
    modifier: Modifier = Modifier,
    State: Anstate = Anstate.INVALID,
    Width: Dp = 350.dp,
    Height: Dp = 130.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val ColorResponse = when (State) {
        Anstate.VALID -> Correct
        Anstate.PERCH -> PerchColor
        Anstate.MATHERR, Anstate.INVALID -> JustWrong
        Anstate.TRIVIAL -> SecCont
    }
    val BorderColor by animateColorAsState(
        targetValue = ColorResponse,
        animationSpec = tween(
            durationMillis = motionDuration(500, reduceMotion),
            delayMillis = motionDuration(100, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "EquateBoxBorderColorAnimation"
    )
    Box(
        modifier = modifier
            .width(Width)
            .height(Height)
            .border(4.dp, BorderColor.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
    )
}
fun operationWheelShape(value: String?): Pair<RoundedPolygon, Float> =
    when (value) {
        "+" -> RoundedPolygon(
            numVertices = 4,
            rounding = CornerRounding(0.28f)
        ) to 45f
        "-" -> RoundedPolygon(
            numVertices = 3,
            rounding = CornerRounding(0.22f)
        ) to 190f
        "×", "x", "X", "*" -> RoundedPolygon.star(
            numVerticesPerRadius = 4,
            innerRadius = 0.42f,
            rounding = CornerRounding(0.08f)
        ) to 5f
        "÷", "/" -> RoundedPolygon.pill() to 120f
        else -> RoundedPolygon.star(
            numVerticesPerRadius = 6,
            innerRadius = 0.7f,
            rounding = CornerRounding(0.2f)
        ) to 0f
    }
/*
 * Copyright 2026 Morphe
 * https://github.com/MorpheApp/morphe-manager
 */
private const val LAVA_SHADER = """
uniform float4 blobs[8];
uniform float4 colors[8];
uniform float alpha;

half4 main(float2 p) {
    float field = 0.0;
    float3 color = float3(0.0);
    for (int i = 0; i < 8; i++) {
        float4 b = blobs[i];
        float2 d = p - b.xy;
        d.y /= b.w;
        float f = b.z * b.z / max(dot(d, d), 1.0);
        field += f;
        color += colors[i].rgb * f;
    }
    color /= max(field, 0.0001);
    float body = smoothstep(0.85, 1.15, field);
    float halo = smoothstep(0.3, 0.9, field) * 0.3;
    float a = max(body, halo) * alpha;
    return half4(color * a, a);
}
"""
private const val BLOB_COUNT = 8
@Composable
fun rememberAnimatedTime(
    speedMultiplier: Float = 1f,
    isRunning: Boolean = true
): State<Float> {
    val animTime = remember { mutableFloatStateOf(0f) }
    val currentSpeed by rememberUpdatedState(speedMultiplier)
    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        var previousFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (previousFrameNanos != 0L) {
                    val deltaSeconds = (frameNanos - previousFrameNanos) / 1_000_000_000f
                    animTime.floatValue += deltaSeconds * currentSpeed
                }
                previousFrameNanos = frameNanos
            }
        }
    }
    return animTime
}
@Composable
fun LavaBackground(
    modifier: Modifier = Modifier,
    state: Anstate = Anstate.INVALID,
    CustomColor: Color? = null,
    speedMultiplier: Float = 1f,
    waxAlpha: Float = 0.20f
) {
    val reduceMotion = LocalReduceMotion.current
    val backgroundTopInset = LocalPageBackgroundTopInset.current
    val IsDarkMode = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val TargetColors = remember(state, CustomColor, IsDarkMode) {
        if (CustomColor != null) {
            val ThemeColor = if (IsDarkMode) {
                lerp(CustomColor, Color.White, 0.16f)
            } else {
                lerp(CustomColor, Color.Black, 0.12f)
            }
            listOf(
                lerp(ThemeColor, Color.White, 0.22f),
                ThemeColor,
                lerp(ThemeColor, Color.Black, 0.18f)
            )
        } else when (state) {
            Anstate.VALID -> listOf(
                Color(0xFF00FF55),
                Color(0xFF81C784),
                Color(0xFFA5D6A7)
            )
            Anstate.PERCH -> listOf(
                Color(0xFFFFB74D),
                Color(0xFFFFC200),
                Color(0xFFFFE082)
            )
            Anstate.TRIVIAL -> listOf(
                Color(0xFF64B5F6),
                Color(0xFF0055FF),
                Color(0xFF81D4FA)
            )
            Anstate.MATHERR -> listOf(
                Color(0xFFE57373),
                Color(0xFFFF0600),
                Color(0xFFFF8A80)
            )
            Anstate.INVALID -> listOf(
                Color(0xFFE57373),
                Color(0xFFEF5350),
                Color(0xFFFF8A80)
            )
        }
    }
    val StateColors = TargetColors.mapIndexed { Index, TargetColor ->
        animateColorAsState(
            targetValue = TargetColor,
            animationSpec = tween(
                durationMillis = motionDuration(1000, reduceMotion),
                delayMillis = motionDuration(200, reduceMotion),
                easing = SmoothColorEasing
            ),
            label = "LavaColorTransition$Index"
        ).value
    }
    val time = rememberAnimatedTime(
        speedMultiplier = speedMultiplier,
        isRunning = !reduceMotion
    )
    val lava = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) LavaShader() else null
    }
    val blobs = remember { LavaBlobs() }
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val extensionPx = backgroundTopInset.toPx()
                if (extensionPx > 0f && size.height > 0f) {
                    scaleY = (size.height + extensionPx) / size.height
                    translationY = -extensionPx / 2f
                }
            }
    ) {
        blobs.update(
            t = time.value,
            size = size,
            density = density
        )
        if (lava != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            drawRect(lava.brushFor(blobs, StateColors, waxAlpha))
        } else {
            drawSoftBlobs(blobs, StateColors, waxAlpha)
        }
    }
}
private class LavaBlobs {
    val x = FloatArray(BLOB_COUNT)
    val y = FloatArray(BLOB_COUNT)
    val radius = FloatArray(BLOB_COUNT)
    val stretch = FloatArray(BLOB_COUNT)
    fun update(t: Float, size: Size, density: Float) {
        val twoPi = 2f * PI.toFloat()
        val timeMillis = t * 1000f
        LAVA_BLOBS.forEachIndexed { i, blob ->
            val climb = twoPi * timeMillis / blob.climbPeriod + blob.phase
            val sway = sin(twoPi * timeMillis / blob.swayPeriod + blob.phase * 1.7f)
            val breath = sin(twoPi * timeMillis / blob.breathPeriod + blob.phase * 0.6f)

            x[i] = (blob.x + 0.05f * sway) * size.width
            y[i] = (0.5f - blob.travel * sin(climb)) * size.height
            radius[i] = blob.radius * density * (1f + 0.09f * breath)
            stretch[i] = 1f + 0.4f * abs(cos(climb))
        }
    }
}
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class LavaShader {
    private val shader = RuntimeShader(LAVA_SHADER)
    private val brush = ShaderBrush(shader)
    private val blobUniform = FloatArray(BLOB_COUNT * 4)
    private val colorUniform = FloatArray(BLOB_COUNT * 4)
    fun brushFor(blobs: LavaBlobs, colors: List<Color>, alpha: Float): Brush {
        for (i in 0 until BLOB_COUNT) {
            blobUniform[i * 4] = blobs.x[i]
            blobUniform[i * 4 + 1] = blobs.y[i]
            blobUniform[i * 4 + 2] = blobs.radius[i]
            blobUniform[i * 4 + 3] = blobs.stretch[i]
            val color = colors[LAVA_BLOBS[i].colorIndex]
            colorUniform[i * 4] = color.red
            colorUniform[i * 4 + 1] = color.green
            colorUniform[i * 4 + 2] = color.blue
            colorUniform[i * 4 + 3] = 1f
        }
        shader.setFloatUniform("blobs", blobUniform)
        shader.setFloatUniform("colors", colorUniform)
        shader.setFloatUniform("alpha", alpha)
        return brush
    }
}

private fun DrawScope.drawSoftBlobs(blobs: LavaBlobs, colors: List<Color>, alpha: Float) {
    for (i in 0 until BLOB_COUNT) {
        val color = colors[LAVA_BLOBS[i].colorIndex]
        val radius = blobs.radius[i] * 1.3f
        val height = radius * blobs.stretch[i]
        val center = Offset(blobs.x[i], blobs.y[i])
        drawOval(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to color.copy(alpha = alpha),
                    0.6f to color.copy(alpha = alpha * 0.8f),
                    1f to Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            topLeft = Offset(center.x - radius, center.y - height),
            size = Size(radius * 2f, height * 2f)
        )
    }
}
private class LavaBlob(
    val x: Float,
    val travel: Float,
    val radius: Float,
    val climbPeriod: Float,
    val swayPeriod: Float,
    val breathPeriod: Float,
    val phase: Float,
    val colorIndex: Int
)
private val LAVA_BLOBS = listOf(
    LavaBlob(0.22f, 0.36f, 64f, 34000f, 13000f, 9000f, 0.0f, 0),
    LavaBlob(0.70f, 0.40f, 52f, 41000f, 15000f, 11000f, 2.1f, 2),
    LavaBlob(0.45f, 0.30f, 46f, 29000f, 11000f, 8000f, 4.0f, 1),
    LavaBlob(0.82f, 0.34f, 58f, 37000f, 17000f, 10000f, 1.2f, 0),
    LavaBlob(0.15f, 0.42f, 42f, 45000f, 12000f, 12000f, 3.3f, 2),
    LavaBlob(0.58f, 0.38f, 60f, 32000f, 14000f, 9500f, 5.1f, 1),
    LavaBlob(0.35f, 0.44f, 38f, 39000f, 16000f, 8500f, 0.7f, 0),
    LavaBlob(0.90f, 0.28f, 44f, 43000f, 10000f, 10500f, 2.8f, 1)
)
