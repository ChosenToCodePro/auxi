package com.shine.auxi.screens
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentGrade
import com.shine.auxi.BlockRole
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.NumberList
import com.shine.auxi.OperationLibraries
import com.shine.auxi.OperationList
import com.shine.auxi.ReflectCoercionEffect
import com.shine.auxi.SoundProfiles
import com.shine.auxi.VisualState
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.buildDisplayAnswerLibraries
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.AuxiTheme
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.skins.LocalSoundProfilePlayer
import com.shine.auxi.skins.SkinButtonColors
import com.shine.auxi.toPoints
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import com.shine.auxi.vertarc.DifficultyChip
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

fun List<List<MathBlockState>>.calculateTotalPoints(): Float {
    return this.flatten().sumOf { blockState ->
        blockState.Evaluate(isAutomaticEnabled = true).toPoints().toDouble()
    }.toFloat()
}
class AssessmentState(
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
): AssessmentState {
    val reduceMotion = LocalReduceMotion.current
    val Pager = rememberPagerState(
        initialPage = InitialPage.coerceIn(0, PageCount - 1),
        pageCount = { PageCount }
    )
    val Scope = rememberCoroutineScope()
    val state = remember(Pager, PageCount, EventDelay, Scope) {
        AssessmentState(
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
fun MathAssessment(
    Prepared: PreparedAssessment,
    Session: AssessmentSession,
    Grade: AssessmentGrade,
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
                Grade = Grade,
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
                        style = AdaptiveTitleStyle(),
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
@Composable
fun EquationBlock(
    BlockState: MathBlockState = remember { MathBlockState() },
    Theme: AuxiTheme? = null,
    HCEnabled: Boolean = true,
    VCEnabled: Boolean = true,
    IsAutoEvalEnabled: Boolean = true,
    XScrolling: Boolean = true,
    YScrolling: Boolean = true,
    OPScrolling: Boolean = true,
    AnsScrolling: Boolean = true,
    NumberItems: List<MathItemSource> = NumberList,
    AnswerLibraries: List<List<MathItemSource>> = OperationLibraries
) {
    val activeTheme = Theme ?: LocalAuxiSkin.current
    val reduceMotion = LocalReduceMotion.current
    val DisplayAnswerLibraries = remember(AnswerLibraries, NumberItems) {
        buildDisplayAnswerLibraries(NumberItems, AnswerLibraries)
    }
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
    val TargetPosition = remember(
        BlockState.X.Value,
        BlockState.OP.Value,
        BlockState.Y.Value,
        DisplayAnswerLibraries
    ) {
        MathEngine.CoercePosition(
            XVal = BlockState.X.Value,
            OpVal = BlockState.OP.Value,
            YVal = BlockState.Y.Value,
            AnswerLibraries = DisplayAnswerLibraries
        )
    }
    val TargetOpIndex = TargetPosition.HorizontalIndex
    val AnsPagerState = rememberPagerState(initialPage = TargetOpIndex.coerceAtLeast(0)) { DisplayAnswerLibraries.size }
    val answerCoercionActivity = remember(AnsPagerState) { mutableStateOf(false) }
    val TargetAnswer = remember(
        BlockState.Ans,
        TargetPosition,
        VCEnabled
    ) {
        val operationIndex = TargetPosition.HorizontalIndex
        val answerIndex = TargetPosition.VerticalIndex
        if (VCEnabled && operationIndex in DisplayAnswerLibraries.indices &&
            answerIndex in DisplayAnswerLibraries[operationIndex].indices
        ) DisplayAnswerLibraries[operationIndex][answerIndex]
        else BlockState.Ans
    }
    val AnsListStates = List(DisplayAnswerLibraries.size) { PageIdx ->
            val InitAnsIdx = if (PageIdx == TargetOpIndex) {
                DisplayAnswerLibraries[PageIdx].indexOfFirst { it.Display == TargetAnswer.Display }.coerceAtLeast(0)
            } else 0
            val initialIndex = if (!BlockState.HasAnswerRollPlayed) {
                    wheelIndex(
                        DisplayAnswerLibraries[PageIdx].indexOfFirst { it.Display == "0"
                        }.coerceAtLeast(0), DisplayAnswerLibraries[PageIdx].size)
            } else {
                wheelIndex(InitAnsIdx, DisplayAnswerLibraries[PageIdx].size)
            }
        rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    }
    LaunchedEffect(TargetOpIndex, HCEnabled, DisplayAnswerLibraries, reduceMotion) {
        if (!HCEnabled || TargetOpIndex !in DisplayAnswerLibraries.indices) return@LaunchedEffect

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
    ReflectCoercionEffect(
        blockState = BlockState,
        targetPosition = TargetPosition,
        answerLibraries = DisplayAnswerLibraries,
        answerListStates = AnsListStates,
        xListState = XListState,
        yListState = YListState,
        answerScrolling = AnsScrolling,
        enabled = VCEnabled,
        activityState = answerCoercionActivity
    )
    LaunchedEffect(AnsPagerState.settledPage, HCEnabled) {
        if (!HCEnabled) return@LaunchedEffect
        if (AnsPagerState.settledPage in OperationList.indices) {
            val TargetOp = OperationList[AnsPagerState.settledPage]
            if (BlockState.OP != TargetOp) {
                BlockState.OP = TargetOp
                val destination = if (OPScrolling) {
                    wheelIndex(AnsPagerState.settledPage, OperationList.size)
                } else AnsPagerState.settledPage
                if (reduceMotion) OPListState.scrollToItem(destination)
                else OPListState.animateScrollToItem(destination)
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
        activeTheme.DrawEquationFrame(
            state = VisualState(
                Role = BlockRole.BLOCKBACKGROUND,
                ActiveIndex = 0,
                NumberState = CurrentState
            ),
            width = 330.dp,
            height = 110.dp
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
                BackgroundRole = BlockRole.NUMBER,
                InitialRollDelayMillis = 400L,
                PlayInitialRoll = XScrolling && !BlockState.HasXInitialRollCompleted,
                ActiveTheme = activeTheme,
                State = XListState,
                ValueShift = { BlockState.X = it },
                ResetVersion = BlockState.ResetVersion,
                OnInitialRollCompleted = { BlockState.HasXInitialRollCompleted = true },
                VertScrollEnabled = XScrolling
            )
            EntityContainer(
                Items = OperationList,
                TargetItem = BlockState.OP,
                Role = BlockRole.OPLOCKED,
                CurrentValue = BlockState.OP.Value,
                Width = 50.dp,
                InitialRollDelayMillis = 0L,
                ActiveTheme = activeTheme,
                State = OPListState,
                FadeContentWhenIdle = false,
                ValueShift = { BlockState.OP = it },
                ResetVersion = BlockState.ResetVersion,
                VertScrollEnabled = OPScrolling,
                TextSize = MathEntityTextSize
            )
            EntityContainer(
                Items = NumberItems,
                TargetItem = BlockState.Y,
                Role = if (YScrolling) BlockRole.NUMBER else BlockRole.NLOCKED,
                BackgroundRole = BlockRole.NUMBER,
                InitialRollDelayMillis = 530L,
                PlayInitialRoll = YScrolling && !BlockState.HasYInitialRollCompleted,
                ActiveTheme = activeTheme,
                State = YListState,
                ValueShift = { BlockState.Y = it },
                ResetVersion = BlockState.ResetVersion,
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
                PagedItems = DisplayAnswerLibraries,
                TargetItem = TargetAnswer,
                PagedStates = AnsListStates,
                PagerState = AnsPagerState,
                InitialRollPage = TargetOpIndex.coerceAtLeast(0),
                IsHorizontalPaged = true,
                Role = if (AnsScrolling) BlockRole.COERCEDANSWER else BlockRole.NLOCKED,
                BackgroundRole = BlockRole.COERCEDANSWER,
                InitialRollDelayMillis = 660L,
                AnswerState = CurrentState,
                ActiveTheme = activeTheme,
                ExternalActivity = answerCoercionActivity,
                ValueShift = { BlockState.Ans = it },
                ResetVersion = BlockState.ResetVersion,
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
    Grade: AssessmentGrade,
    BlockStates: List<MathBlockState> = emptyList(),
    IsEvaluating: Boolean = false,
    OnNextClicked: () -> Unit
) {
    val playSoundProfile = LocalSoundProfilePlayer.current
    val isLastPage = PageIndex == PageCount - 1
    val blockStates = BlockStates.map { it.Evaluate(isAutomaticEnabled = true) }
    val combinedState = when {
        blockStates.any { it == Anstate.INVALID || it == Anstate.MATHERR } -> Anstate.INVALID
        blockStates.any { it == Anstate.PERCH } -> Anstate.PERCH
        blockStates.any { it == Anstate.TRIVIAL } -> Anstate.TRIVIAL
        else -> Anstate.VALID
    }
    val interactionKey = BlockStates.map { block ->
        listOf(block.X.Value, block.OP.Value, block.Y.Value, block.Ans.Value)
    }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        AdaptivePageContent {
        Column(
            modifier = Modifier.padding(30.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            InfoContainer(state = combinedState, modifier = Modifier.fillMaxWidth()) {
            DifficultyChip(
                state = combinedState,
                useDayNightTextColor = true
            )
            Text(
                text = "Balance the Equation",
                style = AdaptiveTitleStyle(),
            )
            Text(
                text = "Stage ${PageIndex + 1} of $PageCount",
                style = MaterialTheme.typography.titleLarge
            )
            }
            BlockStates.forEach { BlockState ->
                FitContentToWidth(330.dp, 110.dp) {
                    EquationBlock(
                        BlockState = BlockState,
                        Theme = LocalAuxiSkin.current,
                        HCEnabled = false,
                        VCEnabled = false,
                        IsAutoEvalEnabled = IsEvaluating,
                        XScrolling = false,
                        YScrolling = false,
                        OPScrolling = false,
                        AnsScrolling = !IsEvaluating
                    )
                }
            }
            Button(
                colors = SkinButtonColors(),
                onClick = { playSoundProfile(SoundProfiles.BUTTON); OnNextClicked() },
                enabled = !IsEvaluating,
                shapes = ButtonDefaults.shapesFor(52.dp),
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
}
