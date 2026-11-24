package com.shine.auxi

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shine.auxi.onboard.OnboardingColorStatusRow
import com.shine.auxi.onboard.OnboardingExpressionBlock
import com.shine.auxi.onboard.OnboardingMorphButton
import com.shine.auxi.onboard.OnboardingOrbEasing
import com.shine.auxi.onboard.OnboardingTutorialHeader
import com.shine.auxi.screens.EntityContainer
import com.shine.auxi.screens.MathBlockState
import com.shine.auxi.screens.MathEntityTextSize
import com.shine.auxi.screens.wheelIndex
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

internal data class OnboardingColorStatus(
    val state: Anstate,
    val color: Color,
    val title: String,
    val description: String
)

internal val OnboardingColorStatuses = listOf(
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
    var IntroWheelGuideTriggered by remember { mutableStateOf(false) }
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
        if (!IntroWheelGuideTriggered) {
            IntroWheelGuideTriggered = true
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
        LocalAuxiSkin.current.DrawBackground(
            state = VisualState(Role = BlockRole.APPBG, ActiveIndex = 0, NumberState = TutorialBackgroundState),
            modifier = Modifier.fillMaxSize()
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
                                    ActiveTheme = LocalAuxiSkin.current,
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
                            LocalAuxiSkin.current.DrawEquationFrame(
                                state = VisualState(Role = BlockRole.SECONDARYBACK, ActiveIndex = 0, NumberState = BalanceState),
                                width = 340.dp,
                                height = 176.dp
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EntityContainer(
                                    Items = BalanceItems,
                                    TargetItem = BalanceLeft,
                                    Role = BlockRole.NUMBER,
                                    ActiveTheme = LocalAuxiSkin.current,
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
                                    ActiveTheme = LocalAuxiSkin.current,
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
                            Theme = LocalAuxiSkin.current,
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
                            Theme = LocalAuxiSkin.current,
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

