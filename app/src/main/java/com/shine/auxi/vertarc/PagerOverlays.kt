package com.shine.auxi

import android.annotation.SuppressLint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinButtonColors
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.IsAuxiDarkTheme
import com.shine.auxi.ui.theme.TextColor
import com.shine.auxi.vertarc.UniversalStatusChip
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

internal class SubmissionReveal(
    val key: String,
    val pageId: Long,
    val grade: AssessmentGrade,
    val points: Float,
    val outcomeTitle: String,
    val pointEvents: List<Pair<String, Float>>,
    val timeSeconds: Int? = null,
    val hasteBonusPoints: Float? = null
) {
    val closeProgress = Animatable(0f)
    var isShown by mutableStateOf(false)
    var isReviewing by mutableStateOf(false)
}
private enum class AnimPhase {
    HIDDEN, COVER, HOLD, REVEAL
}

fun centeredExpansionRect(
    canvasSize: Size,
    progress: Float,
    initialSizePx: Float
): Rect {
    val normalizedProgress = progress.coerceIn(0f, 1f)
    val width = initialSizePx +
        (canvasSize.width - initialSizePx).coerceAtLeast(0f) * normalizedProgress
    val height = initialSizePx +
        (canvasSize.height - initialSizePx).coerceAtLeast(0f) * normalizedProgress
    return Rect(
        left = (canvasSize.width - width) / 2f,
        top = (canvasSize.height - height) / 2f,
        right = (canvasSize.width + width) / 2f,
        bottom = (canvasSize.height + height) / 2f
    )
}

@Composable
fun LoadingOverlay(
    isVisible: Boolean,
    isShufflingComplete: Boolean,
    pointsUsed: Float,
    onRevealStarted: () -> Unit = {},
    onRevealComplete: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    var phase by remember { mutableStateOf(AnimPhase.HIDDEN) }
    val coverProgress = remember { Animatable(0f) }
    val revealProgress = remember { Animatable(0f) }
    var textAnimationStarted by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible, reduceMotion) {
        if (!isVisible) {
            textAnimationStarted = false
            phase = AnimPhase.HIDDEN
            coverProgress.snapTo(0f)
            revealProgress.snapTo(0f)
            return@LaunchedEffect
        }
        phase = AnimPhase.COVER
        textAnimationStarted = false
        coverProgress.snapTo(0f)
        revealProgress.snapTo(1f)
        val coverDuration = motionDuration(700, reduceMotion)
        val revealDuration = motionDuration(700, reduceMotion)
        coverProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = coverDuration,
                easing = motionEasing(reduceMotion)
            )
        )
        phase = AnimPhase.HOLD
        textAnimationStarted = true
        delay((5000 - coverDuration - 700).coerceAtLeast(0).toLong().milliseconds)
        onRevealStarted()
        phase = AnimPhase.REVEAL
        revealProgress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = revealDuration,
                easing = motionEasing(reduceMotion)
            )
        )
        phase = AnimPhase.HIDDEN
    }
    LaunchedEffect(isVisible, isShufflingComplete, phase) {
        if (isVisible && isShufflingComplete && phase == AnimPhase.HIDDEN) {
            onRevealComplete()
        }
    }
    if (!isVisible || phase == AnimPhase.HIDDEN) return
    val usedText = if (pointsUsed % 1f == 0f) {
        pointsUsed.toInt().toString()
    } else {
        pointsUsed.toString()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        val bc = BackgroundColor
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            val initialSize = 10.dp.toPx()
            when (phase) {
                AnimPhase.COVER -> {
                    val rect = centeredExpansionRect(size, coverProgress.value, initialSize)
                    drawRoundRect(
                        color = bc,
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.width, rect.height),
                        cornerRadius = CornerRadius(
                            x = 24.dp.toPx(),
                            y = 24.dp.toPx()
                        )
                    )
                }
                AnimPhase.HOLD -> {
                    drawRect(color = bc)
                }
                AnimPhase.REVEAL -> {
                    val rect = centeredExpansionRect(size, revealProgress.value, initialSize)
                    drawRoundRect(
                        color = bc,
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.width, rect.height),
                        cornerRadius = CornerRadius(
                            x = 24.dp.toPx(),
                            y = 24.dp.toPx()
                        )
                    )
                }
                AnimPhase.HIDDEN -> Unit
            }
        }
        if (phase == AnimPhase.HOLD || phase == AnimPhase.REVEAL) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (phase == AnimPhase.REVEAL) {
                            val rect = centeredExpansionRect(
                                canvasSize = size,
                                progress = revealProgress.value,
                                initialSizePx = 0f
                            )
                            val clipShape = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = rect,
                                        cornerRadius = CornerRadius(24.dp.toPx())
                                    )
                                )
                            }
                            clipPath(clipShape) { this@drawWithContent.drawContent() }
                        } else {
                            drawContent()
                        }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FloatingLoadingText(
                        text = "Shuffling Your Decks and Loading Them In",
                        color = TextColor,
                        start = textAnimationStarted,
                        style = MaterialTheme.typography.displayMedium
                    )
                    FloatingLoadingText(
                        text = "Used: $usedText Points",
                        color = TextColor,
                        start = textAnimationStarted,
                        delayMillis = 1000L,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}
@SuppressLint("UseOfNonLambdaOffsetOverload")
@Composable
private fun FloatingLoadingText(
    text: String,
    color: Color,
    start: Boolean,
    delayMillis: Long = 0L,
    style: TextStyle
) {
    val reduceMotion = LocalReduceMotion.current
    val offsetY = remember { Animatable(24f) }
    val textAlpha = remember { Animatable(0f) }
    LaunchedEffect(start, reduceMotion) {
        if (!start) {
            offsetY.snapTo(24f)
            textAlpha.snapTo(0f)
            return@LaunchedEffect
        }
        delay(delayMillis.milliseconds)
        kotlinx.coroutines.coroutineScope {
            launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = motionDuration(650, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
            }
            launch {
                textAlpha.animateTo(
                    1f,
                    tween(
                        durationMillis = motionDuration(100, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
                textAlpha.animateTo(
                    0.2f,
                    tween(
                        durationMillis = motionDuration(80, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
                textAlpha.animateTo(
                    1f,
                    tween(
                        durationMillis = motionDuration(100, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
                textAlpha.animateTo(
                    0.45f,
                    tween(
                        durationMillis = motionDuration(100, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
                textAlpha.animateTo(
                    1f,
                    tween(
                        durationMillis = motionDuration(270, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
            }
        }
    }
    Text(
        text = text,
        color = color,
        style = style,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .offset(y = offsetY.value.dp)
            .graphicsLayer {
                alpha = textAlpha.value
            }
    )
}

@Composable
internal fun SubmissionCompletionOverlay(
    reveal: SubmissionReveal,
    horizontalPagerEnabled: Boolean,
    isCurrentPage: Boolean,
    isLastPage: Boolean,
    autoAdvanceEnabled: Boolean,
    onAutoAdvance: () -> Unit,
    onReview: () -> Unit
) {
    val playSoundProfile = LocalSoundProfilePlayer.current
    val reduceMotion = LocalReduceMotion.current
    val showStaticContent = reveal.isShown
    val closeProgress = reveal.closeProgress
    val isActive = reveal.isShown
    val isReviewing = reveal.isReviewing
    var inactivityInteractionVersion by remember(reveal.key) { mutableIntStateOf(0) }
    var isOverlayPointerDown by remember(reveal.key) { mutableStateOf(false) }
    var refreshCountdown by remember(reveal.key) { mutableIntStateOf(5) }
    var hasManuallyAdvanced by remember(reveal.key) { mutableStateOf(false) }
    val autoAdvanceProgress = remember(reveal.key) { Animatable(0f) }
    val currentAutoAdvance = rememberUpdatedState(onAutoAdvance)
    val formattedPoints = if (reveal.points % 1f == 0f) {
        reveal.points.toInt().toString()
    } else {
        reveal.points.toString()
    }
    val formattedHasteBonus = reveal.hasteBonusPoints?.let { points ->
        if (points % 1f == 0f) points.toInt().toString() else points.toString()
    }
    val formattedTime = reveal.timeSeconds?.let(::formatElapsedTime)
    val swipePrompt = if (horizontalPagerEnabled) {
        "Swipe Left or Right to continue"
    } else {
        "Swipe Up or Down to continue"
    }

    LaunchedEffect(
        reveal.key,
        isActive,
        isCurrentPage,
        isLastPage,
        autoAdvanceEnabled,
        isReviewing,
        inactivityInteractionVersion,
        isOverlayPointerDown,
        hasManuallyAdvanced
    ) {
        autoAdvanceProgress.snapTo(0f)
        refreshCountdown = 5
        if (!isActive || !isCurrentPage || !autoAdvanceEnabled || isReviewing ||
            isOverlayPointerDown || hasManuallyAdvanced
        ) {
            return@LaunchedEffect
        }
        coroutineScope {
            launch {
                autoAdvanceProgress.animateTo(
                    1f,
                    animationSpec = tween(durationMillis = 5_000, easing = LinearEasing)
                )
            }
            for (secondsRemaining in 5 downTo 1) {
                refreshCountdown = secondsRemaining
                delay(1_000L)
            }
        }
        if (isCurrentPage && !isReviewing) currentAutoAdvance.value()
    }

    LaunchedEffect(reveal.key, isActive) {
        if (isActive && closeProgress.value < 1f) {
            closeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motionDuration(650, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
        }
    }
    val bc = BackgroundColor
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(reveal.key) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    inactivityInteractionVersion++
                    isOverlayPointerDown = true
                    try {
                        do {
                            awaitPointerEvent()
                        } while (currentEvent.changes.any { it.pressed })
                    } finally {
                        isOverlayPointerDown = false
                        inactivityInteractionVersion++
                    }
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            drawRect(bc)
            val progress = closeProgress.value.coerceIn(0f, 1f)
            val holeWidth = size.width * (1f - progress)
            val holeHeight = size.height * (1f - progress)
            if (holeWidth > 0f && holeHeight > 0f) {
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(
                        x = (size.width - holeWidth) / 2f,
                        y = (size.height - holeHeight) / 2f
                    ),
                    size = Size(holeWidth, holeHeight),
                    cornerRadius = CornerRadius(24.dp.toPx()),
                    blendMode = BlendMode.Clear
                )
            }
        }
        if (isActive) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val progressChipColor = if (IsAuxiDarkTheme) Color.White else Color.Black
                val showsUpNext = !(autoAdvanceEnabled && isLastPage)
                UniversalStatusChip(
                    text = if (autoAdvanceEnabled && isLastPage) {
                        "Refresh in $refreshCountdown"
                    } else {
                        "Up Next"
                    },
                    background = progressChipColor.copy(
                        alpha = if (IsAuxiDarkTheme) 0.5f else 0.25f
                    ),
                    foreground = progressChipColor,
                    width = if (autoAdvanceEnabled && isLastPage) 148.dp else 104.dp,
                    modifier = Modifier.clickable(
                        enabled = showsUpNext && isCurrentPage && !isReviewing,
                        onClick = {
                            hasManuallyAdvanced = true
                            currentAutoAdvance.value()
                        }
                    ),
                    borderProgress = if (
                        autoAdvanceEnabled && isCurrentPage && !isReviewing && !isOverlayPointerDown
                    ) autoAdvanceProgress.value else 0f
                )
                if (showStaticContent) {
                    Text(
                        text = reveal.outcomeTitle,
                        color = TextColor,
                        style = MaterialTheme.typography.displayMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "$formattedPoints Points Gained",
                        color = TextColor,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    if (formattedTime != null && formattedHasteBonus != null) {
                        Text(
                            text = "Time: $formattedTime",
                            color = TextColor,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Extra Points Added for Haste: $formattedHasteBonus Points",
                            color = TextColor,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = swipePrompt,
                        color = TextColor,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                } else {
                    FloatingLoadingText(
                        text = reveal.outcomeTitle,
                        color = TextColor,
                        start = true,
                        style = MaterialTheme.typography.displayMedium
                    )
                    FloatingLoadingText(
                        text = "$formattedPoints Points Gained",
                        color = TextColor,
                        start = true,
                        delayMillis = 180L,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    if (formattedTime != null && formattedHasteBonus != null) {
                        FloatingLoadingText(
                            text = "Time: $formattedTime",
                            color = TextColor,
                            start = true,
                            delayMillis = 300L,
                            style = MaterialTheme.typography.titleLarge
                        )
                        FloatingLoadingText(
                            text = "Extra Points Added for Haste: $formattedHasteBonus Points",
                            color = TextColor,
                            start = true,
                            delayMillis = 420L,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    FloatingLoadingText(
                        text = swipePrompt,
                        color = TextColor,
                        start = true,
                        delayMillis = 360L,
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Button(
                    colors = SkinButtonColors(),
                    enabled = !isReviewing,
                    onClick = {
                        playSoundProfile(SoundProfiles.BUTTON)
                        onReview()
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("Review")
                }
            }
        }
    }
}
