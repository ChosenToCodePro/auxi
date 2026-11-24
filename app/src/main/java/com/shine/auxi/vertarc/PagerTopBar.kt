@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.shine.auxi

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.screens.EntityContainer
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.ui.theme.TextColor
import com.shine.auxi.vertarc.ProfileAccountCard
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    scoreListState: LazyListState,
    currentPoints: Float = 0f,
    lifetimePoints: Float = 0f,
    demoModeEnabled: Boolean = false,
    online: Boolean = false,
    isSyncing: Boolean = false,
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
    val syncPillReveal = remember { Animatable(0f) }
    var isProfileExpanded by remember { mutableStateOf(false) }
    var isProfileCardVisible by remember { mutableStateOf(false) }
    var openSettingsAfterClose by remember { mutableStateOf(false) }
    var profileIconCenter by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(online, isSyncing) {
        val transitionMillis = motionDuration(300, reduceMotion)
        val transition = tween<Float>(transitionMillis)
        syncPillReveal.animateTo(0f, transition)
        syncPillReveal.animateTo(1f, transition)
        delay((10_000L - transitionMillis * 2L).coerceAtLeast(0L))
        syncPillReveal.animateTo(0f, transition)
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
    ) {
        if (demoModeEnabled) {
            DemoModeChip(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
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
            if (syncPillReveal.value > 0f) {
                Surface(
                    color = when {
                        isSyncing -> Color(0xFF4A90E2)
                        online -> Color(0xFF2E9D50)
                        else -> Color(0xFFC83D3D)
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .graphicsLayer { alpha = 0.5f }
                        .drawWithContent {
                            val revealWidth = size.width * syncPillReveal.value
                            val revealHeight = size.height * syncPillReveal.value
                            val pillBounds = androidx.compose.ui.geometry.Rect(
                                left = (size.width - revealWidth) / 2f,
                                top = (size.height - revealHeight) / 2f,
                                right = (size.width + revealWidth) / 2f,
                                bottom = (size.height + revealHeight) / 2f
                            )
                            val revealPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = pillBounds,
                                        cornerRadius = CornerRadius(size.height / 2f)
                                    )
                                )
                            }
                            clipPath(revealPath) { this@drawWithContent.drawContent() }
                        }
                ) {
                    Text(
                        text = if (isSyncing) "Syncing" else if (online) "Online" else "Offline",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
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
            IconButton(
                onClick = { isProfileExpanded = true },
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
