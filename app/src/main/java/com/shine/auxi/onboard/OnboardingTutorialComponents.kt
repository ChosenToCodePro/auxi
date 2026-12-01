package com.shine.auxi.onboard

import com.shine.auxi.skins.SkinButtonColors
import com.shine.auxi.skins.SkinButtonVariant
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentType
import com.shine.auxi.BlockRole
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.OnboardingMotionEasing
import com.shine.auxi.OperationList
import com.shine.auxi.ProbGenConf
import com.shine.auxi.SoundProfiles
import com.shine.auxi.VisualState
import com.shine.auxi.buildAnswerLibraries
import com.shine.auxi.buildDisplayAnswerLibraries
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.screens.EntityContainer
import com.shine.auxi.screens.ExpressionTargetBlock
import com.shine.auxi.screens.MathBlockState
import com.shine.auxi.screens.MathEntityTextSize
import com.shine.auxi.screens.directionalWheelIndex
import com.shine.auxi.screens.rememberWheelRotationTicks
import com.shine.auxi.screens.updateVariableWheelDirection
import com.shine.auxi.screens.wheelIndex
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.AuxiTheme
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.toPoints
import com.shine.auxi.ui.theme.OnSurfaceVariantColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun OnboardingColorStatusRow(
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
                    .background(status.color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val points = status.state.toPoints()
                Text(
                    text = if (points % 1f == 0f) points.toInt().toString() else points.toString(),
                    color = Color.Black,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    textAlign = TextAlign.Center
                )
            }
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
internal fun OnboardingExpressionBlock(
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
    Theme: AuxiTheme? = null
) {
    val activeTheme = Theme ?: LocalAuxiSkin.current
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
        Theme = activeTheme,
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
        // Keep every operation page aligned with the current operands. The answer
        // pager and its vertical wheels animate at the same time when the operator
        // changes; initializing off-screen pages at zero can expose a stale zero
        // before the answer correction animation gets a chance to finish.
        val operation = OperationList.getOrNull(PageIndex)
        val InitialAnswerIndex = if (operation != null && BlockState.HasAnswerRollPlayed) {
            MathEngine.CoerceVerticalIndex(
                XVal = BlockState.X.Value,
                OpVal = operation.Value,
                YVal = BlockState.Y.Value,
                HorizIdx = PageIndex,
                AnswerLibraries = AnswerLibraries
            ).takeIf { it in AnswerLibraries[PageIndex].indices } ?: 0
        } else if (PageIndex == TargetOpIndex) {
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
                OperationRotationTicks = rememberWheelRotationTicks(
                    State = OPListState,
                    ItemCount = OperationList.size,
                    IsLooping = OPScrolling && OperationList.size > 1
                ),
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
        Theme.DrawEquationFrame(
            state = VisualState(
                Role = BlockRole.BLOCKBACKGROUND,
                ActiveIndex = 0,
                NumberState = CurrentState
            ),
            width = 330.dp,
            height = 120.dp
        )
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
internal fun OnboardingTutorialHeader(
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
                color = OnSurfaceVariantColor,
                textAlign = TextAlign.Center
            )
        }
    }
}
@Composable
internal fun LegacyOnboardingMorphButton(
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
            colors = SkinButtonColors(SkinButtonVariant.OUTLINED),
            onClick = onClick,
            enabled = enabled,
            modifier = buttonModifier,
            shape = RoundedCornerShape(percent = corner),
            interactionSource = interaction,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) { Text(label) }
    } else {
        Button(
            colors = SkinButtonColors(),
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

@Composable
@Suppress("UNUSED_PARAMETER")
internal fun OnboardingMorphButton(
    label: String,
    enabled: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    outlined: Boolean = false
) {
    val playSound = LocalSoundProfilePlayer.current
    val buttonHeight = if (compact) 42.dp else 60.dp
    val buttonModifier = modifier.heightIn(min = buttonHeight)
    val buttonShapes = ButtonDefaults.shapesFor(buttonHeight)
    if (outlined) {
        OutlinedButton(
            colors = SkinButtonColors(SkinButtonVariant.OUTLINED),
            onClick = { playSound(SoundProfiles.BUTTON); onClick() },
            enabled = enabled,
            modifier = buttonModifier,
            shapes = buttonShapes,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) { Text(label) }
    } else {
        Button(
            colors = SkinButtonColors(),
            onClick = { playSound(SoundProfiles.BUTTON); onClick() },
            enabled = enabled,
            modifier = buttonModifier,
            shapes = buttonShapes,
            contentPadding = if (compact) PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                else ButtonDefaults.contentPaddingFor(buttonHeight)
        ) { Text(label) }
    }
}

/** First-run guide for the controls users meet on the home page. */
