@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.shine.auxi

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.screens.EntityContainer
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.ui.theme.TextColor
import com.shine.auxi.vertarc.ProfileAccountCard
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import com.shine.auxi.ui.theme.IsAuxiDarkTheme

private enum class TopBarStatus { ONLINE, OFFLINE, SYNCING }
private sealed interface TopBarEvent {
    data class Status(val value: TopBarStatus) : TopBarEvent
    data class PagerRefresh(val version: Int) : TopBarEvent
    data class TimerVisibility(val visible: Boolean) : TopBarEvent
    data class TimerCycle(val resetVersion: Int) : TopBarEvent
}
private data class TopBarInput(
    val online: Boolean,
    val syncing: Boolean,
    val refreshing: Boolean,
    val refreshEventVersion: Int,
    val refreshCompletedVersion: Int,
    val timerVisible: Boolean
)

private fun Modifier.revealByCenteredRectangle(progress: () -> Float): Modifier =
    drawWithContent {
        val reveal = progress().coerceIn(0f, 1f)
        if (reveal <= 0f) return@drawWithContent
        val revealWidth = size.width * reveal
        val revealHeight = size.height * reveal
        val revealPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(
                        left = (size.width - revealWidth) / 2f,
                        top = (size.height - revealHeight) / 2f,
                        right = (size.width + revealWidth) / 2f,
                        bottom = (size.height + revealHeight) / 2f
                    ),
                    cornerRadius = CornerRadius(0f, 0f)
                )
            )
        }
        clipPath(revealPath) {
            this@drawWithContent.drawContent()
        }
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
    isRefreshing: Boolean = false,
    refreshEventVersion: Int = 0,
    refreshCompletedVersion: Int = 0,
    averageTimerSeconds: Int? = null,
    averageTimerRunning: Boolean = false,
    pagerLocked: Boolean = false,
    onSettingsClick: () -> Unit = {},
    onProfileCardVisibilityChanged: (Boolean) -> Unit = {},
    onAccountSignIn: suspend () -> Unit,
    onSignedOut: suspend () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val lockIconAlpha by animateFloatAsState(
        targetValue = if (pagerLocked) 1f else 0f,
        animationSpec = tween(motionDuration(180, reduceMotion)),
        label = "pager-lock-icon-alpha"
    )
    val profileCoroutineScope = rememberCoroutineScope()
    val accountNicknameSyncJob = remember { mutableStateOf<Job?>(null) }
    val profileProgress = remember { Animatable(0f) }
    val queuedTopBarEvents = remember { Channel<TopBarEvent>(Channel.UNLIMITED) }
    val currentRefreshing = rememberUpdatedState(isRefreshing)
    val currentOnline = rememberUpdatedState(online)
    val currentTimerSeconds = rememberUpdatedState(averageTimerSeconds)
    val currentSignedIn = rememberUpdatedState(isSignedIn)
    val currentSyncing = rememberUpdatedState(isSyncing)
    val currentRefreshVersion = rememberUpdatedState(refreshEventVersion)
    val currentRefreshCompletedVersion = rememberUpdatedState(refreshCompletedVersion)
    val currentTimerVisible = rememberUpdatedState(averageTimerSeconds != null)
    val currentTimerRunning = rememberUpdatedState(averageTimerRunning)
    val statusProgress = remember { Animatable(0f) }
    val timerProgress = remember { Animatable(0f) }
    val offlineDotProgress = remember { Animatable(0f) }
    val offlineDotBehindProgress = remember { Animatable(0f) }
    var timerCycleReset by remember { mutableIntStateOf(0) }
    var activeStatus by remember { mutableStateOf<TopBarStatus?>(null) }
    var dockedOffline by remember { mutableStateOf(false) }
    var isTimerChipMounted by remember { mutableStateOf(false) }
    var displayedTimerSeconds by remember { mutableIntStateOf(averageTimerSeconds ?: 0) }
    var isProfileExpanded by remember { mutableStateOf(false) }
    var isProfileCardVisible by remember { mutableStateOf(false) }
    var openSettingsAfterClose by remember { mutableStateOf(false) }
    var profileIconCenter by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var scoreBounds by remember { mutableStateOf(Rect.Zero) }
    LaunchedEffect(averageTimerSeconds) {
        averageTimerSeconds?.let { displayedTimerSeconds = it }
    }
    LaunchedEffect(Unit) {
        var lastRefreshVersion = currentRefreshVersion.value
        var lastStatus: Pair<Boolean, Boolean>? = null
        var lastTimerVisible = false
        snapshotFlow {
            TopBarInput(
                online = currentOnline.value,
                syncing = currentSyncing.value && currentSignedIn.value,
                refreshing = currentRefreshing.value,
                refreshEventVersion = currentRefreshVersion.value,
                refreshCompletedVersion = currentRefreshCompletedVersion.value,
                timerVisible = currentTimerVisible.value
            )
        }.collect { input ->
            val status = input.online to input.syncing
            if (input.refreshEventVersion != lastRefreshVersion) {
                lastRefreshVersion = input.refreshEventVersion
                lastStatus = status
                queuedTopBarEvents.send(TopBarEvent.PagerRefresh(input.refreshEventVersion))
            } else if (input.refreshing) {
                lastStatus = status
            } else if (status != lastStatus) {
                lastStatus = status
                val resolved = when {
                    input.syncing -> TopBarStatus.SYNCING
                    input.online -> TopBarStatus.ONLINE
                    else -> TopBarStatus.OFFLINE
                }
                queuedTopBarEvents.send(
                    TopBarEvent.Status(resolved)
                )
            }
            if (input.timerVisible != lastTimerVisible) {
                lastTimerVisible = input.timerVisible
                queuedTopBarEvents.send(TopBarEvent.TimerVisibility(input.timerVisible))
            }
        }
    }

    LaunchedEffect(averageTimerRunning, timerCycleReset) {
        if (!averageTimerRunning) return@LaunchedEffect
        delay(10_000L)
        if (currentTimerRunning.value) {
            queuedTopBarEvents.send(TopBarEvent.TimerCycle(timerCycleReset))
        }
    }

    LaunchedEffect(Unit) {
        val transition = tween<Float>(motionDuration(300, reduceMotion))
        val offlineDotTransition = tween<Float>(
            durationMillis = motionDuration(550, reduceMotion),
            easing = motionEasing(reduceMotion)
        )
        suspend fun retractOfflineDot() {
            offlineDotBehindProgress.animateTo(0f, offlineDotTransition)
            if (offlineDotProgress.value > 0f) {
                dockedOffline = false
                offlineDotProgress.animateTo(0f, offlineDotTransition)
            } else {
                dockedOffline = false
            }
        }
        suspend fun dockOfflineDot() {
            dockedOffline = true
            offlineDotProgress.snapTo(0f)
            offlineDotProgress.animateTo(1f, offlineDotTransition)
        }
        suspend fun syncOfflineDotWithConnection() {
            if (currentOnline.value) {
                retractOfflineDot()
            } else if (!dockedOffline) {
                dockOfflineDot()
            }
        }
        suspend fun presentStatus(
            status: TopBarStatus,
            durationMillis: Long,
            resumeTimerAfter: Boolean = true
        ) {
            syncOfflineDotWithConnection()
            offlineDotBehindProgress.animateTo(
                if (status == TopBarStatus.OFFLINE && !currentOnline.value) 1f else 0f,
                offlineDotTransition
            )
            timerProgress.animateTo(0f, transition)
            activeStatus = status
            statusProgress.snapTo(0f)
            statusProgress.animateTo(1f, transition)
            delay((durationMillis - motionDuration(600, reduceMotion)).coerceAtLeast(0L))
            statusProgress.animateTo(0f, transition)
            activeStatus = null
            offlineDotBehindProgress.animateTo(0f, offlineDotTransition)
            if (resumeTimerAfter && currentTimerSeconds.value != null) {
                isTimerChipMounted = true
                timerProgress.snapTo(0f)
                timerProgress.animateTo(1f, transition)
                timerCycleReset++
            } else {
                timerProgress.snapTo(0f)
                isTimerChipMounted = false
                syncOfflineDotWithConnection()
            }
        }
        for (event in queuedTopBarEvents) {
            when (event) {
                is TopBarEvent.Status -> {
                    val shouldPresent = when (event.value) {
                        TopBarStatus.SYNCING -> currentSignedIn.value
                        TopBarStatus.ONLINE -> currentOnline.value && currentTimerSeconds.value == null
                        TopBarStatus.OFFLINE -> !currentOnline.value
                    }
                    if (shouldPresent) {
                        presentStatus(
                            event.value,
                            if (currentTimerRunning.value) 3_000L else 10_000L
                        )
                    }
                }
                is TopBarEvent.PagerRefresh -> {
                    snapshotFlow { currentRefreshCompletedVersion.value }
                        .first { it >= event.version }
                    syncOfflineDotWithConnection()
                    if (currentTimerSeconds.value == null) {
                        presentStatus(
                            TopBarStatus.ONLINE,
                            1_600L,
                            resumeTimerAfter = false
                        )
                    }
                    if (currentSignedIn.value) {
                        presentStatus(
                            TopBarStatus.SYNCING,
                            10_000L,
                            resumeTimerAfter = currentTimerSeconds.value != null
                        )
                    } else if (currentTimerSeconds.value != null) {
                        isTimerChipMounted = true
                        timerProgress.snapTo(0f)
                        timerProgress.animateTo(1f, transition)
                    }
                }
                is TopBarEvent.TimerVisibility -> {
                    if (activeStatus == null) {
                        if (event.visible) {
                            syncOfflineDotWithConnection()
                            isTimerChipMounted = true
                            timerProgress.snapTo(0f)
                            timerProgress.animateTo(1f, transition)
                        } else {
                            timerProgress.animateTo(0f, transition)
                            isTimerChipMounted = false
                            syncOfflineDotWithConnection()
                        }
                    }
                }
                is TopBarEvent.TimerCycle -> {
                    if (
                        event.resetVersion == timerCycleReset &&
                        currentTimerRunning.value && !currentRefreshing.value
                    ) {
                        if (currentOnline.value) {
                            timerCycleReset++
                        } else {
                            presentStatus(TopBarStatus.OFFLINE, 3_000L)
                        }
                    }
                }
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
        if (dockedOffline || offlineDotProgress.value > 0f) {
            Box(
                modifier = Modifier
                    .offset {
                        val besideScoreX = scoreBounds.right - rootOrigin.x + 6.dp.toPx()
                        val behindScoreX = scoreBounds.center.x - rootOrigin.x - 4.dp.toPx()
                        val targetX = besideScoreX +
                            (behindScoreX - besideScoreX) * offlineDotBehindProgress.value
                        val targetY = scoreBounds.center.y - rootOrigin.y - 4.dp.toPx()
                        IntOffset(
                            x = (targetX - (1f - offlineDotProgress.value) * rootSize.width)
                                .roundToInt(),
                            y = targetY.roundToInt()
                        )
                    }
                    .size(8.dp)
                    .graphicsLayer {
                        alpha = if (dockedOffline) 1f
                        else (offlineDotProgress.value * 5f).coerceIn(0f, 1f)
                    }
                    .background(Color(0xFFC83D3D), CircleShape)
            )
        }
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
                    .width(104.dp)
                    .height(40.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                activeStatus
                    ?.takeUnless { it == TopBarStatus.SYNCING && !currentSignedIn.value }
                    ?.let { status ->
                    val statusColor = when (status) {
                        TopBarStatus.ONLINE -> Color(0xFF2E9D50)
                        TopBarStatus.OFFLINE -> Color(0xFFC83D3D)
                        TopBarStatus.SYNCING -> Color(0xFF4A90E2)
                    }
                    val isDarkTheme = IsAuxiDarkTheme
                    val statusTextColor = when (status) {
                        TopBarStatus.ONLINE -> if (isDarkTheme) Color(0xFF76D995) else Color(0xFF176B35)
                        TopBarStatus.OFFLINE -> if (isDarkTheme) Color(0xFFFF7A80) else Color(0xFFA51D25)
                        TopBarStatus.SYNCING -> if (isDarkTheme) Color(0xFF80B9FF) else Color(0xFF1557A0)
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .width(88.dp)
                            .height(32.dp)
                            .graphicsLayer {
                                alpha = statusProgress.value
                            }
                            .revealByCenteredRectangle { statusProgress.value }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .background(statusColor, CircleShape)
                            )
                            Text(
                                text = when (status) {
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
                if (activeStatus == null && isTimerChipMounted && currentTimerSeconds.value != null) {
                    val timerYellow = Color(0xFFFFC107)
                    val timerTextColor = if (IsAuxiDarkTheme) {
                        Color.White
                    } else {
                        Color.Black
                    }
                    Surface(
                        color = timerYellow.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .width(88.dp)
                            .height(32.dp)
                            .graphicsLayer {
                                alpha = timerProgress.value
                            }
                            .revealByCenteredRectangle { timerProgress.value }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = formatElapsedTime(displayedTimerSeconds),
                                color = timerTextColor,
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = if (pagerLocked) "Pager locked" else null,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { alpha = lockIconAlpha },
                        tint = TextColor
                    )
                    if (pagerLocked) {
                        Text(
                            text = "Pager Locked",
                            color = TextColor,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.graphicsLayer { alpha = lockIconAlpha }
                        )
                    } else {
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
            val playSoundProfile = LocalSoundProfilePlayer.current
            IconButton(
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
                    onSignedOut = onSignedOut,
                    scope = profileCoroutineScope,
                    nicknameSyncJob = accountNicknameSyncJob,
                    online = online
                )
            }
        }
    }
}
