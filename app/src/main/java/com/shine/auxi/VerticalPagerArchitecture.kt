package com.shine.auxi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.shine.auxi.ui.theme.BackgroundColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun MainAppScreen() {
    val gachaManager = remember { GachaManager() }
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

    ExpandingVerticalPager(
        deck = gachaManager.activeDeck,
        pageCount = gachaManager.activeDeck.size,
        totalPoints = gachaManager.totalPoints,
        isRefreshing = isRefreshing,
        onRefresh = {
            scope.launch {
                isRefreshing = true
                try {
                    gachaManager.executePull()
                    delay(4_100.milliseconds)
                } finally {
                    isRefreshing = false
                }
            }
        },
    ) { pageIndex ->
        val profile = gachaManager.activeDeck.getOrNull(pageIndex % gachaManager.activeDeck.size)
        if (profile != null) {
            key(System.identityHashCode(profile)) {
                profile.Content { earnedPoints ->
                    gachaManager.addPoints(earnedPoints)
                }
            }
        }
    }
}
@Composable
fun ExpandingVerticalPager(
    modifier: Modifier = Modifier,
    deck: List<PagesProfiles> = emptyList(),
    pageCount: Int = 10,
    totalPoints: Float = 0f,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    pageContent: @Composable (pageIndex: Int) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { pageCount })
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val scoreListState = rememberLazyListState()
    val targetPointIndex = remember(totalPoints) {
        totalPoints.toInt().coerceIn(0, ScoreLibrary.lastIndex)
    }
    LaunchedEffect(deck) {
        if (pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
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
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                AnimatedVisibility(
                    visible = isRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp),
                    enter = fadeIn(tween(200, easing = Interpolation)) +
                            scaleIn(tween(300, easing = Interpolation), initialScale = 0.3f),
                    exit = fadeOut(tween(400, easing = Interpolation)) +
                            scaleOut(tween(400, easing = Interpolation), targetScale = 0f) +
                            slideOutVertically(tween(400, easing = Interpolation)) { fullHeight -> -fullHeight }
                ) {
                    LoadIndicator(
                        deck = deck,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }
        ) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val density = LocalDensity.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = (pageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                            val isNextIncomingPage = pageOffset > 0f && pageOffset <= 1f
                            val expansion = if (isNextIncomingPage) (1f - pageOffset).coerceIn(0f, 1f) else 1f

                            val minSquarePx = with(density) { 100.dp.toPx() }
                            val totalWidth = containerSize.width.toFloat()
                            val totalHeight = containerSize.height.toFloat()

                            val currentWidthPx = minSquarePx + (totalWidth - minSquarePx) * expansion
                            val currentHeightPx = minSquarePx + (totalHeight - minSquarePx) * expansion
                            val currentCornerRadiusPx = with(density) { (100 * (1f - expansion)).dp.toPx() }

                            val levitationProgress = (expansion / 0.6f).coerceIn(0f, 1f)
                            val startY = (totalHeight + currentHeightPx) / 2f
                            val currentOffsetY = if (expansion >= 1f) 0f else startY * (1f - levitationProgress)

                            if (isNextIncomingPage) {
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
                            } else {
                                clip = false
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pageOffset = (pageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                val isNextIncomingPage = pageOffset > 0f && pageOffset <= 1f
                                val expansion = if (isNextIncomingPage) (1f - pageOffset).coerceIn(0f, 1f) else 1f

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
    }
}