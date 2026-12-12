package com.shine.auxi.onboard
import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.shine.auxi.OnboardingMotionEasing
import com.shine.auxi.Anstate
import com.shine.auxi.screens.InfoContainer
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.SoundProfiles
import com.shine.auxi.motionDuration
import com.shine.auxi.settings.groupedSettingsShape
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinButtonColors
import com.shine.auxi.skins.SkinButtonVariant
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.Primary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

internal val OnboardingOrbEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
@SuppressLint("UseOfNonLambdaOffsetOverload")
@Composable
fun OnboardingWelcome(
    reduceMotion: Boolean,
    onGetStarted: () -> Unit,
    showLogin: Boolean = false,
    onAccountSetup: () -> Unit = {},
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playSoundProfile = LocalSoundProfilePlayer.current
    val succession = remember { Animatable(0f) }
    var buttonsVisible by remember { mutableStateOf(false) }
    val animationColors = remember {
        listOf(
            Color(0xFFE64B4B),
            Color(0xFFF4C542),
            Color(0xFF477DE0),
            Color(0xFF43A66B)
        )
    }
    val backgroundColor = BackgroundColor
    val sparkleTint = Primary
    LaunchedEffect(reduceMotion) {
        succession.snapTo(0f)
        succession.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = motionDuration(6000, reduceMotion),
                easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
            )
        )
        buttonsVisible = true
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize().background(backgroundColor)) {
        val tabletLandscape = maxWidth >= 600.dp && maxWidth > maxHeight
        val actionButtonWidth = if (tabletLandscape) {
            (maxWidth * 0.5f - 40.dp).coerceAtMost(320.dp)
        } else (maxWidth - 56.dp).coerceAtLeast(0.dp)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val progress = succession.value
            val colorPhaseCount = 4f
            val colorSequenceEnd = 0.68f
            val colorProgress = (progress / colorSequenceEnd * colorPhaseCount)
                .coerceIn(0f, colorPhaseCount)
            val phase = colorProgress.toInt().coerceAtMost(3)
            val phaseProgress = (colorProgress - phase).coerceIn(0f, 1f)

            if (progress < colorSequenceEnd) {
                val underlyingColor = if (phase == 0) {
                    backgroundColor
                } else {
                    animationColors[phase - 1]
                }
                drawRect(animationColors[phase])
                drawShrinkingColorAperture(
                    color = underlyingColor,
                    scale = 1f - phaseProgress,
                    progress = phaseProgress
                )
            } else if (progress < 0.78f) {
                drawRect(backgroundColor)
                val finalRevealProgress = ((progress - colorSequenceEnd) /
                    (0.78f - colorSequenceEnd)).coerceIn(0f, 1f)
                drawShrinkingColorAperture(
                    color = animationColors.last(),
                    scale = 1f - finalRevealProgress,
                    progress = finalRevealProgress
                )
            }
        }
        val titleProgress = ((succession.value - 0.78f) / 0.22f).coerceIn(0f, 1f)
        val subtitleProgress = ((titleProgress - 0.12f) / 0.88f).coerceIn(0f, 1f)
        val titleRippleInteraction = remember { MutableInteractionSource() }
        var titleRippleSize by remember { mutableStateOf(IntSize.Zero) }
        var titleRippleTriggered by remember { mutableStateOf(false) }
        val titleRippleIndication = LocalIndication.current
        LaunchedEffect(titleProgress > 0f, titleRippleSize, reduceMotion) {
            if (titleProgress > 0f && titleRippleSize != IntSize.Zero &&
                !reduceMotion && !titleRippleTriggered
            ) {
                titleRippleTriggered = true
                val press = PressInteraction.Press(
                    Offset(titleRippleSize.width / 2f, titleRippleSize.height / 2f)
                )
                titleRippleInteraction.emit(press)
                delay(90L.milliseconds)
                titleRippleInteraction.emit(PressInteraction.Release(press))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { titleRippleSize = it }
                .indication(titleRippleInteraction, titleRippleIndication)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (titleProgress > 0f && !reduceMotion) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.maxDimension * 0.54f
                val sparkleColors = listOf(
                    Color(0xFFFFC857),
                    Color(0xFF8ED8FF),
                    Color(0xFFFF91C8),
                    Color(0xFFB8F28B)
                )
                val glowProgress = OnboardingMotionEasing.transform(titleProgress)
                val glowRadius = size.minDimension * 0.72f * glowProgress
                if (glowRadius > 0f) {
                    val glowAlpha = (sin(PI.toFloat() * titleProgress) * 0.22f)
                        .coerceIn(0f, 0.22f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                sparkleTint.copy(alpha = glowAlpha),
                                sparkleTint.copy(alpha = glowAlpha * 0.22f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = center
                    )
                }
                val particleCount = 48
                repeat(particleCount) { index ->
                    val delay = (index % 8) * 0.035f
                    val particleProgress = ((titleProgress - delay) / (1f - delay))
                        .coerceIn(0f, 1f)
                    if (titleProgress >= delay) {
                        val easedProgress = OnboardingMotionEasing.transform(particleProgress)
                        val angle = (index * 2.399963f) + sin(index * 17.13f) * 0.14f
                        val distance = maxRadius * easedProgress *
                            (0.72f + (index % 5) * 0.07f)
                        val particleCenter = Offset(
                            x = center.x + cos(angle) * distance,
                            y = center.y + sin(angle) * distance
                        )
                        val twinkle = 0.45f + 0.55f *
                            ((sin(particleProgress * PI.toFloat() * 3f + index.toFloat()) + 1f) / 2f)
                        val alpha = ((1f - particleProgress) * twinkle * 0.92f)
                            .coerceIn(0f, 0.92f)
                        val particleColor = sparkleColors[index % sparkleColors.size]
                            .copy(alpha = alpha)
                        val sparkleRadius = (0.8f + (index % 4) * 0.35f +
                            sin(particleProgress * PI.toFloat()) * 0.7f).dp.toPx()
                        drawCircle(
                            color = particleColor,
                            radius = sparkleRadius,
                            center = particleCenter
                        )
                        if (index % 6 == 0) {
                            val glintRadius = sparkleRadius * 2.6f
                            drawLine(
                                color = particleColor,
                                start = Offset(
                                    particleCenter.x - glintRadius,
                                    particleCenter.y
                                ),
                                end = Offset(
                                    particleCenter.x + glintRadius,
                                    particleCenter.y
                                ),
                                strokeWidth = 0.7.dp.toPx()
                            )
                            drawLine(
                                color = particleColor,
                                start = Offset(
                                    particleCenter.x,
                                    particleCenter.y - glintRadius
                                ),
                                end = Offset(
                                    particleCenter.x,
                                    particleCenter.y + glintRadius
                                ),
                                strokeWidth = 0.7.dp.toPx()
                            )
                        }
                    }
                }
            }
        }
        val titleContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OnboardingFloatingText(
                    text = "Auxiliary",
                    style = MaterialTheme.typography.displaySmall,
                    progress = titleProgress
                )
                Spacer(Modifier.height(8.dp))
                OnboardingFloatingText(
                    text = "Coding Logic Back to Us",
                    style = MaterialTheme.typography.titleMedium,
                    progress = subtitleProgress
                )
            }
        }
        if (tabletLandscape) {
            Box(
                modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth(0.5f).fillMaxHeight()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (LocalAuxiSkin.current.id == "RubyDung") {
                    if (titleProgress > 0f) {
                        InfoContainer(state = Anstate.INVALID) { titleContent() }
                    }
                } else titleContent()
            }
        } else {
            Box(
                modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center
            ) { titleContent() }
        }
        val GetStartedInteraction = remember { MutableInteractionSource() }
        val SkipInteraction = remember { MutableInteractionSource() }
        val GetStartedPressed by GetStartedInteraction.collectIsPressedAsState()
        val SkipPressed by SkipInteraction.collectIsPressedAsState()
        val GetStartedNeighborOffset by animateDpAsState(
            targetValue = if (SkipPressed) (-4).dp else 0.dp,
            animationSpec = tween(
                durationMillis = motionDuration(150, reduceMotion),
                easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
            ),
            label = "OnboardingGetStartedNeighborPush"
        )
        val SkipNeighborOffset by animateDpAsState(
            targetValue = if (GetStartedPressed) 4.dp else 0.dp,
            animationSpec = tween(
                durationMillis = motionDuration(150, reduceMotion),
                easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
            ),
            label = "OnboardingSkipNeighborPush"
        )
        AnimatedVisibility(
            visible = buttonsVisible,
            modifier = Modifier
                .align(if (tabletLandscape) Alignment.BottomEnd else Alignment.BottomCenter)
                .fillMaxWidth(if (tabletLandscape) 0.5f else 1f)
                .navigationBarsPadding()
                .padding(horizontal = if (tabletLandscape) 20.dp else 28.dp)
                .padding(bottom = 12.dp),
            enter = slideInVertically(
                animationSpec = tween(
                    durationMillis = motionDuration(500, reduceMotion),
                    easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
                ),
                initialOffsetY = { it }
            ) + fadeIn(
                animationSpec = tween(
                    durationMillis = motionDuration(350, reduceMotion),
                    easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
                )
            )
        ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = if (tabletLandscape) Alignment.End else Alignment.CenterHorizontally
                ) {
                    val buttonCount = if (showLogin) 3 else 2
                    Button(
                        colors = SkinButtonColors(),
                        onClick = { playSoundProfile(SoundProfiles.BUTTON); onGetStarted() },
                        modifier = Modifier
                            .width(actionButtonWidth)
                            .heightIn(min = 60.dp)
                            .offset(y = GetStartedNeighborOffset),
                        shapes = ButtonDefaults.shapes(shape = groupedSettingsShape(0, buttonCount)),
                        interactionSource = GetStartedInteraction
                    ) {
                        Text("Get Started")
                    }
                    if (showLogin) {
                        OutlinedButton(
                            colors = SkinButtonColors(SkinButtonVariant.OUTLINED),
                            onClick = {
                                playSoundProfile(SoundProfiles.BUTTON)
                                onAccountSetup()
                            },
                            modifier = Modifier
                                .width(actionButtonWidth)
                                .heightIn(min = 60.dp),
                            shapes = ButtonDefaults.shapes(
                                shape = groupedSettingsShape(1, buttonCount)
                            )
                        ) {
                            Text("Sign in")
                        }
                    }
                    OutlinedButton(
                        colors = SkinButtonColors(SkinButtonVariant.OUTLINED),
                        onClick = { playSoundProfile(SoundProfiles.BUTTON); onSkip() },
                        modifier = Modifier
                            .width(actionButtonWidth)
                            .heightIn(min = 60.dp)
                            .offset(y = SkipNeighborOffset),
                        shapes = ButtonDefaults.shapes(
                            shape = groupedSettingsShape(if (showLogin) 2 else 1, buttonCount)
                        ),
                        interactionSource = SkipInteraction
                    ) {
                        Text("Skip, I know what I’m doing.")
                    }
                }
        }
    }
}

@SuppressLint("UseOfNonLambdaOffsetOverload")
private fun DrawScope.drawShrinkingColorAperture(
    color: Color,
    scale: Float,
    progress: Float
) {
    val width = size.width * scale
    val height = size.height * scale
    val left = (size.width - width) / 2f
    val top = (size.height - height) / 2f
    val cornerRadius = 64.dp.toPx() * progress
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(cornerRadius, cornerRadius)
    )
}

