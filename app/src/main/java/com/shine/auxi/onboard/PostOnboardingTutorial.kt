package com.shine.auxi.onboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds
import com.shine.auxi.ui.theme.SurfaceColor

@Composable
fun PostOnboardingTutorial(
    reduceMotion: Boolean,
    horizontalPagerEnabled: Boolean = true,
    directionOnly: Boolean = false,
    onFinish: () -> Unit,
    onNudgePager: (pageOffsetFraction: Float, durationMillis: Int) -> Unit = { _, _ -> }
) {
    var step by remember(directionOnly) { mutableIntStateOf(if (directionOnly) 5 else 0) }
    var isTransitioning by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val bubbleReveal = remember { Animatable(0f) }
    val overlayReveal = remember { Animatable(1f) }
    val focus = listOf(
        Offset(0.09f, 0.105f), Offset(0.91f, 0.105f),
        Offset(0.50f, 0.135f), Offset(0.09f, 0.925f), Offset(0.88f, 0.925f)
    )
    val messages = listOf(
        "This is where all your scores go. Scores can decrease when you refresh because loading screens costs one point. Spending points can also bring up... interesting content besides math.",
        "Your account, stats, and general settings live here. You can change how the app behaves in Settings.",
        "This shows the grade level the current screen's math is most closely aligned with.",
        "This is your Home button. It returns to the top page and refreshes your decks. You can change its behavior in Settings.",
        "This is Reset. Tap it to restore the wheel if you changed its values. Once submitted, the screen can no longer be reset."
    )
    val spotlightProgress = remember { Animatable(1f) }
    LaunchedEffect(step, reduceMotion) {
        if (step < 5) {
            bubbleReveal.snapTo(0f)
            bubbleReveal.animateTo(
                1f,
                tween(motionDuration(300, reduceMotion), easing = motionEasing(reduceMotion))
            )
        }
        isTransitioning = false
    }
    LaunchedEffect(step, reduceMotion) {
        if (step < 5) {
            spotlightProgress.snapTo(0f)
            spotlightProgress.animateTo(
                1f,
                tween(motionDuration(560, reduceMotion), easing = if (reduceMotion) LinearEasing else OnboardingOrbEasing)
            )
        }
    }
    val orbCycle = remember { Animatable(0f) }
    var finishButtonBottomPx by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(step, reduceMotion, isTransitioning) {
        if (step == 5 && !isTransitioning) {
            if (reduceMotion) {
                orbCycle.snapTo(0f)
                return@LaunchedEffect
            }
            while (true) {
                orbCycle.snapTo(0f)
                onNudgePager(0.035f, 2600)
                orbCycle.animateTo(0.62f, tween(2600, easing = LinearEasing))
                onNudgePager(0f, 1100)
                orbCycle.animateTo(0.90f, tween(1100, easing = LinearEasing))
                orbCycle.animateTo(1f, tween(380, easing = LinearEasing))
                delay(280.milliseconds)
            }
        } else orbCycle.snapTo(0f)
    }
    fun finishWithOutro() {
        if (isTransitioning) return
        isTransitioning = true
        scope.launch {
            if (step < 5) {
                bubbleReveal.animateTo(
                    0f,
                    tween(motionDuration(220, reduceMotion), easing = motionEasing(reduceMotion))
                )
            }
            overlayReveal.animateTo(
                0f,
                tween(motionDuration(220, reduceMotion), easing = motionEasing(reduceMotion))
            )
            onFinish()
        }
    }
    fun advanceStep() {
        if (isTransitioning) return
        isTransitioning = true
        scope.launch {
            bubbleReveal.animateTo(
                0f,
                tween(motionDuration(220, reduceMotion), easing = motionEasing(reduceMotion))
            )
            step = (step + 1).coerceAtMost(5)
        }
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .pointerInput(step, isTransitioning, horizontalPagerEnabled) {
                if (step != 5 || isTransitioning) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    var previousY = down.position.y
                    var previousX = down.position.x
                    var totalVerticalMovement = 0f
                    var totalHorizontalMovement = 0f
                    var swipeDismissed = false
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: break
                        totalVerticalMovement += change.position.y - previousY
                        totalHorizontalMovement += change.position.x - previousX
                        previousY = change.position.y
                        previousX = change.position.x
                        val dismissSwipeDetected = if (horizontalPagerEnabled) {
                            abs(totalHorizontalMovement) > viewConfiguration.touchSlop
                        } else totalVerticalMovement < -viewConfiguration.touchSlop
                        if (!swipeDismissed && dismissSwipeDetected) {
                            swipeDismissed = true
                            event.changes.forEach { it.consume() }
                            finishWithOutro()
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .drawWithContent {
                val width = size.width * overlayReveal.value
                val height = size.height * overlayReveal.value
                clipRect(
                    left = (size.width - width) / 2f,
                    top = (size.height - height) / 2f,
                    right = (size.width + width) / 2f,
                    bottom = (size.height + height) / 2f
                ) { this@drawWithContent.drawContent() }
            }
    ) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
        val center = if (step < 5) Offset(focus[step].x * widthPx, focus[step].y * heightPx)
            else Offset(widthPx / 2f, heightPx / 2f)
        Canvas(
            Modifier.fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .pointerInput(step) {
                    awaitEachGesture {
                        awaitFirstDown()
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                    }
                }
        ) {
            drawRect(Color.Black.copy(alpha = if (step == 5) 0.66f else 0.72f))
            if (step < 5) {
                val largeRadius = max(size.width, size.height) * 1.5f
                val radius = largeRadius * (1f - spotlightProgress.value) + 72.dp.toPx() * spotlightProgress.value
                drawCircle(Color.Transparent, radius = radius, center = center, blendMode = BlendMode.Clear)
            }
        }
        if (step < 5) {
            val bubbleAtCenter = step >= 3 || center.y < heightPx * .25f
            Column(
                Modifier.align(if (bubbleAtCenter) Alignment.Center else Alignment.TopCenter)
                    .padding(horizontal = 22.dp)
                    .then(if (bubbleAtCenter) Modifier else Modifier.padding(top = 145.dp))
                    .widthIn(max = 420.dp)
                    .drawWithContent {
                        val width = size.width * bubbleReveal.value
                        val height = size.height * bubbleReveal.value
                        clipRect(
                            left = (size.width - width) / 2f,
                            top = (size.height - height) / 2f,
                            right = (size.width + width) / 2f,
                            bottom = (size.height + height) / 2f
                        ) { this@drawWithContent.drawContent() }
                    }
                    .background(SurfaceColor, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(messages[step], style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = TextColor)
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OnboardingMorphButton(
                        "Skip", !isTransitioning, reduceMotion, ::finishWithOutro,
                        compact = true, outlined = true
                    )
                    OnboardingMorphButton(
                        "Next", !isTransitioning, reduceMotion, ::advanceStep,
                        compact = true
                    )
                }
            }
        } else {
            Column(
                Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (horizontalPagerEnabled) "Swipe Left or Right" else "Swipe Up",
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    color = Color.White
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    if (horizontalPagerEnabled) {
                        "Swipe anywhere except over an active number wheel to move between pages. You can change this behavior in Settings."
                    } else {
                        "Anywhere except over an active number wheel to move to the next page. You can change this behavior in Settings."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = Color.White
                )
                Spacer(Modifier.height(84.dp))
                OnboardingMorphButton(
                    "Finish Tutorial",
                    !isTransitioning,
                    reduceMotion,
                    ::finishWithOutro,
                    Modifier.fillMaxWidth().onGloballyPositioned {
                        finishButtonBottomPx = it.boundsInRoot().bottom
                    }
                )
            }
            Canvas(Modifier.fillMaxSize()) {
                val ascent = (orbCycle.value / 0.62f).coerceIn(0f, 1f)
                val retract = ((orbCycle.value - 0.62f) / 0.28f).coerceIn(0f, 1f)
                val tailProgress = if (orbCycle.value <= 0.62f) ascent else 1f - retract
                val orbAlpha = if (orbCycle.value <= 0.90f) 1f
                    else ((1f - orbCycle.value) / 0.10f).coerceIn(0f, 1f)
                val tailLength = 120.dp.toPx() * tailProgress
                val orbX: Float
                val orbY: Float
                if (horizontalPagerEnabled) {
                    val startX = size.width * .90f
                    val peakX = size.width * .10f
                    orbX = startX - (startX - peakX) * ascent
                    orbY = (finishButtonBottomPx ?: (size.height * .68f)) + 18.dp.toPx()
                    if (tailLength > 0f && orbAlpha > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(Color.White.copy(alpha = .55f * orbAlpha), Color.Transparent),
                                startX = orbX,
                                endX = orbX + tailLength
                            ),
                            topLeft = Offset(orbX, orbY - 2.dp.toPx()),
                            size = Size(tailLength, 4.dp.toPx())
                        )
                    }
                } else {
                    val startY = size.height * .90f
                    val peakY = (finishButtonBottomPx ?: (size.height * .68f)) + 18.dp.toPx()
                    orbX = size.width / 2f
                    orbY = startY - (startY - peakY).coerceAtLeast(0f) * ascent
                    if (tailLength > 0f && orbAlpha > 0f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = .55f * orbAlpha), Color.Transparent),
                                startY = orbY,
                                endY = orbY + tailLength
                            ),
                            topLeft = Offset(orbX - 2.dp.toPx(), orbY),
                            size = Size(4.dp.toPx(), tailLength)
                        )
                    }
                }
                drawCircle(Color.White.copy(alpha = .25f * orbAlpha), 17.dp.toPx(), Offset(orbX, orbY))
                drawCircle(Color.White.copy(alpha = orbAlpha), 7.dp.toPx(), Offset(orbX, orbY))
            }
        }
    }
}

