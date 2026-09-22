package com.shine.auxi

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.shine.auxi.screens.AddAssesment
import com.shine.auxi.screens.GridPuzzleScreenPreview
import com.shine.auxi.screens.TestScreen
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.SecCont
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.launch

@Composable
fun MainAppScreen() {
    val screens = remember {
        listOf<@Composable () -> Unit>(
            { AddAssesment() },
            { TestScreen() },
            { GridPuzzleScreenPreview() }
        ).shuffled()
    }

    ExpandingVerticalPager(pageCount = Int.MAX_VALUE) { pageIndex ->
        screens[pageIndex % screens.size]()
    }
}
@Composable
fun ExpandingVerticalPager(
    modifier: Modifier = Modifier,
    pageCount: Int = 10,
    pageContent: @Composable (pageIndex: Int) -> Unit
) {
    var currentPage by remember { mutableIntStateOf(0) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val interpolation = remember { CubicBezierEasing(0.20f, 0.5f, 0f, 1f) }

    val dragY = remember { Animatable(0f) }
    val expansionProgress = remember { Animatable(0f) }
    var isExpanding by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val threshold = containerSize.height * 0.2f
    val dragProgress = if (threshold > 0f) (-dragY.value / threshold).coerceIn(0f, 1f) else 0f
    val hasNextPage = currentPage < pageCount - 1

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .onSizeChanged { containerSize = it }
            .draggable(
                enabled = !isExpanding && hasNextPage,
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    if (delta < 0 || dragY.value < 0) {
                        scope.launch {
                            dragY.snapTo((dragY.value + delta).coerceAtMost(0f))
                        }
                    }
                },
                onDragStopped = { velocity ->
                    val isFlingUp = velocity < -1000f
                    val isPastThreshold = -dragY.value >= threshold

                    if ((isPastThreshold || isFlingUp) && hasNextPage) {
                        isExpanding = true
                        scope.launch {
                            expansionProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 800, easing = interpolation)
                            )
                            currentPage++
                            expansionProgress.snapTo(0f)
                            dragY.snapTo(0f)
                            isExpanding = false
                        }
                    } else {
                        scope.launch {
                            dragY.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 700, easing = interpolation)
                            )
                        }
                    }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            pageContent(currentPage)
        }
        if ((dragY.value < 0f || isExpanding) && hasNextPage) {
            val density = LocalDensity.current
            val minSquarePx = with(density) { 100.dp.toPx() }
            val expansion = expansionProgress.value

            val totalWidth = containerSize.width.toFloat()
            val totalHeight = containerSize.height.toFloat()

            val currentWidthPx = minSquarePx + (totalWidth - minSquarePx) * expansion
            val currentHeightPx = minSquarePx + (totalHeight - minSquarePx) * expansion
            val currentCornerRadiusPx = with(density) { (100 * (1f - expansion)).dp.toPx() }

            val startY = totalHeight / 2f
            val levitationProgress = (dragProgress / 0.4f).coerceIn(0f, 1f)
            val currentOffsetY = if (isExpanding) 0f else startY * (1f - levitationProgress)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        clip = true
                        shape = GenericShape { size, _ ->
                            val left = (size.width - currentWidthPx) / 2f
                            val top = ((size.height - currentHeightPx) / 2f) + currentOffsetY
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(left, top, left + currentWidthPx, top + currentHeightPx),
                                    cornerRadius = CornerRadius(currentCornerRadiusPx)
                                )
                            )
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val innerScale = 1.30f - (expansion * 0.30f)
                            scaleX = innerScale
                            scaleY = innerScale
                        }
                ) {
                    pageContent(currentPage + 1)
                }
            }

            if (expansion < 0.99f) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = currentOffsetY
                            alpha = 1f - expansion
                        }
                        .size(
                            width = with(density) { currentWidthPx.toDp() },
                            height = with(density) { currentHeightPx.toDp() }
                        )
                        .clip(RoundedCornerShape(with(density) { (24 * (1f - expansion)).dp }))
                        .background(SecCont),
                    contentAlignment = Alignment.Center
                ) {
                    if (expansion < 0.5f) {
                        Text(
                            text = "Next",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextColor,
                            modifier = Modifier.graphicsLayer {
                                alpha = (1f - (expansion / 0.5f)).coerceIn(0f, 1f)
                            }
                        )
                    }
                }
            }
        }
    }
}