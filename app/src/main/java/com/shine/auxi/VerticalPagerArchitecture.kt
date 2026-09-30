package com.shine.auxi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.SecCont
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen() {
    val gachaManager = remember { GachaManager() }

    ExpandingVerticalPager(
        deck = gachaManager.activeDeck,
        pageCount = gachaManager.activeDeck.size,
        totalPoints = gachaManager.totalPoints,
        onRefresh = {
            gachaManager.executePull()
        }
    ) { pageIndex ->
        val profile = gachaManager.activeDeck.getOrNull(pageIndex % gachaManager.activeDeck.size)
        profile?.Content { earnedPoints ->
            gachaManager.addPoints(earnedPoints)
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpandingVerticalPager(
    modifier: Modifier = Modifier,
    deck: List<PagesProfiles> = emptyList(),
    pageCount: Int = 10,
    totalPoints: Float = 0f,
    onRefresh: () -> Unit,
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
    val flingVelocityThreshold = 1000f
    val dragProgress = if (threshold > 0f) (-dragY.value / threshold).coerceIn(0f, 1f) else 0f
    val hasNextPage = currentPage < pageCount - 1

    val pullToRefreshState = rememberPullToRefreshState()
    var isRefreshing by remember { mutableStateOf(false) }
    var animCompletionDeferred by remember { mutableStateOf<CompletableDeferred<Unit>?>(null) }

    val scoreListState = rememberLazyListState()
    val targetPointIndex = remember(totalPoints) {
        totalPoints.toInt().coerceIn(0, ScoreLibrary.lastIndex)
    }

    LaunchedEffect(deck) {
        currentPage = 0
    }

    LaunchedEffect(targetPointIndex) {
        scoreListState.animateScrollToItem(targetPointIndex)
    }

    // 1. Single source of truth for active page indices
    val visiblePages = if ((dragY.value < 0f || isExpanding) && hasNextPage) {
        listOf(currentPage, currentPage + 1)
    } else {
        listOf(currentPage)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .onSizeChanged { containerSize = it }
            .pointerInput(isExpanding, hasNextPage, containerSize, isRefreshing) {
                if (isExpanding || containerSize.height == 0) return@pointerInput
                val velocityTracker = VelocityTracker()

                detectVerticalDragGestures(
                    onDragEnd = {
                        val velocity = velocityTracker.calculateVelocity().y
                        if (dragY.value < 0f) {
                            val isPastThreshold = -dragY.value >= threshold
                            val isFlingUp = velocity < -flingVelocityThreshold
                            if ((isPastThreshold || isFlingUp) && hasNextPage) {
                                isExpanding = true
                                scope.launch {
                                    expansionProgress.animateTo(1f, tween(500, easing = interpolation))
                                    isExpanding = false
                                    expansionProgress.snapTo(0f)
                                    dragY.snapTo(0f)
                                    currentPage++
                                }
                            } else {
                                scope.launch {
                                    dragY.animateTo(0f, tween(700, easing = interpolation))
                                }
                            }
                        } else if (pullToRefreshState.distanceFraction > 0f) {
                            if (pullToRefreshState.distanceFraction >= 1f && !isRefreshing) {
                                scope.launch {
                                    isRefreshing = true
                                    pullToRefreshState.animateToThreshold()
                                    onRefresh()

                                    val deferred = CompletableDeferred<Unit>()
                                    animCompletionDeferred = deferred
                                    withTimeoutOrNull(2500.milliseconds) {
                                        deferred.await()
                                    }
                                    isRefreshing = false
                                    pullToRefreshState.animateToHidden()
                                }
                            } else {
                                scope.launch {
                                    pullToRefreshState.animateToHidden()
                                }
                            }
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        if ((dragAmount < 0f || dragY.value < 0f) && hasNextPage && pullToRefreshState.distanceFraction == 0f) {
                            change.consume()
                            scope.launch {
                                val newDragY = (dragY.value + dragAmount).coerceAtMost(0f)
                                dragY.snapTo(newDragY)
                            }
                        } else if ((dragAmount > 0f || pullToRefreshState.distanceFraction > 0f) && dragY.value == 0f && !isRefreshing) {
                            change.consume()
                            scope.launch {
                                val dragDeltaFraction = dragAmount / (containerSize.height * 0.25f)
                                val newFraction = (pullToRefreshState.distanceFraction + dragDeltaFraction).coerceIn(0f, 1.5f)
                                pullToRefreshState.snapTo(newFraction)
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // 2. Render all visible pages in ONE unified slot position
        visiblePages.forEach { pageIndex ->
            key(pageIndex) {
                val isNextPage = (pageIndex == currentPage + 1)

                val density = LocalDensity.current
                val expansion = expansionProgress.value
                val minSquarePx = with(density) { 100.dp.toPx() }
                val totalWidth = containerSize.width.toFloat()
                val totalHeight = containerSize.height.toFloat()

                val currentWidthPx = minSquarePx + (totalWidth - minSquarePx) * expansion
                val currentHeightPx = minSquarePx + (totalHeight - minSquarePx) * expansion
                val currentCornerRadiusPx = with(density) { (100 * (1f - expansion)).dp.toPx() }

                val levitationProgress = (dragProgress / 0.6f).coerceIn(0f, 1f)
                val startY = (totalHeight + currentHeightPx) / 2f
                val currentOffsetY = if (isExpanding) 0f else startY * (1f - levitationProgress)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isNextPage) {
                                Modifier.graphicsLayer {
                                    clip = true
                                    shape = GenericShape { size, _ ->
                                        val left = (size.width - currentWidthPx) / 2f
                                        val top = ((size.height - currentHeightPx) / 2f) + currentOffsetY
                                        addRoundRect(
                                            RoundRect(
                                                rect = Rect(
                                                    left,
                                                    top,
                                                    left + currentWidthPx,
                                                    top + currentHeightPx
                                                ),
                                                cornerRadius = CornerRadius(currentCornerRadiusPx)
                                            )
                                        )
                                    }
                                }
                            } else Modifier
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isNextPage) {
                                    Modifier.graphicsLayer {
                                        val innerScale = 1.20f - (expansion * 0.20f)
                                        scaleX = innerScale
                                        scaleY = innerScale
                                    }
                                } else Modifier
                            )
                    ) {
                        pageContent(pageIndex)
                    }
                }
            }
        }

        // Overlay decorations ("Skip Page" badge)
        if ((dragY.value < 0f || isExpanding) && hasNextPage) {
            val expansion = expansionProgress.value
            val density = LocalDensity.current
            val minSquarePx = with(density) { 100.dp.toPx() }
            val totalWidth = containerSize.width.toFloat()
            val totalHeight = containerSize.height.toFloat()
            val currentWidthPx = minSquarePx + (totalWidth - minSquarePx) * expansion
            val currentHeightPx = minSquarePx + (totalHeight - minSquarePx) * expansion
            val levitationProgress = (dragProgress / 0.6f).coerceIn(0f, 1f)
            val startY = (totalHeight + currentHeightPx) / 2f
            val currentOffsetY = if (isExpanding) 0f else startY * (1f - levitationProgress)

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
                        .clip(RoundedCornerShape((24 * (1f - expansion)).dp))
                        .background(SecCont),
                    contentAlignment = Alignment.Center
                ) {
                    if (expansion < 0.5f) {
                        Text(
                            text = "Skip Page",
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

        // Pull to refresh spinner
        val pullFraction = pullToRefreshState.distanceFraction
        if (pullFraction > 0f || isRefreshing) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        translationY = (pullFraction * 90.dp.toPx()).coerceAtMost(60.dp.toPx())
                        scaleX = pullFraction.coerceIn(0.2f, 1f)
                        scaleY = pullFraction.coerceIn(0.2f, 1f)
                        alpha = pullFraction.coerceIn(0f, 1f)
                    },
                contentAlignment = Alignment.Center
            ) {
                LoadIndicator(
                    deck = deck,
                    modifier = Modifier.size(64.dp),
                    onAnimationComplete = {
                        animCompletionDeferred?.complete(Unit)
                    }
                )
            }
        }

        // Points counter
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 16.dp, end = 16.dp)
        ) {
            NumberContainer(
                Items = ScoreLibrary,
                State = scoreListState,
                Width = 55.dp,
                IsScrollEnabled = false,
                ValueShift = {}
            )
        }
    }
}