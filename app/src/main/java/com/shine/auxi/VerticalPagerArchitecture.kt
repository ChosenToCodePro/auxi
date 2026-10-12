package com.shine.auxi
import android.annotation.SuppressLint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.PrimaryContainer
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
@Composable
fun MainAppScreen() {
    val scope = rememberCoroutineScope()
    val assessmentSessions = remember { mutableMapOf<Long, AssessmentSession>() }
    var isShufflingComplete by remember { mutableStateOf(false) }
    var pointsUsed by remember { mutableFloatStateOf(0f) }
    val gachaManager = remember { GachaManager() }
    var isRefreshing by remember { mutableStateOf(false) }
    var isCommitted by remember { mutableStateOf(false) }
    LaunchedEffect(gachaManager) { gachaManager.initialize() }
    val deck = gachaManager.activeDeck
    ExpandingVerticalPager(
        deck = deck,
        pageCount = deck.size,
        totalPoints = gachaManager.totalPoints,
        isRefreshing = isRefreshing,
        onRefreshingChange = { isRefreshing = it },
        isCommitted = isCommitted,
        onCommittedChange = { isCommitted = it },
        isShufflingComplete = isShufflingComplete,
        onShufflingCompleteChange = { isShufflingComplete = it },
        pointsUsed = pointsUsed,
        onRefreshAnimationComplete = {},
        onRefresh = {
            if (!isRefreshing) {
                scope.launch {
                    isRefreshing = true
                    isCommitted = false
                    isShufflingComplete = false
                    pointsUsed = 0f
                    try {
                        val pointsBefore = gachaManager.totalPoints
                        delay(1000L.milliseconds)
                        gachaManager.executePull()
                        pointsUsed = (
                                pointsBefore - gachaManager.totalPoints
                                ).coerceAtLeast(0f)
                        isCommitted = true
                    } catch (e: Exception) {
                        isCommitted = false
                        isRefreshing = false
                        isShufflingComplete = false
                    }
                }
            }
        },
        ){ pageIndex ->
        val entry = deck.getOrNull(pageIndex)
        if (entry != null) {
            val assessment = entry.assessment
            if (assessment != null) {
                val session = assessmentSessions.getOrPut(assessment.id) {
                    AssessmentSession(assessment)
                }
                key(entry.id) {
                    entry.profile.Content(
                        Prepared = assessment,
                        Session = session,
                        onEarnPoints = { earnedPoints: Float ->
                            gachaManager.addPoints(earnedPoints)
                        }
                    )
                }
            } else {
                key(entry.id) {
                    entry.profile.Content(
                        Prepared = null,
                        Session = null,
                        onEarnPoints = { earnedPoints: Float ->
                            gachaManager.addPoints(earnedPoints)
                        }
                    )
                }
            }
        }
    }
}
@Composable
fun ExpandingVerticalPager(
    modifier: Modifier = Modifier,
    deck: List<DeckEntry> = emptyList(),
    pageCount: Int = 10,
    totalPoints: Float = 0f,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onRefreshingChange: (Boolean) -> Unit,
    isCommitted: Boolean,
    onCommittedChange: (Boolean) -> Unit,
    isShufflingComplete: Boolean,
    onShufflingCompleteChange: (Boolean) -> Unit,
    pointsUsed: Float,
    onRefreshAnimationComplete: () -> Unit,
    pageContent: @Composable (pageIndex: Int) -> Unit
)  {
    val refreshState = rememberPullToRefreshState()
    val pagerState = rememberPagerState(pageCount = { pageCount })
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val scoreListState = rememberLazyListState()
    val targetPointIndex = remember(totalPoints) {
        totalPoints.toInt().coerceIn(0, ScoreLibrary.lastIndex)
    }
    LaunchedEffect(targetPointIndex) {
        scoreListState.animateScrollToItem(targetPointIndex)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .onSizeChanged { containerSize = it },
        contentAlignment = Alignment.Center
    ) {
        PullToRefreshBox(
            state = refreshState,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
            indicator ={}
        ) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 3,
                key = { pageIndex ->
                    deck.getOrNull(pageIndex)?.id ?: pageIndex
                }
            ) { pageIndex ->
            val density = LocalDensity.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset =
                                (pageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                            val isNextIncomingPage = pageOffset > 0f && pageOffset <= 1f
                            val expansion =
                                if (isNextIncomingPage) (1f - pageOffset).coerceIn(0f, 1f) else 1f

                            val minSquarePx = with(density) { 100.dp.toPx() }
                            val totalWidth = containerSize.width.toFloat()
                            val totalHeight = containerSize.height.toFloat()

                            val currentWidthPx =
                                minSquarePx + (totalWidth - minSquarePx) * expansion
                            val currentHeightPx =
                                minSquarePx + (totalHeight - minSquarePx) * expansion
                            val currentCornerRadiusPx =
                                with(density) { (100 * (1f - expansion)).dp.toPx() }

                            val levitationProgress = (expansion / 0.6f).coerceIn(0f, 1f)
                            val startY = (totalHeight + currentHeightPx) / 2f
                            val currentOffsetY =
                                if (expansion >= 1f) 0f else startY * (1f - levitationProgress)

                            if (isNextIncomingPage) {
                                clip = true
                                shape = GenericShape { size, _ ->
                                    val left = (size.width - currentWidthPx) / 2f
                                    val top =
                                        ((size.height - currentHeightPx) / 2f) + currentOffsetY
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
                            } else {
                                clip = false
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pageOffset =
                                    (pageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                val isNextIncomingPage = pageOffset > 0f && pageOffset <= 1f
                                val expansion = if (isNextIncomingPage) (1f - pageOffset).coerceIn(
                                    0f,
                                    1f
                                ) else 1f

                                if (isNextIncomingPage) {
                                    val innerScale = 1.20f - (expansion * 0.20f)
                                    scaleX = innerScale
                                    scaleY = innerScale
                                } else {
                                    scaleX = 1f
                                    scaleY = 1f
                                }
                            }
                    ) {
                        pageContent(pageIndex)
                    }
                }
            }
        }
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
                VertScrollEnabled = false,
                ValueShift = {}
            )
        }
        LoadingOverlay(
            isVisible = isRefreshing,
            isShufflingComplete = isShufflingComplete,
            pointsUsed = pointsUsed,
            onRevealComplete = {
                onCommittedChange(false)
                onRefreshingChange(false)
                onShufflingCompleteChange(false)
                onRefreshAnimationComplete()
            }
        )
        val pullProgress = refreshState.distanceFraction.coerceIn(0f, 1f)
        val indicatorOffset = with(LocalDensity.current) {
            (pullProgress * 100.dp.toPx()).toDp()
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = indicatorOffset - 10.dp)
                .graphicsLayer {
                    alpha = pullProgress.coerceIn(0f, 1f)
                }
        ) {
            LoadIndicator(
                deck = deck.map { it.profile },
                isCommitted = isCommitted,
                modifier = Modifier.size(64.dp),
                onAnimationComplete = {
                    if (isCommitted) {
                        onShufflingCompleteChange(true)
                    }
                }
            )
        }
    }
}
private enum class AnimPhase {
    HIDDEN, COVER, HOLD, REVEAL
}
@Composable
fun LoadingOverlay(
    isVisible: Boolean,
    isShufflingComplete: Boolean,
    pointsUsed: Float,
    onRevealComplete: () -> Unit
) {
    var phase by remember { mutableStateOf(AnimPhase.HIDDEN) }
    var screenSize by remember { mutableStateOf(IntSize.Zero) }

    val coverProgress = remember { Animatable(0f) }
    val revealProgress = remember { Animatable(0f) }
    var textAnimationStarted by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible) {
        if (!isVisible) {
            textAnimationStarted = true
            phase = AnimPhase.HIDDEN
            coverProgress.snapTo(0f)
            revealProgress.snapTo(0f)
            return@LaunchedEffect
        }
        textAnimationStarted = true
        phase = AnimPhase.COVER
        coverProgress.snapTo(0f)
        revealProgress.snapTo(0f)
        coverProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 700,
                easing = Interpolation
            )
        )
        phase = AnimPhase.HOLD
    }
    LaunchedEffect(isVisible, isShufflingComplete) {
        if (!isVisible || !isShufflingComplete || phase != AnimPhase.HOLD) {
            return@LaunchedEffect
        }
        textAnimationStarted = true
        delay(500L.milliseconds)
        textAnimationStarted = false
        phase = AnimPhase.REVEAL
        revealProgress.snapTo(0f)
        try {
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis =1000,
                    easing = Interpolation
                )
            )
        } finally {
        }
        textAnimationStarted=false
        onRevealComplete()    }
    if (!isVisible) return
    val usedText = if (pointsUsed % 1f == 0f) {
        pointsUsed.toInt().toString()
    } else {
        pointsUsed.toString()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { screenSize = it }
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
        val bc = PrimaryContainer
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            val initialSize = 10.dp.toPx()
            fun expandingRect(progress: Float): Rect {
                val width = initialSize +
                        (size.width - initialSize).coerceAtLeast(0f) * progress
                val height = initialSize +
                        (size.height - initialSize).coerceAtLeast(0f) * progress
                return Rect(
                    left = (size.width - width) / 2f,
                    top = (size.height - height) / 2f,
                    right = (size.width + width) / 2f,
                    bottom = (size.height + height) / 2f
                )
            }
            when (phase) {
                AnimPhase.COVER -> {
                    val rect = expandingRect(coverProgress.value)
                    drawRoundRect(
                        color = bc,
                        topLeft = androidx.compose.ui.geometry.Offset(rect.left, rect.top),
                        size = androidx.compose.ui.geometry.Size(rect.width, rect.height),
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
                    val rect = expandingRect(revealProgress.value)
                    val outside = androidx.compose.ui.graphics.Path().apply {
                        addRect(
                            Rect(
                                0f, 0f, size.width, size.height
                            )
                        )
                        addRoundRect(
                            RoundRect(
                                rect = rect,
                                cornerRadius = CornerRadius(
                                    x = 24.dp.toPx(),
                                    y = 24.dp.toPx()
                                )
                            )
                        )
                        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                    }
                    drawPath(path = outside, color = bc)
                }
                AnimPhase.HIDDEN -> Unit
            }
        }
        if (phase == AnimPhase.HOLD ||
            phase == AnimPhase.REVEAL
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
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextColor,
                    start = textAnimationStarted
                )
                FloatingLoadingText(
                    text = "Used: $usedText Points",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextColor,
                    start = textAnimationStarted,
                    delayMillis = 1000L
                )
            }
        }
    }
}
@SuppressLint("UseOfNonLambdaOffsetOverload")
@Composable
private fun FloatingLoadingText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    start: Boolean,
    delayMillis: Long = 0L
) {
    val offsetY = remember { Animatable(24f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(start) {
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
                        durationMillis = 650,
                        easing = Interpolation
                    )
                )
            }

            launch {
                // A quick ignition, followed by progressively softer flickers.
                textAlpha.animateTo(
                    1f,
                    tween(100, easing = Interpolation)
                )
                textAlpha.animateTo(
                    0.2f,
                    tween(80, easing = Interpolation)
                )
                textAlpha.animateTo(
                    1f,
                    tween(100, easing = Interpolation)
                )
                textAlpha.animateTo(
                    0.45f,
                    tween(100, easing = Interpolation)
                )
                textAlpha.animateTo(
                    1f,
                    tween(270, easing = Interpolation)
                )
            }
        }
    }

    Text(
        text = text,
        style = style,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .offset(y = offsetY.value.dp)
            .graphicsLayer {
                alpha = textAlpha.value
            }
    )
}