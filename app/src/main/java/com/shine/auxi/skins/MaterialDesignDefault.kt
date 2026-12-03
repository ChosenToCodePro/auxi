package com.shine.auxi.skins
import android.graphics.RuntimeShader
import android.os.Build
import android.view.SoundEffectConstants
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedToggleButtonDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.shine.auxi.Anstate
import com.shine.auxi.BlockRole
import com.shine.auxi.OnboardingMotionEasing
import com.shine.auxi.SmoothColorEasing
import com.shine.auxi.SoundProfiles
import com.shine.auxi.VisualState
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.screens.LocalPageBackgroundTopInset
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.ui.theme.Correct
import com.shine.auxi.ui.theme.IsAuxiDarkTheme
import com.shine.auxi.ui.theme.JustWrong
import com.shine.auxi.ui.theme.OnPrimaryColor
import com.shine.auxi.ui.theme.OutlineColor
import com.shine.auxi.ui.theme.PerchColor
import com.shine.auxi.ui.theme.Primary
import com.shine.auxi.ui.theme.SecCont
import com.shine.auxi.ui.theme.Secondary
import com.shine.auxi.ui.theme.SurfaceVariantColor
import com.shine.auxi.ui.theme.Tertiary
import com.shine.auxi.ui.theme.TextColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Material Design's visual and interaction implementation, exposed through Skins.kt. */
internal object MaterialDesignSkinImplementation : AuxiSkin {
    override val id: String = "MaterialDesign"
    @Composable
    override fun rememberWheelValueFeedback(state: VisualState): WheelValueFeedback = rememberMaterialWheelValueFeedback()
    override fun delayMillis(state: VisualState, event: SkinEvent, suggestedMillis: Long): Long = when (event) {
        SkinEvent.SHAPE_HINT_INITIAL_DELAY -> 15_000L
        SkinEvent.SHAPE_HINT_VISIBLE_DELAY, SkinEvent.SHAPE_HINT_HIDDEN_DELAY -> 5_000L
        SkinEvent.SHAPE_HINT_STEP -> if (state.Spinning) 600L else 1_000L
        SkinEvent.SHAPE_HINT_REVEAL -> if (state.Spinning) 450L else 0L
        else -> suggestedMillis
    }
    override fun soundProfile(profile: SoundProfiles): SkinSoundDefinition? = when (profile) {
        SoundProfiles.SUBMISSION -> SkinSoundDefinition(
            notes = listOf(523.25f, 659.25f, 783.99f).map { frequency ->
                SkinSoundNote(frequency, 115, gain = 0.74f, waveform = SkinSoundWaveform.CHIME)
            }
        )
        SoundProfiles.TIMERSTART -> SkinSoundDefinition(
            notes = listOf(
                SkinSoundNote(659.25f, 100, gain = 0.58f, waveform = SkinSoundWaveform.CHIME),
                SkinSoundNote(880f, 160, gain = 0.54f, waveform = SkinSoundWaveform.CHIME)
            )
        )
        SoundProfiles.BGMUSIC -> SkinSoundDefinition(
            notes = listOf(261.63f, 329.63f, 392f, 329.63f, 293.66f, 349.23f, 440f, 349.23f)
                .map { frequency ->
                    SkinSoundNote(frequency, 620, gain = 0.55f, waveform = SkinSoundWaveform.SINE)
                },
            gain = 0.20f,
            loops = true
        )
        SoundProfiles.TENSCORE -> SkinSoundDefinition(
            notes = listOf(523.25f, 659.25f, 783.99f, 1046.5f).map { frequency ->
                SkinSoundNote(frequency, 90, gain = 0.78f, waveform = SkinSoundWaveform.CHIME)
            }
        )
        SoundProfiles.INCREMENT, SoundProfiles.DECREMENT -> null
        SoundProfiles.GACHAPULL -> SkinSoundDefinition(
            notes = listOf(
                SkinSoundNote(
                    startFrequencyHz = 440f,
                    endFrequencyHz = 130f,
                    durationMillis = 700,
                    gain = 0.70f,
                    waveform = SkinSoundWaveform.SOFT_NOISE
                )
            )
        )
        SoundProfiles.GACHAPULLFINISH -> SkinSoundDefinition(
            notes = listOf(784f, 1046.5f).map { frequency ->
                SkinSoundNote(frequency, 90, gain = 0.72f, waveform = SkinSoundWaveform.CHIME)
            }
        )
        SoundProfiles.FIVESTAR -> SkinSoundDefinition(
            notes = listOf(880f, 1108.73f, 1318.51f, 1760f).mapIndexed { index, frequency ->
                SkinSoundNote(frequency, 150 + index * 26, gain = 0.78f, waveform = SkinSoundWaveform.CHIME)
            }
        )
        SoundProfiles.BUTTON -> SkinSoundDefinition(
            notes = listOf(SkinSoundNote(560f, 34, gain = 0.34f, waveform = SkinSoundWaveform.PLUCK))
        )
    }
    @Composable
    override fun DrawOperationShapeBackground(
        operationValue: String,
        rotationTicks: Int,
        modifier: Modifier
    ) {
        MaterialOperationShapeBackground(
            operationValue = operationValue,
            rotationTicks = rotationTicks,
            modifier = modifier
        )
    }
    @Composable
    override fun DrawExponentBaseBackground(value: String, rotationTicks: Int, modifier: Modifier) {
        MaterialWheel(
            Ticks = rotationTicks,
            modifier = modifier,
            Rad = 8,
            Color = Tertiary.copy(alpha = 0.5f),
            RotationDurationMillis = 420,
            RotationEasing = OnboardingMotionEasing
        )
    }
    @Composable
    override fun DrawGuideOrb(state: VisualState, modifier: Modifier) {
        Canvas(modifier) {
            val radius = size.minDimension / 2f
            drawCircle(Color.White.copy(alpha = 0.24f), radius = radius)
            drawCircle(Color.White, radius = radius * 0.24f)
        }
    }
    @Composable
    override fun ToggleColors(state: VisualState): SwitchColors = when (state.Role) {
        BlockRole.TOGGLES -> SwitchDefaults.colors(
            checkedThumbColor = OnPrimaryColor,
            checkedTrackColor = Primary,
            checkedBorderColor = Primary,
            uncheckedThumbColor = OutlineColor,
            uncheckedTrackColor = SurfaceVariantColor,
            uncheckedBorderColor = OutlineColor
        )
        else -> SwitchDefaults.colors()
    }
    @Composable
    override fun buttonColors(state: VisualState, variant: SkinButtonVariant): ButtonColors =
        when (variant) {
            SkinButtonVariant.FILLED -> ButtonDefaults.buttonColors()
            SkinButtonVariant.OUTLINED -> ButtonDefaults.outlinedButtonColors()
            SkinButtonVariant.TEXT -> ButtonDefaults.textButtonColors()
        }
    @Composable
    override fun iconButtonColors(state: VisualState, filled: Boolean): IconButtonColors =
        if (filled) IconButtonDefaults.filledIconButtonColors()
        else IconButtonDefaults.iconButtonColors()
    @Composable
    override fun toggleButtonColors(state: VisualState) = OutlinedToggleButtonDefaults.colors(
        containerColor = Primary.copy(alpha = 0.22f),
        contentColor = TextColor,
        checkedContainerColor = Tertiary,
        checkedContentColor = Color.White
    )
    @Composable
    override fun ToggleNumberTextStyle(state: VisualState): TextStyle = when (state.Role) {
        BlockRole.TOGGLES -> MaterialTheme.typography.headlineSmall
        else -> MaterialTheme.typography.headlineSmall
    }
    @Composable
    override fun ToggleNumberTextColor(state: VisualState): Color = when {
        state.ActiveIndex == 1 && IsAuxiDarkTheme -> Color.Black
        state.ActiveIndex == 1 -> Color.White
        else -> TextColor
    }
    @Composable
    override fun DrawBackground(state: VisualState, modifier: Modifier) {
        val reduceMotion = LocalReduceMotion.current
        val wheelTicks = state.RotationTicks ?: state.ActiveIndex
        when (state.Role) {
            BlockRole.NUMBER, BlockRole.EXPONENTVALUE, BlockRole.TOTALCOUNT, BlockRole.TARGETANSWER, BlockRole.XNUMBER, BlockRole.YNUMBER, BlockRole.ANSWER, BlockRole.COERCEDANSWER -> MaterialWheel(Ticks = wheelTicks, modifier = modifier, Rad = 8, Color = Tertiary)
            BlockRole.NLOCKED -> MaterialWheel(Ticks = wheelTicks, modifier = modifier, Rad = 8, Color = Secondary)
            BlockRole.OPERATION, BlockRole.OPLOCKED -> {
                val (polygon, rotation) = remember(state.Value) { operationWheelShape(state.Value) }
                MaterialWheel(
                    Ticks = wheelTicks,
                    modifier = modifier,
                    Rad = 6,
                    Color = if (state.Role == BlockRole.OPERATION) Primary else Secondary,
                    Polygon = polygon,
                    PolygonRotationDegrees = rotation
                )
            }
            BlockRole.OPSHBG -> {
                MaterialOperationShapeBackground(
                    operationValue = state.Value.orEmpty(),
                    rotationTicks = wheelTicks,
                    modifier = modifier
                )
            }
            BlockRole.SHAPEHINT -> MaterialOperationShapeBackground(
                operationValue = state.Value.orEmpty(),
                rotationTicks = wheelTicks,
                modifier = modifier,
                continuous = state.Spinning
            )
            BlockRole.SHAPECOERCED -> MaterialOperationShapeBackground(
                operationValue = state.Value.orEmpty(),
                rotationTicks = wheelTicks,
                modifier = modifier,
                continuous = state.Spinning
            )
            BlockRole.BLOCKBACKGROUND -> {
                val response = when (state.NumberState) {
                    Anstate.VALID -> Correct
                    Anstate.PERCH -> PerchColor
                    Anstate.MATHERR, Anstate.INVALID -> JustWrong
                    Anstate.TRIVIAL -> SecCont
                }
                val color by animateColorAsState(
                    targetValue = response,
                    animationSpec = tween(
                        durationMillis = motionDuration(500, reduceMotion),
                        delayMillis = motionDuration(100, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    ),
                    label = "EquateBoxColorAnimation"
                )
                Box(
                    modifier = modifier.border(
                        width = 4.dp,
                        color = color.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(24.dp)
                    )
                )
            }
            BlockRole.SCORE -> MaterialWheel(Ticks = wheelTicks, modifier = modifier, Rad = 4, Color = Primary)
            BlockRole.APPBG -> LavaBackground(modifier = modifier, state = state.NumberState, CustomColor = state.Tint)
            BlockRole.INFOCONTAINER -> Unit
            BlockRole.TOGGLES -> Unit
            BlockRole.BUTTONS -> Unit
            BlockRole.GUIDEORB -> DrawGuideOrb(state, modifier)
            BlockRole.EXPONENTBASE -> {}
        }
    }
}
@Composable
private fun MaterialOperationShapeBackground(
    operationValue: String,
    rotationTicks: Int,
    modifier: Modifier,
    continuous: Boolean = false
) {
    val (polygon, _) = remember(operationValue) { operationWheelShape(operationValue) }
    MaterialWheel(
        Ticks = rotationTicks,
        modifier = modifier,
        Rad = 6,
        Color = Secondary.copy(alpha = 0.5f),
        Polygon = polygon,
        PolygonRotationDegrees = 0f,
        Continuous = continuous
    )
}
@Composable
fun rememberMaterialWheelValueFeedback(): WheelValueFeedback {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val playProfile = LocalSoundProfilePlayer.current
    return remember(haptic, view, playProfile) {
        WheelValueFeedback(
            playSound = { profile ->
                if (profile == SoundProfiles.INCREMENT || profile == SoundProfiles.DECREMENT) {
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                } else {
                    playProfile(profile)
                }
            },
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
    PolygonRotationDegrees: Float = 0f,
    RotationDurationMillis: Int? = null,
    RotationEasing: Easing? = null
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
            val requestedAngle = Ticks * 15f + PolygonRotationDegrees
            rotation.animateTo(
                targetValue = requestedAngle,
                animationSpec = tween(
                    delayMillis = 15,
                    durationMillis = motionDuration(
                        RotationDurationMillis ?: if (shapeChanged) 250 else 150,
                        reduceMotion
                    ),
                    easing = if (reduceMotion) motionEasing(true)
                    else RotationEasing ?: motionEasing(false)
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
    waxAlpha: Float = 0.20f,
    blobScale: Float = 1f
) {
    val reduceMotion = LocalReduceMotion.current
    val backgroundTopInset = LocalPageBackgroundTopInset.current
    val IsDarkMode = IsAuxiDarkTheme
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
            density = density,
            scale = blobScale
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
    fun update(t: Float, size: Size, density: Float, scale: Float) {
        val twoPi = 2f * PI.toFloat()
        val timeMillis = t * 1000f
        LAVA_BLOBS.forEachIndexed { i, blob ->
            val climb = twoPi * timeMillis / blob.climbPeriod + blob.phase
            val sway = sin(twoPi * timeMillis / blob.swayPeriod + blob.phase * 1.7f)
            val breath = sin(twoPi * timeMillis / blob.breathPeriod + blob.phase * 0.6f)

            x[i] = (blob.x + 0.05f * sway) * size.width
            y[i] = (0.5f - blob.travel * sin(climb)) * size.height
            radius[i] = blob.radius * density * scale * (1f + 0.16f * breath)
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
