package com.shine.auxi

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun LongPressPagerTutorialOverlay(
    reduceMotion: Boolean,
    onUnderstand: () -> Unit,
    onLongPressLock: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val reveal = remember { Animatable(1f) }
    val ringProgress = remember { Animatable(0f) }
    val currentOnLongPressLock = rememberUpdatedState(onLongPressLock)
    var isFinishing by remember { mutableStateOf(false) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            ringProgress.snapTo(0.5f)
        } else {
            while (true) {
                ringProgress.snapTo(0f)
                ringProgress.animateTo(1f, tween(1600, easing = LinearEasing))
                delay(180.milliseconds)
            }
        }
    }

    fun finish(useLongPress: Boolean) {
        if (isFinishing) return
        isFinishing = true
        scope.launch {
            reveal.animateTo(
                0f,
                tween(motionDuration(240, reduceMotion), easing = motionEasing(reduceMotion))
            )
            if (useLongPress) currentOnLongPressLock.value()
            else onUnderstand()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    var longPressTriggered = false
                    var hasMoved = false
                    val downTime = SystemClock.uptimeMillis()
                    do {
                        val event = withTimeoutOrNull(16L) {
                            awaitPointerEvent(PointerEventPass.Initial)
                        }
                        if (event != null) {
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: break
                            if ((change.position - down.position).getDistance() >
                                viewConfiguration.touchSlop
                            ) hasMoved = true
                        }
                        if (!hasMoved && !longPressTriggered &&
                            SystemClock.uptimeMillis() - downTime >=
                            viewConfiguration.longPressTimeoutMillis
                        ) {
                            longPressTriggered = true
                            finish(useLongPress = true)
                        }
                        if (longPressTriggered) event?.changes?.forEach { it.consume() }
                    } while (event?.changes?.any { it.pressed } != false)
                }
            }
            .drawWithContent {
                val width = size.width * reveal.value
                val height = size.height * reveal.value
                clipRect(
                    left = (size.width - width) / 2f,
                    top = (size.height - height) / 2f,
                    right = (size.width + width) / 2f,
                    bottom = (size.height + height) / 2f
                ) { this@drawWithContent.drawContent() }
            }
            .background(Color.Black.copy(alpha = 0.70f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val progress = ringProgress.value
            val radius = size.minDimension * 0.22f * (1f - progress)
            if (radius > 0f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.5f * progress),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
            }
            val orbCenter = Offset(size.width / 2f, size.height * 0.37f)
            drawCircle(Color.White.copy(alpha = 0.22f), 23.dp.toPx(), orbCenter)
            drawCircle(Color.White, 9.dp.toPx(), orbCenter)
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(88.dp))
            Text(
                "Long Press to Lock the Pager",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                color = Color.White
            )
            Text(
                "Touch and hold anywhere to lock page swipes. Long press again to unlock. You can change this behavior in Settings.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = Color.White
            )
            Spacer(Modifier.height(16.dp))
            OnboardingMorphButton(
                "I Understand",
                enabled = !isFinishing,
                reduceMotion = reduceMotion,
                onClick = { finish(useLongPress = false) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun OnboardingFloatingText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    progress: Float
) {
    val alpha = onboardingBlinkAlpha(progress)
    Text(
        text = text,
        style = style,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .offset(y = (24f * (1f - progress)).dp)
            .graphicsLayer { this.alpha = alpha }
    )
}

private fun onboardingBlinkAlpha(progress: Float): Float {
    val stops = listOf(0f, 0.17f, 0.34f, 0.56f, 0.76f, 1f)
    val values = listOf(0f, 1f, 0.2f, 1f, 0.45f, 1f)
    val index = (0 until stops.lastIndex).firstOrNull { progress <= stops[it + 1] }
        ?: (stops.lastIndex - 1)
    val localProgress = ((progress - stops[index]) / (stops[index + 1] - stops[index]))
        .coerceIn(0f, 1f)
    return values[index] + (values[index + 1] - values[index]) * localProgress
}
