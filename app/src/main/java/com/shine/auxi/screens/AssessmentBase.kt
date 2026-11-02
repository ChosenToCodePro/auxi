package com.shine.auxi.screens
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shine.auxi.BlockRole
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentDifficulty
import com.shine.auxi.DifficultyLevel
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.NumberList
import com.shine.auxi.OperationLibraries
import com.shine.auxi.OperationList
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.AuxiTheme
import com.shine.auxi.skins.BlockBackground
import com.shine.auxi.skins.MaterialDesign
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
fun Anstate.toPoints(): Float = when (this) {
    Anstate.VALID -> 2.0f
    Anstate.PERCH -> 1.0f
    Anstate.TRIVIAL -> 0.5f
    Anstate.MATHERR, Anstate.INVALID -> 0.0f
}
fun List<List<MathBlockState>>.calculateTotalPoints(): Float {
    return this.flatten().sumOf { blockState ->
        blockState.Evaluate(isAutomaticEnabled = true).toPoints().toDouble()
    }.toFloat()
}
class AssesmentState(
    val Pager: PagerState,
    val PageCount: Int,
    private val Scope: CoroutineScope,
    private val EvalDelay: Long = 3000L
) {
    private var ReduceMotion = false
    fun updateReduceMotion(enabled: Boolean) {
        ReduceMotion = enabled
    }

    var EvalPageIndex by mutableStateOf<Int?>(null)
        private set
    var IsCompleted by mutableStateOf(false)
        private set
    val IsEvaluating: Boolean
        get() = EvalPageIndex == Pager.currentPage || Pager.isScrollInProgress || IsCompleted
    fun lockAndAdvance(onComplete: () -> Unit = {}) {
        if (IsEvaluating || IsCompleted || Pager.isScrollInProgress) return
        val currentPage = Pager.currentPage
        Scope.launch {
            EvalPageIndex = currentPage
            try {
                delay(EvalDelay.milliseconds)
                if (currentPage < PageCount - 1) {
                    Pager.animateScrollToPage(
                        currentPage + 1,
                        animationSpec = tween(
                            durationMillis = motionDuration(600, ReduceMotion),
                            easing = motionEasing(ReduceMotion)
                        )
                    )
                } else {
                    IsCompleted = true
                    onComplete()
                }
            } finally {
                EvalPageIndex = null
            }
        }
    }
}
@Composable
fun rememberState(
    PageCount: Int,
    InitialPage: Int = 0,
    EventDelay: Long = 3000L
): AssesmentState {
    val reduceMotion = LocalReduceMotion.current
    val Pager = rememberPagerState(
        initialPage = InitialPage.coerceIn(0, PageCount - 1),
        pageCount = { PageCount }
    )
    val Scope = rememberCoroutineScope()
    val state = remember(Pager, PageCount, EventDelay, Scope) {
        AssesmentState(
            Pager = Pager,
            PageCount = PageCount,
            Scope = Scope,
            EvalDelay = EventDelay
        )
    }
    SideEffect { state.updateReduceMotion(reduceMotion) }
    return state
}
@Composable
fun MathAssesment(
    Prepared: PreparedAssessment,
    Session: AssessmentSession,
    Difficulty: AssessmentDifficulty = AssessmentDifficulty(DifficultyLevel.EASY),
    PageCount: Int = Prepared.problems.size,
    BlocksPerPage: Int = Prepared.problems.firstOrNull()?.size ?: 3,
    IsHorizontalScrollEnabled: Boolean = false,
    OnAssessmentCompleted: (score: Float, maxPossibleScore: Float) -> Unit = { _, _ -> }
) {
    val reduceMotion = LocalReduceMotion.current
    val AssesmentPager = rememberState(
        PageCount = PageCount,
        InitialPage = Session.currentPage
    )
    val BC = BackgroundColor
    val PageStates = Session.pageStates
    LaunchedEffect(AssesmentPager.Pager, Session) {
        snapshotFlow { AssesmentPager.Pager.currentPage }
            .collect { page ->
                Session.currentPage = page
            }
    }
    val MaxPossibleScore = (PageCount * BlocksPerPage * 2).toFloat()
    val FrameProgress by animateFloatAsState(
        targetValue = if (AssesmentPager.IsCompleted) 0f else 1f,
        animationSpec = tween(
            durationMillis = motionDuration(1200, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "ShrinkWindowAnimation"
    )
    val TextProgress by animateFloatAsState(
        targetValue = if (AssesmentPager.IsCompleted) 1f else 0f,
        animationSpec = tween(
            durationMillis = motionDuration(600, reduceMotion),
            delayMillis = motionDuration(300, reduceMotion),
            easing = motionEasing(reduceMotion)
        ),
        label = "CompleteTextAnim"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor),
        contentAlignment = Alignment.Center
    ) {
        HorizontalPager(
            state = AssesmentPager.Pager,
            userScrollEnabled = IsHorizontalScrollEnabled && !AssesmentPager.IsEvaluating && !AssesmentPager.IsCompleted,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            EquationPage(
                PageIndex = pageIndex,
                PageCount = PageCount,
                BlockStates = PageStates[pageIndex],
                Difficulty = Difficulty,
                IsEvaluating = AssesmentPager.EvalPageIndex == pageIndex ||
                        AssesmentPager.Pager.isScrollInProgress ||
                        AssesmentPager.IsCompleted,
                OnNextClicked = {
                    AssesmentPager.lockAndAdvance {
                        val score = PageStates.calculateTotalPoints()
                        OnAssessmentCompleted(score, MaxPossibleScore)
                    }
                }
            )
        }
        if (FrameProgress < 1f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(100.dp))
                    .drawWithContent {
                        val holeWidth = size.width * FrameProgress
                        val holeHeight = size.height * FrameProgress
                        val holePath = Path().apply {
                            addRect(
                                Rect(
                                    offset = Offset(
                                        x = (size.width - holeWidth) / 2f,
                                        y = (size.height - holeHeight) / 2f
                                    ),
                                    size = Size(holeWidth, holeHeight)
                                )
                            )
                        }
                        clipPath(holePath, clipOp = ClipOp.Difference) {
                            drawRect(color = BC)
                        }
                        drawContent()
                    },
                contentAlignment = Alignment.Center
            ) {
                if (TextProgress > 0f) {
                    Text(
                        text = "Complete!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextColor,
                        modifier = Modifier
                            .padding(16.dp)
                            .graphicsLayer {
                                alpha = TextProgress
                                translationY = (1f - TextProgress) * 80.dp.toPx()
                            }
                    )
                }
            }
        }
    }
}
private fun answerIndexFor(
    xValue: String,
    operation: String,
    yValue: String,
    answerLibraries: List<List<MathItemSource>>
): Int {
        val operationIndex = MathEngine.CoerceHorizontalIndex(operation)
        val library = answerLibraries.getOrNull(operationIndex) ?: return -1
        val x = xValue.toFloatOrNull() ?: return -1
        val y = yValue.toFloatOrNull() ?: return -1
        val answer = MathEngine.Calculate(x, operation, y)
            ?: return if ((operation == "/" || operation == "÷") && y == 0f) {
                library.indexOfFirst { it.Display == "?" }
            } else -1
        val display = if (answer % 1f == 0f) answer.toInt().toString() else answer.toString()
        return library.indexOfFirst { it.Display == display || it.Value == answer.toString() }
}
@Composable
fun EquationBlock(
    BlockState: MathBlockState = remember { MathBlockState() },
    Theme: AuxiTheme = MaterialDesign,
    HasCoercionEnabled: Boolean = true,
    IsAutoEvalEnabled: Boolean = true,
    XScrolling: Boolean = true,
    YScrolling: Boolean = true,
    OPScrolling: Boolean = true,
    AnsScrolling: Boolean = true,
    NumberItems: List<MathItemSource> = NumberList,
    AnswerLibraries: List<List<MathItemSource>> = OperationLibraries
) {
    val InitX = remember(BlockState, XScrolling, NumberItems, BlockState.HasXInitialRollCompleted) {
            val selected = NumberItems.indexOfFirst { it.Value == BlockState.X.Value }.coerceAtLeast(0)
            val initial = if (XScrolling && !BlockState.HasXInitialRollCompleted) {
                    NumberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
            } else selected
            if (XScrolling) wheelIndex(
                initial,
                NumberItems.size
            )
            else initial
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
    val XListState = rememberLazyListState(initialFirstVisibleItemIndex = InitX)
    val YListState = rememberLazyListState(initialFirstVisibleItemIndex = InitY)
    val OPListState = rememberLazyListState(initialFirstVisibleItemIndex = InitOp)
    val TargetOpIndex = remember(BlockState.OP) { MathEngine.CoerceHorizontalIndex(BlockState.OP.Value) }
    val AnsPagerState = rememberPagerState(initialPage = TargetOpIndex.coerceAtLeast(0)) { AnswerLibraries.size }
    val TargetAnswer = remember(
        BlockState.X.Value,
        BlockState.OP.Value,
        BlockState.Y.Value,
        BlockState.Ans,
        HasCoercionEnabled,
        AnswerLibraries
    ) {
        val answerIndex = answerIndexFor(
            BlockState.X.Value,
            BlockState.OP.Value,
            BlockState.Y.Value,
            AnswerLibraries
        )
        val operationIndex = MathEngine.CoerceHorizontalIndex(BlockState.OP.Value)
        if (HasCoercionEnabled && answerIndex >= 0) AnswerLibraries[operationIndex][answerIndex]
        else BlockState.Ans
    }
    val AnsListStates = List(AnswerLibraries.size) { PageIdx ->
            val InitAnsIdx = if (PageIdx == TargetOpIndex) {
                AnswerLibraries[PageIdx].indexOfFirst { it.Display == TargetAnswer.Display }.coerceAtLeast(0)
            } else 0
            val initialIndex = if (!BlockState.HasAnswerRollPlayed) {
                    wheelIndex(
                        AnswerLibraries[PageIdx].indexOfFirst { it.Display == "0"
                        }.coerceAtLeast(0), AnswerLibraries[PageIdx].size)
            } else {
                wheelIndex(InitAnsIdx, AnswerLibraries[PageIdx].size)
            }
        rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    }
    LaunchedEffect(
        BlockState.X.Value,
        BlockState.Y.Value,
        BlockState.OP.Value,
        HasCoercionEnabled,
        AnswerLibraries
    ) {
        if (!HasCoercionEnabled) return@LaunchedEffect
        val operationIndex = MathEngine.CoerceHorizontalIndex(BlockState.OP.Value)
        val targetAnswerIndex = answerIndexFor(
            BlockState.X.Value,
            BlockState.OP.Value,
            BlockState.Y.Value,
            AnswerLibraries
        )
        if (operationIndex in AnswerLibraries.indices) {
            if (AnsPagerState.currentPage != operationIndex) {
                AnsPagerState.animateScrollToPage(operationIndex)
            }
            if (targetAnswerIndex in AnswerLibraries[operationIndex].indices) {
                val listState = AnsListStates[operationIndex]
                val scrollDestination = if (AnsScrolling) {
                    nearestWheelIndex(
                        targetAnswerIndex,
                        listState.firstVisibleItemIndex,
                        AnswerLibraries[operationIndex].size
                    )
                } else targetAnswerIndex
                listState.animateScrollToItem(scrollDestination)
                BlockState.Ans = AnswerLibraries[operationIndex][targetAnswerIndex]
            }
        }
    }
    LaunchedEffect(AnsPagerState.currentPage) {
        if (AnsPagerState.currentPage in OperationList.indices) {
            val TargetOp = OperationList[AnsPagerState.currentPage]
            if (BlockState.OP != TargetOp) {
                BlockState.OP = TargetOp
                OPListState.animateScrollToItem(
                    if (OPScrolling) wheelIndex(AnsPagerState.currentPage, OperationList.size)
                    else AnsPagerState.currentPage
                )
            }
        }
    }
    val CurrentState = remember(BlockState.X, BlockState.Y, BlockState.OP, BlockState.Ans, IsAutoEvalEnabled) {
        BlockState.Evaluate(IsAutoEvalEnabled)
    }
    Box(
        modifier = Modifier
            .requiredSize(width = 330.dp, height = 110.dp)
            .systemGestureExclusion(),
        contentAlignment = Alignment.Center
    ) {
        BlockBackground(
            Theme = Theme,
            InMotion = CurrentState != Anstate.INVALID,
            State = CurrentState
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
                State = XListState,
                ValueShift = { BlockState.X = it },
                OnInitialRollCompleted = { BlockState.HasXInitialRollCompleted = true },
                VertScrollEnabled = XScrolling
            )
            EntityContainer(
                Items = OperationList,
                TargetItem = BlockState.OP,
                Role = BlockRole.OPLOCKED,
                InitialRollDelayMillis = 0L,
                ActiveTheme = Theme,
                State = OPListState,
                ValueShift = { BlockState.OP = it },
                VertScrollEnabled = OPScrolling,
                TextSize = 25.sp
            )
            EntityContainer(
                Items = NumberItems,
                TargetItem = BlockState.Y,
                Role = if (YScrolling) BlockRole.NUMBER else BlockRole.NLOCKED,
                InitialRollDelayMillis = 530L,
                PlayInitialRoll = YScrolling && !BlockState.HasYInitialRollCompleted,
                ActiveTheme = Theme,
                State = YListState,
                ValueShift = { BlockState.Y = it },
                OnInitialRollCompleted = { BlockState.HasYInitialRollCompleted = true },
                VertScrollEnabled = YScrolling
            )
            Box(
                modifier = Modifier.height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "=",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    fontSize = 25.sp,
                    color = TextColor
                )
            }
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
                ValueShift = { BlockState.Ans = it },
                VertScrollEnabled = AnsScrolling,
                LoopingEnabled = true,
                PlayInitialRoll = AnsScrolling && !BlockState.HasAnswerRollPlayed,
                OnInitialRollStarted = { BlockState.HasAnswerRollPlayed = true }
            )
        }
    }
}

@Composable
private fun EquationPage(
    PageIndex: Int,
    PageCount: Int,
    Difficulty: AssessmentDifficulty,
    BlockStates: List<MathBlockState> = emptyList(),
    IsEvaluating: Boolean = false,
    OnNextClicked: () -> Unit
) {
    val isLastPage = PageIndex == PageCount - 1
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.padding(30.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DifficultyPill(difficulty = Difficulty)
            Text(
                text = "Balance the Equation",
                style = MaterialTheme.typography.headlineMedium,
                color = TextColor
            )
            Text(
                text = "Stage ${PageIndex + 1} of $PageCount",
                style = MaterialTheme.typography.titleLarge,
                color = TextColor
            )
            BlockStates.forEach { BlockState ->
                EquationBlock(
                    BlockState = BlockState,
                    Theme = MaterialDesign,
                    HasCoercionEnabled = false,
                    IsAutoEvalEnabled = IsEvaluating,
                    XScrolling = false,
                    YScrolling = false,
                    OPScrolling = false,
                    AnsScrolling = !IsEvaluating
                )
            }
            Button(
                onClick = OnNextClicked,
                enabled = !IsEvaluating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = when {
                        IsEvaluating -> "Checking Answers..."
                        isLastPage -> "Finish"
                        else -> "Next"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
