package com.shine.auxi.screens
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentType
import com.shine.auxi.BlockRole
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.NumberList
import com.shine.auxi.OperationLibraries
import com.shine.auxi.OperationList
import com.shine.auxi.ProbGenConf
import com.shine.auxi.VisualState
import com.shine.auxi.buildAnswerLibraries
import com.shine.auxi.buildAnswerLibrariesByOperation
import com.shine.auxi.buildDisplayAnswerLibraries
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.AuxiTheme
import com.shine.auxi.skins.BlockBackground
import com.shine.auxi.skins.MaterialDesign
import com.shine.auxi.skins.MaterialWheel
import com.shine.auxi.skins.operationWheelShape
import com.shine.auxi.ui.theme.Secondary
import com.shine.auxi.ui.theme.TextColor
import kotlin.math.abs

val LocalAssessmentReviewMode = staticCompositionLocalOf { false }
@Composable
fun ExpressionTargetBlock(
    Theme: AuxiTheme,
    AnsScrolling: Boolean,
    BlockState: MathBlockState,
    AnswerLibraries: List<List<MathItemSource>>,
    TargetAnswer: MathItemSource,
    TargetOpIndex: Int,
    AnsListStates: List<LazyListState>,
    AnsPagerState: PagerState,
    TargetNumberItems: List<MathItemSource> = NumberList,
    TargetListState: LazyListState = rememberLazyListState(),
    CurrentState: Anstate = Anstate.INVALID,
    AnimateAnswerChanges: Boolean = false,
    AnswerChangeDirection: Int = 0,
    BlockHeight: Dp = 150.dp,
    EntitySize: Dp = 120.dp,
    EntityHeight: Dp = 130.dp,
    EntityItemHeight: Dp = 65.dp,
    EntityTextSize: TextUnit = MathEntityTextSize,
    EquationHeight: Dp = 130.dp,
    EquationTextSize: TextUnit = 30.sp
) {
    Box(
        modifier = Modifier
            .requiredSize(width = 350.dp, height = BlockHeight),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 1.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EntityContainer(
                PagedItems = AnswerLibraries,
                TargetItem = TargetAnswer,
                PagedStates = AnsListStates,
                PagerState = AnsPagerState,
                InitialRollPage = TargetOpIndex.coerceAtLeast(0),
                IsHorizontalPaged = true,
                Role = if (AnsScrolling) BlockRole.ANSWER else BlockRole.NLOCKED,
                InitialRollDelayMillis = 660L,
                AnswerState = CurrentState,
                ActiveTheme = Theme,
                Width = EntitySize,
                Height = EntityHeight,
                ItemHeight = EntityItemHeight,
                TextSize = EntityTextSize,
                BackgroundSlot = { wheelState ->
                    Box(
                        modifier = Modifier.size(EntitySize),
                        contentAlignment = Alignment.Center
                    ) {
                        Theme.DrawBackground(
                            state = wheelState.copy(Role = BlockRole.ANSWER),
                            modifier = Modifier.size(EntitySize)
                        )
                        val (polygon, rotation) = remember(BlockState.OP.Value) {
                            operationWheelShape(BlockState.OP.Value)
                        }
                        MaterialWheel(
                            modifier = Modifier.size(EntitySize),
                            Rad = 6,
                            Color = Secondary,
                            Polygon = polygon,
                            PolygonRotationDegrees = rotation
                        )
                    }
                },
                ValueShift = { BlockState.Ans = it },
                ResetVersion = BlockState.ResetVersion,
                VertScrollEnabled = AnsScrolling,
                LoopingEnabled = true,
                PlayInitialRoll = AnsScrolling && !BlockState.HasAnswerRollPlayed,
                OnInitialRollStarted = { BlockState.HasAnswerRollPlayed = true },
                TouchInput = false,
                PagerGesturePassthrough = true,
                AnimateTargetChanges = AnimateAnswerChanges,
                TargetChangeDirection = AnswerChangeDirection
            )
            Box(
                modifier = Modifier.height(EquationHeight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "=",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    fontSize = EquationTextSize,
                    color = TextColor
                )
            }
            EntityContainer(
                Items = TargetNumberItems,
                TargetItem = BlockState.TargetValue,
                Role = BlockRole.NUMBER,
                InitialRollDelayMillis = 700L,
                ActiveTheme = Theme,
                State = TargetListState,
                ValueShift = { BlockState.TargetValue = it },
                ResetVersion = BlockState.ResetVersion,
                VertScrollEnabled = true,
                Width = EntitySize,
                Height = EntityHeight,
                ItemHeight = EntityItemHeight,
                TextSize = EntityTextSize,
                TouchInput = false,
                PagerGesturePassthrough = true
            )
        }
    }
}
@Composable
fun ExpressionSourceBlock(
    Theme: AuxiTheme,
    CurrentState: Anstate,
    XScrolling: Boolean,
    YScrolling: Boolean,
    OPScrolling: Boolean,
    BlockState: MathBlockState,
    NumberItems: List<MathItemSource>,
    XListState: LazyListState,
    YListState: LazyListState,
    OPListState: LazyListState,
    BlockHeight: Dp = 160.dp,
    BackgroundHeight: Dp = 120.dp,
    WheelHeight: Dp = 140.dp,
    WheelItemHeight: Dp = 70.dp,
    NumberTextSize: TextUnit = MathEntityTextSize,
    OperationTextSize: TextUnit = MathEntityTextSize,
    AnimateTargetChanges: Boolean = false,
    TouchInput: Boolean = true,
    BlockWidth: Dp = 350.dp,
    BackgroundWidth: Dp = 360.dp,
    NumberEntityWidth: Dp = 120.dp,
    OperationEntityWidth: Dp = 100.dp,
    HorizontalSpacing: Dp = 1.dp
) {
    Box(
        modifier = Modifier
            .requiredSize(width = BlockWidth, height = BlockHeight),
        contentAlignment = Alignment.Center
    ) {
        BlockBackground(
            State = CurrentState,
            Width = BackgroundWidth,
            Height = BackgroundHeight
        )
        Row(
            modifier = Modifier.padding(horizontal = 1.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(HorizontalSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EntityContainer(
                Items = NumberItems,
                TargetItem = BlockState.X,
                Role = if (XScrolling) BlockRole.NUMBER else BlockRole.NLOCKED,
                InitialRollDelayMillis = 400L,
                PlayInitialRoll = XScrolling && !BlockState.HasXInitialRollCompleted,
                ActiveTheme = Theme,
                Width = NumberEntityWidth,
                Height = WheelHeight,
                ItemHeight = WheelItemHeight,
                State = XListState,
                ValueShift = { BlockState.X = it },
                ResetVersion = BlockState.ResetVersion,
                OnInitialRollCompleted = { BlockState.HasXInitialRollCompleted = true },
                VertScrollEnabled = XScrolling,
                TextSize = NumberTextSize,
                AnimateTargetChanges = AnimateTargetChanges,
                TouchInput = TouchInput
            )
            EntityContainer(
                Items = OperationList,
                TargetItem = BlockState.OP,
                Role = BlockRole.OPLOCKED,
                CurrentValue = BlockState.OP.Value,
                Width = OperationEntityWidth,
                Height = WheelHeight,
                ItemHeight = WheelItemHeight,
                InitialRollDelayMillis = 0L,
                ActiveTheme = Theme,
                State = OPListState,
                ValueShift = { BlockState.OP = it },
                ResetVersion = BlockState.ResetVersion,
                VertScrollEnabled = OPScrolling,
                TextSize = OperationTextSize,
                TouchInput = TouchInput
            )
            EntityContainer(
                Items = NumberItems,
                TargetItem = BlockState.Y,
                Role = if (YScrolling) BlockRole.NUMBER else BlockRole.NLOCKED,
                InitialRollDelayMillis = 530L,
                PlayInitialRoll = YScrolling && !BlockState.HasYInitialRollCompleted,
                ActiveTheme = Theme,
                Width = NumberEntityWidth,
                Height = WheelHeight,
                ItemHeight = WheelItemHeight,
                State = YListState,
                ValueShift = { BlockState.Y = it },
                ResetVersion = BlockState.ResetVersion,
                OnInitialRollCompleted = { BlockState.HasYInitialRollCompleted = true },
                VertScrollEnabled = YScrolling,
                TextSize = NumberTextSize,
                AnimateTargetChanges = AnimateTargetChanges,
                TouchInput = TouchInput
            )
        }
    }
}
@Composable
fun ExpressionBlock(
    DifficultyContent: @Composable () -> Unit,
    BlockState: MathBlockState? = null,
    Theme: AuxiTheme = MaterialDesign,
    HCEnabled: Boolean = true,
    VCEnabled: Boolean = true,
    IsAutoEvalEnabled: Boolean = true,
    XScrolling: Boolean = true,
    YScrolling: Boolean = true,
    OPScrolling: Boolean = true,
    AnsScrolling: Boolean = true,
    NumberItems: List<MathItemSource> = NumberList,
    NumberItemsByOperation: Map<String, List<MathItemSource>> = emptyMap(),
    AnswerLibraries: List<List<MathItemSource>> = OperationLibraries,
    Config: ProbGenConf = targetScreenEVariantConfig(AssessmentType.ADDITION),
    TargetAScrolling: Boolean = true
) {
    val EffectiveNumberItemsByOperation = remember(
        NumberItemsByOperation,
        Config.NumberRangesByOperation
    ) {
        when {
            NumberItemsByOperation.isNotEmpty() -> NumberItemsByOperation
            Config.NumberRangesByOperation.isNotEmpty() ->
                Config.NumberRangesByOperation.mapValues { (_, range) ->
                    range.map { value ->
                        MathItemSource(Display = value.toString(), Value = value.toString())
                    }
                }
            else -> emptyMap()
        }
    }
    val EffectiveNumberItems = remember(
        NumberItems,
        Config.NumberRange,
        EffectiveNumberItemsByOperation
    ) {
        when {
            EffectiveNumberItemsByOperation.isNotEmpty() ->
                EffectiveNumberItemsByOperation.values.flatten().distinctBy { it.Value }
            NumberItems === NumberList -> {
                Config.NumberRange.map { value ->
                    MathItemSource(Display = value.toString(), Value = value.toString())
                }
            }
            else -> NumberItems
        }
    }
    val EffectiveAnswerLibraries = remember(
        AnswerLibraries,
        EffectiveNumberItems,
        EffectiveNumberItemsByOperation,
        Config.AllowTrivial
    ) {
        if (AnswerLibraries === OperationLibraries) {
            if (EffectiveNumberItemsByOperation.isNotEmpty()) {
                buildAnswerLibrariesByOperation(
                    EffectiveNumberItemsByOperation,
                    EffectiveNumberItems,
                    Config.AllowTrivial
                )
            } else buildAnswerLibraries(EffectiveNumberItems, Config.AllowTrivial)
        } else AnswerLibraries
    }
    val DisplayAnswerLibraries = remember(
        AnswerLibraries,
        EffectiveAnswerLibraries,
        EffectiveNumberItems,
        EffectiveNumberItemsByOperation
    ) {
        if (EffectiveNumberItemsByOperation.isNotEmpty()) {
            buildDisplayAnswerLibraries(
                EffectiveNumberItemsByOperation,
                EffectiveNumberItems,
                EffectiveAnswerLibraries
            )
        } else buildDisplayAnswerLibraries(EffectiveNumberItems, EffectiveAnswerLibraries)
    }
    val GeneratedState = remember(
        BlockState,
        Config,
        EffectiveNumberItems,
        EffectiveNumberItemsByOperation,
        EffectiveAnswerLibraries
    ) {
        BlockState ?: MathBlockState.Generate(
            Config = Config,
            AvailableNumbers = EffectiveNumberItems,
            AvailableNumbersByOperation = EffectiveNumberItemsByOperation,
            AvailableAnswerLibraries = EffectiveAnswerLibraries
        )
    }
    ExpressionBlockContent(
        BlockState = GeneratedState,
        Theme = Theme,
        HCEnabled = HCEnabled,
        VCEnabled = VCEnabled,
        IsAutoEvalEnabled = IsAutoEvalEnabled,
        XScrolling = XScrolling,
        YScrolling = YScrolling,
        OPScrolling = OPScrolling,
        AnsScrolling = AnsScrolling,
        NumberItems = EffectiveNumberItems,
        NumberItemsByOperation = EffectiveNumberItemsByOperation,
        AnswerLibraries = DisplayAnswerLibraries,
        TargetAType = Config.TargetAType,
        TargetAScrolling = TargetAScrolling,
        DifficultyContent = DifficultyContent
    )
}

@Composable
private fun ExpressionBlockContent(
    BlockState: MathBlockState,
    Theme: AuxiTheme,
    HCEnabled: Boolean,
    VCEnabled: Boolean,
    IsAutoEvalEnabled: Boolean,
    XScrolling: Boolean,
    YScrolling: Boolean,
    OPScrolling: Boolean,
    AnsScrolling: Boolean,
    NumberItems: List<MathItemSource>,
    NumberItemsByOperation: Map<String, List<MathItemSource>>,
    AnswerLibraries: List<List<MathItemSource>>,
    TargetAType: AssessmentType,
    TargetAScrolling: Boolean,
    DifficultyContent: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val isReadOnlyReview = LocalAssessmentReviewMode.current
    val SourceNumberItems = NumberItemsByOperation[BlockState.OP.Value] ?: NumberItems

    LaunchedEffect(BlockState.OP.Value, SourceNumberItems) {
        if (SourceNumberItems.isEmpty()) return@LaunchedEffect

        fun nearestAllowedNumber(current: MathItemSource): MathItemSource =
            SourceNumberItems.minByOrNull { candidate ->
                abs(
                    (candidate.Value.toFloatOrNull() ?: 0f) -
                        (current.Value.toFloatOrNull() ?: 0f)
                )
            } ?: SourceNumberItems.first()

        if (SourceNumberItems.none { it.Value == BlockState.X.Value }) {
            BlockState.X = nearestAllowedNumber(BlockState.X)
        }
        if (SourceNumberItems.none { it.Value == BlockState.Y.Value }) {
            BlockState.Y = nearestAllowedNumber(BlockState.Y)
        }
    }

    val InitX = remember(BlockState, XScrolling, SourceNumberItems, BlockState.HasXInitialRollCompleted) {
        val selected = SourceNumberItems.indexOfFirst { it.Value == BlockState.X.Value }.coerceAtLeast(0)
        val initial = if (XScrolling && !BlockState.HasXInitialRollCompleted) {
            SourceNumberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
        } else selected
        if (XScrolling) wheelIndex(initial, SourceNumberItems.size) else initial
    }
    val InitY = remember(BlockState, YScrolling, SourceNumberItems, BlockState.HasYInitialRollCompleted) {
        val selected = SourceNumberItems.indexOfFirst { it.Value == BlockState.Y.Value }.coerceAtLeast(0)
        val initial = if (YScrolling && !BlockState.HasYInitialRollCompleted) {
            SourceNumberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
        } else selected
        if (YScrolling) wheelIndex(initial, SourceNumberItems.size) else initial
    }
    val InitOp = remember(BlockState, OPScrolling) {
        val selectedIndex = OperationList.indexOfFirst { it.Value == BlockState.OP.Value }.coerceAtLeast(0)
        if (OPScrolling) wheelIndex(selectedIndex, OperationList.size) else selectedIndex
    }
    val InitialTargetAOperationIndex = remember(BlockState) {
        MathEngine.CoerceHorizontalIndex(BlockState.OP.Value).coerceAtLeast(0)
    }
    val TargetAOperationIndex = when (TargetAType) {
        AssessmentType.ADDITION -> 0
        AssessmentType.SUBTRACTION -> 1
        AssessmentType.MULTIPLICATION -> 2
        AssessmentType.DIVISION -> 3
        AssessmentType.RANDOM -> InitialTargetAOperationIndex
    }
    val InitialTargetA = remember(BlockState) { BlockState.TargetValue }
    val TargetAItems = remember(BlockState, TargetAOperationIndex, AnswerLibraries, NumberItems, InitialTargetA) {
        val library = AnswerLibraries.getOrNull(TargetAOperationIndex)
            ?.takeIf { it.isNotEmpty() }
            ?: NumberItems
        if (library.any { it.Value == InitialTargetA.Value }) library
        else library + InitialTargetA
    }
    val InitTargetA = remember(BlockState, TargetAItems) {
        val selectedIndex = TargetAItems.indexOfFirst { it.Value == BlockState.TargetValue.Value }.coerceAtLeast(0)
        wheelIndex(selectedIndex, TargetAItems.size)
    }
    val XListState = rememberLazyListState(initialFirstVisibleItemIndex = InitX)
    val YListState = rememberLazyListState(initialFirstVisibleItemIndex = InitY)
    val OPListState = rememberLazyListState(initialFirstVisibleItemIndex = InitOp)
    val TargetAListState = rememberLazyListState(initialFirstVisibleItemIndex = InitTargetA)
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
    val AnsPagerState = rememberPagerState(initialPage = TargetOpIndex.coerceAtLeast(0)) { AnswerLibraries.size }
    val TargetAnswer = remember(
        BlockState.Ans,
        TargetPosition,
        VCEnabled
    ) {
        val operationIndex = TargetPosition.HorizontalIndex
        val answerIndex = TargetPosition.VerticalIndex
        if (VCEnabled && operationIndex in AnswerLibraries.indices &&
            answerIndex in AnswerLibraries[operationIndex].indices
        ) AnswerLibraries[operationIndex][answerIndex]
        else BlockState.Ans
    }
    val AnsListStates = List(AnswerLibraries.size) { PageIdx ->
        val InitAnsIdx = if (PageIdx == TargetOpIndex) {
            AnswerLibraries[PageIdx].indexOfFirst { it.Display == TargetAnswer.Display }.coerceAtLeast(0)
        } else 0
        val initialIndex = if (!BlockState.HasAnswerRollPlayed) {
            wheelIndex(
                AnswerLibraries[PageIdx].indexOfFirst { it.Display == "0" }.coerceAtLeast(0),
                AnswerLibraries[PageIdx].size
            )
        } else {
            wheelIndex(InitAnsIdx, AnswerLibraries[PageIdx].size)
        }
        rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    }
    val PreviousVariableWheelIndices = remember(XListState, YListState) {
        intArrayOf(XListState.firstVisibleItemIndex, YListState.firstVisibleItemIndex)
    }
    LaunchedEffect(TargetOpIndex, HCEnabled, AnswerLibraries, reduceMotion) {
        if (!HCEnabled || TargetOpIndex !in AnswerLibraries.indices) return@LaunchedEffect

        val PagerIsAlreadySettledAtTarget =
            !AnsPagerState.isScrollInProgress &&
                    AnsPagerState.settledPage == TargetOpIndex &&
                    AnsPagerState.currentPage == TargetOpIndex &&
                    abs(AnsPagerState.currentPageOffsetFraction) < 0.001f
        if (!PagerIsAlreadySettledAtTarget) {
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
        AnswerLibraries,
        AnsScrolling,
        reduceMotion
    ) {
        val currentXWheelIndex = XListState.firstVisibleItemIndex
        val currentYWheelIndex = YListState.firstVisibleItemIndex
        val variableScrollDirection = updateVariableWheelDirection(
            PreviousVariableWheelIndices,
            currentXWheelIndex,
            currentYWheelIndex,
            BlockState.OP.Value
        )
        if (!VCEnabled) return@LaunchedEffect
        val operationIndex = TargetPosition.HorizontalIndex
        val targetAnswerIndex = TargetPosition.VerticalIndex
        if (operationIndex in AnswerLibraries.indices &&
            targetAnswerIndex in AnswerLibraries[operationIndex].indices
        ) {
            val listState = AnsListStates[operationIndex]
            val scrollDestination = if (AnsScrolling) {
                directionalWheelIndex(
                    targetAnswerIndex,
                    listState.firstVisibleItemIndex,
                    AnswerLibraries[operationIndex].size,
                    variableScrollDirection
                )
            } else targetAnswerIndex
            BlockState.Ans = AnswerLibraries[operationIndex][targetAnswerIndex]
            if (reduceMotion) listState.scrollToItem(scrollDestination)
            else listState.animateScrollToItem(scrollDestination)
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
        BlockState.Evaluate(IsAutoEvalEnabled, compareTarget = true)
    }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Theme.DrawBackground(
            state = VisualState(
                Role = BlockRole.APPBG,
                ActiveIndex = 0,
                NumberState = CurrentState
            ),
            modifier = Modifier.fillMaxSize()
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DifficultyContent()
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
                TargetNumberItems = TargetAItems,
                TargetListState = TargetAListState,
                CurrentState = CurrentState
            )
            ExpressionSourceBlock(
                Theme = Theme,
                CurrentState = CurrentState,
                XScrolling = XScrolling,
                YScrolling = YScrolling,
                OPScrolling = OPScrolling,
                BlockState = BlockState,
                NumberItems = SourceNumberItems,
                XListState = XListState,
                YListState = YListState,
                OPListState = OPListState,
                TouchInput = !isReadOnlyReview,
                BlockWidth = 330.dp,
                BackgroundWidth = 330.dp,
                NumberEntityWidth = 115.dp,
                OperationEntityWidth = 90.dp,
                HorizontalSpacing = 0.dp
            )
        }
    }
}
