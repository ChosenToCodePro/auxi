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
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentDifficulty
import com.shine.auxi.AssessmentType
import com.shine.auxi.BlockRole
import com.shine.auxi.DifficultyLevel
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.NumberList
import com.shine.auxi.OperationLibraries
import com.shine.auxi.OperationList
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ProbGenConf
import com.shine.auxi.ScreenRarity
import com.shine.auxi.VisualState
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.buildAnswerLibraries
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
data class TargetScreenE(
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random(),
    val targetAnswerOperation: AssessmentType = AssessmentType.ADDITION
) : PagesProfiles(
    rarity = ScreenRarity.COMMON,
    displayShape = displayShape,
    assessmentType = AssessmentType.RANDOM,
    assessmentConfig = targetScreenEVariantConfig(targetAnswerOperation)
) {
    @Composable
    override fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    ) {
        val assessment = requireNotNull(Prepared) {
            "Target assessment requires prepared problems."
        }
        val session = requireNotNull(Session) {
            "Target assessment requires an assessment session."
        }
        val blockState = session.pageStates.firstOrNull()?.firstOrNull()
            ?: error("Target assessment has no generated problem state.")
        ExpressionBlock(
            BlockState = blockState,
            NumberItems = assessment.numberItems,
            AnswerLibraries = assessment.answerLibraries,
            Config = requireNotNull(assessmentConfig)
        )
    }
}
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
    BlockHeight: Dp = 200.dp,
    EntitySize: Dp = 150.dp,
    EntityHeight: Dp = 200.dp,
    EntityItemHeight: Dp = 100.dp,
    EntityTextSize: TextUnit = 45.sp,
    EquationHeight: Dp = 200.dp,
    EquationTextSize: TextUnit = 37.5.sp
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
    BlockHeight: Dp = 200.dp,
    BackgroundHeight: Dp = 150.dp,
    WheelHeight: Dp = 190.dp,
    WheelItemHeight: Dp = 100.dp,
    NumberTextSize: TextUnit = 45.sp,
    OperationTextSize: TextUnit = 38.sp,
    AnimateTargetChanges: Boolean = false,
    TouchInput: Boolean = true
) {
    Box(
        modifier = Modifier
            .requiredSize(width = 350.dp, height = BlockHeight),
        contentAlignment = Alignment.Center
    ) {
        BlockBackground(
            State = CurrentState,
            Width = 360.dp,
            Height = BackgroundHeight
        )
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
                Width = 100.dp,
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
                Width = 120.dp,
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
    AnswerLibraries: List<List<MathItemSource>> = OperationLibraries,
    Config: ProbGenConf = targetScreenEVariantConfig(AssessmentType.ADDITION),
    TargetAScrolling: Boolean = true
) {
    val EffectiveNumberItems = remember(NumberItems, Config.NumberRange) {
        if (NumberItems === NumberList) {
            Config.NumberRange.map { value ->
                MathItemSource(Display = value.toString(), Value = value.toString())
            }
        } else NumberItems
    }
    val EffectiveAnswerLibraries = remember(
        AnswerLibraries,
        EffectiveNumberItems,
        Config.AllowTrivial
    ) {
        if (AnswerLibraries === OperationLibraries) {
            buildAnswerLibraries(EffectiveNumberItems, Config.AllowTrivial)
        } else AnswerLibraries
    }
    val DisplayAnswerLibraries = remember(AnswerLibraries, EffectiveAnswerLibraries, EffectiveNumberItems) {
        buildDisplayAnswerLibraries(EffectiveNumberItems, EffectiveAnswerLibraries)
    }
    val GeneratedState = remember(BlockState, Config, EffectiveNumberItems, EffectiveAnswerLibraries) {
        BlockState ?: MathBlockState.Generate(
            Config = Config,
            AvailableNumbers = EffectiveNumberItems,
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
        AnswerLibraries = DisplayAnswerLibraries,
        TargetAType = Config.TargetAType,
        TargetAScrolling = TargetAScrolling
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
    AnswerLibraries: List<List<MathItemSource>>,
    TargetAType: AssessmentType,
    TargetAScrolling: Boolean
) {
    val reduceMotion = LocalReduceMotion.current
    val isReadOnlyReview = LocalAssessmentReviewMode.current

    val InitX = remember(BlockState, XScrolling, NumberItems, BlockState.HasXInitialRollCompleted) {
        val selected = NumberItems.indexOfFirst { it.Value == BlockState.X.Value }.coerceAtLeast(0)
        val initial = if (XScrolling && !BlockState.HasXInitialRollCompleted) {
            NumberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
        } else selected
        if (XScrolling) wheelIndex(initial, NumberItems.size) else initial
    }
    val InitY = remember(BlockState, YScrolling, NumberItems, BlockState.HasYInitialRollCompleted) {
        val selected = NumberItems.indexOfFirst { it.Value == BlockState.Y.Value }.coerceAtLeast(0)
        val initial = if (YScrolling && !BlockState.HasYInitialRollCompleted) {
            NumberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
        } else selected
        if (YScrolling) wheelIndex(initial, NumberItems.size) else initial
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
        AnswerLibraries
    ) {
        val currentXWheelIndex = XListState.firstVisibleItemIndex
        val currentYWheelIndex = YListState.firstVisibleItemIndex
        val variableScrollDirection = updateVariableWheelDirection(
            PreviousVariableWheelIndices,
            currentXWheelIndex,
            currentYWheelIndex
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
            listState.animateScrollToItem(scrollDestination)
            BlockState.Ans = AnswerLibraries[operationIndex][targetAnswerIndex]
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
                NumberItems = NumberItems,
                XListState = XListState,
                YListState = YListState,
                OPListState = OPListState,
                TouchInput = !isReadOnlyReview
            )
        }
    }
}
