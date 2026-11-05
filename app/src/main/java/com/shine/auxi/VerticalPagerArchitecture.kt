package com.shine.auxi
import android.annotation.SuppressLint
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.DeckEntry
import com.shine.auxi.algorithms.GachaManager
import com.shine.auxi.remote.AuthManager
import com.shine.auxi.remote.MaskEmail
import com.shine.auxi.screens.EntityContainer
import com.shine.auxi.screens.LocalPageBackgroundTopInset
import com.shine.auxi.screens.LocalVerticalPageSettled
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.settings.LocalSoundEnabled
import com.shine.auxi.settings.LocalVibrationEnabled
import com.shine.auxi.settings.MainSettingsUI
import com.shine.auxi.settings.ScoreStorage
import com.shine.auxi.settings.SettingsConfig
import com.shine.auxi.settings.groupedSettingsShape
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun MainAppScreen(
    settingsConfig: SettingsConfig
) {
    val settings by settingsConfig.current.collectAsState()
    val reduceMotion = settings.reduceMotion
    val scope = rememberCoroutineScope()
    val assessmentSessions = remember { mutableMapOf<Long, AssessmentSession>() }
    var isShufflingComplete by remember { mutableStateOf(false) }
    var pointsUsed by remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val gachaManager = remember { GachaManager(context, scope) }
    var showSettings by remember { mutableStateOf(false) }
    var isProfileCardOpen by remember { mutableStateOf(false) }
    var settingsIsHome by remember { mutableStateOf(true) }
    val settingsBackProgress = remember {
        Animatable(0f)
    }
    PredictiveBackHandler(
        enabled = showSettings && settingsIsHome
    ) { progress ->
        try {
            progress.collect { event ->
                settingsBackProgress.snapTo(event.progress)
            }
            settingsBackProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motionDuration(300, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
            showSettings = false
            settingsBackProgress.snapTo(0f)
        } catch (e: CancellationException) {
            settingsBackProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = motionDuration(300, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
            throw e
        }
    }
    var isRefreshing by remember { mutableStateOf(true) }
    var isCommitted by remember { mutableStateOf(false) }
    suspend fun runLoadingSequence(action: suspend () -> Unit) {
        isRefreshing = true
        isCommitted = false
        isShufflingComplete = false
        pointsUsed = 0f
        try {
            delay(1000L.milliseconds)
            action()
            isCommitted = true
        } catch (e: CancellationException) {
            isRefreshing = false
            isCommitted = false
            isShufflingComplete = false
            throw e
        } catch (_: Exception) {
            isRefreshing = false
            isCommitted = false
            isShufflingComplete = false
        }
    }
    LaunchedEffect(gachaManager) {
        runLoadingSequence {
            try {
                AuthManager.AwaitSession()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            if (AuthManager.IsSignedIn()) {
                try {
                    val loaded = gachaManager.loadAccountProgress()
                    if (loaded) {
                        gachaManager.retryPendingAssessmentRewards()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            gachaManager.initialize()
        }
    }
    val deck = gachaManager.activeDeck
    DoubleTapConfirmHost(
        enabled = settings.doubleTapToConfirmEnabled &&
            !showSettings && !isProfileCardOpen && !isRefreshing,
        reduceMotion = reduceMotion
    ) {
      CompositionLocalProvider(
          LocalReduceMotion provides reduceMotion,
          LocalSoundEnabled provides settings.soundEnabled,
          LocalVibrationEnabled provides settings.vibrationEnabled
      ) {
      Box(
        modifier = Modifier.fillMaxSize()
      ) {
        ExpandingVerticalPager(
            deck = deck,
            pageCount = deck.size,
            totalPoints = gachaManager.totalPoints,
            lifetimePoints = gachaManager.lifetimePoints,
            isRefreshing = isRefreshing,
            onRefreshingChange = { isRefreshing = it },
            isCommitted = isCommitted,
            onCommittedChange = { isCommitted = it },
            isShufflingComplete = isShufflingComplete,
            onShufflingCompleteChange = { isShufflingComplete = it },
            pointsUsed = pointsUsed,
            onRefreshAnimationComplete = {},
            onAccountSignIn = {
                scope.launch {
                    runLoadingSequence {
                        assessmentSessions.clear()
                        gachaManager.resetProgress()
                        try {
                            val loaded = gachaManager.loadAccountProgress()
                            if (loaded) {
                                gachaManager.retryPendingAssessmentRewards()
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                        }
                        gachaManager.initialize()
                    }
                }
            },
            onSignOut = {
                scope.launch {
                    runLoadingSequence {
                        assessmentSessions.clear()
                        gachaManager.resetProgress()
                        gachaManager.initialize()
                    }
                }
            },
            onRefresh = {
                if (!isRefreshing) {
                    scope.launch {
                        runLoadingSequence {
                            val pointsBefore = gachaManager.totalPoints
                            gachaManager.executePull()
                            pointsUsed = (
                                    pointsBefore - gachaManager.totalPoints
                                    ).coerceAtLeast(0f)
                        }
                    }
                }
            },
            onSettingsClick = {
                showSettings = true
            },
            onProfileCardVisibilityChanged = { isProfileCardOpen = it }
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
                            onEarnPoints = { eventId: String, earnedPoints: Float ->
                                gachaManager.addPoints(eventId, earnedPoints)
                            }
                        )
                    }
                } else {
                    key(entry.id) {
                        entry.profile.Content(
                            Prepared = null,
                            Session = null,
                            onEarnPoints = {eventId: String, earnedPoints: Float ->
                                gachaManager.addPoints(eventId, earnedPoints)
                            }
                        )
                    }
                }
            }
        }
        if (showSettings) {
            MainSettingsUI(
                settingsConfig = settingsConfig,
                onClose = {
                    scope.launch {
                        settingsBackProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = motionDuration(220, reduceMotion),
                                easing = motionEasing(reduceMotion)
                            )
                        )
                        showSettings = false
                        settingsBackProgress.snapTo(0f)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val progress = settingsBackProgress.value
                        val scale = 1f - progress
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - progress
                        shape = RoundedCornerShape(28.dp * progress)
                        clip = progress > 0f
                    },
                onHomeChanged = { isHome ->
                    settingsIsHome = isHome
                },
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
    lifetimePoints: Float = 0f,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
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
    pageContent: @Composable (pageIndex: Int) -> Unit
)  {
    val refreshState = rememberPullToRefreshState()
    val pagerState = rememberPagerState(pageCount = { pageCount })
    LaunchedEffect(isRefreshing, isCommitted, deck) {
        if (isRefreshing && isCommitted && deck.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var topBarHeightPx by remember { mutableIntStateOf(0) }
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
                beyondViewportPageCount = 0,
                key = { pageIndex ->
                    deck.getOrNull(pageIndex)?.id ?: pageIndex
                }
            ) { pageIndex ->
                val density = LocalDensity.current
                val pageContentTopInset = with(density) {
                    (topBarHeightPx.toDp() - 40.dp).coerceAtLeast(0.dp)
                }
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
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = pageContentTopInset)
                        ) {
                            CompositionLocalProvider(
                                LocalPageBackgroundTopInset provides pageContentTopInset,
                                LocalVerticalPageSettled provides (
                                    pageIndex == pagerState.settledPage && !pagerState.isScrollInProgress
                                )
                            ) {
                                pageContent(pageIndex)
                            }
                        }
                    }
                }
            }
        }
        TopBar(
            currentPoints = totalPoints,
            lifetimePoints = lifetimePoints,
            scoreListState = scoreListState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { topBarHeightPx = it.height },
            onSettingsClick = onSettingsClick,
            onProfileCardVisibilityChanged = onProfileCardVisibilityChanged,
            onAccountSignIn = onAccountSignIn,
            onSignedOut = onSignOut
        )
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
        AnimatedVisibility(
            visible = pagerState.currentPage > 0 && !isRefreshing,
            enter = fadeIn() + slideInVertically { fullHeight -> fullHeight },
            exit = fadeOut() + slideOutVertically { fullHeight -> fullHeight },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 40.dp, end = 16.dp)
        ) {
            FloatingActionButton(
                onClick = onRefresh,
                modifier = Modifier
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh deck"
                )
            }
        }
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
    val reduceMotion = LocalReduceMotion.current
    var phase by remember { mutableStateOf(AnimPhase.HIDDEN) }
    var screenSize by remember { mutableStateOf(IntSize.Zero) }

    val coverProgress = remember { Animatable(0f) }
    val revealProgress = remember { Animatable(0f) }
    var textAnimationStarted by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible, reduceMotion) {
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
                durationMillis = motionDuration(700, reduceMotion),
                easing = motionEasing(reduceMotion)
            )
        )
        phase = AnimPhase.HOLD
    }
    LaunchedEffect(isVisible, isShufflingComplete, reduceMotion) {
        if (!isVisible || !isShufflingComplete) return@LaunchedEffect
        snapshotFlow { phase }.first { it == AnimPhase.HOLD }
        textAnimationStarted = true
        delay((if (reduceMotion) 0L else 500L).milliseconds)
        textAnimationStarted = false
        phase = AnimPhase.REVEAL
        revealProgress.snapTo(0f)
        try {
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motionDuration(1000, reduceMotion),
                    easing = motionEasing(reduceMotion)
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
        val bc = BackgroundColor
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
fun TopBar(
    modifier: Modifier = Modifier,
    scoreListState: LazyListState,
    currentPoints: Float = 0f,
    lifetimePoints: Float = 0f,
    onSettingsClick: () -> Unit = {},
    onProfileCardVisibilityChanged: (Boolean) -> Unit = {},
    onAccountSignIn: suspend () -> Unit,
    onSignedOut: suspend () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val profileProgress = remember { Animatable(0f) }
    var isProfileExpanded by remember { mutableStateOf(false) }
    var isProfileCardVisible by remember { mutableStateOf(false) }
    var openSettingsAfterClose by remember { mutableStateOf(false) }
    var profileIconCenter by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(isProfileCardVisible) {
        onProfileCardVisibilityChanged(isProfileCardVisible)
    }

    LaunchedEffect(isProfileExpanded, reduceMotion) {
        val target = if (isProfileExpanded) 1f else 0f
        if (isProfileExpanded) isProfileCardVisible = true
        profileProgress.animateTo(
            targetValue = target,
            animationSpec = tween(
                durationMillis = motionDuration(250, reduceMotion),
                easing = motionEasing(reduceMotion)
            )
        )
        if (!isProfileExpanded) {
            isProfileCardVisible = false
            if (openSettingsAfterClose) {
                openSettingsAfterClose = false
                onSettingsClick()
            }
        }
    }
    fun closeProfile(openSettings: Boolean = false) {
        if (openSettings) openSettingsAfterClose = true
        isProfileExpanded = false
    }
    BackHandler(enabled = isProfileCardVisible) {
        closeProfile()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
    ) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(8.dp))
            EntityContainer(
                Items = ScoreLibrary,
                State = scoreListState,
                Width = 40.dp,
                VertScrollEnabled = false,
                ValueShift = {},
                TextSize = 20.sp,
                Role = BlockRole.SCORE
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { isProfileExpanded = true },
                modifier = Modifier.onGloballyPositioned { coordinates ->
                    val position = coordinates.positionInRoot()
                    profileIconCenter = Offset(
                        x = position.x + coordinates.size.width / 2f,
                        y = position.y + coordinates.size.height / 2f
                    )
                }
            ) {
                Icon(
                    painter = painterResource(R.drawable.account_circle),
                    contentDescription = "Open profile",
                    modifier = Modifier.size(25.dp),
                    tint = TextColor
                )
            }
        }
        if (isProfileCardVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.32f * profileProgress.value }
                    .clickable(enabled = isProfileExpanded) { closeProfile() }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(20.dp)
                    .widthIn(max = 420.dp)
                    .graphicsLayer {
                        val progress = profileProgress.value
                        val scale = 0.06f + 0.94f * progress
                        scaleX = scale
                        scaleY = scale
                        translationX =
                            (profileIconCenter.x - rootSize.width / 2f) * (1f - progress)
                        translationY =
                            (profileIconCenter.y - rootSize.height / 2f) * (1f - progress)
                        alpha = progress
                    }
            ) {
                ProfileAccountCard(
                    currentPoints = currentPoints,
                    lifetimePoints = lifetimePoints,
                    onSettingsClick = { closeProfile(openSettings = true) },
                    onDismiss = { closeProfile() },
                    onSignedIn = onAccountSignIn,
                    onSignedOut = onSignedOut
                )
            }
        }
    }
}
private enum class ProfileView {
    HOME,
    SIGN_IN,
    SIGN_UP,
    ACCOUNTS
}
@Composable
private fun ProfileAccountCard(
    currentPoints: Float,
    lifetimePoints: Float,
    onSettingsClick: () -> Unit,
    onDismiss: () -> Unit,
    onSignedIn: suspend () -> Unit,
    onSignedOut: suspend () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var view by remember { mutableStateOf(ProfileView.HOME) }
    var signedIn by remember {
        mutableStateOf(AuthManager.IsSignedIn())
    }
    var busy by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var savedEmails by remember {
        mutableStateOf(
            context.getSharedPreferences(
                "auxiliary_accounts",
                android.content.Context.MODE_PRIVATE
            ).getStringSet("emails", emptySet())
                ?.toList()
                ?: emptyList()
        )
    }
    fun rememberEmail(value: String) {
        val normalized = value.trim()
        if (normalized.isBlank()) return
        val updated = (savedEmails + normalized).distinct()
        savedEmails = updated
        context.getSharedPreferences(
            "auxiliary_accounts",
            android.content.Context.MODE_PRIVATE
        ).edit {
            putStringSet("emails", updated.toSet())
        }
    }
    fun runAuth(
        action: suspend () -> Unit,
        successMessage: String,
        dismissOnSuccess: Boolean = false
    ) {
        scope.launch {
            busy = true
            status = ""
            try {
                action()
                signedIn = AuthManager.IsSignedIn()
                val completedSignIn = signedIn &&
                        view in setOf(ProfileView.SIGN_IN, ProfileView.SIGN_UP)
                if (completedSignIn) {
                    onSignedIn()
                }
                status = successMessage
                if (signedIn) {
                    rememberEmail(email)
                    password = ""
                    view = ProfileView.HOME
                }
                if (dismissOnSuccess || completedSignIn) {
                    onDismiss()
                }
            } catch (error: Exception) {
                status = when (view) {
                    ProfileView.SIGN_IN -> {
                        val message = error.message.orEmpty()
                        if (
                            message.contains("invalid login credentials", ignoreCase = true) ||
                            message.contains("invalid credentials", ignoreCase = true)
                        ) {
                            "The email or password is incorrect. Please try again."
                        } else {
                            "We couldn't sign you in. Please check your connection and try again."
                        }
                    }
                    ProfileView.SIGN_UP -> {
                        val message = error.message.orEmpty()
                        when {
                            message.contains("already registered", ignoreCase = true) ||
                                    message.contains("user already exists", ignoreCase = true) ->
                                "An account with this email may already exist. Try signing in."
                            message.contains("password", ignoreCase = true) ->
                                "Your password doesn't meet the requirements. Please check it and try again."
                            else ->
                                "We couldn't create your account. Please check your details and try again."
                        }
                    }
                    else -> "Something went wrong. Please try again."
                }
            } finally {
                busy = false
            }
        }
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close profile"
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = "Profile avatar",
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = when (view) {
                    ProfileView.SIGN_IN -> "Sign in"
                    ProfileView.SIGN_UP -> "Create account"
                    ProfileView.ACCOUNTS -> "Manage accounts"
                    ProfileView.HOME -> "Your Account"
                },
                style = MaterialTheme.typography.headlineSmall
            )
            if (view == ProfileView.HOME) {
                Text(
                    text = if (signedIn) {
                        AuthManager.UserEmail()
                            ?.let { MaskEmail(it) }
                            ?: "Signed in"
                    } else {
                        "Currently Not Signed In"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileStat(
                        label = "Current points",
                        value = currentPoints,
                        icon = painterResource(R.drawable.award)
                    )
                    ProfileStat(
                        label = "Lifetime points",
                        value = lifetimePoints,
                        icon = painterResource(R.drawable.lifetime)
                    )
                }
                if (!signedIn) {
                    Button(
                        onClick = {
                            status = ""
                            view = ProfileView.SIGN_IN
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp),
                        shape = groupedSettingsShape(index = 0, itemCount = 3),
                    ) {
                        Text("Sign in")
                    }
                    OutlinedButton(
                        onClick = {
                            status = ""
                            view = ProfileView.SIGN_UP
                        },
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(min = 60.dp),
                        shape = groupedSettingsShape(index = 1, itemCount = 3),
                    ) {
                        Text("Create account")
                    }
                } else {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            runAuth(
                                action = {
                                    AuthManager.SignOut()
                                    onSignedOut()
                                    ScoreStorage.saveScore(context, 0f)
                                    ScoreStorage.saveLifetimeScore(context, 0f)
                                },
                                successMessage = "Signed out. Progress reset.",
                                dismissOnSuccess = true
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp),
                        shape = groupedSettingsShape(index = 0, itemCount = 2),
                    ) {
                        Text("Sign out")
                    }
                }
                OutlinedButton(
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp),
                    shape = groupedSettingsShape(
                        index = if (signedIn) 1 else 2,
                        itemCount = if (signedIn) 2 else 3
                    )
                ) {
                    Text("General settings")
                }
            }
            if (
                view == ProfileView.SIGN_IN ||
                view == ProfileView.SIGN_UP
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation =
                        PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = !busy &&
                            email.isNotBlank() &&
                            password.isNotBlank(),
                    onClick = {
                        if (view == ProfileView.SIGN_IN) {
                            runAuth(
                                action = {
                                    AuthManager.SignIn(email, password)
                                },
                                successMessage = "Signed in.",
                                dismissOnSuccess = true
                            )
                        } else {
                            runAuth(
                                action = {
                                    AuthManager.SignUp(email, password)
                                },
                                successMessage = "Account created."
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (busy) "Please wait..."
                        else if (view == ProfileView.SIGN_IN) {
                            "Sign in"
                        } else {
                            "Create account"
                        }
                    )
                }
                TextButton(
                    enabled = !busy,
                    onClick = {
                        status = ""
                        view = if (view == ProfileView.SIGN_IN) {
                            ProfileView.SIGN_UP
                        } else {
                            ProfileView.SIGN_IN
                        }
                    }
                ) {
                    Text(
                        if (view == ProfileView.SIGN_IN) {
                            "Need an account? Create one"
                        } else {
                            "Already registered? Sign in"
                        }
                    )
                }
                TextButton(
                    enabled = !busy,
                    onClick = { view = ProfileView.HOME }
                ) {
                    Text("Back")
                }
            }
            if (view == ProfileView.ACCOUNTS) {
                if (savedEmails.isEmpty()) {
                    Text("No previously used accounts.")
                }
                savedEmails.forEach { savedEmail ->
                    OutlinedButton(
                        onClick = {
                            email = savedEmail
                            password = ""
                            status = ""
                            view = ProfileView.SIGN_IN
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(savedEmail)
                    }
                }
                Text(
                    "Choose an email, then enter its password to sign in."
                )
                TextButton(
                    onClick = { view = ProfileView.HOME }
                ) {
                    Text("Back")
                }
            }
            if (busy) {
                CircularProgressIndicator()
            }
            if (status.isNotBlank()) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
@Composable
private fun ProfileStat(
    label: String,
    value: Float,
    icon: Painter
) {
    Card(
        shape = RoundedCornerShape(16.dp)
    ) {
        Row{
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .padding(2.dp)
            )
            Column(
                    modifier = Modifier.padding(5.dp),
            horizontalAlignment = Alignment.Start
            ) {
                Text(text = value.toString(), style = MaterialTheme.typography.titleLarge)
                Text(text = label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
@Composable
private fun DoubleTapConfirmHost(
    enabled: Boolean,
    reduceMotion: Boolean,
    content: @Composable () -> Unit
) {
    var showOverlay by remember { mutableStateOf(false) }
    var trigger by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }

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
        delay((3000 - enterDuration - exitDuration).coerceAtLeast(0).milliseconds)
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val doubleTapTimeoutMillis = viewConfiguration.doubleTapTimeoutMillis
                val touchSlop = viewConfiguration.touchSlop
                var previousTapTime = 0L
                var previousTapPosition = Offset.Zero
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    var isTap = true
                    var upPosition: Offset
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.size > 1) isTap = false
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: return@awaitEachGesture
                        upPosition = change.position
                        if ((upPosition - down.position).getDistance() > touchSlop) {
                            isTap = false
                        }
                    } while (event.changes.any { it.pressed })

                    if (isTap) {
                        val now = SystemClock.uptimeMillis()
                        val isSecondTap = previousTapTime != 0L &&
                            now - previousTapTime <= doubleTapTimeoutMillis &&
                            (upPosition - previousTapPosition).getDistance() <= touchSlop
                        if (isSecondTap) {
                            trigger++
                            previousTapTime = 0L
                        } else {
                            previousTapTime = now
                            previousTapPosition = upPosition
                        }
                    } else {
                        previousTapTime = 0L
                    }
                }
            }
    ) {
        content()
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
                    text = "Answer Locked. Proceeding...",
                    style = MaterialTheme.typography.displayMedium,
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
