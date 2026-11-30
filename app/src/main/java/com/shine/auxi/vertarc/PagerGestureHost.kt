package com.shine.auxi.vertarc
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shine.auxi.R
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.time.Duration.Companion.milliseconds
import com.shine.auxi.ui.theme.IsAuxiDarkTheme
@Composable
internal fun DoubleTapConfirmHost(
    enabled: Boolean,
    gestureEnabled: Boolean,
    longPressEnabled: Boolean,
    isPagerLocked: Boolean,
    tutorialLockRequest: Int,
    submissionVersion: Int,
    reduceMotion: Boolean,
    onPagerLockChanged: (Boolean) -> Unit,
    onOverlayVisibilityChanged: (Boolean) -> Unit = {},
    isDoubleTapExcluded: (Offset) -> Boolean = { false },
    onDoubleTap: () -> Boolean = { false },
    content: @Composable () -> Unit
) {
    var showOverlay by remember { mutableStateOf(false) }
    var trigger by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    var pagerLockHoldProgress by remember { mutableFloatStateOf(0f) }
    val pagerLockReveal = remember { Animatable(0f) }
    val pagerLockOutro = remember { Animatable(0f) }
    val pagerLockTextOutro = remember { Animatable(0f) }
    var showPagerLockedOverlay by remember { mutableStateOf(false) }
    var pagerLockOverlayTitle by remember { mutableStateOf("Pager is now Locked.") }
    var pagerLockOverlaySubtitle by remember {
        mutableStateOf("Long press again to unlock. You can change this behavior in settings.")
    }
    var pagerUnlockOverlayRequest by remember { mutableIntStateOf(0) }
    var handledPagerUnlockOverlayRequest by remember { mutableIntStateOf(0) }
    val currentOnDoubleTap = rememberUpdatedState(onDoubleTap)
    val currentOnPagerLockChanged = rememberUpdatedState(onPagerLockChanged)
    val currentPagerLocked = rememberUpdatedState(isPagerLocked)
    val currentDoubleTapExclusion = rememberUpdatedState(isDoubleTapExcluded)
    var hostRootPosition by remember { mutableStateOf(Offset.Zero) }
    val currentHostRootPosition = rememberUpdatedState(hostRootPosition)

    LaunchedEffect(showOverlay) {
        onOverlayVisibilityChanged(showOverlay)
    }

    LaunchedEffect(trigger, enabled) {
        if (trigger == 0) return@LaunchedEffect
        if (!enabled) {
            showOverlay = false
            progress.snapTo(0f)
            trigger = 0
            return@LaunchedEffect
        }

        showOverlay = true
        progress.snapTo(0f)
        val enterDuration = motionDuration(450, reduceMotion)
        val exitDuration = motionDuration(250, reduceMotion)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = enterDuration,
                easing = motionEasing(reduceMotion)
            )
        )
        delay((2000 - enterDuration - exitDuration).coerceAtLeast(0).milliseconds)
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = exitDuration,
                easing = motionEasing(reduceMotion)
            )
        )
        showOverlay = false
        trigger = 0
    }
    LaunchedEffect(submissionVersion) {
        if (submissionVersion > 0) trigger++
    }
    LaunchedEffect(isPagerLocked, pagerUnlockOverlayRequest, reduceMotion) {
        val showUnlockMessage = !isPagerLocked &&
            pagerUnlockOverlayRequest > handledPagerUnlockOverlayRequest
        if (!isPagerLocked && !showUnlockMessage) {
            showPagerLockedOverlay = false
            pagerLockReveal.snapTo(0f)
            pagerLockOutro.snapTo(0f)
            pagerLockTextOutro.snapTo(0f)
            handledPagerUnlockOverlayRequest = pagerUnlockOverlayRequest
            return@LaunchedEffect
        }
        if (showUnlockMessage) {
            handledPagerUnlockOverlayRequest = pagerUnlockOverlayRequest
        }
        pagerLockOverlayTitle = if (isPagerLocked) {
            "Pager is now Locked."
        } else {
            "Pager is now Unlocked."
        }
        pagerLockOverlaySubtitle = if (isPagerLocked) {
            "Long press again to unlock. You can change this behavior in settings."
        } else {
            "Long press again to lock. You can change this behavior in settings."
        }
        showPagerLockedOverlay = true
        pagerLockOutro.snapTo(0f)
        pagerLockTextOutro.snapTo(0f)
        pagerLockReveal.snapTo(0f)
        pagerLockReveal.animateTo(
            1f,
            tween(motionDuration(260, reduceMotion), easing = motionEasing(reduceMotion))
        )
        delay(650L.milliseconds)
        pagerLockTextOutro.animateTo(
            1f,
            tween(motionDuration(420, reduceMotion), easing = motionEasing(reduceMotion))
        )
        pagerLockOutro.animateTo(
            1f,
            tween(motionDuration(420, reduceMotion), easing = motionEasing(reduceMotion))
        )
        showPagerLockedOverlay = false
    }
    LaunchedEffect(longPressEnabled) {
        if (!longPressEnabled) pagerLockHoldProgress = 0f
    }
    LaunchedEffect(tutorialLockRequest, reduceMotion) {
        if (tutorialLockRequest == 0) return@LaunchedEffect
        pagerLockHoldProgress = 0f
        val startedAt = SystemClock.uptimeMillis()
        while (SystemClock.uptimeMillis() - startedAt < 850L) {
            delay(16L.milliseconds)
            pagerLockHoldProgress =
                ((SystemClock.uptimeMillis() - startedAt) / 850f).coerceIn(0f, 1f)
        }
        pagerLockHoldProgress = 1f
        currentOnPagerLockChanged.value(true)
        pagerLockHoldProgress = 0f
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { hostRootPosition = it.positionInRoot() }
            .pointerInput(gestureEnabled, longPressEnabled) {
                if (!gestureEnabled && !longPressEnabled) return@pointerInput
                val doubleTapTimeoutMillis = viewConfiguration.doubleTapTimeoutMillis
                val touchSlop = viewConfiguration.touchSlop
                val lockIndicatorDelayMillis = 350L
                val lockIndicatorDurationMillis = 850L
                var previousTapTime = 0L
                var previousTapPosition = Offset.Zero
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    var isTap = true
                    var upPosition = down.position
                    var holdCompleted = false
                    val downTime = SystemClock.uptimeMillis()
                    if (longPressEnabled) pagerLockHoldProgress = 0f
                    do {
                        val event = withTimeoutOrNull(16L) {
                            awaitPointerEvent(PointerEventPass.Initial)
                        }
                        if (event != null) {
                            if (event.changes.size > 1) {
                                isTap = false
                                pagerLockHoldProgress = 0f
                            }
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: break
                            upPosition = change.position
                            if ((upPosition - down.position).getDistance() > touchSlop) {
                                isTap = false
                                pagerLockHoldProgress = 0f
                            }
                        }
                        val heldForMillis = SystemClock.uptimeMillis() - downTime
                        if (longPressEnabled && isTap && !holdCompleted) {
                            pagerLockHoldProgress =
                                ((heldForMillis - lockIndicatorDelayMillis).toFloat() /
                                    lockIndicatorDurationMillis.toFloat()).coerceIn(0f, 1f)
                            if (heldForMillis >=
                                lockIndicatorDelayMillis + lockIndicatorDurationMillis
                            ) {
                                holdCompleted = true
                                val wasLocked = currentPagerLocked.value
                                if (wasLocked) pagerUnlockOverlayRequest++
                                currentOnPagerLockChanged.value(!wasLocked)
                                pagerLockHoldProgress = 0f
                            }
                        }
                        if (holdCompleted) {
                            event?.changes?.forEach { it.consume() }
                        }
                    } while (event?.changes?.any { it.pressed } != false)

                    if (!holdCompleted) pagerLockHoldProgress = 0f
                    val isExcludedFromDoubleTap = currentDoubleTapExclusion.value(
                        currentHostRootPosition.value + down.position
                    )
                    if (!holdCompleted && isTap && gestureEnabled && !isExcludedFromDoubleTap) {
                        val now = SystemClock.uptimeMillis()
                        val isSecondTap = previousTapTime != 0L &&
                            now - previousTapTime <= doubleTapTimeoutMillis &&
                            (upPosition - previousTapPosition).getDistance() <= touchSlop
                        if (isSecondTap) {
                            currentOnDoubleTap.value()
                            previousTapTime = 0L
                        } else {
                            previousTapTime = now
                            previousTapPosition = upPosition
                        }
                    } else if (!holdCompleted) {
                        previousTapTime = 0L
                    }
                }
            }
    ) {
        content()
        if (pagerLockHoldProgress > 0f) {
            val holdIndicatorColor = if (!IsAuxiDarkTheme) {
                Color(0xFF202124)
            } else Color.White
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val holdProgress = pagerLockHoldProgress.coerceIn(0f, 1f)
                if (holdProgress > 0f) {
                    val startRadius = hypot(size.width.toDouble(), size.height.toDouble())
                        .toFloat() / 2f + 24.dp.toPx()
                    val radius = startRadius * (1f - holdProgress)
                    val edgeProgress = (
                        (startRadius - size.minDimension / 2f) / startRadius
                    ).coerceIn(0f, 1f)
                    val opacity = if (holdProgress <= edgeProgress) {
                        0.25f * (holdProgress / edgeProgress.coerceAtLeast(0.001f))
                    } else {
                        0.25f + 0.75f *
                            ((holdProgress - edgeProgress) / (1f - edgeProgress).coerceAtLeast(0.001f))
                    }.coerceIn(0f, 1f)
                    if (radius > 0f) {
                        drawCircle(
                            holdIndicatorColor.copy(alpha = 0.20f * opacity),
                            radius,
                            center
                        )
                        drawCircle(
                            holdIndicatorColor.copy(alpha = 0.75f * opacity),
                            radius,
                            center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            }
        }
        if (showPagerLockedOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = hypot(
                        size.width.toDouble(),
                        size.height.toDouble()
                    ).toFloat() / 2f * pagerLockReveal.value
                    if (radius > 0f) {
                        drawCircle(
                            Color.Black.copy(
                                alpha = 0.62f * pagerLockReveal.value *
                                    (1f - pagerLockOutro.value)
                            ),
                            radius,
                            center
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        pagerLockOverlayTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            alpha = pagerLockReveal.value * (1f - pagerLockTextOutro.value)
                            translationY = -48.dp.toPx() * pagerLockTextOutro.value
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        pagerLockOverlaySubtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            alpha = pagerLockReveal.value * (1f - pagerLockTextOutro.value)
                            translationY = 48.dp.toPx() * pagerLockTextOutro.value
                        }
                    )
                }
            }
        }
        if (showOverlay) {
            val currentProgress = progress.value
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f * currentProgress)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.confirm),
                    contentDescription = "Confirm",
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            translationY = -56.dp.toPx() * currentProgress
                        },
                    colorFilter = ColorFilter.tint(Color.White)
                )
                Text(
                    text = "Answer submitted.",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    modifier = Modifier.graphicsLayer {
                        translationY = 56.dp.toPx() * currentProgress
                        alpha = currentProgress
                    }
                )
            }
        }
    }
}
