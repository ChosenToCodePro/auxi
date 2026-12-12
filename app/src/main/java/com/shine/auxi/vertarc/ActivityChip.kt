package com.shine.auxi.vertarc
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.BlockRole
import com.shine.auxi.DemoModeChip
import com.shine.auxi.R
import com.shine.auxi.ScoreLibrary
import com.shine.auxi.SoundProfiles
import com.shine.auxi.formatElapsedTime
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.screens.EntityContainer
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinButtonColors
import com.shine.auxi.skins.SkinIconButtonColors
import com.shine.auxi.ui.theme.IsAuxiDarkTheme
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun UniversalStatusChip(
    text: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier,
    width: Dp = 104.dp,
    borderProgress: Float = 0f,
    showLockIcon: Boolean = false
) {
    Surface(
        color = background,
        contentColor = foreground,
        shape = RoundedCornerShape(50),
        modifier = modifier.width(width).height(40.dp)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val p = borderProgress.coerceIn(0f, 1f)
                if (p > 0f) {
                    val stroke = 3.dp.toPx()
                    val left = stroke / 2f
                    val top = stroke / 2f
                    val right = size.width - stroke / 2f
                    val bottom = size.height - stroke / 2f
                    val radius = min((bottom - top) / 2f, (right - left) / 2f)
                    val straightX = (right - left - 2f * radius).coerceAtLeast(0f)
                    val straightY = (bottom - top - 2f * radius).coerceAtLeast(0f)
                    val arcLength = PI.toFloat() * radius / 2f
                    val pathLengths = listOf(
                        straightX, arcLength, straightY, arcLength,
                        straightX, arcLength, straightY, arcLength
                    )
                    val targetDistance = pathLengths.sum() * p
                    var distance = 0f
                    fun drawPartial(length: Float, pointAt: (Float) -> Offset) {
                        val endFraction = if (length > 0f) {
                            ((targetDistance - distance) / length).coerceIn(0f, 1f)
                        } else 0f
                        if (endFraction > 0f) {
                            val samples = (16f * endFraction).toInt().coerceAtLeast(1)
                            var previous = pointAt(0f)
                            for (sample in 1..samples) {
                                val next = pointAt(endFraction * sample / samples)
                                drawLine(Color.White, previous, next, strokeWidth = stroke, cap = StrokeCap.Round)
                                previous = next
                            }
                        }
                        distance += length
                    }
                    drawPartial(straightX) { f -> Offset(left + radius + straightX * f, top) }
                    drawPartial(arcLength) { f ->
                        val angle = (-90f + 90f * f) * PI.toFloat() / 180f
                        Offset(right - radius + radius * cos(angle.toDouble()).toFloat(), top + radius + radius * sin(angle.toDouble()).toFloat())
                    }
                    drawPartial(straightY) { f -> Offset(right, top + radius + straightY * f) }
                    drawPartial(arcLength) { f ->
                        val angle = 90f * f * PI.toFloat() / 180f
                        Offset(right - radius + radius * cos(angle.toDouble()).toFloat(), bottom - radius + radius * sin(angle.toDouble()).toFloat())
                    }
                    drawPartial(straightX) { f -> Offset(right - radius - straightX * f, bottom) }
                    drawPartial(arcLength) { f ->
                        val angle = (90f + 90f * f) * PI.toFloat() / 180f
                        Offset(left + radius + radius * cos(angle.toDouble()).toFloat(), bottom - radius + radius * sin(angle.toDouble()).toFloat())
                    }
                    drawPartial(straightY) { f -> Offset(left, bottom - radius - straightY * f) }
                    drawPartial(arcLength) { f ->
                        val angle = (180f + 90f * f) * PI.toFloat() / 180f
                        Offset(left + radius + radius * cos(angle.toDouble()).toFloat(), top + radius + radius * sin(angle.toDouble()).toFloat())
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (showLockIcon) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = foreground
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(text, color = foreground, style = MaterialTheme.typography.labelMedium, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun PagerLockedActivityChip(
    modifier: Modifier = Modifier,
    foregroundOverride: Color? = null
) {
    val lockChipColor = if (IsAuxiDarkTheme) Color.White else Color.Black
    UniversalStatusChip(
        text = "Pager Locked",
        background = lockChipColor.copy(alpha = if (IsAuxiDarkTheme) 0.5f else 0.25f),
        foreground = foregroundOverride ?: lockChipColor,
        modifier = modifier,
        width = 148.dp,
        borderProgress = 1f,
        showLockIcon = true
    )
}

@Composable
private fun OfflineActivityDot(
    dockedOffline: Boolean,
    progress: Float,
    behindProgress: Float,
    scoreBounds: Rect,
    rootOrigin: Offset,
    rootSize: IntSize
) {
    if (!dockedOffline && progress <= 0f) return
    Box(
        modifier = Modifier
            .offset {
                val besideScoreX = scoreBounds.right - rootOrigin.x + 6.dp.toPx()
                val behindScoreX = scoreBounds.center.x - rootOrigin.x - 4.dp.toPx()
                val targetX = besideScoreX + (behindScoreX - besideScoreX) * behindProgress
                val targetY = scoreBounds.center.y - rootOrigin.y - 4.dp.toPx()
                IntOffset(
                    x = (targetX - (1f - progress) * rootSize.width).roundToInt(),
                    y = targetY.roundToInt()
                )
            }
            .size(8.dp)
            .graphicsLayer {
                alpha = if (dockedOffline) 1f else (progress * 5f).coerceIn(0f, 1f)
            }
            .background(Color(0xFFC83D3D), CircleShape)
    )
}

private enum class TopBarStatus { ONLINE, OFFLINE, SYNCING }
private data class TopBarInput(
    val online: Boolean,
    val syncing: Boolean,
    val refreshing: Boolean,
    val refreshEventVersion: Int
)

/** Shared centered intro/outro clip: the border contracts or expands while the content stays its size. */
internal fun Modifier.introOutroClip(
    shape: Shape = RoundedCornerShape(50),
    progress: () -> Float
): Modifier = drawWithContent {
    val reveal = progress().coerceIn(0f, 1f)
    if (reveal <= 0f) return@drawWithContent
    if (reveal >= 1f) {
        drawContent()
        return@drawWithContent
    }

    val revealSize = Size(size.width * reveal, size.height * reveal)
    val shapeOutline = shape.createOutline(revealSize, layoutDirection, this)
    val shapePath = Path().apply {
        when (shapeOutline) {
            is Outline.Rectangle -> addRect(shapeOutline.rect)
            is Outline.Rounded -> addRoundRect(shapeOutline.roundRect)
            is Outline.Generic -> addPath(shapeOutline.path)
        }
    }
    val offset = Offset(
        x = (size.width - revealSize.width) / 2f,
        y = (size.height - revealSize.height) / 2f
    )
    val revealPath = Path().apply { addPath(shapePath, offset) }
    clipPath(revealPath) { this@drawWithContent.drawContent() }
}

@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    scoreListState: LazyListState,
    currentPoints: Float = 0f,
    lifetimePoints: Float = 0f,
    demoModeEnabled: Boolean = false,
    online: Boolean = false,
    isSyncing: Boolean = false,
    isSignedIn: Boolean = false,
    DisableLogin: Boolean = true,
    isRefreshing: Boolean = false,
    refreshEventVersion: Int = 0,
    refreshCompletedVersion: Int = 0,
    averageTimerSeconds: Int? = null,
    pagerLocked: Boolean = false,
    lockChipProgress: Float? = null,
    profileIconTint: Color? = null,
    rightHandedLayout: Boolean = true,
    onToggleHandedness: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onProfileCardVisibilityChanged: (Boolean) -> Unit = {},
    onAccountSignIn: suspend () -> Unit,
    onSignedOut: suspend () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val pagerLockForeground = if (IsAuxiDarkTheme || profileIconTint == Color.White) {
        Color.White
    } else Color.Black
    val profileCoroutineScope = rememberCoroutineScope()
    val accountNicknameSyncJob = remember { mutableStateOf<Job?>(null) }
    val profileProgress = remember { Animatable(0f) }
    val statusCoroutineScope = rememberCoroutineScope()
    val currentRefreshing = rememberUpdatedState(isRefreshing)
    val currentOnline = rememberUpdatedState(online)
    val currentTimerSeconds = rememberUpdatedState(averageTimerSeconds)
    val currentSignedIn = rememberUpdatedState(isSignedIn)
    val currentSyncing = rememberUpdatedState(isSyncing)
    val currentRefreshVersion = rememberUpdatedState(refreshEventVersion)
    val statusProgress = remember { Animatable(0f) }
    val timerProgress = remember { Animatable(0f) }
    val offlineDotProgress = remember { Animatable(0f) }
    val offlineDotBehindProgress = remember { Animatable(0f) }
    val unlockChipOutroProgress = remember { Animatable(1f) }
    val lockingChipRevealProgress = remember { Animatable(0f) }
    val lockedChipRevealProgress = remember { Animatable(0f) }
    var activeStatus by remember { mutableStateOf<TopBarStatus?>(null) }
    var dockedOffline by remember { mutableStateOf(false) }
    var isTimerChipMounted by remember { mutableStateOf(false) }
    var displayedTimerSeconds by remember { mutableIntStateOf(averageTimerSeconds ?: 0) }
    var handledPagerRefreshVersion by remember { mutableIntStateOf(0) }
    var statusDisplayJob by remember { mutableStateOf<Job?>(null) }
    var isRefreshStatusSequenceRunning by remember { mutableStateOf(false) }
    var showPagerLockedAnnouncement by remember { mutableStateOf(false) }
    var showUnlockChipOutro by remember { mutableStateOf(false) }
    var showLockingChip by remember { mutableStateOf(false) }
    var showLockedChip by remember { mutableStateOf(false) }
    var isProfileExpanded by remember { mutableStateOf(false) }
    var isProfileCardVisible by remember { mutableStateOf(false) }
    var openSettingsAfterClose by remember { mutableStateOf(false) }
    var profileIconCenter by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var profileCardSize by remember { mutableStateOf(IntSize.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var scoreBounds by remember { mutableStateOf(Rect.Zero) }
    val tabletLandscape = with(LocalDensity.current) {
        rootSize.width > rootSize.height && rootSize.width.toDp() >= 600.dp
    }
    val profileCardEdgePadding = if (tabletLandscape) 12.dp else 20.dp
    suspend fun dockOfflineDot() {
        dockedOffline = true
        offlineDotProgress.snapTo(0f)
        offlineDotProgress.animateTo(
            1f,
            tween(motionDuration(550, reduceMotion), easing = motionEasing(reduceMotion))
        )
    }
    suspend fun presentRecentStatus(status: TopBarStatus) {
        offlineDotBehindProgress.snapTo(0f)
        offlineDotProgress.snapTo(0f)
        dockedOffline = false
        timerProgress.animateTo(0f, tween(motionDuration(260, reduceMotion)))
        isTimerChipMounted = false
        activeStatus = status
        statusProgress.snapTo(0f)
        val transition = tween<Float>(motionDuration(260, reduceMotion), easing = motionEasing(reduceMotion))
        statusProgress.animateTo(1f, transition)
        delay((if (status == TopBarStatus.OFFLINE) 10_000L else 3_000L).milliseconds)
        statusProgress.animateTo(0f, transition)
        activeStatus = null
        if (status == TopBarStatus.OFFLINE && !currentOnline.value) dockOfflineDot()
        if (currentTimerSeconds.value != null) {
            isTimerChipMounted = true
            timerProgress.snapTo(0f)
            timerProgress.animateTo(1f, transition)
        }
    }
    fun showRecentStatuses(statuses: List<TopBarStatus>, refreshSequence: Boolean = false) {
        statusDisplayJob?.cancel()
        isRefreshStatusSequenceRunning = refreshSequence
        statusDisplayJob = statusCoroutineScope.launch {
            try {
                statuses.forEach { presentRecentStatus(it) }
            } finally {
                if (refreshSequence) isRefreshStatusSequenceRunning = false
            }
        }
    }
    LaunchedEffect(averageTimerSeconds) {
        averageTimerSeconds?.let { displayedTimerSeconds = it }
    }
    LaunchedEffect(lockChipProgress, pagerLocked) {
        if (lockChipProgress != null && lockChipProgress < 0f) {
            showUnlockChipOutro = true
            unlockChipOutroProgress.snapTo(1f)
        } else if (!pagerLocked && lockChipProgress == null && showUnlockChipOutro) {
            // The border has fully retracted with the hold. Keep the chip mounted briefly
            // and clip it closed along its rounded shape before removing it.
            unlockChipOutroProgress.animateTo(
                0f,
                tween(motionDuration(220, reduceMotion), easing = motionEasing(reduceMotion))
            )
            showUnlockChipOutro = false
        }
    }
    val lockingChipActive = lockChipProgress != null && lockChipProgress >= 0f && !pagerLocked
    LaunchedEffect(lockingChipActive, pagerLocked) {
        if (lockingChipActive) {
            showLockingChip = true
            lockingChipRevealProgress.snapTo(0f)
            lockingChipRevealProgress.animateTo(
                1f,
                tween(motionDuration(260, reduceMotion), easing = motionEasing(reduceMotion))
            )
        } else if (pagerLocked) {
            // A completed lock switches directly to the persistent locked chip.
            showLockingChip = false
            lockingChipRevealProgress.snapTo(0f)
        } else if (showLockingChip) {
            // Any interrupted lock sequence retracts the chip before it is removed.
            lockingChipRevealProgress.animateTo(
                0f,
                tween(motionDuration(220, reduceMotion), easing = motionEasing(reduceMotion))
            )
            showLockingChip = false
        }
    }
    LaunchedEffect(averageTimerSeconds != null) {
        if (averageTimerSeconds != null) {
            isTimerChipMounted = true
            timerProgress.animateTo(1f, tween(motionDuration(260, reduceMotion)))
        } else {
            timerProgress.animateTo(0f, tween(motionDuration(260, reduceMotion)))
            isTimerChipMounted = false
        }
    }
    LaunchedEffect(pagerLocked) {
        if (!pagerLocked) {
            showPagerLockedAnnouncement = false
            return@LaunchedEffect
        }
        showPagerLockedAnnouncement = true
        delay(3_000L.milliseconds)
        showPagerLockedAnnouncement = false
    }
    val lockedChipStatus = activeStatus
        ?.takeUnless { it == TopBarStatus.SYNCING && !currentSignedIn.value }
    val lockedChipActive = pagerLocked &&
        (showPagerLockedAnnouncement || averageTimerSeconds == null) &&
        lockedChipStatus == null &&
        !(currentOnline.value && currentSyncing.value && currentSignedIn.value)
    LaunchedEffect(lockedChipActive) {
        if (lockedChipActive) {
            showLockedChip = true
            lockedChipRevealProgress.snapTo(0f)
            lockedChipRevealProgress.animateTo(
                1f,
                tween(motionDuration(260, reduceMotion), easing = motionEasing(reduceMotion))
            )
        } else if (showLockedChip) {
            lockedChipRevealProgress.animateTo(
                0f,
                tween(motionDuration(220, reduceMotion), easing = motionEasing(reduceMotion))
            )
            showLockedChip = false
        }
    }
    LaunchedEffect(refreshEventVersion, refreshCompletedVersion) {
        if (
            refreshEventVersion !in (handledPagerRefreshVersion + 1)..refreshCompletedVersion
        ) return@LaunchedEffect
        handledPagerRefreshVersion = refreshEventVersion
        val recentEvents = if (currentOnline.value) {
            buildList {
                add(TopBarStatus.ONLINE)
                if (currentSignedIn.value) add(TopBarStatus.SYNCING)
            }
        } else listOf(TopBarStatus.OFFLINE)
        showRecentStatuses(recentEvents, refreshSequence = true)
    }
    LaunchedEffect(Unit) {
        var lastRefreshVersion = currentRefreshVersion.value
        var lastNetworkState: Pair<Boolean, Boolean>? = null
        snapshotFlow {
            TopBarInput(
                online = currentOnline.value,
                syncing = currentSyncing.value && currentSignedIn.value,
                refreshing = currentRefreshing.value,
                refreshEventVersion = currentRefreshVersion.value
            )
        }.collect { input ->
            val networkState = input.online to input.syncing
            if (input.refreshEventVersion != lastRefreshVersion) {
                lastRefreshVersion = input.refreshEventVersion
                lastNetworkState = networkState
            } else if (input.refreshing) {
                lastNetworkState = networkState
            } else {
                val previous = lastNetworkState
                val recentEvents = buildList {
                    if (previous == null || previous.first != input.online) {
                        add(if (input.online) TopBarStatus.ONLINE else TopBarStatus.OFFLINE)
                    }
                    val previousSyncing = previous?.second ?: false
                    val previousOnline = previous?.first ?: input.online
                    if (input.online && input.syncing && (!previousSyncing || !previousOnline)) {
                        add(TopBarStatus.SYNCING)
                    }
                }
                val refreshWillShowSyncing = isRefreshStatusSequenceRunning &&
                    recentEvents.all { it == TopBarStatus.SYNCING }
                if (recentEvents.isNotEmpty() && !refreshWillShowSyncing) {
                    showRecentStatuses(recentEvents)
                }
                lastNetworkState = networkState
            }
        }
    }

    LaunchedEffect(isProfileCardVisible) {
        onProfileCardVisibilityChanged(isProfileCardVisible)
    }

    LaunchedEffect(isProfileExpanded, reduceMotion) {
        val target = if (isProfileExpanded) 1f else 0f
        if (isProfileExpanded) isProfileCardVisible = true
        profileProgress.animateTo(
            targetValue = target,
            animationSpec = tween(
                durationMillis = motionDuration(400, reduceMotion),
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
            .onGloballyPositioned { rootOrigin = it.positionInRoot() }
    ) {
        if (demoModeEnabled) {
            DemoModeChip(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
            )
        }
        OfflineActivityDot(
            dockedOffline = dockedOffline,
            progress = offlineDotProgress.value,
            behindProgress = offlineDotBehindProgress.value,
            scoreBounds = scoreBounds,
            rootOrigin = rootOrigin,
            rootSize = rootSize
        )
        Row(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.onGloballyPositioned { scoreBounds = it.boundsInRoot() }
            ) {
                EntityContainer(
                    Items = ScoreLibrary,
                    State = scoreListState,
                    Width = 56.dp,
                    VertScrollEnabled = false,
                    TouchInput = false,
                    ValueShift = {},
                    TextSize = 20.sp,
                    Role = BlockRole.SCORE
                )
            }
            Box(
                modifier = Modifier
                    // Anchor the chip over the independent offline dot beside the score.
                    .padding(start = 6.dp)
                    .width(160.dp)
                    .height(40.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                val isLiveSyncing = currentOnline.value && currentSyncing.value && currentSignedIn.value
                val statusToShow = if (isLiveSyncing) TopBarStatus.SYNCING else {
                    activeStatus?.takeUnless { it == TopBarStatus.SYNCING && !currentSignedIn.value }
                }
                when {
                    lockChipProgress != null && lockChipProgress < 0f -> {
                        val lockChipColor = if (IsAuxiDarkTheme) Color.White else Color.Black
                        UniversalStatusChip(
                            text = "Unlocking Pager...",
                            background = lockChipColor.copy(alpha = if (IsAuxiDarkTheme) 0.5f else 0.25f),
                            foreground = pagerLockForeground,
                            width = 148.dp,
                            borderProgress = kotlin.math.abs(lockChipProgress)
                        )
                    }
                    showUnlockChipOutro -> {
                        val lockChipColor = if (IsAuxiDarkTheme) Color.White else Color.Black
                        UniversalStatusChip(
                            text = "Unlocking Pager...",
                            background = lockChipColor.copy(alpha = if (IsAuxiDarkTheme) 0.5f else 0.25f),
                            foreground = pagerLockForeground,
                            modifier = Modifier.introOutroClip { unlockChipOutroProgress.value },
                            width = 148.dp
                        )
                    }
                    showLockingChip -> {
                        val lockChipColor = if (IsAuxiDarkTheme) Color.White else Color.Black
                        UniversalStatusChip(
                            text = "Locking Pager...",
                            background = lockChipColor.copy(alpha = if (IsAuxiDarkTheme) 0.5f else 0.25f),
                            foreground = pagerLockForeground,
                            modifier = Modifier.introOutroClip { lockingChipRevealProgress.value },
                            width = 148.dp,
                            borderProgress = lockChipProgress?.coerceAtLeast(0f) ?: 0f
                        )
                    }
                    statusToShow != null -> {
                        val shownStatus = statusToShow
                        val statusColor = when (shownStatus) {
                            TopBarStatus.ONLINE -> Color(0xFF2E9D50)
                            TopBarStatus.OFFLINE -> Color(0xFFC83D3D)
                            TopBarStatus.SYNCING -> Color(0xFF4A90E2)
                        }
                        val statusTextColor = when (shownStatus) {
                            TopBarStatus.ONLINE -> if (IsAuxiDarkTheme) Color(0xFF76D995) else Color(0xFF176B35)
                            TopBarStatus.OFFLINE -> if (IsAuxiDarkTheme) Color(0xFFFF7A80) else Color(0xFFA51D25)
                            TopBarStatus.SYNCING -> if (IsAuxiDarkTheme) Color(0xFF80B9FF) else Color(0xFF1557A0)
                        }
                        Surface(
                            color = statusColor.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .width(88.dp)
                                .height(32.dp)
                                .then(
                                    if (isLiveSyncing) Modifier
                                    else Modifier
                                        .introOutroClip { statusProgress.value }
                                )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                Box(Modifier.size(6.dp).background(statusColor, CircleShape))
                                Text(
                                    text = when (shownStatus) {
                                        TopBarStatus.ONLINE -> "Online"
                                        TopBarStatus.OFFLINE -> "Offline"
                                        TopBarStatus.SYNCING -> "Syncing"
                                    },
                                    color = statusTextColor,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                    showLockedChip || lockedChipActive -> {
                        PagerLockedActivityChip(
                            foregroundOverride = pagerLockForeground,
                            modifier = Modifier.introOutroClip { lockedChipRevealProgress.value }
                        )
                    }
                    isTimerChipMounted && averageTimerSeconds != null -> {
                        val timerTextColor = if (IsAuxiDarkTheme) Color.White else Color.Black
                        Surface(
                            color = Color(0xFFFFC107).copy(alpha = 0.5f),
                            contentColor = timerTextColor,
                            shape = RoundedCornerShape(50),
                            border = if (pagerLocked) BorderStroke(2.dp, Color.White) else null,
                            modifier = Modifier
                                .width(if (pagerLocked) 112.dp else 88.dp)
                                .height(32.dp)
                                .introOutroClip { timerProgress.value }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                            ) {
                                if (pagerLocked) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = timerTextColor
                                    )
                                }
                                Text(
                                    text = formatElapsedTime(displayedTimerSeconds),
                                    color = timerTextColor,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                    pagerLocked -> PagerLockedActivityChip(
                        foregroundOverride = pagerLockForeground,
                        modifier = Modifier.introOutroClip { lockedChipRevealProgress.value }
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            val playSoundProfile = LocalSoundProfilePlayer.current
            if (tabletLandscape) {
                Button(
                    colors = SkinButtonColors(),
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        playSoundProfile(SoundProfiles.BUTTON)
                        onToggleHandedness()
                    }
                ) {
                    Text(
                        if (rightHandedLayout) "Switch to Left Hand" else "Switch to Right Hand"
                    )
                }
            }
            IconButton(
                colors = SkinIconButtonColors(filled = false),
                onClick = { playSoundProfile(SoundProfiles.BUTTON); isProfileExpanded = true },
                shapes = IconButtonDefaults.shapes(),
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
                    tint = profileIconTint ?: TextColor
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
                    .align(if (tabletLandscape) Alignment.CenterEnd else Alignment.Center)
                    .padding(if (tabletLandscape) 12.dp else 20.dp)
                    .widthIn(max = if (tabletLandscape) 360.dp else 420.dp)
                    .onSizeChanged { profileCardSize = it }
                    .graphicsLayer {
                        val progress = profileProgress.value
                        val scale = 0.06f + 0.94f * progress
                        scaleX = scale
                        scaleY = scale
                        val targetCenterX = if (tabletLandscape) {
                            rootOrigin.x + rootSize.width - profileCardEdgePadding.toPx() - profileCardSize.width / 2f
                        } else rootOrigin.x + rootSize.width / 2f
                        val targetCenterY = rootOrigin.y + rootSize.height / 2f
                        translationX = (profileIconCenter.x - targetCenterX) * (1f - progress)
                        translationY = (profileIconCenter.y - targetCenterY) * (1f - progress)
                        alpha = progress
                    }
            ) {
                ProfileAccountCard(
                    currentPoints = currentPoints,
                    lifetimePoints = lifetimePoints,
                    onSettingsClick = { closeProfile(openSettings = true) },
                    onDismiss = { closeProfile() },
                    onSignedIn = onAccountSignIn,
                    onSignedOut = onSignedOut,
                    scope = profileCoroutineScope,
                    nicknameSyncJob = accountNicknameSyncJob,
                    online = online,
                    compactLandscape = tabletLandscape,
                    disableLogin = DisableLogin
                )
            }
        }
    }
}
