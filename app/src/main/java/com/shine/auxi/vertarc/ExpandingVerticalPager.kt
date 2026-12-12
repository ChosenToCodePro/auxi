package com.shine.auxi.vertarc

import android.annotation.SuppressLint
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.shine.auxi.LoadIndicator
import com.shine.auxi.LoadingOverlay
import com.shine.auxi.ScoreLibrary
import com.shine.auxi.SoundProfiles
import com.shine.auxi.algorithms.DeckEntry
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.onboard.LongPressPagerTutorialOverlay
import com.shine.auxi.onboard.PostOnboardingTutorial
import com.shine.auxi.screens.EntityGuideHost
import com.shine.auxi.screens.LocalAutoLockExemptWheelGestureActive
import com.shine.auxi.screens.LocalOuterPagerIsHorizontal
import com.shine.auxi.screens.LocalPageBackgroundTopInset
import com.shine.auxi.screens.LocalPageSettled
import com.shine.auxi.screens.LocalPagerWheelGestureActive
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.skins.LocalSkinPageIndex
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinButtonColors
import com.shine.auxi.skins.SkinIconButtonColors
import com.shine.auxi.ui.theme.BackgroundColor
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

@Composable
fun ExpandingVerticalPager(
    modifier: Modifier = Modifier,
    ShowPostOnboardingTutorial: Boolean = false,
    ShowPagerDirectionTutorial: Boolean = false,
    ShowLongPressPagerTutorial: Boolean = false,
    PagerLocked: Boolean = false,
    PagerLockChipProgress: Float? = null,
    AutoLockPager: Boolean = false,
    onAutoLockPager: () -> Unit = {},
    onCancelAutoLockPager: () -> Unit = {},
    onPostOnboardingTutorialFinished: () -> Unit = {},
    onPagerDirectionTutorialFinished: () -> Unit = {},
    onLongPressPagerTutorialDismissed: () -> Unit = {},
    onLongPressPagerTutorialLock: () -> Unit = {},
    deck: List<DeckEntry> = emptyList(),
    pageCount: Int = deck.size,
    HorizontalPagerEnabled: Boolean = false,
    DemoModeEnabled: Boolean = false,
    Online: Boolean = false,
    IsSyncing: Boolean = false,
    IsSignedIn: Boolean = false,
    DisableLogin: Boolean = true,
    RefreshEventVersion: Int = 0,
    RefreshCompletedVersion: Int = 0,
    AverageTimerSeconds: Int? = null,
    HomeButtonRefreshEnabled: Boolean = true,
    ShowLoadingOverlay: Boolean = true,
    PullToRefreshEnabled: Boolean = true,
    PagerGestureExclusionEnabled: Boolean = false,
    ShowSubmitButton: Boolean = true,
    AutoAdvanceOnSubmit: Boolean = false,
    totalPoints: Float = 0f,
    lifetimePoints: Float = 0f,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onResetCurrentPage: (Int) -> Unit = {},
    onSubmitCurrentPage: (Int) -> Unit = {},
    isSubmitEnabled: (Int) -> Boolean = { true },
    isResetEnabled: (Int) -> Boolean = { true },
    onCurrentPageChanged: (Int) -> Unit = {},
    onRefreshingChange: (Boolean) -> Unit,
    isCommitted: Boolean,
    onCommittedChange: (Boolean) -> Unit,
    isShufflingComplete: Boolean,
    onShufflingCompleteChange: (Boolean) -> Unit,
    pointsUsed: Float,
    onRefreshAnimationComplete: () -> Unit,
    onAccountSignIn: suspend () -> Unit,
    onSignOut: suspend () -> Unit,
    onSettingsClick: () -> Unit = {},
    onProfileCardVisibilityChanged: (Boolean) -> Unit = {},
    rightHandedLayout: Boolean = true,
    onToggleHandedness: () -> Unit = {},
    pageOverlayContent: @Composable (
        pageIndex: Int,
        isCurrentPage: Boolean,
        autoAdvanceEnabled: Boolean,
        onAutoAdvance: () -> Unit
    ) -> Unit = { _, _, _, _ -> },
    pageContent: @Composable (pageIndex: Int) -> Unit
)  {
    val playSoundProfile = LocalSoundProfilePlayer.current
    val refreshState = rememberPullToRefreshState()
    val pagerState = rememberPagerState(pageCount = { pageCount })
    var autoLockExemptWheelGestureActive by remember { mutableStateOf(false) }
    val pullDownRefreshThresholdPx = with(LocalDensity.current) { 80.dp.toPx() }
    val HomeButtonScope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val HorizontalPagerFlingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = tween(
            durationMillis = motionDuration(500, reduceMotion),
            easing = motionEasing(reduceMotion)
        )
    )
    val GestureExclusionHeightPx = with(LocalDensity.current) { 200.dp.toPx() }
    val GestureExclusionWidthPx = with(LocalDensity.current) { 32.dp.toPx() }
    val deckPageIds = remember(deck) { deck.map { it.id } }
    val deckProfiles = remember(deck) { deck.map { it.profile } }
    val currentIsRefreshing = rememberUpdatedState(isRefreshing)
    val currentOnAutoLockPager = rememberUpdatedState(onAutoLockPager)
    val currentOnCancelAutoLockPager = rememberUpdatedState(onCancelAutoLockPager)
    LaunchedEffect(isRefreshing, isCommitted, deckPageIds) {
        if (isRefreshing && isCommitted && deck.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }
    LaunchedEffect(deckPageIds) {
        if (deck.isNotEmpty()) pagerState.scrollToPage(0)
    }
    LaunchedEffect(pagerState.currentPage) {
        onCurrentPageChanged(pagerState.currentPage)
    }
    LaunchedEffect(pagerState, AutoLockPager) {
        var previousRefreshing = currentIsRefreshing.value
        var observedPagerScroll = false
        snapshotFlow {
            Triple(
                pagerState.isScrollInProgress,
                pagerState.settledPage,
                currentIsRefreshing.value to autoLockExemptWheelGestureActive
            )
        }.collect { flowState ->
            val scrolling = flowState.first
            val settledPage = flowState.second
            val refreshing = flowState.third.first
            val wheelGestureExempt = flowState.third.second
            if (wheelGestureExempt) observedPagerScroll = false
            if (scrolling && !observedPagerScroll && !wheelGestureExempt) {
                observedPagerScroll = true
                currentOnCancelAutoLockPager.value()
            }
            val pagerHasSettled = observedPagerScroll && !scrolling
            val refreshReturnedToFirstPage =
                previousRefreshing && !refreshing && !scrolling && settledPage == 0
            if (pagerHasSettled || refreshReturnedToFirstPage) {
                if (AutoLockPager) currentOnAutoLockPager.value()
                observedPagerScroll = false
            }
            previousRefreshing = refreshing
        }
    }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var pagerWheelGestureActive by remember { mutableStateOf(false) }
    val currentPagerWheelGestureActive = rememberUpdatedState(pagerWheelGestureActive)
    val currentOnRefresh = rememberUpdatedState(onRefresh)
    val onPagerWheelGestureActive: (Boolean) -> Unit = remember {
        { active -> pagerWheelGestureActive = active }
    }
    val scoreListState = rememberLazyListState()
    val targetPointIndex = remember(totalPoints) {
        totalPoints.toInt().coerceIn(0, ScoreLibrary.lastIndex)
    }
    LaunchedEffect(targetPointIndex, reduceMotion) {
        if (scoreListState.firstVisibleItemIndex == targetPointIndex) return@LaunchedEffect
        if (reduceMotion) scoreListState.scrollToItem(targetPointIndex)
        else scoreListState.animateScrollToItem(targetPointIndex)
    }
    val RenderPage: @Composable (Int) -> Unit = { PageIndex ->
        val Density = LocalDensity.current
        val PageContentTopInset = with(Density) {
            (topBarHeightPx.toDp() - 40.dp).coerceAtLeast(0.dp) + 16.dp
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val PageOffset =
                        (PageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                    val IsIncomingPage = !reduceMotion && (
                        if (HorizontalPagerEnabled) {
                            pagerState.isScrollInProgress &&
                                PageIndex != pagerState.settledPage &&
                                abs(PageOffset) <= 1f
                        } else {
                            PageOffset > 0f && PageOffset <= 1f
                        }
                    )
                    val PageExpansion = if (IsIncomingPage) {
                        (1f - abs(PageOffset)).coerceIn(0f, 1f)
                    } else 1f

                    val MinSquarePx = with(Density) { 100.dp.toPx() }
                    val TotalWidth = containerSize.width.toFloat()
                    val TotalHeight = containerSize.height.toFloat()
                    val CurrentWidthPx = MinSquarePx +
                        (TotalWidth - MinSquarePx) * PageExpansion
                    val CurrentHeightPx = MinSquarePx +
                        (TotalHeight - MinSquarePx) * PageExpansion
                    val CurrentCornerRadiusPx = with(Density) {
                        (100 * (1f - PageExpansion)).dp.toPx()
                    }
                    val LevitationProgress = (PageExpansion / 0.6f).coerceIn(0f, 1f)
                    val StartX = (TotalWidth + CurrentWidthPx) / 2f
                    val StartY = (TotalHeight + CurrentHeightPx) / 2f
                    val CurrentOffsetX = if (HorizontalPagerEnabled && IsIncomingPage) {
                        sign(PageOffset) * StartX * (1f - LevitationProgress)
                    } else 0f
                    val CurrentOffsetY = if (!HorizontalPagerEnabled && IsIncomingPage) {
                        StartY * (1f - LevitationProgress)
                    } else 0f

                    clip = IsIncomingPage
                    if (IsIncomingPage) {
                        shape = GenericShape { Size, _ ->
                            val Left = (Size.width - CurrentWidthPx) / 2f + CurrentOffsetX
                            val Top = (Size.height - CurrentHeightPx) / 2f + CurrentOffsetY
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(
                                        Left,
                                        Top,
                                        Left + CurrentWidthPx,
                                        Top + CurrentHeightPx
                                    ),
                                    cornerRadius = CornerRadius(CurrentCornerRadiusPx)
                                )
                            )
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val PageOffset =
                            (PageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                        val IsIncomingPage = !reduceMotion && (
                            if (HorizontalPagerEnabled) {
                                pagerState.isScrollInProgress &&
                                    PageIndex != pagerState.settledPage &&
                                    abs(PageOffset) <= 1f
                            } else {
                                PageOffset > 0f && PageOffset <= 1f
                            }
                        )
                        val PageExpansion = if (IsIncomingPage) {
                            (1f - abs(PageOffset)).coerceIn(0f, 1f)
                        } else 1f
                        val InnerScale = if (IsIncomingPage) {
                            1.20f - (PageExpansion * 0.20f)
                        } else 1f
                        scaleX = InnerScale
                        scaleY = InnerScale
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = PageContentTopInset)
                ) {
                    EntityGuideHost {
                        CompositionLocalProvider(
                            LocalSkinPageIndex provides PageIndex,
                            LocalPageBackgroundTopInset provides PageContentTopInset,
                            LocalOuterPagerIsHorizontal provides HorizontalPagerEnabled,
                            LocalPagerWheelGestureActive provides onPagerWheelGestureActive,
                            LocalAutoLockExemptWheelGestureActive provides { active ->
                                autoLockExemptWheelGestureActive = active
                            },
                            LocalPageSettled provides (
                                PageIndex == pagerState.settledPage && !pagerState.isScrollInProgress
                            )
                        ) {
                            val pageForeground = LocalAuxiSkin.current.pageContentForeground(PageIndex)
                            if (pageForeground != null) {
                                val baseColors = MaterialTheme.colorScheme
                                MaterialTheme(
                                    colorScheme = baseColors.copy(
                                        onBackground = pageForeground,
                                        onSurface = pageForeground,
                                        onSurfaceVariant = pageForeground,
                                        onPrimary = pageForeground,
                                        onPrimaryContainer = pageForeground,
                                        onSecondary = pageForeground,
                                        onSecondaryContainer = pageForeground,
                                        onTertiary = pageForeground,
                                        onTertiaryContainer = Color.Black,
                                        onError = pageForeground
                                    )
                                ) {
                                    CompositionLocalProvider(LocalContentColor provides pageForeground) {
                                        pageContent(PageIndex)
                                    }
                                }
                            } else {
                                pageContent(PageIndex)
                            }
                        }
                    }
                }
            }
            pageOverlayContent(
                PageIndex,
                PageIndex == pagerState.currentPage,
                AutoAdvanceOnSubmit
            ) {
                if (PageIndex == pagerState.currentPage && !pagerState.isScrollInProgress) {
                    if (PageIndex == pageCount - 1) {
                        currentOnRefresh.value()
                    } else {
                        HomeButtonScope.launch {
                            if (reduceMotion) {
                                pagerState.scrollToPage(PageIndex + 1)
                            } else {
                                pagerState.animateScrollToPage(
                                    PageIndex + 1,
                                    animationSpec = tween(
                                        durationMillis = motionDuration(500, false),
                                        easing = motionEasing(false)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .onSizeChanged { containerSize = it },
        contentAlignment = Alignment.Center
    ) {
        val PagerModifier = Modifier
            .fillMaxSize()
            .then(
                if (PagerGestureExclusionEnabled) {
                    Modifier
                        .systemGestureExclusion { Coordinates ->
                            val ExclusionHeight = Coordinates.size.height
                                .toFloat()
                                .coerceAtMost(GestureExclusionHeightPx)
                            val Top = ((Coordinates.size.height - ExclusionHeight) / 2f)
                                .coerceAtLeast(0f)
                            Rect(
                                left = 0f,
                                top = Top,
                                right = Coordinates.size.width.toFloat()
                                    .coerceAtMost(GestureExclusionWidthPx),
                                bottom = Top + ExclusionHeight
                            )
                        }
                        .systemGestureExclusion { Coordinates ->
                            val ExclusionHeight = Coordinates.size.height
                                .toFloat()
                                .coerceAtMost(GestureExclusionHeightPx)
                            val Top = ((Coordinates.size.height - ExclusionHeight) / 2f)
                                .coerceAtLeast(0f)
                            val Right = Coordinates.size.width.toFloat()
                            Rect(
                                left = (Right - GestureExclusionWidthPx).coerceAtLeast(0f),
                                top = Top,
                                right = Right,
                                bottom = Top + ExclusionHeight
                            )
                        }
                } else {
                    Modifier
                }
            )
            .then(
                if (HorizontalPagerEnabled && PullToRefreshEnabled && !PagerLocked) {
                    Modifier.pointerInput(isRefreshing, true, false) {
                        if (isRefreshing || PagerLocked) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            var previous = down.position
                            var horizontalDistance = 0f
                            var verticalDistance = 0f
                            var rejected = down.position.y < topBarHeightPx
                            var refreshTriggered = false
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: break
                                val delta = change.position - previous
                                previous = change.position
                                horizontalDistance += delta.x
                                verticalDistance += delta.y
                                if (currentPagerWheelGestureActive.value) rejected = true
                                if (abs(horizontalDistance) > viewConfiguration.touchSlop &&
                                    abs(horizontalDistance) > abs(verticalDistance)
                                ) rejected = true
                                if (!rejected && !refreshTriggered &&
                                    verticalDistance > viewConfiguration.touchSlop &&
                                    verticalDistance > abs(horizontalDistance) &&
                                    verticalDistance >= pullDownRefreshThresholdPx
                                ) {
                                    refreshTriggered = true
                                    event.changes.forEach { it.consume() }
                                    currentOnRefresh.value()
                                } else if (refreshTriggered) {
                                    event.changes.forEach { it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                } else Modifier
            )
        val PagerPages: @Composable () -> Unit = {
            if (HorizontalPagerEnabled) {
                HorizontalPager(
                    state = pagerState,
                    modifier = PagerModifier,
                    userScrollEnabled = !pagerWheelGestureActive && !PagerLocked,
                    flingBehavior = HorizontalPagerFlingBehavior,
                    beyondViewportPageCount = 0,
                    key = { PageIndex -> deck.getOrNull(PageIndex)?.id ?: PageIndex }
                ) { PageIndex -> RenderPage(PageIndex) }
            } else {
                VerticalPager(
                    state = pagerState,
                    modifier = PagerModifier,
                    userScrollEnabled = !pagerWheelGestureActive && !PagerLocked,
                    flingBehavior = HorizontalPagerFlingBehavior,
                    beyondViewportPageCount = 0,
                    key = { PageIndex -> deck.getOrNull(PageIndex)?.id ?: PageIndex }
                ) { PageIndex -> RenderPage(PageIndex) }
            }
        }
        // Keep this wrapper mounted while the lock changes so page state is not disposed.
        if (PullToRefreshEnabled && !HorizontalPagerEnabled) {
            PullToRefreshBox(
                state = refreshState,
                isRefreshing = isRefreshing,
                onRefresh = { if (!PagerLocked) onRefresh() },
                modifier = Modifier.fillMaxSize(),
                indicator = {}
            ) {
                PagerPages()
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                PagerPages()
            }
        }
        TopBar(
            currentPoints = totalPoints,
            lifetimePoints = lifetimePoints,
            demoModeEnabled = DemoModeEnabled,
            online = Online,
            isSyncing = IsSyncing,
            isSignedIn = IsSignedIn,
            DisableLogin = DisableLogin,
            isRefreshing = isRefreshing,
            refreshEventVersion = RefreshEventVersion,
            refreshCompletedVersion = RefreshCompletedVersion,
            averageTimerSeconds = AverageTimerSeconds,
            pagerLocked = PagerLocked,
            lockChipProgress = PagerLockChipProgress,
            profileIconTint = LocalAuxiSkin.current.pageContentForeground(pagerState.settledPage),
            rightHandedLayout = rightHandedLayout,
            scoreListState = scoreListState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { topBarHeightPx = it.height },
            onSettingsClick = onSettingsClick,
            onProfileCardVisibilityChanged = onProfileCardVisibilityChanged,
            onToggleHandedness = onToggleHandedness,
            onAccountSignIn = onAccountSignIn,
            onSignedOut = onSignOut
        )
        BottomPagerControls(
            modifier = Modifier.align(Alignment.BottomCenter),
            pageCount = deck.size,
            pagerState = pagerState,
            horizontalPagerEnabled = HorizontalPagerEnabled,
            homeButtonRefreshEnabled = HomeButtonRefreshEnabled,
            showSubmitButton = ShowSubmitButton,
            rightHandedLayout = rightHandedLayout,
            onSubmitEnabled = isSubmitEnabled,
            onSubmit = onSubmitCurrentPage,
            onResetEnabled = isResetEnabled,
            onReset = onResetCurrentPage,
            onHome = {
                HomeButtonScope.launch {
                    if (reduceMotion) pagerState.scrollToPage(0)
                    else pagerState.animateScrollToPage(
                        0,
                        animationSpec = tween(
                            durationMillis = motionDuration(500, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        )
                    )
                    if (HomeButtonRefreshEnabled) onRefresh()
                }
            }
        )
        if (ShowLoadingOverlay) {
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
        }
        if (ShowPostOnboardingTutorial || ShowPagerDirectionTutorial) {
            PostOnboardingTutorial(
                reduceMotion = reduceMotion,
                horizontalPagerEnabled = HorizontalPagerEnabled,
                directionOnly = ShowPagerDirectionTutorial && !ShowPostOnboardingTutorial,
                onFinish = {
                    if (ShowPagerDirectionTutorial && !ShowPostOnboardingTutorial) {
                        onPagerDirectionTutorialFinished()
                    } else {
                        HomeButtonScope.launch {
                            if (reduceMotion) pagerState.scrollToPage(0)
                            else pagerState.animateScrollToPage(
                                0,
                                animationSpec = tween(
                                    durationMillis = motionDuration(500, reduceMotion),
                                    easing = motionEasing(reduceMotion)
                                )
                            )
                            onPostOnboardingTutorialFinished()
                        }
                    }
                },
                onNudgePager = { pageOffsetFraction, durationMillis ->
                    HomeButtonScope.launch {
                        pagerState.animateScrollToPage(
                            pagerState.currentPage,
                            animationSpec = tween(
                                durationMillis = motionDuration(durationMillis, reduceMotion),
                                easing = motionEasing(reduceMotion)
                            ),
                            pageOffsetFraction = pageOffsetFraction
                        )
                    }
                }
            )
        }
        if (ShowLongPressPagerTutorial) {
            LongPressPagerTutorialOverlay(
                reduceMotion = reduceMotion,
                onUnderstand = onLongPressPagerTutorialDismissed,
                onLongPressLock = onLongPressPagerTutorialLock
            )
        }
        val pullProgress = refreshState.distanceFraction.coerceIn(0f, 1f)
        val indicatorOffset = with(LocalDensity.current) {
            ((if (isRefreshing) 1f else pullProgress) * 100.dp.toPx()).toDp()
        }
        val indicatorAlpha = if (isRefreshing) 1f else pullProgress
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = indicatorOffset - 10.dp)
                .graphicsLayer {
                    alpha = indicatorAlpha.coerceIn(0f, 1f)
                }
        ) {
            LoadIndicator(
                deck = deckProfiles,
                isCommitted = isCommitted,
                isLoading = isRefreshing,
                refreshState = refreshState,
                modifier = Modifier.size(64.dp),
                onAnimationComplete = {
                    if (isCommitted) {
                        onShufflingCompleteChange(true)
                    }
                },
                onEpicRarityShown = { playSoundProfile(SoundProfiles.FIVESTAR) }
            )
        }
    }
}

@SuppressLint("UseOfNonLambdaOffsetOverload", "FrequentlyChangingValue")
@Composable
private fun BottomPagerControls(
    modifier: Modifier,
    pageCount: Int,
    pagerState: PagerState,
    horizontalPagerEnabled: Boolean,
    homeButtonRefreshEnabled: Boolean,
    showSubmitButton: Boolean,
    rightHandedLayout: Boolean,
    onSubmitEnabled: (Int) -> Boolean,
    onSubmit: (Int) -> Unit,
    onResetEnabled: (Int) -> Boolean,
    onReset: (Int) -> Unit,
    onHome: () -> Unit
) {
    val playSoundProfile = LocalSoundProfilePlayer.current
    val reduceMotion = LocalReduceMotion.current
    val navigationBarBottomInset = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    val bottomControlPadding = navigationBarBottomInset +
        if (navigationBarBottomInset >= 32.dp) 20.dp else 8.dp
    val homeInteractionSource = remember { MutableInteractionSource() }
    val homeIsPressed by homeInteractionSource.collectIsPressedAsState()
    val submitInteractionSource = remember { MutableInteractionSource() }
    val submitIsPressed by submitInteractionSource.collectIsPressedAsState()
    val submitPressScale by animateFloatAsState(
        targetValue = if (submitIsPressed) 0.96f else 1f,
        animationSpec = tween(
            durationMillis = motionDuration(110, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "SubmitButtonPress"
    )
    val sidePush by animateDpAsState(
        targetValue = if (submitIsPressed) 4.dp else 0.dp,
        animationSpec = tween(
            durationMillis = motionDuration(110, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "SubmitButtonSidePush"
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val tabletLandscape = maxWidth >= 600.dp && maxWidth > maxHeight
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomControlPadding)
            .height(64.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HomePagerButtonSlot(
            sidePush = sidePush,
            interactionSource = homeInteractionSource,
            homeButtonRefreshEnabled = homeButtonRefreshEnabled,
            onHome = onHome
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .clipToBounds()
        ) {
            for (pageIndex in 0 until pageCount) {
                val pageOffset =
                    (pageIndex - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                if (abs(pageOffset) <= 1.5f) {
                    val submitAvailable = onSubmitEnabled(pageIndex)
                    val submitAlpha by animateFloatAsState(
                        targetValue = if (submitAvailable) 1f else 0.42f,
                        animationSpec = tween(
                            durationMillis = motionDuration(220, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "SubmitButtonAvailability$pageIndex"
                    )
                    val resetAvailable = onResetEnabled(pageIndex)
                    val resetAlpha by animateFloatAsState(
                        targetValue = if (resetAvailable) 1f else 0.42f,
                        animationSpec = tween(
                            durationMillis = motionDuration(220, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "ResetButtonAvailability$pageIndex"
                    )
                    val resetInteractionSource = remember(pageIndex) {
                        MutableInteractionSource()
                    }
                    val resetIsPressed by resetInteractionSource.collectIsPressedAsState()
                    val submitHomeSqueeze by animateDpAsState(
                        targetValue = if (homeIsPressed) 6.dp else 0.dp,
                        animationSpec = tween(
                            durationMillis = motionDuration(130, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "HomeSubmitSqueeze$pageIndex"
                    )
                    val submitResetSqueeze by animateDpAsState(
                        targetValue = if (resetIsPressed) 6.dp else 0.dp,
                        animationSpec = tween(
                            durationMillis = motionDuration(130, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "ResetSubmitSqueeze$pageIndex"
                    )
                    val submitLabelOffset by animateDpAsState(
                        targetValue = when {
                            homeIsPressed -> 2.dp
                            resetIsPressed -> (-2).dp
                            else -> 0.dp
                        },
                        animationSpec = tween(
                            durationMillis = motionDuration(130, reduceMotion),
                            easing = motionEasing(reduceMotion)
                        ),
                        label = "SubmitLabelDirectionalOffset$pageIndex"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = if (horizontalPagerEnabled) {
                                    pageOffset * size.width
                                } else {
                                    0f
                                }
                                translationY = if (horizontalPagerEnabled) {
                                    0f
                                } else {
                                    pageOffset * size.height
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showSubmitButton && tabletLandscape) {
                            BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                                val submitButtonWidth = maxWidth * 0.58f
                                val submitButtonOffset by animateDpAsState(
                                    targetValue = if (rightHandedLayout) {
                                        maxWidth - submitButtonWidth
                                    } else 0.dp,
                                    animationSpec = tween(
                                        durationMillis = motionDuration(320, reduceMotion),
                                        easing = motionEasing(reduceMotion)
                                    ),
                                    label = "landscapeSubmitHandednessPosition"
                                )
                                Button(
                                    colors = SkinButtonColors(),
                                    onClick = {
                                        playSoundProfile(SoundProfiles.BUTTON)
                                        if (pagerState.currentPage == pageIndex &&
                                            !pagerState.isScrollInProgress
                                        ) {
                                            onSubmit(pageIndex)
                                        }
                                    },
                                    enabled = submitAvailable,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .offset(x = submitButtonOffset)
                                        .width(submitButtonWidth)
                                        .padding(horizontal = submitHomeSqueeze + submitResetSqueeze)
                                        .height(56.dp)
                                        .graphicsLayer {
                                            scaleY = submitPressScale
                                            alpha = submitAlpha
                                        },
                                    interactionSource = submitInteractionSource
                                ) {
                                    Text("Submit", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        } else if (showSubmitButton) {
                            Button(
                                colors = SkinButtonColors(),
                                onClick = {
                                    playSoundProfile(SoundProfiles.BUTTON)
                                    if (pagerState.currentPage == pageIndex &&
                                        !pagerState.isScrollInProgress
                                    ) {
                                        onSubmit(pageIndex)
                                    }
                                },
                                enabled = submitAvailable,
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = submitHomeSqueeze, end = submitResetSqueeze)
                                    .height(56.dp)
                                    .graphicsLayer {
                                        scaleX = 1f
                                        scaleY = submitPressScale
                                        alpha = submitAlpha
                                    },
                                interactionSource = submitInteractionSource
                            ) {
                                Text(
                                    "Submit",
                                    modifier = Modifier.offset(x = submitLabelOffset),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            colors = SkinIconButtonColors(filled = true),
                            onClick = {
                                playSoundProfile(SoundProfiles.BUTTON)
                                if (pagerState.currentPage == pageIndex &&
                                    !pagerState.isScrollInProgress
                                ) {
                                    onReset(pageIndex)
                                }
                            },
                            enabled = resetAvailable,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier
                                .size(56.dp)
                                .graphicsLayer {
                                    translationX = sidePush.toPx()
                                    alpha = resetAlpha
                                },
                            interactionSource = resetInteractionSource
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = "Reset current page"
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun HomePagerButtonSlot(
    sidePush: Dp,
    interactionSource: MutableInteractionSource,
    homeButtonRefreshEnabled: Boolean,
    onHome: () -> Unit
) {
    val playSoundProfile = LocalSoundProfilePlayer.current
    Box(
        modifier = Modifier.size(56.dp),
        contentAlignment = Alignment.Center
    ) {
        FilledIconButton(
            colors = SkinIconButtonColors(filled = true),
            onClick = {
                playSoundProfile(SoundProfiles.BUTTON)
                onHome()
            },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    translationX = -sidePush.toPx()
                },
            interactionSource = interactionSource
        ) {
            Icon(
                imageVector = Icons.Default.Home,
                contentDescription = if (homeButtonRefreshEnabled) {
                    "Return to first page and refresh deck"
                } else {
                    "Return to first page"
                }
            )
        }
    }
}

