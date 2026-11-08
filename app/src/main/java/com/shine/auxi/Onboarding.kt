package com.shine.auxi
import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.shine.auxi.remote.AuthManager
import com.shine.auxi.remote.Receive
import com.shine.auxi.remote.Send
import com.shine.auxi.screens.DifficultyPill
import com.shine.auxi.screens.EntityContainer
import com.shine.auxi.screens.ExpressionTargetBlock
import com.shine.auxi.screens.MathBlockState
import com.shine.auxi.screens.directionalWheelIndex
import com.shine.auxi.screens.updateVariableWheelDirection
import com.shine.auxi.screens.wheelIndex
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.settings.groupedSettingsShape
import com.shine.auxi.skins.AuxiTheme
import com.shine.auxi.skins.BlockBackground
import com.shine.auxi.skins.LavaBackground
import com.shine.auxi.skins.MaterialDesign
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds
private val OnboardingOrbEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
@SuppressLint("UseOfNonLambdaOffsetOverload")
@Composable
fun OnboardingWelcome(
    reduceMotion: Boolean,
    onGetStarted: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val succession = remember { Animatable(0f) }
    var buttonsVisible by remember { mutableStateOf(false) }
    val animationColors = remember {
        listOf(
            Color(0xFFE64B4B),
            Color(0xFFF4C542),
            Color(0xFF477DE0),
            Color(0xFF43A66B)
        )
    }
    val backgroundColor = MaterialTheme.colorScheme.background
    val sparkleTint = MaterialTheme.colorScheme.primary
    LaunchedEffect(reduceMotion) {
        succession.snapTo(0f)
        succession.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = motionDuration(6000, reduceMotion),
                easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
            )
        )
        buttonsVisible = true
    }
    Box(modifier = modifier.fillMaxSize().background(backgroundColor)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val progress = succession.value
            val colorPhaseCount = 4f
            val colorSequenceEnd = 0.68f
            val colorProgress = (progress / colorSequenceEnd * colorPhaseCount)
                .coerceIn(0f, colorPhaseCount)
            val phase = colorProgress.toInt().coerceAtMost(3)
            val phaseProgress = (colorProgress - phase).coerceIn(0f, 1f)

            if (progress < colorSequenceEnd) {
                val underlyingColor = if (phase == 0) {
                    backgroundColor
                } else {
                    animationColors[phase - 1]
                }
                drawRect(animationColors[phase])
                drawShrinkingColorAperture(
                    color = underlyingColor,
                    scale = 1f - phaseProgress,
                    progress = phaseProgress
                )
            } else if (progress < 0.78f) {
                drawRect(backgroundColor)
                val finalRevealProgress = ((progress - colorSequenceEnd) /
                    (0.78f - colorSequenceEnd)).coerceIn(0f, 1f)
                drawShrinkingColorAperture(
                    color = animationColors.last(),
                    scale = 1f - finalRevealProgress,
                    progress = finalRevealProgress
                )
            }
        }
        val titleProgress = ((succession.value - 0.78f) / 0.22f).coerceIn(0f, 1f)
        val subtitleProgress = ((titleProgress - 0.12f) / 0.88f).coerceIn(0f, 1f)
        val titleRippleInteraction = remember { MutableInteractionSource() }
        var titleRippleSize by remember { mutableStateOf(IntSize.Zero) }
        var titleRippleTriggered by remember { mutableStateOf(false) }
        val titleRippleIndication = LocalIndication.current
        LaunchedEffect(titleProgress > 0f, titleRippleSize, reduceMotion) {
            if (titleProgress > 0f && titleRippleSize != IntSize.Zero &&
                !reduceMotion && !titleRippleTriggered
            ) {
                titleRippleTriggered = true
                val press = PressInteraction.Press(
                    Offset(titleRippleSize.width / 2f, titleRippleSize.height / 2f)
                )
                titleRippleInteraction.emit(press)
                delay(90L.milliseconds)
                titleRippleInteraction.emit(PressInteraction.Release(press))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { titleRippleSize = it }
                .indication(titleRippleInteraction, titleRippleIndication)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (titleProgress > 0f && !reduceMotion) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.maxDimension * 0.54f
                val sparkleColors = listOf(
                    Color(0xFFFFC857),
                    Color(0xFF8ED8FF),
                    Color(0xFFFF91C8),
                    Color(0xFFB8F28B)
                )
                val glowProgress = OnboardingMotionEasing.transform(titleProgress)
                val glowRadius = size.minDimension * 0.72f * glowProgress
                if (glowRadius > 0f) {
                    val glowAlpha = (sin(PI.toFloat() * titleProgress) * 0.22f)
                        .coerceIn(0f, 0.22f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                sparkleTint.copy(alpha = glowAlpha),
                                sparkleTint.copy(alpha = glowAlpha * 0.22f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = center
                    )
                }
                val particleCount = 48
                repeat(particleCount) { index ->
                    val delay = (index % 8) * 0.035f
                    val particleProgress = ((titleProgress - delay) / (1f - delay))
                        .coerceIn(0f, 1f)
                    if (titleProgress >= delay) {
                        val easedProgress = OnboardingMotionEasing.transform(particleProgress)
                        val angle = (index * 2.399963f) + sin(index * 17.13f) * 0.14f
                        val distance = maxRadius * easedProgress *
                            (0.72f + (index % 5) * 0.07f)
                        val particleCenter = Offset(
                            x = center.x + cos(angle) * distance,
                            y = center.y + sin(angle) * distance
                        )
                        val twinkle = 0.45f + 0.55f *
                            ((sin(particleProgress * PI.toFloat() * 3f + index.toFloat()) + 1f) / 2f)
                        val alpha = ((1f - particleProgress) * twinkle * 0.92f)
                            .coerceIn(0f, 0.92f)
                        val particleColor = sparkleColors[index % sparkleColors.size]
                            .copy(alpha = alpha)
                        val sparkleRadius = (0.8f + (index % 4) * 0.35f +
                            sin(particleProgress * PI.toFloat()) * 0.7f).dp.toPx()
                        drawCircle(
                            color = particleColor,
                            radius = sparkleRadius,
                            center = particleCenter
                        )
                        if (index % 6 == 0) {
                            val glintRadius = sparkleRadius * 2.6f
                            drawLine(
                                color = particleColor,
                                start = Offset(
                                    particleCenter.x - glintRadius,
                                    particleCenter.y
                                ),
                                end = Offset(
                                    particleCenter.x + glintRadius,
                                    particleCenter.y
                                ),
                                strokeWidth = 0.7.dp.toPx()
                            )
                            drawLine(
                                color = particleColor,
                                start = Offset(
                                    particleCenter.x,
                                    particleCenter.y - glintRadius
                                ),
                                end = Offset(
                                    particleCenter.x,
                                    particleCenter.y + glintRadius
                                ),
                                strokeWidth = 0.7.dp.toPx()
                            )
                        }
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OnboardingFloatingText(
                text = "Auxiliary",
                style = MaterialTheme.typography.displaySmall,
                progress = titleProgress
            )
            Spacer(Modifier.height(8.dp))
            OnboardingFloatingText(
                text = "Coding Logic Back to Us",
                style = MaterialTheme.typography.titleMedium,
                progress = subtitleProgress
            )
        }

        val GetStartedInteraction = remember { MutableInteractionSource() }
        val SkipInteraction = remember { MutableInteractionSource() }
        val GetStartedPressed by GetStartedInteraction.collectIsPressedAsState()
        val SkipPressed by SkipInteraction.collectIsPressedAsState()
        val GetStartedNeighborOffset by animateDpAsState(
            targetValue = if (SkipPressed) (-4).dp else 0.dp,
            animationSpec = tween(
                durationMillis = motionDuration(150, reduceMotion),
                easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
            ),
            label = "OnboardingGetStartedNeighborPush"
        )
        val SkipNeighborOffset by animateDpAsState(
            targetValue = if (GetStartedPressed) 4.dp else 0.dp,
            animationSpec = tween(
                durationMillis = motionDuration(150, reduceMotion),
                easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
            ),
            label = "OnboardingSkipNeighborPush"
        )
        AnimatedVisibility(
            visible = buttonsVisible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp)
                .padding(bottom = 12.dp),
            enter = slideInVertically(
                animationSpec = tween(
                    durationMillis = motionDuration(500, reduceMotion),
                    easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
                ),
                initialOffsetY = { it }
            ) + fadeIn(
                animationSpec = tween(
                    durationMillis = motionDuration(350, reduceMotion),
                    easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
                )
            )
        ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = onGetStarted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .offset(y = GetStartedNeighborOffset),
                        shape = groupedSettingsShape(0, 2),
                        interactionSource = GetStartedInteraction
                    ) {
                        Text("Get Started")
                    }
                    OutlinedButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .offset(y = SkipNeighborOffset),
                        shape = groupedSettingsShape(1, 2),
                        interactionSource = SkipInteraction
                    ) {
                        Text("Skip, I know what I’m doing.")
                    }
                }
        }
    }
}

@SuppressLint("UseOfNonLambdaOffsetOverload")
@Composable
fun OnboardingAccountSetup(
    reduceMotion: Boolean,
    onAccountSignedIn: suspend () -> Unit,
    onComplete: () -> Unit,
    onSkip: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val signInInteraction = remember { MutableInteractionSource() }
    val skipInteraction = remember { MutableInteractionSource() }
    val signInPressed by signInInteraction.collectIsPressedAsState()
    val skipPressed by skipInteraction.collectIsPressedAsState()
    val skipOffset by animateDpAsState(
        targetValue = if (signInPressed) 4.dp else 0.dp,
        animationSpec = tween(
            durationMillis = motionDuration(150, reduceMotion),
            easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
        ),
        label = "OnboardingSkipNeighborPush"
    )
    val signInOffset by animateDpAsState(
        targetValue = if (skipPressed) (-4).dp else 0.dp,
        animationSpec = tween(
            durationMillis = motionDuration(150, reduceMotion),
            easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
        ),
        label = "OnboardingSignInNeighborPush"
    )
    val signInCorner by animateIntAsState(
        targetValue = if (signInPressed) 26 else 50,
        animationSpec = tween(
            durationMillis = motionDuration(150, reduceMotion),
            easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
        ),
        label = "OnboardingSignInCorner"
    )
    val skipCorner by animateIntAsState(
        targetValue = if (skipPressed) 26 else 50,
        animationSpec = tween(
            durationMillis = motionDuration(150, reduceMotion),
            easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
        ),
        label = "OnboardingSkipCorner"
    )
    val skipNickname = {
        val cleanNickname = nickname.trim().take(32)
        val preferences = context.getSharedPreferences(
            "auxiliary_profile",
            android.content.Context.MODE_PRIVATE
        )
        preferences.edit {
            if (cleanNickname.isBlank() || cleanNickname == "Your Account") remove("nickname")
            else putString("nickname", cleanNickname)
        }
        onSkip(cleanNickname)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Sign in",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Sign in to link your progress and nickname to your account.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it.take(32) },
                label = { Text("Nickname") },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            if (status.isNotBlank()) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (busy) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 28.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        status = "Signing in…"
                        try {
                            AuthManager.SignIn(email, password)
                            val userId = AuthManager.UserId()
                                ?: error("The account session could not be started.")
                            val cleanNickname = nickname.trim().take(32)
                            val preferences = context.getSharedPreferences(
                                "auxiliary_profile",
                                android.content.Context.MODE_PRIVATE
                            )
                            val pendingKey = "pending_nickname_$userId"
                            val accountKey = "account_nickname_$userId"
                            val retryCountKey = "nickname_retry_count_$userId"
                            val retryAtKey = "nickname_retry_at_$userId"
                            val nicknameToSync = cleanNickname.ifBlank {
                                preferences.getString(pendingKey, null).orEmpty()
                            }
                            if (nicknameToSync.isNotBlank()) {
                                preferences.edit {
                                    putString(pendingKey, nicknameToSync)
                                    remove(retryCountKey)
                                    remove(retryAtKey)
                                }
                            }
                            var nicknameSynced = nicknameToSync.isBlank()
                            try {
                                val resolvedNickname = withContext(Dispatchers.IO) {
                                    Receive.initializeGachaProgress()
                                    if (nicknameToSync.isNotBlank()) {
                                        Send.updateAccountNickname(nicknameToSync).nickname
                                    } else {
                                        Receive.accountNickname().nickname
                                    }
                                }
                                preferences.edit {
                                    putString(
                                        accountKey,
                                        resolvedNickname.takeIf { it.isNotBlank() } ?: "Your Account"
                                    )
                                    if (nicknameToSync.isNotBlank()) {
                                        remove(pendingKey)
                                        remove(retryCountKey)
                                        remove(retryAtKey)
                                    }
                                    remove("nickname")
                                }
                                nicknameSynced = true
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                // Leave the pending nickname for the profile card's passive sync.
                            }
                            onAccountSignedIn()
                            status = if (nicknameSynced) {
                                "Signed in."
                            } else {
                                "Signed in. Your nickname will sync when online."
                            }
                            onComplete()
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            val message = error.message.orEmpty()
                            status = if (
                                message.contains("invalid login credentials", ignoreCase = true) ||
                                message.contains("invalid credentials", ignoreCase = true)
                            ) {
                                "The email or password is incorrect. Please try again."
                            } else {
                                "We couldn't sign you in. Check your details and try again."
                            }
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy && email.isNotBlank() && password.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .offset(y = signInOffset),
                shape = RoundedCornerShape(percent = signInCorner),
                interactionSource = signInInteraction
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Sign in")
                }
            }
            OutlinedButton(
                onClick = skipNickname,
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .offset(y = skipOffset),
                shape = RoundedCornerShape(percent = skipCorner),
                interactionSource = skipInteraction
            ) {
                Text("Skip, I know what I’m doing.")
            }
        }
    }
}

@Composable
fun OnboardingTutorial(
    reduceMotion: Boolean,
    onFinishWithRefresh: suspend () -> Boolean,
    modifier: Modifier = Modifier
) {
    var page by remember { mutableIntStateOf(0) }
    val TutorialScope = rememberCoroutineScope()
    val OrbGuideProgress = remember { Animatable(0f) }
    val OrbGuideAlpha = remember { Animatable(0f) }
    val WheelOrbOffset = remember { Animatable(0f) }
    var OrbGuideJob by remember { mutableStateOf<Job?>(null) }
    val WheelOrbOffsetPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        8.dp.toPx()
    }
    var IntroWheelTapCount by remember { mutableIntStateOf(0) }
    var IntroWheelBounds by remember { mutableStateOf<Rect?>(null) }
    val IntroNumbers = remember {
        (1..10).map { Value -> MathItemSource(Value.toString(), Value.toString()) }
    }
    var IntroNumber by remember { mutableStateOf(IntroNumbers.first()) }
    val IntroWheelState = rememberLazyListState()
    fun OnIntroWheelTap() {
        IntroWheelTapCount++
        if (IntroWheelTapCount >= 3) {
            IntroWheelTapCount = 0
            OrbGuideJob?.cancel()
            OrbGuideJob = TutorialScope.launch {
                OrbGuideProgress.snapTo(0f)
                OrbGuideAlpha.snapTo(0f)
                WheelOrbOffset.snapTo(0f)
                suspend fun RiseOrbAndNudgeWheel() {
                    val OrbFadeIn = launch {
                        OrbGuideAlpha.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = motionDuration(140, reduceMotion),
                                easing = if (reduceMotion) LinearEasing else OnboardingOrbEasing
                            )
                        )
                    }
                    val WheelNudge = launch {
                        WheelOrbOffset.animateTo(
                            targetValue = -WheelOrbOffsetPx,
                            animationSpec = tween(
                                durationMillis = motionDuration(260, reduceMotion),
                                easing = if (reduceMotion) LinearEasing else OnboardingOrbEasing
                            )
                        )
                    }
                    OrbGuideProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = motionDuration(900, reduceMotion),
                            easing = if (reduceMotion) LinearEasing else OnboardingOrbEasing
                        )
                    )
                    OrbFadeIn.join()
                    WheelNudge.join()
                    if (reduceMotion) {
                        WheelOrbOffset.snapTo(0f)
                    } else {
                        WheelOrbOffset.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        )
                    }
                }

                RiseOrbAndNudgeWheel()
                delay(2_000L.milliseconds)
                OrbGuideAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = motionDuration(140, reduceMotion),
                        easing = LinearEasing
                    )
                )
                OrbGuideProgress.snapTo(0f)
                RiseOrbAndNudgeWheel()
                delay(2_000L.milliseconds)
                OrbGuideAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = motionDuration(200, reduceMotion),
                        easing = LinearEasing
                    )
                )
            }
        }
    }
    val BalanceItems = remember { AdditionLibrary }
    val BalanceTarget = remember {
        BalanceItems.filter { it.Value != "0.0" }.random()
    }
    val BalanceLeftStart = remember(BalanceItems, BalanceTarget) {
        BalanceItems.filter { it.Value != BalanceTarget.Value }.random()
    }
    var BalanceLeft by remember { mutableStateOf(BalanceLeftStart) }
    val BalanceLeftWheelState = rememberLazyListState(
        initialFirstVisibleItemIndex = wheelIndex(
            BalanceItems.indexOf(BalanceLeftStart).coerceAtLeast(0),
            BalanceItems.size
        )
    )
    val BalanceRightWheelState = rememberLazyListState(
        initialFirstVisibleItemIndex = wheelIndex(
            BalanceItems.indexOf(BalanceTarget).coerceAtLeast(0),
            BalanceItems.size
        )
    )
    LaunchedEffect(BalanceLeftWheelState, BalanceItems) {
        snapshotFlow {
            val LayoutInfo = BalanceLeftWheelState.layoutInfo
            val ViewportCenter = LayoutInfo.viewportSize.height / 2
            LayoutInfo.visibleItemsInfo.minByOrNull { ItemInfo ->
                abs(ItemInfo.offset + ItemInfo.size / 2 - ViewportCenter)
            }?.index
        }.collect { VirtualIndex ->
            if (VirtualIndex != null && BalanceItems.isNotEmpty()) {
                val ItemIndex = ((VirtualIndex % BalanceItems.size) + BalanceItems.size) %
                        BalanceItems.size
                BalanceLeft = BalanceItems[ItemIndex]
            }
        }
    }
    val IsBalanced = BalanceLeft.Value == BalanceTarget.Value

    val VariablePracticeConfig = remember {
        ProbGenConf(
            RandomizeX = true,
            RandomizeY = true,
            RandomizeOP = false,
            RandomizeAns = false,
            RandomizeTargetA = true,
            TargetAType = AssessmentType.ADDITION,
            AllowTrivial = false
        )
    }
    val VariablePracticeState = remember {
        MathBlockState.Generate(Config = VariablePracticeConfig)
    }

    val Eight = remember { NumberList.first { it.Value == "8" } }
    val Sixteen = remember { AdditionLibrary.first { it.Value == "16.0" } }
    val FixedOperationState = remember {
        MathBlockState(
            iX = Eight,
            iY = Eight,
            iOP = OperationList.first { it.Value == "+" },
            iAns = Sixteen,
            iTargetA = MathItemSource(Display = "64", Value = "64")
        )
    }
    val FixedOperationConfig = remember {
        ProbGenConf(
            RandomizeX = false,
            RandomizeY = false,
            RandomizeOP = false,
            RandomizeAns = false,
            RandomizeTargetA = false,
            TargetAType = AssessmentType.ADDITION,
            OverrideX = Eight,
            OverrideY = Eight,
            OverrideOP = OperationList.first { it.Value == "+" },
            OverrideAns = Sixteen,
            OverrideTargetA = MathItemSource(Display = "64", Value = "64"),
            AllowTrivial = false
        )
    }
    val FixedOperationIsMatched = remember(
        FixedOperationState.X,
        FixedOperationState.OP,
        FixedOperationState.Y
    ) {
        val answer = MathEngine.Calculate(
            FixedOperationState.X.Value.toFloatOrNull() ?: Float.NaN,
            FixedOperationState.OP.Value,
            FixedOperationState.Y.Value.toFloatOrNull() ?: Float.NaN
        )
        answer != null && abs(answer - 64f) < 0.01f
    }

    var confirmationTrigger by remember { mutableIntStateOf(0) }
    var showConfirmation by remember { mutableStateOf(false) }
    val confirmationProgress = remember { Animatable(0f) }
    LaunchedEffect(confirmationTrigger) {
        if (confirmationTrigger == 0) return@LaunchedEffect
        showConfirmation = true
        confirmationProgress.snapTo(0f)
        confirmationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = motionDuration(450, reduceMotion),
                easing = motionEasing(reduceMotion)
            )
        )
        delay(motionDuration(180, reduceMotion).toLong().milliseconds)
        if (!onFinishWithRefresh()) {
            showConfirmation = false
        }
    }

    val DoubleTapModifier = if (page == 4) {
        Modifier.pointerInput(page, showConfirmation) {
            detectTapGestures(
                onDoubleTap = {
                    if (!showConfirmation) confirmationTrigger++
                }
            )
        }
    } else Modifier

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(DoubleTapModifier)
    ) {
        val TutorialBackgroundState = when (page) {
            1 -> if (IsBalanced) Anstate.VALID else Anstate.INVALID
            2 -> VariablePracticeState.Evaluate(isAutomaticEnabled = true, compareTarget = true)
            3 -> FixedOperationState.Evaluate(isAutomaticEnabled = true, compareTarget = true)
            else -> Anstate.INVALID
        }
        LavaBackground(
            modifier = Modifier.fillMaxSize(),
            state = TutorialBackgroundState
        )
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val Forward = targetState > initialState
                val Enter = slideInHorizontally(
                    animationSpec = tween(
                        motionDuration(420, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                ) { if (Forward) it else -it / 4 } + fadeIn(
                    tween(motionDuration(280, reduceMotion), easing = motionEasing(reduceMotion))
                )
                val Exit = slideOutHorizontally(
                    animationSpec = tween(
                        motionDuration(360, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                ) { if (Forward) -it / 4 else it } + fadeOut(
                    tween(motionDuration(180, reduceMotion), easing = motionEasing(reduceMotion))
                )
                Enter togetherWith Exit
            },
            label = "OnboardingTutorialPageTransition"
        ) { tutorialPage ->
        if (tutorialPage == 4) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Now double tap to lock your answer",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextColor,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (tutorialPage) {
                    0 -> OnboardingTutorialHeader(
                        title = "This is a number wheel.",
                        subtitle = "It scrolls."
                    )
                    1 -> OnboardingTutorialHeader(
                        title = "You will balance these",
                        subtitle = "...a lot."
                    )
                    2 -> OnboardingTutorialHeader(
                        title = "So close",
                        subtitle = "Yet So Far",
                        supportingText = "The two numbers on the bottom represent X and Y. " +
                                "They change the number in the left so you can match it with the right."
                    )
                    3 -> OnboardingTutorialHeader(
                        title = "Swap Perspectives",
                        subtitle = "Change the operation instead. Maybe that's all you have to do."
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    when (tutorialPage) {
                        0 -> Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .onGloballyPositioned {
                                        IntroWheelBounds = it.boundsInRoot()
                                    }
                                    .pointerInput(tutorialPage) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(
                                                requireUnconsumed = false,
                                                pass = PointerEventPass.Initial
                                            )
                                            var maximumDisplacement = 0f
                                            var pointerStillDown = true
                                            var completedTap = false
                                            while (pointerStillDown) {
                                                val event = awaitPointerEvent(PointerEventPass.Final)
                                                val change = event.changes.firstOrNull {
                                                    it.id == down.id
                                                } ?: break
                                                val displacement = change.position - down.position
                                                maximumDisplacement = max(
                                                    maximumDisplacement,
                                                    max(
                                                        abs(displacement.x),
                                                        abs(displacement.y)
                                                    )
                                                )
                                                pointerStillDown = change.pressed
                                                completedTap = !change.pressed
                                            }
                                            if (completedTap &&
                                                maximumDisplacement < viewConfiguration.touchSlop
                                            ) {
                                                OnIntroWheelTap()
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                EntityContainer(
                                    Items = IntroNumbers,
                                    TargetItem = IntroNumber,
                                    Role = BlockRole.NUMBER,
                                    ActiveTheme = MaterialDesign,
                                    Width = 132.dp,
                                    Height = 190.dp,
                                    ItemHeight = 88.dp,
                                    State = IntroWheelState,
                                    ValueShift = { IntroNumber = it },
                                    VertScrollEnabled = true,
                                    TouchInput = true,
                                    LoopingEnabled = true,
                                    PlayInitialRoll = true,
                                    ContentOffsetY = WheelOrbOffset.value,
                                    TextSize = 48.sp
                                )
                            }
                        }
                        1 -> Box(contentAlignment = Alignment.Center) {
                            BlockBackground(
                                State = if (IsBalanced) Anstate.VALID else Anstate.INVALID,
                                Width = 340.dp,
                                Height = 176.dp
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EntityContainer(
                                    Items = BalanceItems,
                                    TargetItem = BalanceLeft,
                                    Role = BlockRole.NUMBER,
                                    ActiveTheme = MaterialDesign,
                                    Width = 120.dp,
                                    Height = 150.dp,
                                    ItemHeight = 82.dp,
                                    State = BalanceLeftWheelState,
                                    ValueShift = {},
                                    VertScrollEnabled = true,
                                    TouchInput = true,
                                    LoopingEnabled = true,
                                    PlayInitialRoll = false,
                                    TextSize = 40.sp
                                )
                                Text(
                                    text = "=",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = TextColor
                                )
                                EntityContainer(
                                    Items = BalanceItems,
                                    TargetItem = BalanceTarget,
                                    Role = BlockRole.NUMBER,
                                    ActiveTheme = MaterialDesign,
                                    Width = 120.dp,
                                    Height = 150.dp,
                                    ItemHeight = 82.dp,
                                    State = BalanceRightWheelState,
                                    ValueShift = {},
                                    VertScrollEnabled = true,
                                    TouchInput = false,
                                    LoopingEnabled = true,
                                    PlayInitialRoll = false,
                                    TextSize = 40.sp
                                )
                            }
                        }
                        2 -> OnboardingExpressionBlock(
                            BlockState = VariablePracticeState,
                            Theme = MaterialDesign,
                            HCEnabled = true,
                            VCEnabled = true,
                            IsAutoEvalEnabled = true,
                            XScrolling = true,
                            YScrolling = true,
                            OPScrolling = false,
                            AnsScrolling = true,
                            Config = VariablePracticeConfig,
                            XTouchInput = true,
                            YTouchInput = true,
                            OPTouchInput = false
                        )
                        3 -> OnboardingExpressionBlock(
                            BlockState = FixedOperationState,
                            Theme = MaterialDesign,
                            HCEnabled = true,
                            VCEnabled = true,
                            IsAutoEvalEnabled = true,
                            XScrolling = false,
                            YScrolling = false,
                            OPScrolling = true,
                            AnsScrolling = true,
                            Config = FixedOperationConfig,
                            XTouchInput = false,
                            YTouchInput = false,
                            OPTouchInput = true
                        )
                    }
                }

                if (tutorialPage == 0) {
                    Text(
                        text = "You will use it. So much more than you think.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                }

                OnboardingMorphButton(
                    label = "Next",
                    enabled = when (tutorialPage) {
                        1 -> IsBalanced
                        3 -> FixedOperationIsMatched
                        else -> true
                    },
                    reduceMotion = reduceMotion,
                    onClick = { page = (tutorialPage + 1).coerceAtMost(4) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }
        }
        }
        val OrbColor = MaterialTheme.colorScheme.onSurface
        if (page == 0) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val travelProgress = if (reduceMotion) OrbGuideProgress.value
                else OnboardingOrbEasing.transform(OrbGuideProgress.value)
                val alpha = OrbGuideAlpha.value.coerceIn(0f, 1f)
                if (alpha > 0f) {
                    val wheelBounds = IntroWheelBounds
                    if (wheelBounds == null) return@Canvas
                    val gap = 18.dp.toPx()
                    val orbRadius = 15.dp.toPx()
                    val centerX = if (wheelBounds.right + gap + orbRadius < size.width) {
                        wheelBounds.right + gap
                    } else {
                        wheelBounds.left - gap
                    }
                    val startY = wheelBounds.bottom - 12.dp.toPx()
                    val currentY = startY - 140.dp.toPx() * travelProgress
                    val trailWidth = 2.5.dp.toPx()
                    val trailLength = 80.dp.toPx()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                OrbColor.copy(alpha = 0.6f * alpha),
                                Color.Transparent
                            ),
                            startY = currentY,
                            endY = currentY + trailLength
                        ),
                        topLeft = Offset(centerX - trailWidth / 2f, currentY),
                        size = Size(trailWidth, trailLength)
                    )
                    drawCircle(
                        color = OrbColor.copy(alpha = 0.25f * alpha),
                        radius = 15.dp.toPx(),
                        center = Offset(centerX, currentY)
                    )
                    drawCircle(
                        color = OrbColor.copy(alpha = alpha),
                        radius = 6.dp.toPx(),
                        center = Offset(centerX, currentY)
                    )
                }
            }
        }
        if (showConfirmation) {
            OnboardingDoubleTapConfirmation(progress = confirmationProgress.value)
        }
    }
}
@Composable
private fun OnboardingExpressionBlock(
    BlockState: MathBlockState,
    HCEnabled: Boolean,
    VCEnabled: Boolean,
    IsAutoEvalEnabled: Boolean,
    XScrolling: Boolean,
    YScrolling: Boolean,
    OPScrolling: Boolean,
    AnsScrolling: Boolean,
    XTouchInput: Boolean,
    YTouchInput: Boolean,
    OPTouchInput: Boolean,
    Config: ProbGenConf,
    Theme: AuxiTheme = MaterialDesign
) {
    val EffectiveNumberItems = remember(Config.NumberRange) {
        Config.NumberRange.map { Value ->
            MathItemSource(Display = Value.toString(), Value = Value.toString())
        }
    }
    val EffectiveAnswerLibraries = remember(EffectiveNumberItems, Config.AllowTrivial) {
        buildAnswerLibraries(EffectiveNumberItems, Config.AllowTrivial)
    }
    val DisplayAnswerLibraries = remember(EffectiveAnswerLibraries, EffectiveNumberItems) {
        buildDisplayAnswerLibraries(EffectiveNumberItems, EffectiveAnswerLibraries)
    }
    OnboardingExpressionBlockContent(
        BlockState = BlockState,
        Theme = Theme,
        HCEnabled = HCEnabled,
        VCEnabled = VCEnabled,
        IsAutoEvalEnabled = IsAutoEvalEnabled,
        XScrolling = XScrolling,
        YScrolling = YScrolling,
        OPScrolling = OPScrolling,
        AnsScrolling = AnsScrolling,
        XTouchInput = XTouchInput,
        YTouchInput = YTouchInput,
        OPTouchInput = OPTouchInput,
        NumberItems = EffectiveNumberItems,
        AnswerLibraries = DisplayAnswerLibraries,
        TargetAType = Config.TargetAType
    )
}

@Composable
private fun OnboardingExpressionBlockContent(
    BlockState: MathBlockState,
    Theme: AuxiTheme,
    HCEnabled: Boolean,
    VCEnabled: Boolean,
    IsAutoEvalEnabled: Boolean,
    XScrolling: Boolean,
    YScrolling: Boolean,
    OPScrolling: Boolean,
    AnsScrolling: Boolean,
    XTouchInput: Boolean,
    YTouchInput: Boolean,
    OPTouchInput: Boolean,
    NumberItems: List<MathItemSource>,
    AnswerLibraries: List<List<MathItemSource>>,
    TargetAType: AssessmentType
) {
    val reduceMotion = LocalReduceMotion.current
    val InitX = remember(BlockState, XScrolling, NumberItems, BlockState.HasXInitialRollCompleted) {
        val selectedIndex = NumberItems.indexOfFirst { it.Value == BlockState.X.Value }
            .coerceAtLeast(0)
        val initialIndex = if (XScrolling && !BlockState.HasXInitialRollCompleted) {
            NumberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
        } else selectedIndex
        if (XScrolling) wheelIndex(initialIndex, NumberItems.size) else initialIndex
    }
    val InitY = remember(BlockState, YScrolling, NumberItems, BlockState.HasYInitialRollCompleted) {
        val selectedIndex = NumberItems.indexOfFirst { it.Value == BlockState.Y.Value }
            .coerceAtLeast(0)
        val initialIndex = if (YScrolling && !BlockState.HasYInitialRollCompleted) {
            NumberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
        } else selectedIndex
        if (YScrolling) wheelIndex(initialIndex, NumberItems.size) else initialIndex
    }
    val InitOp = remember(BlockState, OPScrolling) {
        val selectedIndex = OperationList.indexOfFirst { it.Value == BlockState.OP.Value }
            .coerceAtLeast(0)
        if (OPScrolling) wheelIndex(selectedIndex, OperationList.size) else selectedIndex
    }
    val InitialTargetOperation = remember(BlockState) {
        MathEngine.CoerceHorizontalIndex(BlockState.OP.Value).coerceAtLeast(0)
    }
    val TargetOperationIndex = when (TargetAType) {
        AssessmentType.ADDITION -> 0
        AssessmentType.SUBTRACTION -> 1
        AssessmentType.MULTIPLICATION -> 2
        AssessmentType.DIVISION -> 3
        AssessmentType.RANDOM -> InitialTargetOperation
    }
    val InitialTarget = remember(BlockState) { BlockState.TargetValue }
    val TargetItems = remember(BlockState, TargetOperationIndex, AnswerLibraries, NumberItems, InitialTarget) {
        val Library = AnswerLibraries.getOrNull(TargetOperationIndex)
            ?.takeIf { it.isNotEmpty() }
            ?: NumberItems
        if (Library.any { it.Value == InitialTarget.Value }) Library else Library + InitialTarget
    }
    val InitTarget = remember(BlockState, TargetItems) {
        val selectedIndex = TargetItems.indexOfFirst {
            it.Value == BlockState.TargetValue.Value
        }.coerceAtLeast(0)
        wheelIndex(selectedIndex, TargetItems.size)
    }
    val XListState = rememberLazyListState(initialFirstVisibleItemIndex = InitX)
    val YListState = rememberLazyListState(initialFirstVisibleItemIndex = InitY)
    val OPListState = rememberLazyListState(initialFirstVisibleItemIndex = InitOp)
    val TargetListState = rememberLazyListState(initialFirstVisibleItemIndex = InitTarget)
    val TargetPosition = remember(
        BlockState.X.Value,
        BlockState.OP.Value,
        BlockState.Y.Value,
        AnswerLibraries
    ) {
        MathEngine.CoercePosition(
            XVal = BlockState.X.Value,
            OpVal = BlockState.OP.Value,
            YVal = BlockState.Y.Value,
            AnswerLibraries = AnswerLibraries
        )
    }
    val TargetOpIndex = TargetPosition.HorizontalIndex
    val AnsPagerState = rememberPagerState(
        initialPage = TargetOpIndex.coerceAtLeast(0)
    ) { AnswerLibraries.size }
    val TargetAnswer = remember(BlockState.Ans, TargetPosition, VCEnabled) {
        val OperationIndex = TargetPosition.HorizontalIndex
        val AnswerIndex = TargetPosition.VerticalIndex
        if (VCEnabled && OperationIndex in AnswerLibraries.indices &&
            AnswerIndex in AnswerLibraries[OperationIndex].indices
        ) {
            AnswerLibraries[OperationIndex][AnswerIndex]
        } else BlockState.Ans
    }
    val AnsListStates = List(AnswerLibraries.size) { PageIndex ->
        val InitialAnswerIndex = if (PageIndex == TargetOpIndex) {
            AnswerLibraries[PageIndex]
                .indexOfFirst { it.Display == TargetAnswer.Display }
                .coerceAtLeast(0)
        } else 0
        val InitialIndex = if (!BlockState.HasAnswerRollPlayed) {
            wheelIndex(
                AnswerLibraries[PageIndex]
                    .indexOfFirst { it.Display == "0" }
                    .coerceAtLeast(0),
                AnswerLibraries[PageIndex].size
            )
        } else wheelIndex(InitialAnswerIndex, AnswerLibraries[PageIndex].size)
        rememberLazyListState(initialFirstVisibleItemIndex = InitialIndex)
    }
    val PreviousVariableWheelIndices = remember(XListState, YListState) {
        intArrayOf(XListState.firstVisibleItemIndex, YListState.firstVisibleItemIndex)
    }

    LaunchedEffect(TargetOpIndex, HCEnabled, AnswerLibraries, reduceMotion) {
        if (!HCEnabled) return@LaunchedEffect
        if (TargetOpIndex !in AnswerLibraries.indices) return@LaunchedEffect
        val PagerAlreadySettled = !AnsPagerState.isScrollInProgress &&
            AnsPagerState.settledPage == TargetOpIndex &&
            AnsPagerState.currentPage == TargetOpIndex &&
            abs(AnsPagerState.currentPageOffsetFraction) < 0.001f
        if (!PagerAlreadySettled) {
            AnsPagerState.animateScrollToPage(
                page = TargetOpIndex,
                animationSpec = tween(
                    durationMillis = motionDuration(450, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
        }
    }
    LaunchedEffect(
        BlockState.X.Value,
        BlockState.Y.Value,
        BlockState.OP.Value,
        VCEnabled,
        AnsScrolling,
        AnswerLibraries
    ) {
        val VariableDirection = updateVariableWheelDirection(
            PreviousVariableWheelIndices,
            XListState.firstVisibleItemIndex,
            YListState.firstVisibleItemIndex
        )
        if (!VCEnabled) return@LaunchedEffect
        val OperationIndex = TargetPosition.HorizontalIndex
        val AnswerIndex = TargetPosition.VerticalIndex
        if (OperationIndex in AnswerLibraries.indices &&
            AnswerIndex in AnswerLibraries[OperationIndex].indices
        ) {
            val ListState = AnsListStates[OperationIndex]
            val Destination = if (AnsScrolling) {
                directionalWheelIndex(
                    AnswerIndex,
                    ListState.firstVisibleItemIndex,
                    AnswerLibraries[OperationIndex].size,
                    VariableDirection
                )
            } else AnswerIndex
            ListState.animateScrollToItem(Destination)
            BlockState.Ans = AnswerLibraries[OperationIndex][AnswerIndex]
        }
    }
    val CurrentState = remember(
        BlockState.X,
        BlockState.Y,
        BlockState.OP,
        BlockState.Ans,
        BlockState.TargetValue,
        IsAutoEvalEnabled
    ) {
        BlockState.Evaluate(
            isAutomaticEnabled = IsAutoEvalEnabled,
            compareTarget = true
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DifficultyPill(AssessmentDifficulty(DifficultyLevel.EASY))
            Text(
                text = "Target Number:",
                style = MaterialTheme.typography.displaySmall,
                color = TextColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = BlockState.TargetValue.Display,
                style = MaterialTheme.typography.displayLarge,
                color = TextColor,
                textAlign = TextAlign.Center
            )
            ExpressionTargetBlock(
                Theme = Theme,
                AnsScrolling = AnsScrolling,
                BlockState = BlockState,
                AnswerLibraries = AnswerLibraries,
                TargetAnswer = TargetAnswer,
                TargetOpIndex = TargetOpIndex,
                AnsListStates = AnsListStates,
                AnsPagerState = AnsPagerState,
                TargetNumberItems = TargetItems,
                TargetListState = TargetListState,
                CurrentState = CurrentState
            )
            OnboardingExpressionSourceBlock(
                Theme = Theme,
                CurrentState = CurrentState,
                XScrolling = XScrolling,
                YScrolling = YScrolling,
                OPScrolling = OPScrolling,
                XTouchInput = XTouchInput,
                YTouchInput = YTouchInput,
                OPTouchInput = OPTouchInput,
                BlockState = BlockState,
                NumberItems = NumberItems,
                XListState = XListState,
                YListState = YListState,
                OPListState = OPListState
            )
        }
    }
}

@Composable
private fun OnboardingExpressionSourceBlock(
    Theme: AuxiTheme,
    CurrentState: Anstate,
    XScrolling: Boolean,
    YScrolling: Boolean,
    OPScrolling: Boolean,
    XTouchInput: Boolean,
    YTouchInput: Boolean,
    OPTouchInput: Boolean,
    BlockState: MathBlockState,
    NumberItems: List<MathItemSource>,
    XListState: LazyListState,
    YListState: LazyListState,
    OPListState: LazyListState
) {
    Box(
        modifier = Modifier.requiredSize(width = 350.dp, height = 200.dp),
        contentAlignment = Alignment.Center
    ) {
        BlockBackground(State = CurrentState, Width = 360.dp, Height = 150.dp)
        Row(
            modifier = Modifier.padding(horizontal = 1.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EntityContainer(
                Items = NumberItems,
                TargetItem = BlockState.X,
                Role = if (XScrolling) BlockRole.NUMBER else BlockRole.NLOCKED,
                InitialRollDelayMillis = 400L,
                PlayInitialRoll = XScrolling && !BlockState.HasXInitialRollCompleted,
                ActiveTheme = Theme,
                Width = 120.dp,
                Height = 190.dp,
                ItemHeight = 100.dp,
                State = XListState,
                ValueShift = { BlockState.X = it },
                ResetVersion = BlockState.ResetVersion,
                OnInitialRollCompleted = { BlockState.HasXInitialRollCompleted = true },
                VertScrollEnabled = XScrolling,
                TextSize = 45.sp,
                TouchInput = XTouchInput
            )
            EntityContainer(
                Items = OperationList,
                TargetItem = BlockState.OP,
                Role = BlockRole.OPLOCKED,
                CurrentValue = BlockState.OP.Value,
                ActiveTheme = Theme,
                Width = 100.dp,
                Height = 190.dp,
                ItemHeight = 100.dp,
                State = OPListState,
                ValueShift = { BlockState.OP = it },
                ResetVersion = BlockState.ResetVersion,
                VertScrollEnabled = OPScrolling,
                TextSize = 38.sp,
                TouchInput = OPTouchInput
            )
            EntityContainer(
                Items = NumberItems,
                TargetItem = BlockState.Y,
                Role = if (YScrolling) BlockRole.NUMBER else BlockRole.NLOCKED,
                InitialRollDelayMillis = 530L,
                PlayInitialRoll = YScrolling && !BlockState.HasYInitialRollCompleted,
                ActiveTheme = Theme,
                Width = 120.dp,
                Height = 190.dp,
                ItemHeight = 100.dp,
                State = YListState,
                ValueShift = { BlockState.Y = it },
                ResetVersion = BlockState.ResetVersion,
                OnInitialRollCompleted = { BlockState.HasYInitialRollCompleted = true },
                VertScrollEnabled = YScrolling,
                TextSize = 45.sp,
                TouchInput = YTouchInput
            )
        }
    }
}

@Composable
private fun OnboardingTutorialHeader(
    title: String,
    subtitle: String,
    supportingText: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = TextColor,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.titleMedium,
            color = TextColor,
            textAlign = TextAlign.Center
        )
        if (supportingText != null) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
@Composable
private fun OnboardingMorphButton(
    label: String,
    enabled: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateIntAsState(
        targetValue = if (pressed) 26 else 50,
        animationSpec = tween(
            durationMillis = motionDuration(150, reduceMotion),
            easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
        ),
        label = "OnboardingTutorialButtonShape"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(
            durationMillis = motionDuration(110, reduceMotion),
            easing = if (reduceMotion) LinearEasing else OnboardingMotionEasing
        ),
        label = "OnboardingTutorialButtonPress"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 60.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = if (pressed) 1.dp.toPx() else 0f
            },
        shape = RoundedCornerShape(percent = corner),
        interactionSource = interaction
    ) {
        Text(label)
    }
}

@Composable
private fun OnboardingDoubleTapConfirmation(progress: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f * progress)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.confirm),
            contentDescription = "Answer submitted",
            modifier = Modifier
                .size(96.dp)
                .graphicsLayer { translationY = -56.dp.toPx() * progress },
            colorFilter = ColorFilter.tint(Color.White)
        )
        Text(
            text = "Answer submitted.",
            style = MaterialTheme.typography.displaySmall,
            color = Color.White,
            modifier = Modifier.graphicsLayer {
                translationY = 56.dp.toPx() * progress
                alpha = progress
            }
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawShrinkingColorAperture(
    color: Color,
    scale: Float,
    progress: Float
) {
    val width = size.width * scale
    val height = size.height * scale
    val left = (size.width - width) / 2f
    val top = (size.height - height) / 2f
    val cornerRadius = 64.dp.toPx() * progress
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top),
        size = androidx.compose.ui.geometry.Size(width, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius)
    )
}

@Composable
private fun OnboardingFloatingText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    progress: Float
) {
    val alpha = onboardingBlinkAlpha(progress)
    Text(
        text = text,
        style = style,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .offset(y = (24f * (1f - progress)).dp)
            .graphicsLayer { this.alpha = alpha }
    )
}

private fun onboardingBlinkAlpha(progress: Float): Float {
    val stops = listOf(0f, 0.17f, 0.34f, 0.56f, 0.76f, 1f)
    val values = listOf(0f, 1f, 0.2f, 1f, 0.45f, 1f)
    val index = (0 until stops.lastIndex).firstOrNull { progress <= stops[it + 1] }
        ?: (stops.lastIndex - 1)
    val localProgress = ((progress - stops[index]) / (stops[index + 1] - stops[index]))
        .coerceIn(0f, 1f)
    return values[index] + (values[index + 1] - values[index]) * localProgress
}
