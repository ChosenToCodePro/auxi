package com.shine.auxi
import android.app.Activity
import android.annotation.SuppressLint
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.shine.auxi.remote.AuthManager
import com.shine.auxi.remote.Receive
import com.shine.auxi.remote.Send
import com.shine.auxi.screens.EntityContainer
import com.shine.auxi.screens.ExpressionTargetBlock
import com.shine.auxi.screens.MathBlockState
import com.shine.auxi.screens.MathEntityTextSize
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
import kotlinx.coroutines.withTimeoutOrNull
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
                .widthIn(350.dp)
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
    val View = LocalView.current
    val scope = rememberCoroutineScope()
    DisposableEffect(View) {
        val Window = View.context.findActivity()?.window
        val OriginalSoftInputMode = Window?.attributes?.softInputMode
        if (OriginalSoftInputMode != null) {
            Window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }
        onDispose {
            if (Window != null && OriginalSoftInputMode != null) {
                Window.setSoftInputMode(OriginalSoftInputMode)
            }
        }
    }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var isCreatingAccount by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var IsSignInPressed by remember { mutableStateOf(false) }
    var IsSignUpPressed by remember { mutableStateOf(false) }
    var IsLaterPressed by remember { mutableStateOf(false) }
    val SignInShape = groupedSettingsShape(0, 3)
    val SignUpShape = groupedSettingsShape(1, 3)
    val LaterShape = groupedSettingsShape(2, 3)

    suspend fun finishAccountSetup(nicknameToSync: String) {
        val userId = AuthManager.UserId()
            ?: error("The account session could not be started.")
        val preferences = context.getSharedPreferences(
            "auxiliary_profile",
            Context.MODE_PRIVATE
        )
        val pendingKey = "pending_nickname_$userId"
        val accountKey = "account_nickname_$userId"
        val retryCountKey = "nickname_retry_count_$userId"
        val retryAtKey = "nickname_retry_at_$userId"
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
            // Keep a pending nickname for the profile card's passive sync.
        }
        onAccountSignedIn()
        status = if (nicknameSynced) {
            "Signed in."
        } else {
            "Signed in. Your nickname will sync when online."
        }
        onComplete()
    }

    val skipNickname = {
        val cleanNickname = nickname.trim().take(32)
        val preferences = context.getSharedPreferences(
            "auxiliary_profile",
            Context.MODE_PRIVATE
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
                .navigationBarsPadding()
                .padding(bottom = 210.dp)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isCreatingAccount) "Create account" else "Sign in",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isCreatingAccount) {
                    "Create an account to link your progress and nickname."
                } else {
                    "Sign in to link your progress and nickname to your account."
                },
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
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            AnimatedVisibility(visible = isCreatingAccount) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it.take(32) },
                    label = { Text("Nickname") },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OnboardingAccountMorphButton(
                onClick = {
                    scope.launch {
                        busy = true
                        status = "Signing in…"
                        try {
                            AuthManager.SignIn(email, password)
                            finishAccountSetup(nicknameToSync = "")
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
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                shape = SignInShape,
                outlined = false,
                reduceMotion = reduceMotion,
                pressedNeighborOffsetY = when {
                    IsSignUpPressed || IsLaterPressed -> (-3).dp
                    else -> 0.dp
                },
                onPressedChange = { IsSignInPressed = it }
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
            OnboardingAccountMorphButton(
                onClick = {
                    if (!isCreatingAccount) {
                        isCreatingAccount = true
                        status = ""
                    } else {
                        scope.launch {
                            busy = true
                            status = "Creating account…"
                            try {
                                AuthManager.SignUp(email, password)
                                if (!AuthManager.IsSignedIn()) {
                                    status = "Account created. Check your email to confirm it, then sign in."
                                    isCreatingAccount = false
                                    return@launch
                                }
                                finishAccountSetup(nickname.trim().take(32))
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                status = "We couldn't create the account. Check your details and try again."
                            } finally {
                                busy = false
                            }
                        }
                    }
                },
                enabled = !busy && (
                    !isCreatingAccount || (email.isNotBlank() && password.isNotBlank())
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                shape = SignUpShape,
                outlined = true,
                reduceMotion = reduceMotion,
                pressedNeighborOffsetY = when {
                    IsSignInPressed -> 3.dp
                    IsLaterPressed -> (-3).dp
                    else -> 0.dp
                },
                onPressedChange = { IsSignUpPressed = it }
            ) {
                Text(if (isCreatingAccount) "Create account" else "Sign up")
            }
            OnboardingAccountMorphButton(
                onClick = skipNickname,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                shape = LaterShape,
                outlined = true,
                reduceMotion = reduceMotion,
                pressedNeighborOffsetY = when {
                    IsSignInPressed || IsSignUpPressed -> 3.dp
                    else -> 0.dp
                },
                onPressedChange = { IsLaterPressed = it }
            ) {
                Text("I’ll log in later.")
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun OnboardingAccountMorphButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
    shape: androidx.compose.ui.graphics.Shape,
    outlined: Boolean,
    reduceMotion: Boolean,
    pressedNeighborOffsetY: androidx.compose.ui.unit.Dp,
    onPressedChange: (Boolean) -> Unit,
    content: @Composable RowScope.() -> Unit
) {
    val Interaction = remember { MutableInteractionSource() }
    val IsPressed by Interaction.collectIsPressedAsState()
    val NeighborOffset by animateDpAsState(
        targetValue = pressedNeighborOffsetY,
        animationSpec = tween(
            durationMillis = motionDuration(110, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "OnboardingAccountButtonNeighborPush"
    )
    LaunchedEffect(IsPressed) { onPressedChange(IsPressed) }
    val AnimatedModifier = modifier.graphicsLayer {
        translationY = NeighborOffset.toPx()
    }
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = AnimatedModifier,
            shape = shape,
            interactionSource = Interaction,
            content = content
        )
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = AnimatedModifier,
            shape = shape,
            interactionSource = Interaction,
            content = content
        )
    }
}

private data class OnboardingColorStatus(
    val state: Anstate,
    val color: Color,
    val title: String,
    val description: String
)

private val OnboardingColorStatuses = listOf(
    OnboardingColorStatus(
        Anstate.INVALID,
        Color(0xFFE86262),
        "Invalid",
        "When your answer does not match the target and is more than two units away, red shows that it is not quite right yet."
    ),
    OnboardingColorStatus(
        Anstate.PERCH,
        Color(0xFFFFC200),
        "Perching",
        "When your answer is within two units of the target, yellow shows that you are close."
    ),
    OnboardingColorStatus(
        Anstate.TRIVIAL,
        Color(0xFF0055FF),
        "Trivial",
        "The equation is right, but uses a simple case such as adding or subtracting 0, adding 1, multiplying by 0 or 1, or dividing by 1 or by itself. It still earns points, but fewer than a valid answer."
    ),
    OnboardingColorStatus(
        Anstate.VALID,
        Color(0xFF78CE78),
        "Valid",
        "When X and Y produce the target value without using a trivial case, green marks a valid answer. It earns more points than Trivial."
    )
)

@Composable
fun OnboardingTutorial(
    reduceMotion: Boolean,
    onFinishWithRefresh: suspend () -> Boolean,
    onBackAtFirstPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var page by remember { mutableIntStateOf(0) }
    BackHandler {
        if (page > 0) page-- else onBackAtFirstPage()
    }
    val TutorialScope = rememberCoroutineScope()
    val OrbGuideProgress = remember { Animatable(0f) }
    val OrbGuideAlpha = remember { Animatable(0f) }
    val WheelOrbOffset = remember { Animatable(0f) }
    var OrbGuideJob by remember { mutableStateOf<Job?>(null) }
    val WheelOrbOffsetPx = with(LocalDensity.current) {
        8.dp.toPx()
    }
    var IntroWheelTapCount by remember { mutableIntStateOf(0) }
    var IntroWheelBounds by remember { mutableStateOf<Rect?>(null) }
    val IntroNumbers = remember {
        (1..10).map { Value -> MathItemSource(Value.toString(), Value.toString()) }
    }
    var IntroNumber by remember { mutableStateOf(IntroNumbers.first()) }
    var HighlightedColorStatus by remember { mutableIntStateOf(0) }
    LaunchedEffect(page) {
        if (page == 4) {
            HighlightedColorStatus = 0
            while (true) {
                delay(1_500.milliseconds)
                HighlightedColorStatus = (HighlightedColorStatus + 1) % OnboardingColorStatuses.size
            }
        } else {
            HighlightedColorStatus = 0
        }
    }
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
                    val OrbFadeIn = this@launch.launch {
                        OrbGuideAlpha.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = motionDuration(140, reduceMotion),
                                easing = if (reduceMotion) LinearEasing else OnboardingOrbEasing
                            )
                        )
                    }
                    val WheelNudge = this@launch.launch {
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
    val BalanceDifference = abs(
        (BalanceLeft.Value.toFloatOrNull() ?: Float.POSITIVE_INFINITY) -
            (BalanceTarget.Value.toFloatOrNull() ?: Float.NaN)
    )
    val BalanceState = when {
        IsBalanced -> Anstate.VALID
        BalanceDifference <= 2f -> Anstate.PERCH
        else -> Anstate.INVALID
    }

    val VariablePracticeConfig = remember {
        ProbGenConf(
            RandomizeX = true,
            RandomizeY = true,
            RandomizeOP = false,
            RandomizeAns = false,
            RandomizeTargetA = true,
            TargetAType = AssessmentType.ADDITION,
            AllowTrivial = false,
            NumberRange = AdditionInputRange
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
        ).apply {
            // The operands are fixed for this lesson, so show their calculated answer
            // immediately instead of playing the generic initial answer-wheel roll.
            HasAnswerRollPlayed = true
        }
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

    val DoubleTapModifier = if (page == 5) {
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
            0 -> Anstate.TRIVIAL
            1 -> BalanceState
            2 -> VariablePracticeState.Evaluate(isAutomaticEnabled = true, compareTarget = true)
            3 -> FixedOperationState.Evaluate(isAutomaticEnabled = true, compareTarget = true)
            4 -> OnboardingColorStatuses[HighlightedColorStatus].state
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
        if (tutorialPage == 5) {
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
                    4 -> OnboardingTutorialHeader(
                        title = "Answer Colors",
                        subtitle = "Each color tells you how your answer is doing."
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
                                    TextSize = MathEntityTextSize
                                )
                            }
                        }
                        1 -> Box(contentAlignment = Alignment.Center) {
                            BlockBackground(
                                State = BalanceState,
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
                                    TextSize = MathEntityTextSize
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
                                    TextSize = MathEntityTextSize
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
                        4 -> Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OnboardingColorStatuses.forEachIndexed { index, status ->
                                OnboardingColorStatusRow(
                                    status = status,
                                    highlighted = HighlightedColorStatus == index,
                                    reduceMotion = reduceMotion
                                )
                            }
                        }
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
                    onClick = { page = (tutorialPage + 1).coerceAtMost(5) },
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
                    val wheelBounds = IntroWheelBounds ?: return@Canvas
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
private fun OnboardingColorStatusRow(
    status: OnboardingColorStatus,
    highlighted: Boolean,
    reduceMotion: Boolean
) {
    val containerBorderColor by animateColorAsState(
        targetValue = if (highlighted) status.color.copy(alpha = 0.5f)
            else Color.Gray.copy(alpha = 0.5f),
        animationSpec = tween(
            durationMillis = motionDuration(420, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "AnswerStatusContainerColor${status.title}"
    )
    val highlightProgress = remember { Animatable(0f) }
    LaunchedEffect(highlighted, reduceMotion) {
        if (!highlighted) {
            highlightProgress.snapTo(0f)
            return@LaunchedEffect
        }
        highlightProgress.snapTo(0f)
        highlightProgress.animateTo(
            0.5f,
            tween(motionDuration(360, reduceMotion), easing = motionEasing(reduceMotion))
        )
        delay(780.milliseconds)
        highlightProgress.animateTo(
            1f,
            tween(motionDuration(360, reduceMotion), easing = motionEasing(reduceMotion))
        )
    }
    val progress = highlightProgress.value
    val thicknessProgress = if (progress <= 0.5f) progress * 2f else (1f - progress) * 2f
    val borderAlpha = when {
        progress < 0.15f -> (progress / 0.15f).coerceIn(0f, 1f)
        progress > 0.85f -> ((1f - progress) / 0.15f).coerceIn(0f, 1f)
        else -> 1f
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, containerBorderColor, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(status.color, CircleShape)
            )
            if (borderAlpha > 0f) {
                Canvas(Modifier.size(64.dp)) {
                    val strokeWidth = 1.5.dp.toPx() + 5.5.dp.toPx() * thicknessProgress
                    drawCircle(
                        color = Color.White.copy(alpha = borderAlpha),
                        radius = 24.dp.toPx() + strokeWidth / 2f,
                        center = center,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = status.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Normal
                ),
                color = TextColor,
                textAlign = TextAlign.Start
            )
            Text(
                text = status.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextColor,
                textAlign = TextAlign.Start
            )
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
        AnswerLibraries,
        reduceMotion
    ) {
        val VariableDirection = updateVariableWheelDirection(
            PreviousVariableWheelIndices,
            XListState.firstVisibleItemIndex,
            YListState.firstVisibleItemIndex,
            BlockState.OP.Value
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
            BlockState.Ans = AnswerLibraries[OperationIndex][AnswerIndex]
            if (reduceMotion) ListState.scrollToItem(Destination)
            else ListState.animateScrollToItem(Destination)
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
        modifier = Modifier.requiredSize(width = 330.dp, height = 160.dp),
        contentAlignment = Alignment.Center
    ) {
        BlockBackground(State = CurrentState, Width = 330.dp, Height = 120.dp)
        Row(
            modifier = Modifier.padding(horizontal = 1.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EntityContainer(
                Items = NumberItems,
                TargetItem = BlockState.X,
                Role = if (XScrolling) BlockRole.NUMBER else BlockRole.NLOCKED,
                InitialRollDelayMillis = 400L,
                PlayInitialRoll = XScrolling && !BlockState.HasXInitialRollCompleted,
                ActiveTheme = Theme,
                Width = 115.dp,
                Height = 140.dp,
                ItemHeight = 70.dp,
                State = XListState,
                ValueShift = { BlockState.X = it },
                ResetVersion = BlockState.ResetVersion,
                OnInitialRollCompleted = { BlockState.HasXInitialRollCompleted = true },
                VertScrollEnabled = XScrolling,
                TextSize = MathEntityTextSize,
                TouchInput = XTouchInput
            )
            EntityContainer(
                Items = OperationList,
                TargetItem = BlockState.OP,
                Role = BlockRole.OPLOCKED,
                CurrentValue = BlockState.OP.Value,
                ActiveTheme = Theme,
                Width = 90.dp,
                Height = 140.dp,
                ItemHeight = 70.dp,
                State = OPListState,
                ValueShift = { BlockState.OP = it },
                ResetVersion = BlockState.ResetVersion,
                VertScrollEnabled = OPScrolling,
                TextSize = MathEntityTextSize,
                TouchInput = OPTouchInput
            )
            EntityContainer(
                Items = NumberItems,
                TargetItem = BlockState.Y,
                Role = if (YScrolling) BlockRole.NUMBER else BlockRole.NLOCKED,
                InitialRollDelayMillis = 530L,
                PlayInitialRoll = YScrolling && !BlockState.HasYInitialRollCompleted,
                ActiveTheme = Theme,
                Width = 115.dp,
                Height = 140.dp,
                ItemHeight = 70.dp,
                State = YListState,
                ValueShift = { BlockState.Y = it },
                ResetVersion = BlockState.ResetVersion,
                OnInitialRollCompleted = { BlockState.HasYInitialRollCompleted = true },
                VertScrollEnabled = YScrolling,
                TextSize = MathEntityTextSize,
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
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    outlined: Boolean = false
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
    val buttonModifier = modifier
            .heightIn(min = if (compact) 42.dp else 60.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = if (pressed) 1.dp.toPx() else 0f
            }
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = buttonModifier,
            shape = RoundedCornerShape(percent = corner),
            interactionSource = interaction,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) { Text(label) }
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = buttonModifier,
            shape = RoundedCornerShape(percent = corner),
            interactionSource = interaction,
            contentPadding = if (compact) PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                else ButtonDefaults.ContentPadding
        ) { Text(label) }
    }
}

/** First-run guide for the controls users meet on the home page. */
@Composable
fun PostOnboardingTutorial(
    reduceMotion: Boolean,
    horizontalPagerEnabled: Boolean = true,
    directionOnly: Boolean = false,
    onFinish: () -> Unit,
    onNudgePager: (pageOffsetFraction: Float, durationMillis: Int) -> Unit = { _, _ -> }
) {
    var step by remember(directionOnly) { mutableIntStateOf(if (directionOnly) 5 else 0) }
    var isTransitioning by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val bubbleReveal = remember { Animatable(0f) }
    val overlayReveal = remember { Animatable(1f) }
    val focus = listOf(
        Offset(0.09f, 0.105f), Offset(0.91f, 0.105f),
        Offset(0.50f, 0.135f), Offset(0.09f, 0.925f), Offset(0.88f, 0.925f)
    )
    val messages = listOf(
        "This is where all your scores go. Scores can decrease when you refresh because loading screens costs one point. Spending points can also bring up... interesting content besides math.",
        "Your account, stats, and general settings live here. You can change how the app behaves in Settings.",
        "This shows the difficulty of the current screen.",
        "This is your Home button. It returns to the top page and refreshes your decks. You can change its behavior in Settings.",
        "This is Reset. Tap it to restore the wheel if you changed its values. Once submitted, the screen can no longer be reset."
    )
    val spotlightProgress = remember { Animatable(1f) }
    LaunchedEffect(step, reduceMotion) {
        if (step < 5) {
            bubbleReveal.snapTo(0f)
            bubbleReveal.animateTo(
                1f,
                tween(motionDuration(300, reduceMotion), easing = motionEasing(reduceMotion))
            )
        }
        isTransitioning = false
    }
    LaunchedEffect(step, reduceMotion) {
        if (step < 5) {
            spotlightProgress.snapTo(0f)
            spotlightProgress.animateTo(
                1f,
                tween(motionDuration(560, reduceMotion), easing = if (reduceMotion) LinearEasing else OnboardingOrbEasing)
            )
        }
    }
    val orbCycle = remember { Animatable(0f) }
    var finishButtonBottomPx by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(step, reduceMotion, isTransitioning) {
        if (step == 5 && !isTransitioning) {
            if (reduceMotion) {
                orbCycle.snapTo(0f)
                return@LaunchedEffect
            }
            while (true) {
                orbCycle.snapTo(0f)
                onNudgePager(0.035f, 2600)
                orbCycle.animateTo(0.62f, tween(2600, easing = LinearEasing))
                onNudgePager(0f, 1100)
                orbCycle.animateTo(0.90f, tween(1100, easing = LinearEasing))
                orbCycle.animateTo(1f, tween(380, easing = LinearEasing))
                delay(280.milliseconds)
            }
        } else orbCycle.snapTo(0f)
    }
    fun finishWithOutro() {
        if (isTransitioning) return
        isTransitioning = true
        scope.launch {
            if (step < 5) {
                bubbleReveal.animateTo(
                    0f,
                    tween(motionDuration(220, reduceMotion), easing = motionEasing(reduceMotion))
                )
            }
            overlayReveal.animateTo(
                0f,
                tween(motionDuration(220, reduceMotion), easing = motionEasing(reduceMotion))
            )
            onFinish()
        }
    }
    fun advanceStep() {
        if (isTransitioning) return
        isTransitioning = true
        scope.launch {
            bubbleReveal.animateTo(
                0f,
                tween(motionDuration(220, reduceMotion), easing = motionEasing(reduceMotion))
            )
            step = (step + 1).coerceAtMost(5)
        }
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .pointerInput(step, isTransitioning, horizontalPagerEnabled) {
                if (step != 5 || isTransitioning) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    var previousY = down.position.y
                    var previousX = down.position.x
                    var totalVerticalMovement = 0f
                    var totalHorizontalMovement = 0f
                    var swipeDismissed = false
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: break
                        totalVerticalMovement += change.position.y - previousY
                        totalHorizontalMovement += change.position.x - previousX
                        previousY = change.position.y
                        previousX = change.position.x
                        val dismissSwipeDetected = if (horizontalPagerEnabled) {
                            kotlin.math.abs(totalHorizontalMovement) > viewConfiguration.touchSlop
                        } else totalVerticalMovement < -viewConfiguration.touchSlop
                        if (!swipeDismissed && dismissSwipeDetected) {
                            swipeDismissed = true
                            event.changes.forEach { it.consume() }
                            finishWithOutro()
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .drawWithContent {
                val width = size.width * overlayReveal.value
                val height = size.height * overlayReveal.value
                clipRect(
                    left = (size.width - width) / 2f,
                    top = (size.height - height) / 2f,
                    right = (size.width + width) / 2f,
                    bottom = (size.height + height) / 2f
                ) { this@drawWithContent.drawContent() }
            }
    ) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
        val center = if (step < 5) Offset(focus[step].x * widthPx, focus[step].y * heightPx)
            else Offset(widthPx / 2f, heightPx / 2f)
        Canvas(
            Modifier.fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .pointerInput(step) {
                    awaitEachGesture {
                        awaitFirstDown()
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                    }
                }
        ) {
            drawRect(Color.Black.copy(alpha = if (step == 5) 0.66f else 0.72f))
            if (step < 5) {
                val largeRadius = max(size.width, size.height) * 1.5f
                val radius = largeRadius * (1f - spotlightProgress.value) + 72.dp.toPx() * spotlightProgress.value
                drawCircle(Color.Transparent, radius = radius, center = center, blendMode = BlendMode.Clear)
            }
        }
        if (step < 5) {
            val bubbleAtCenter = step >= 3 || center.y < heightPx * .25f
            Column(
                Modifier.align(if (bubbleAtCenter) Alignment.Center else Alignment.TopCenter)
                    .padding(horizontal = 22.dp)
                    .then(if (bubbleAtCenter) Modifier else Modifier.padding(top = 145.dp))
                    .widthIn(max = 420.dp)
                    .drawWithContent {
                        val width = size.width * bubbleReveal.value
                        val height = size.height * bubbleReveal.value
                        clipRect(
                            left = (size.width - width) / 2f,
                            top = (size.height - height) / 2f,
                            right = (size.width + width) / 2f,
                            bottom = (size.height + height) / 2f
                        ) { this@drawWithContent.drawContent() }
                    }
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(messages[step], style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = TextColor)
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OnboardingMorphButton(
                        "Skip", !isTransitioning, reduceMotion, ::finishWithOutro,
                        compact = true, outlined = true
                    )
                    OnboardingMorphButton(
                        "Next", !isTransitioning, reduceMotion, ::advanceStep,
                        compact = true
                    )
                }
            }
        } else {
            Column(
                Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (horizontalPagerEnabled) "Swipe Left or Right" else "Swipe Up",
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    color = Color.White
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    if (horizontalPagerEnabled) {
                        "Swipe anywhere except over an active number wheel to move between pages. You can change this behavior in Settings."
                    } else {
                        "Anywhere except over an active number wheel to move to the next page. You can change this behavior in Settings."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = Color.White
                )
                Spacer(Modifier.height(84.dp))
                OnboardingMorphButton(
                    "Finish Tutorial",
                    !isTransitioning,
                    reduceMotion,
                    ::finishWithOutro,
                    Modifier.fillMaxWidth().onGloballyPositioned {
                        finishButtonBottomPx = it.boundsInRoot().bottom
                    }
                )
            }
            Canvas(Modifier.fillMaxSize()) {
                val ascent = (orbCycle.value / 0.62f).coerceIn(0f, 1f)
                val retract = ((orbCycle.value - 0.62f) / 0.28f).coerceIn(0f, 1f)
                val tailProgress = if (orbCycle.value <= 0.62f) ascent else 1f - retract
                val orbAlpha = if (orbCycle.value <= 0.90f) 1f
                    else ((1f - orbCycle.value) / 0.10f).coerceIn(0f, 1f)
                val tailLength = 120.dp.toPx() * tailProgress
                val orbX: Float
                val orbY: Float
                if (horizontalPagerEnabled) {
                    val startX = size.width * .90f
                    val peakX = size.width * .10f
                    orbX = startX - (startX - peakX) * ascent
                    orbY = (finishButtonBottomPx ?: (size.height * .68f)) + 18.dp.toPx()
                    if (tailLength > 0f && orbAlpha > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(Color.White.copy(alpha = .55f * orbAlpha), Color.Transparent),
                                startX = orbX,
                                endX = orbX + tailLength
                            ),
                            topLeft = Offset(orbX, orbY - 2.dp.toPx()),
                            size = Size(tailLength, 4.dp.toPx())
                        )
                    }
                } else {
                    val startY = size.height * .90f
                    val peakY = (finishButtonBottomPx ?: (size.height * .68f)) + 18.dp.toPx()
                    orbX = size.width / 2f
                    orbY = startY - (startY - peakY).coerceAtLeast(0f) * ascent
                    if (tailLength > 0f && orbAlpha > 0f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = .55f * orbAlpha), Color.Transparent),
                                startY = orbY,
                                endY = orbY + tailLength
                            ),
                            topLeft = Offset(orbX - 2.dp.toPx(), orbY),
                            size = Size(4.dp.toPx(), tailLength)
                        )
                    }
                }
                drawCircle(Color.White.copy(alpha = .25f * orbAlpha), 17.dp.toPx(), Offset(orbX, orbY))
                drawCircle(Color.White.copy(alpha = orbAlpha), 7.dp.toPx(), Offset(orbX, orbY))
            }
        }
    }
}

@Composable
fun LongPressPagerTutorialOverlay(
    reduceMotion: Boolean,
    onUnderstand: () -> Unit,
    onLongPressLock: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val reveal = remember { Animatable(1f) }
    val ringProgress = remember { Animatable(0f) }
    val currentOnLongPressLock = rememberUpdatedState(onLongPressLock)
    var isFinishing by remember { mutableStateOf(false) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            ringProgress.snapTo(0.5f)
        } else {
            while (true) {
                ringProgress.snapTo(0f)
                ringProgress.animateTo(1f, tween(1600, easing = LinearEasing))
                delay(180.milliseconds)
            }
        }
    }

    fun finish(useLongPress: Boolean) {
        if (isFinishing) return
        isFinishing = true
        scope.launch {
            reveal.animateTo(
                0f,
                tween(motionDuration(240, reduceMotion), easing = motionEasing(reduceMotion))
            )
            if (useLongPress) currentOnLongPressLock.value()
            else onUnderstand()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    var longPressTriggered = false
                    var hasMoved = false
                    val downTime = SystemClock.uptimeMillis()
                    do {
                        val event = withTimeoutOrNull(16L) {
                            awaitPointerEvent(PointerEventPass.Initial)
                        }
                        if (event != null) {
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: break
                            if ((change.position - down.position).getDistance() >
                                viewConfiguration.touchSlop
                            ) hasMoved = true
                        }
                        if (!hasMoved && !longPressTriggered &&
                            SystemClock.uptimeMillis() - downTime >=
                            viewConfiguration.longPressTimeoutMillis
                        ) {
                            longPressTriggered = true
                            finish(useLongPress = true)
                        }
                        if (longPressTriggered) event?.changes?.forEach { it.consume() }
                    } while (event?.changes?.any { it.pressed } != false)
                }
            }
            .drawWithContent {
                val width = size.width * reveal.value
                val height = size.height * reveal.value
                clipRect(
                    left = (size.width - width) / 2f,
                    top = (size.height - height) / 2f,
                    right = (size.width + width) / 2f,
                    bottom = (size.height + height) / 2f
                ) { this@drawWithContent.drawContent() }
            }
            .background(Color.Black.copy(alpha = 0.70f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val progress = ringProgress.value
            val radius = size.minDimension * 0.22f * (1f - progress)
            if (radius > 0f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.5f * progress),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
            }
            val orbCenter = Offset(size.width / 2f, size.height * 0.37f)
            drawCircle(Color.White.copy(alpha = 0.22f), 23.dp.toPx(), orbCenter)
            drawCircle(Color.White, 9.dp.toPx(), orbCenter)
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(88.dp))
            Text(
                "Long Press to Lock the Pager",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                color = Color.White
            )
            Text(
                "Touch and hold anywhere to lock page swipes. Long press again to unlock. You can change this behavior in Settings.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = Color.White
            )
            Spacer(Modifier.height(16.dp))
            OnboardingMorphButton(
                "I Understand",
                enabled = !isFinishing,
                reduceMotion = reduceMotion,
                onClick = { finish(useLongPress = false) },
                modifier = Modifier.fillMaxWidth()
            )
        }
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
        size = Size(width, height),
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
