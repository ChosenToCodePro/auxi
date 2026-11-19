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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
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
import com.shine.auxi.DemoModeChip
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.Job

@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    scoreListState: LazyListState,
    currentPoints: Float = 0f,
    lifetimePoints: Float = 0f,
    demoModeEnabled: Boolean = false,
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
                Width = 40.dp,
                VertScrollEnabled = false,
                TouchInput = false,
                ValueShift = {},
                TextSize = 20.sp,
                Role = BlockRole.SCORE
            )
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
                    nicknameSyncJob = accountNicknameSyncJob
                )
            }
        }
    }
}
