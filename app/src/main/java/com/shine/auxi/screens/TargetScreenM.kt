package com.shine.auxi.screens

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.AdditionLibrary
import com.shine.auxi.Anstate
import com.shine.auxi.AssessmentGrade
import com.shine.auxi.AssessmentType
import com.shine.auxi.BlockRole
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.GradeLevel
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.MultiplicationLibrary
import com.shine.auxi.OperationList
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ProbGenConf
import com.shine.auxi.ReflectCoercionBehavior
import com.shine.auxi.ReflectCoercionEffect
import com.shine.auxi.ScreenRarity
import com.shine.auxi.VisualState
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.CustomAssessmentPreparation
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.algorithms.ProblemSeed
import com.shine.auxi.buildAnswerLibraries
import com.shine.auxi.motionDuration
import com.shine.auxi.motionEasing
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.skins.LocalAuxiSkin
import com.shine.auxi.toPoints
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import com.shine.auxi.vertarc.DifficultyChip
import kotlin.math.abs

val LocalOuterPagerIsHorizontal = staticCompositionLocalOf { false }
interface TargetScreenMPreparation : CustomAssessmentPreparation {
    fun prepareTargetScreenMAssessment(id: Long): PreparedAssessment
    override fun prepareAssessment(id: Long): PreparedAssessment =
        prepareTargetScreenMAssessment(id)
}

interface TargetScreenMSubmission {
    val isTargetScreenMComplete: Boolean
    val pointsEarnedThisScreen: Float
    val targetScreenMStageTwoResult: Anstate?
    fun canSubmitTargetScreenM(): Boolean
    fun submitTargetScreenM(
        session: AssessmentSession,
        onEarnPoints: (String, Float) -> Unit
    ): Boolean
    fun canResetTargetScreenM(session: AssessmentSession): Boolean
    fun resetTargetScreenM(session: AssessmentSession)
}
private val TargetScreenMTargetAnswerLibraries = listOf(
    AdditionLibrary.filter { (it.Value.toFloatOrNull() ?: Float.NaN) in 0f..20f },
    MultiplicationLibrary.filter { (it.Value.toFloatOrNull() ?: Float.NaN) in 0f..20f }
)
private val TargetScreenMTargetAnswers = TargetScreenMTargetAnswerLibraries.flatten()
    .distinctBy { it.Value }
private val TargetScreenMNumberItems = (0..20).map { value ->
    MathItemSource(value.toString(), value.toString())
}
private val TargetScreenMSourceBlockHeight = 160.dp
private val TargetScreenMExpressionPagerHeight = TargetScreenMSourceBlockHeight
private val TargetScreenMAnswerLibraries by lazy {
    val operationAnswers = buildAnswerLibraries(TargetScreenMNumberItems, allowTrivial = true)
    OperationList.map { operation ->
        val visibleAnswers = operationAnswers[
            MathEngine.CoerceHorizontalIndex(operation.Value)
        ].filter { (it.Value.toFloatOrNull() ?: Float.NaN) in 0f..20f }
        if (operation.Value == "/") {
            listOf(MathItemSource("?", "?")) + visibleAnswers
        } else {
            visibleAnswers
        }
    }
}
private val TargetScreenMNumberItemsByOperation = OperationList.associate { operation ->
    operation.Value to TargetScreenMNumberItems
}
private val TargetScreenMConfig = ProbGenConf(
    RandomizeX = true,
    RandomizeY = true,
    RandomizeOP = false,
    RandomizeAns = false,
    RandomizeTargetA = true,
    TargetAType = AssessmentType.RANDOM,
    AllowTrivial = false,
    NumberRange = 0..20,
    XNumberItems = TargetScreenMNumberItems,
    YNumberItems = TargetScreenMNumberItems,
    NumberRangesByOperation = OperationList.associate { operation ->
        operation.Value to (0..20)
    }
)

private fun MathBlockState.coerceTargetScreenMAnswer() {
    val position = MathEngine.CoercePosition(
        XVal = X.Value,
        OpVal = OP.Value,
        YVal = Y.Value,
        AnswerLibraries = TargetScreenMAnswerLibraries
    )
    val answer = TargetScreenMAnswerLibraries
        .getOrNull(position.HorizontalIndex)
        ?.getOrNull(position.VerticalIndex)
        ?: return
    Ans = answer
}

class TargetScreenM(
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random(),
    val ShowLavaLamp: Boolean = true
) : PagesProfiles(
    rarity = ScreenRarity.COMMON,
    displayShape = displayShape,
    assessmentType = AssessmentType.RANDOM,
    assessmentConfig = TargetScreenMConfig,
    grade = AssessmentGrade(GradeLevel.SIXTH)
), TargetScreenMPreparation, TargetScreenMSubmission {
    override var pointsEarnedThisScreen by androidx.compose.runtime.mutableFloatStateOf(0f)
        private set
    var submittedPhase by mutableIntStateOf(0)
        private set
    override var isTargetScreenMComplete by androidx.compose.runtime.mutableStateOf(false)
        private set
    override var targetScreenMStageTwoResult by androidx.compose.runtime.mutableStateOf<Anstate?>(null)
        private set
    private val recordedNumberPairs = mutableStateListOf<String>()
    private val answerScrollDirections = mutableStateMapOf<MathBlockState, Int>()
    fun answerScrollDirection(block: MathBlockState): Int =
        answerScrollDirections[block] ?: 0
    fun updateAnswerScrollDirection(block: MathBlockState, direction: Int) {
        answerScrollDirections[block] = direction
    }
    override fun prepareTargetScreenMAssessment(id: Long): PreparedAssessment {
        val solvableTargets = TargetScreenMTargetAnswerLibraries.flatten()
            .distinctBy { it.Value }
            .filter { (it.Value.toFloatOrNull() ?: 0f) >= 4f }
        val target = solvableTargets.random()
        val usedPairs = mutableSetOf<String>()
        val blockSeeds = List(2) { blockIndex ->
            val operation = if (blockIndex == 0) OperationList.first()
            else OperationList.random()
            val numberItems = TargetScreenMNumberItemsByOperation.getValue(operation.Value)
            var chosenValues: Triple<MathItemSource, MathItemSource, MathItemSource>? = null
            var attempts = 0
            while (chosenValues == null && attempts < 500) {
                attempts++
                val x = numberItems.random()
                val y = numberItems.random()
                if (operation.Value == "/" && y.Value == "0") continue
                val pairKey = numberPairKey(operation.Value, x.Value, y.Value) ?: continue
                if (pairKey in usedPairs) continue
                if (MathEngine.IsTrivial(
                        x.Value.toFloat(), operation.Value, y.Value.toFloat()
                    )
                ) continue
                val result = MathEngine.Calculate(
                    x.Value.toFloat(), operation.Value, y.Value.toFloat()
                ) ?: continue
                val answer = TargetScreenMAnswerLibraries[
                    MathEngine.CoerceHorizontalIndex(operation.Value)
                ].firstOrNull { it.Value.toFloatOrNull() == result } ?: continue
                chosenValues = Triple(x, y, answer)
                usedPairs += pairKey
            }
            val (x, y, answer) = checkNotNull(chosenValues) {
                "Unable to seed a distinct TargetScreenM expression after 500 attempts."
            }
            ProblemSeed(
                XItem = x,
                OPItem = operation,
                YItem = y,
                AnsItem = answer,
                TargetAItem = target
            )
        }
        return PreparedAssessment(
            id = id,
            type = AssessmentType.RANDOM,
            problems = listOf(blockSeeds),
            numberItems = TargetScreenMTargetAnswers,
            answerLibraries = TargetScreenMAnswerLibraries
        )
    }

    override fun canSubmitTargetScreenM(): Boolean = !isTargetScreenMComplete

    override fun submitTargetScreenM(
        session: AssessmentSession,
        onEarnPoints: (String, Float) -> Unit
    ): Boolean {
        if (isTargetScreenMComplete) return false
        val blocks = session.pageStates.firstOrNull().orEmpty()
        when (submittedPhase) {
            0 -> {
                val initialBlock = blocks.getOrNull(0) ?: return false
                initialBlock.coerceTargetScreenMAnswer()
                recordNumberPairUponSubmission(initialBlock)
                val initialPoints = initialBlock.Evaluate(
                    isAutomaticEnabled = true,
                    compareTarget = true
                ).toPoints()
                onEarnPoints(
                    "${session.id}:target-m:initial",
                    initialPoints
                )
                pointsEarnedThisScreen += initialPoints
                submittedPhase = 1
                return true
            }
            1 -> {
                val secondBlock = blocks.getOrNull(1) ?: return false
                val isDuplicate = isNumberPairRecorded(secondBlock)
                secondBlock.coerceTargetScreenMAnswer()
                val result = if (isDuplicate) {
                    Anstate.INVALID
                } else {
                    secondBlock.Evaluate(true, compareTarget = true)
                }
                targetScreenMStageTwoResult = result
                if (!isDuplicate) recordNumberPairUponSubmission(secondBlock)
                val points = result.toPoints()
                onEarnPoints("${session.id}:target-m:second-stage", points)
                pointsEarnedThisScreen += points
                isTargetScreenMComplete = true
                submittedPhase = 2
                return true
            }
            else -> Unit
        }
        return false
    }

    fun recordNumberPairUponSubmission(block: MathBlockState): Boolean {
        val key = numberPairKey(block) ?: return false
        if (key in recordedNumberPairs) return false
        recordedNumberPairs.add(key)
        return true
    }

    fun isNumberPairRecorded(block: MathBlockState): Boolean =
        numberPairKey(block)?.let { it in recordedNumberPairs } == true

    private fun numberPairKey(block: MathBlockState): String? {
        return numberPairKey(block.OP.Value, block.X.Value, block.Y.Value)
    }

    private fun numberPairKey(operation: String, xValue: String, yValue: String): String? {
        val x = xValue.toFloatOrNull() ?: return null
        val y = yValue.toFloatOrNull() ?: return null
        val operands = if (operation == "+" || operation == "*") {
            if (x <= y) "$x:$y" else "$y:$x"
        } else "$x:$y"
        return "$operation:$operands"
    }
    override fun canResetTargetScreenM(session: AssessmentSession): Boolean =
        submittedPhase == 0 &&
            session.pageStates.flatten().any { it.HasUserModified }
    override fun resetTargetScreenM(session: AssessmentSession) {
        session.pageStates.flatten().forEach { it.ResetToInitialValues() }
        recordedNumberPairs.clear()
        answerScrollDirections.clear()
        submittedPhase = 0
        pointsEarnedThisScreen = 0f
        isTargetScreenMComplete = false
        targetScreenMStageTwoResult = null
    }
    @Composable
    override fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    ) {
        val prepared = requireNotNull(Prepared)
        val session = requireNotNull(Session)
        TargetScreenMContent(
            profile = this,
            blocks = session.pageStates.firstOrNull().orEmpty(),
            answerLibraries = prepared.answerLibraries,
            showLavaLamp = ShowLavaLamp
        )
    }
}

@Composable
private fun TargetScreenMContent(
    profile: TargetScreenM,
    blocks: List<MathBlockState>,
    answerLibraries: List<List<MathItemSource>>,
    showLavaLamp: Boolean
) {
    val outerPagerIsHorizontal = LocalOuterPagerIsHorizontal.current
    val expressionPagerIsHorizontal = !outerPagerIsHorizontal
    val reduceMotion = LocalReduceMotion.current
    val expressionPager = rememberPagerState(pageCount = { 2 })
    LaunchedEffect(profile.submittedPhase, reduceMotion) {
        if (profile.submittedPhase > 0 && expressionPager.currentPage == 0) {
            expressionPager.animateScrollToPage(
                page = 1,
                animationSpec = tween(
                    durationMillis = motionDuration(450, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
        } else if (profile.submittedPhase == 0 && expressionPager.currentPage != 0) {
            expressionPager.animateScrollToPage(
                page = 0,
                animationSpec = tween(
                    durationMillis = motionDuration(450, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
        }
    }
    val activeAssessmentBlockIndex = profile.submittedPhase.coerceIn(0, 1)
    val activeAssessmentBlock = blocks.getOrNull(activeAssessmentBlockIndex)
    val activeBlockState = activeAssessmentBlock?.let { block ->
        if (activeAssessmentBlockIndex == 1 &&
            profile.isNumberPairRecorded(block) &&
            !profile.isTargetScreenMComplete
        ) {
            Anstate.INVALID
        } else {
            block.Evaluate(true, compareTarget = true)
        }
    } ?: Anstate.INVALID
    val navigationBarBottomInset = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        if (showLavaLamp) {
            LocalAuxiSkin.current.DrawBackground(
                state = VisualState(Role = BlockRole.APPBG, ActiveIndex = 0, NumberState = activeBlockState),
                modifier = Modifier.fillMaxSize()
            )
        }
        AdaptivePageContent {
        val tabletLandscape = LocalAdaptiveWindowProfile.current.supports(
            AdaptiveContentProfile.TabletLandscape
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (tabletLandscape) 0.dp else 12.dp)
                .padding(bottom = navigationBarBottomInset + 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val targetInfo: @Composable () -> Unit = { InfoContainer(
                state = activeBlockState,
                modifier = Modifier.fillMaxWidth()
            ) {
                DifficultyChip(
                    state = activeBlockState,
                    useDayNightTextColor = true
                )
                Text(
                    text = "Target Number:",
                    style = AdaptiveTitleStyle(),
                    textAlign = TextAlign.Center
                )
                activeAssessmentBlock?.let {
                    Text(
                        text = it.TargetValue.Display,
                        style = MaterialTheme.typography.displayLarge,
                        textAlign = TextAlign.Center
                    )
                }
                if (expressionPager.currentPage == 1) {
                    Text(
                        text = "Find another way to match the number above",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } }
            val targetBlock: @Composable () -> Unit = { activeAssessmentBlock?.let {
                TargetScreenMTargetBlock(
                    profile = profile,
                    block = it,
                    answerLibraries = answerLibraries
                )
            } }
            val sourceBlocks: @Composable () -> Unit = {
            if (expressionPagerIsHorizontal) {
                HorizontalPager(
                    state = expressionPager,
                    // The submission phase advances this pager; a completed part cannot be revisited.
                    userScrollEnabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TargetScreenMExpressionPagerHeight),
                    verticalAlignment = Alignment.Top
                ) { page ->
                    TargetScreenMExpressionPage(
                        page = page,
                        profile = profile,
                        blocks = blocks,
                        answerLibraries = answerLibraries
                    )
                }
                TargetScreenMPageIndicator(
                    currentPage = expressionPager.currentPage,
                    isVertical = false
                )
            } else {
                Row(
                    modifier = Modifier
                        .then(
                            if (tabletLandscape) {
                                Modifier.height(TargetScreenMExpressionPagerHeight)
                            } else Modifier.weight(1f)
                        ),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TargetScreenMPageIndicator(
                        currentPage = expressionPager.currentPage,
                        isVertical = true
                    )
                    if (blocks.isNotEmpty()) {
                        VerticalPager(
                            state = expressionPager,
                            userScrollEnabled = false,
                            modifier = Modifier.weight(1f)
                        ) { page ->
                            TargetScreenMExpressionPage(
                                page = page,
                                profile = profile,
                                blocks = blocks,
                                answerLibraries = answerLibraries
                            )
                        }
                    }
                }
            }
            }
            if (tabletLandscape) {
                HandednessSwapLayout(Modifier.fillMaxSize(), LocalRightHandedLayout.current) { rightHanded ->
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val sidePadding = maxWidth * 0.05f
                    val targetAlignment = if (rightHanded) Alignment.TopStart else Alignment.TopEnd
                    val sourceAlignment = if (rightHanded) Alignment.TopEnd else Alignment.TopStart
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .fillMaxHeight()
                            .align(targetAlignment)
                            .padding(horizontal = sidePadding),
                        contentAlignment = targetAlignment
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (rightHanded) Alignment.Start else Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            targetInfo()
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                targetBlock()
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .fillMaxHeight()
                            .align(sourceAlignment)
                            .padding(horizontal = sidePadding),
                        contentAlignment = Alignment.Center
                    ) {
                        sourceBlocks()
                    }
                }
                }
            } else {
                targetInfo()
                targetBlock()
                sourceBlocks()
            }
        }
        }
    }
}

@Composable
private fun TargetScreenMTargetBlock(
    profile: TargetScreenM,
    block: MathBlockState,
    answerLibraries: List<List<MathItemSource>>
) {
    val operationIndex = MathEngine.CoerceHorizontalIndex(block.OP.Value).coerceAtLeast(0)
    val reduceMotion = LocalReduceMotion.current
    val answerPager = rememberPagerState(
        initialPage = operationIndex,
        pageCount = { answerLibraries.size }
    )
    val answerCoercionActivity = remember(answerPager) { mutableStateOf(false) }
    val answerStates = answerLibraries.map { library ->
        val initialIndex = library.indexOfFirst { it.Value == block.Ans.Value }.coerceAtLeast(0)
        rememberLazyListState(
            initialFirstVisibleItemIndex = wheelIndex(initialIndex, library.size)
        )
    }
    val targetIndex = TargetScreenMTargetAnswers
        .indexOfFirst { it.Value == block.TargetValue.Value }
        .coerceAtLeast(0)
    val targetState = rememberLazyListState(
        initialFirstVisibleItemIndex = wheelIndex(targetIndex, TargetScreenMTargetAnswers.size)
    )
    val targetPosition = remember(
        block.X.Value,
        block.OP.Value,
        block.Y.Value,
        answerLibraries
    ) {
        MathEngine.CoercePosition(
            XVal = block.X.Value,
            OpVal = block.OP.Value,
            YVal = block.Y.Value,
            AnswerLibraries = answerLibraries
        )
    }
    val targetOperationIndex = targetPosition.HorizontalIndex
    val targetAnswer = remember(block.Ans, targetPosition) {
        val operationIndex = targetPosition.HorizontalIndex
        val answerIndex = targetPosition.VerticalIndex
        if (operationIndex in answerLibraries.indices &&
            answerIndex in answerLibraries[operationIndex].indices
        ) {
            answerLibraries[operationIndex][answerIndex]
        } else block.Ans
    }
    val answerScrollDirection = profile.answerScrollDirection(block)
    LaunchedEffect(operationIndex, answerLibraries, reduceMotion) {
        if (operationIndex !in answerLibraries.indices) return@LaunchedEffect
        val pagerAlreadySettled = !answerPager.isScrollInProgress &&
            answerPager.settledPage == operationIndex &&
            answerPager.currentPage == operationIndex &&
            abs(answerPager.currentPageOffsetFraction) < 0.001f
        if (!pagerAlreadySettled) {
            answerPager.animateScrollToPage(
                page = operationIndex,
                animationSpec = tween(
                    durationMillis = motionDuration(450, reduceMotion),
                    easing = motionEasing(reduceMotion)
                )
            )
        }
    }
    ReflectCoercionEffect(
        blockState = block,
        targetPosition = targetPosition,
        answerLibraries = answerLibraries,
        answerListStates = answerStates,
        answerScrolling = true,
        behavior = ReflectCoercionBehavior(
            deriveDirectionFromOperands = false,
            directionOverride = answerScrollDirection
        ),
        activityState = answerCoercionActivity
    )
    ExpressionTargetBlock(
        Theme = LocalAuxiSkin.current,
        AnsScrolling = true,
        BlockState = block,
        AnswerLibraries = answerLibraries,
        TargetAnswer = targetAnswer,
        TargetOpIndex = targetOperationIndex,
        AnsListStates = answerStates,
        AnsPagerState = answerPager,
        OperationRotationTicks = rememberValueRotationTicks(block.OP.Value, OperationList),
        TargetNumberItems = TargetScreenMTargetAnswers,
        TargetHintOperations = remember(block.TargetValue.Value) {
            findTargetHintOperations(
                targetValue = block.TargetValue.Value,
                operations = OperationList,
                numberItemsByOperation = TargetScreenMNumberItemsByOperation
            )
        },
        TargetListState = targetState,
        CurrentState = block.Evaluate(true, compareTarget = true),
        CoercionActivity = answerCoercionActivity,
        BlockHeight = 150.dp,
        EntitySize = 120.dp,
        EntityHeight = 130.dp,
        EntityItemHeight = 65.dp,
        EntityTextSize = MathEntityTextSize,
        EquationHeight = 130.dp,
        EquationTextSize = 30.sp
    )
}

@Composable
private fun TargetScreenMExpressionPage(
    page: Int,
    profile: TargetScreenM,
    blocks: List<MathBlockState>,
    answerLibraries: List<List<MathItemSource>>
) {
    val firstBlockIndex = if (page == 0) 0 else 1
    val blockCount = 1
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        repeat(blockCount) { offset ->
            val blockIndex = firstBlockIndex + offset
            val block = blocks.getOrNull(blockIndex) ?: return@repeat
            Box(
                modifier = Modifier.requiredSize(350.dp, TargetScreenMSourceBlockHeight),
                contentAlignment = Alignment.Center
            ) {
                TargetScreenMSourceExpression(
                    profile = profile,
                    block = block,
                    isDuplicateInvalid = blockIndex == 1 &&
                        profile.isNumberPairRecorded(block) &&
                        !profile.isTargetScreenMComplete,
                    blockHeight = TargetScreenMSourceBlockHeight,
                    backgroundHeight = 130.dp,
                    wheelHeight = 140.dp,
                    wheelItemHeight = 70.dp,
                    numberTextSize = MathEntityTextSize,
                    operationTextSize = MathEntityTextSize
                )
                if ((blockIndex == 0 && profile.submittedPhase >= 1) ||
                    (blockIndex == 1 && profile.submittedPhase >= 2)
                ) {
                    TargetScreenMDisabledOverlay()
                }
            }
        }
    }
}

@Composable
private fun TargetScreenMDisabledOverlay() {
    Box(
        modifier = Modifier
            .width(330.dp)
            .height(120.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.42f))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
    )
}

@Composable
private fun TargetScreenMSourceExpression(
    profile: TargetScreenM,
    block: MathBlockState,
    isDuplicateInvalid: Boolean,
    blockHeight: androidx.compose.ui.unit.Dp,
    backgroundHeight: androidx.compose.ui.unit.Dp,
    wheelHeight: androidx.compose.ui.unit.Dp,
    wheelItemHeight: androidx.compose.ui.unit.Dp,
    numberTextSize: androidx.compose.ui.unit.TextUnit,
    operationTextSize: androidx.compose.ui.unit.TextUnit
) {
    val numberItems = TargetScreenMNumberItemsByOperation[block.OP.Value]
        ?: TargetScreenMNumberItemsByOperation.getValue("+")
    val initialXIndex = if (!block.HasXInitialRollCompleted) {
        numberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
    } else {
        numberItems.indexOfFirst { it.Value == block.X.Value }.coerceAtLeast(0)
    }
    val initialYIndex = if (!block.HasYInitialRollCompleted) {
        numberItems.indexOfFirst { it.Value == "0" }.coerceAtLeast(0)
    } else {
        numberItems.indexOfFirst { it.Value == block.Y.Value }.coerceAtLeast(0)
    }
    val initialOperationIndex = OperationList.indexOfFirst {
        it.Value == block.OP.Value
    }.coerceAtLeast(0)
    val xState = rememberLazyListState(
        initialFirstVisibleItemIndex = wheelIndex(initialXIndex, numberItems.size)
    )
    val yState = rememberLazyListState(
        initialFirstVisibleItemIndex = wheelIndex(initialYIndex, numberItems.size)
    )
    val operationState = rememberLazyListState(
        initialFirstVisibleItemIndex = wheelIndex(initialOperationIndex, OperationList.size)
    )
    val previousVariableWheelIndices = remember(xState, yState) {
        intArrayOf(xState.firstVisibleItemIndex, yState.firstVisibleItemIndex)
    }
    LaunchedEffect(block.X.Value, block.Y.Value, block.OP.Value) {
        val direction = updateVariableWheelDirection(
            previousVariableWheelIndices,
            xState.firstVisibleItemIndex,
            yState.firstVisibleItemIndex,
            block.OP.Value
        )
        profile.updateAnswerScrollDirection(block, direction)
    }
    LaunchedEffect(block.OP.Value, numberItems) {
        fun nearestAllowed(item: MathItemSource): MathItemSource =
            numberItems.minByOrNull { candidate ->
                abs(
                    (candidate.Value.toFloatOrNull() ?: 0f) -
                        (item.Value.toFloatOrNull() ?: 0f)
                )
            } ?: numberItems.first()
        if (block.X !in numberItems) block.X = nearestAllowed(block.X)
        if (block.Y !in numberItems) block.Y = nearestAllowed(block.Y)
    }
    val validation = if (isDuplicateInvalid) Anstate.INVALID
    else block.Evaluate(isAutomaticEnabled = true, compareTarget = true)
    ExpressionSourceBlock(
        Theme = LocalAuxiSkin.current,
        CurrentState = validation,
        XScrolling = true,
        YScrolling = true,
        OPScrolling = true,
        BlockState = block,
        NumberItems = numberItems,
        XListState = xState,
        YListState = yState,
        OPListState = operationState,
        BlockHeight = blockHeight,
        BackgroundHeight = backgroundHeight,
        WheelHeight = wheelHeight,
        WheelItemHeight = wheelItemHeight,
        NumberTextSize = numberTextSize,
        OperationTextSize = operationTextSize,
        AnimateTargetChanges = true,
        TouchInput = !LocalAssessmentReviewMode.current,
        BlockWidth = 350.dp,
        BackgroundWidth = 350.dp,
        NumberEntityWidth = 115.dp,
        OperationEntityWidth = 90.dp,
        HorizontalSpacing = 0.dp
    )
}
@Composable
private fun TargetScreenMPageIndicator(
    currentPage: Int,
    isVertical: Boolean
) {
    val labels = listOf("●", "●")
    if (isVertical) {
        Column(
            modifier = Modifier.padding(end = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            labels.forEachIndexed { index, _ ->
                Text(
                    text = if (currentPage == index) "●" else "○",
                    color = TextColor,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .offset(y = (-8).dp)
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, _ ->
                Text(
                    text = if (currentPage == index) "●" else "○",
                    color = TextColor,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
