package com.shine.auxi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Interpolatable.Companion.lerp
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.screens.AverageTogglePuzzle
import com.shine.auxi.screens.BonusPoints
import com.shine.auxi.screens.GridPuzzle
import com.shine.auxi.screens.MathBlockState
import com.shine.auxi.screens.TargetExponent
import com.shine.auxi.screens.TargetPercent
import com.shine.auxi.screens.TargetScreenE
import com.shine.auxi.screens.TargetScreenM
import com.shine.auxi.screens.directionalWheelIndex
import com.shine.auxi.screens.updateVariableWheelDirection
import com.shine.auxi.settings.LocalReduceMotion
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.JustWrong
import kotlin.math.abs
import kotlin.math.roundToInt

/* MATHEMATICAL CONFIGURATIONS */
data class AnswerPosition(
    val HorizontalIndex: Int,
    val VerticalIndex: Int
)
// Critical Parts of System, Modification is Highly Discouraged and Permission to adjust this is Necessary as well as comprehensibly breaking down the old behavior and the replacing or rectifying change.
object MathEngine {
    fun IsTrivial(V1: Float, OpVal: String, V2: Float): Boolean {
        return when (OpVal) {
            "+" -> V1 == 0f || V2 == 0f || V1 == 1f || V2 == 1f
            "-" -> V1 == 0f || V2 == 0f
            "*", "×" -> V1 == 0f || V2 == 0f || V1 == 1f || V2 == 1f
            "/", "÷" -> V1 == 0f || V2 == 0f || V2 == 1f || V1 == V2
            else -> false
        }
    }
    fun Calculate(V1: Float, OpVal: String, V2: Float): Float? {
        if (!V1.isFinite() || !V2.isFinite()) return null
        if ((OpVal == "/" || OpVal == "÷") && V2 == 0f) return null
        val result = when (OpVal) {
            "+" -> V1 + V2
            "-" -> V1 - V2
            "*", "×" -> V1 * V2
            "/", "÷" -> {
                val scaledResult = V1 / V2 * 100f
                if (!scaledResult.isFinite() ||
                    scaledResult < Int.MIN_VALUE.toFloat() ||
                    scaledResult > Int.MAX_VALUE.toFloat()
                ) return null
                scaledResult.roundToInt() / 100f
            }
            else -> null
        }
        return result?.takeIf(Float::isFinite)
    }
    fun CoerceHorizontalIndex(OpVal: String): Int {
        return when (OpVal) {
            "+" -> 0
            "-" -> 1
            "*", "×" -> 2
            "/", "÷" -> 3
            else -> -1
        }
    }
    fun CoerceVerticalIndex(
        XVal: String,
        OpVal: String,
        YVal: String,
        HorizIdx: Int = CoerceHorizontalIndex(OpVal),
        AnswerLibraries: List<List<MathItemSource>> = OperationLibraries
    ): Int {
        if (HorizIdx == -1) return -1
        val V1 = XVal.toFloatOrNull() ?: return -1
        val V2 = YVal.toFloatOrNull() ?: return -1
        val TargetLibrary = AnswerLibraries.getOrNull(HorizIdx) ?: return -1
        if ((OpVal == "/" || OpVal == "÷") && V2 == 0f) {
            return TargetLibrary.indexOfFirst { it.Display == "?" || it.Value == "?" }
        }
        val ActualValue = Calculate(V1, OpVal, V2) ?: return -1
        return TargetLibrary.indexOfFirst { item ->
            item.Value.toFloatOrNull()?.let { abs(it - ActualValue) < 0.0001f } == true
        }
    }
    fun CoercePosition(
        XVal: String,
        OpVal: String,
        YVal: String,
        AnswerLibraries: List<List<MathItemSource>> = OperationLibraries
    ): AnswerPosition {
        val HorizIdx = CoerceHorizontalIndex(OpVal)
        val VertIdx = CoerceVerticalIndex(
            XVal = XVal,
            OpVal = OpVal,
            YVal = YVal,
            HorizIdx = HorizIdx,
            AnswerLibraries = AnswerLibraries
        )
        return AnswerPosition(
            HorizontalIndex = HorizIdx,
            VerticalIndex = VertIdx
        )
    }
}

/** Shared coercion defaults match the standard operand-driven answer wheel. */
data class ReflectCoercionBehavior(
    val animateScroll: Boolean = true,
    val deriveDirectionFromOperands: Boolean = true,
    val directionOverride: Int? = null,
    val updateAnswerBeforeScroll: Boolean = true
)

@Composable
fun ReflectCoercionEffect(
    blockState: MathBlockState,
    targetPosition: AnswerPosition,
    answerLibraries: List<List<MathItemSource>>,
    answerListStates: List<LazyListState>,
    xListState: LazyListState? = null,
    yListState: LazyListState? = null,
    answerScrolling: Boolean,
    enabled: Boolean = true,
    behavior: ReflectCoercionBehavior = ReflectCoercionBehavior(),
    activityState: MutableState<Boolean>? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val previousOperandWheelIndices = remember(xListState, yListState) {
        intArrayOf(
            xListState?.firstVisibleItemIndex ?: 0,
            yListState?.firstVisibleItemIndex ?: 0
        )
    }
    LaunchedEffect(
        blockState,
        blockState.X.Value,
        blockState.Y.Value,
        blockState.OP.Value,
        targetPosition,
        enabled,
        answerScrolling,
        answerLibraries,
        behavior,
        reduceMotion
    ) {
        if (!enabled) return@LaunchedEffect
        val direction = behavior.directionOverride ?: if (
            behavior.deriveDirectionFromOperands && xListState != null && yListState != null
        ) {
            updateVariableWheelDirection(
                previousOperandWheelIndices,
                xListState.firstVisibleItemIndex,
                yListState.firstVisibleItemIndex,
                blockState.OP.Value
            )
        } else 0
        val operationIndex = targetPosition.HorizontalIndex
        val answerIndex = targetPosition.VerticalIndex
        if (operationIndex !in answerLibraries.indices ||
            answerIndex !in answerLibraries[operationIndex].indices
        ) return@LaunchedEffect

        val operationAnswers = answerLibraries[operationIndex]
        val listState = answerListStates.getOrNull(operationIndex) ?: return@LaunchedEffect
        if (behavior.updateAnswerBeforeScroll) {
            blockState.Ans = operationAnswers[answerIndex]
        }
        val destination = if (answerScrolling) {
            directionalWheelIndex(
                answerIndex,
                listState.firstVisibleItemIndex,
                operationAnswers.size,
                direction
            )
        } else answerIndex
        activityState?.value = true
        try {
            if (behavior.animateScroll && !reduceMotion) {
                listState.animateScrollToItem(destination)
            } else {
                listState.scrollToItem(destination)
            }
        } finally {
            activityState?.value = false
        }
    }
}

enum class Anstate {
    VALID, INVALID, PERCH, TRIVIAL, MATHERR;
    companion object {
        fun Evaluate(
            x: String,
            op: String,
            y: String,
            ans: String,
            target: String,
            compareTarget: Boolean = false
        ): Anstate {
            val AnswerValue = ans.toFloatOrNull()
            if (compareTarget) {
                val Target = target.toFloatOrNull() ?: return INVALID
                val V1 = x.toFloatOrNull()
                val V2 = y.toFloatOrNull()
                if ((op == "/" || op == "÷") && V2 == 0f) return MATHERR
                if (V1 != null && V2 != null && MathEngine.IsTrivial(V1, op, V2)) {
                    return TRIVIAL
                }
                val isMultiplicationOrDivision =
                    op == "*" || op == "×" || op == "/" || op == "÷"
                // Multiplication and division classify from the actual source expression,
                // so a stale or rounded answer-wheel value cannot hide an exact hit.
                val ComparisonValue = if (isMultiplicationOrDivision) {
                    val sourceX = V1 ?: return INVALID
                    val sourceY = V2 ?: return INVALID
                    MathEngine.Calculate(sourceX, op, sourceY) ?: return INVALID
                } else {
                    AnswerValue ?: return INVALID
                }
                val Diff = abs(ComparisonValue - Target)
                return when {
                    Diff < 0.01f -> VALID
                    op == "+" || op == "-" -> if (Diff <= 2f) PERCH else INVALID
                    isMultiplicationOrDivision && hasOneStepOperandNearHit(
                        x = V1 ?: return INVALID,
                        y = V2 ?: return INVALID,
                        op = op,
                        target = Target
                    ) -> PERCH
                    else -> INVALID
                }
            }
            val Ans = AnswerValue ?: return INVALID
            val V1 = x.toFloatOrNull() ?: return INVALID
            val V2 = y.toFloatOrNull() ?: return INVALID
            val Actual = MathEngine.Calculate(V1, op, V2) ?: run {
                return if ((op == "/" || op == "÷") && V2 == 0f) MATHERR else INVALID
            }
            val Diff = abs(Actual - Ans)
            val IsCorrect = Diff < 0.01f
            if (!IsCorrect){
                return if (Diff <= 2.0f) PERCH else INVALID
            }
            val isTrivial = MathEngine.IsTrivial(V1, op, V2)
            return if (isTrivial) TRIVIAL else VALID
        }

        private fun hasOneStepOperandNearHit(
            x: Float,
            y: Float,
            op: String,
            target: Float
        ): Boolean {
            val oneStepAdjustments = listOf(-1f, 0f, 1f)
            return oneStepAdjustments.any { xAdjustment ->
                oneStepAdjustments.any { yAdjustment ->
                    !(xAdjustment == 0f && yAdjustment == 0f) && MathEngine.Calculate(x + xAdjustment, op, y + yAdjustment)
                        ?.let { abs(it - target) < 0.01f } == true
                }
            }
        }
    }
}
fun Anstate.toPoints(): Float = when (this) {
    Anstate.VALID -> 2.0f
    Anstate.TRIVIAL -> 1.0f
    Anstate.PERCH -> 0.5f
    Anstate.MATHERR, Anstate.INVALID -> 0.0f
}
enum class BlockRole{
    NUMBER,
    EXPONENTBASE,
    EXPONENTVALUE,
    TOTALCOUNT,
    TARGETANSWER,
    XNUMBER,
    YNUMBER,
    NLOCKED,
    OPLOCKED,
    OPERATION,
    ANSWER,
    COERCEDANSWER,
    SCORE,
    BLOCKBACKGROUND,
    APPBG,
    INFOCONTAINER,
    OPSHBG,
    SHAPEHINT,
    SHAPECOERCED,
    BUTTONS,
    TOGGLES,
    GUIDEORB
}
enum class SoundProfiles {
    SUBMISSION,
    TIMERSTART,
    BGMUSIC,
    TENSCORE,
    INCREMENT,
    DECREMENT,
    GACHAPULL,
    GACHAPULLFINISH,
    FIVESTAR,
    BUTTON
}
data class VisualState(
    val Role: BlockRole,
    val ActiveIndex: Int,
    val NumberState: Anstate = Anstate.INVALID,
    val Spinning: Boolean = false,
    val Value: String? = null,
    val Tint: Color? = null,
    val RotationTicks: Int? = null,
    val EntityDisplayValue: String? = null
)
// Critical Parts of System, Modification is Highly Discouraged and Permission to adjust this is Necessary as well as comprehensibly breaking down the old behavior and the replacing or rectifying change.
data class MathItemSource(
    val Display : String,
    val Value  : String,
    val TextColor : Color? = null
)
val NumberList = (0..10).map {
    MathItemSource(
        Display = it.toString(),
        Value = it.toString()
    )
}
val AdditionInputRange: IntRange = 0..50
val SubtractionInputRange: IntRange = -50..50
val MultiplicationInputRange: IntRange = 0..10
val DivisionInputRange: IntRange = 0..10

fun operationInputRange(operation: String): IntRange = when (operation) {
    "+" -> AdditionInputRange
    "-" -> SubtractionInputRange
    "*", "×" -> MultiplicationInputRange
    "/", "÷" -> DivisionInputRange
    else -> NumberList.indices
}
val OperationList = listOf(
    MathItemSource(
        Display = "+",
        Value = "+"
    ),
    MathItemSource(
        Display = "-",
        Value = "-"
    ),
    MathItemSource(
        Display = "×",
        Value = "*"
    ),
    MathItemSource(
        Display = "÷",
        Value = "/"
    ),
)
val AdditionLibrary: List<MathItemSource> by lazy {
    val Results = AdditionInputRange.flatMap { x ->
        AdditionInputRange.map { y -> (x + y).toFloat() }
    }.toSortedSet()
    Results.map { Value ->
        val DisplayText = if (Value % 1f == 0f) Value.toInt().toString() else Value.toString()
        MathItemSource(Display = DisplayText, Value = Value.toString())
    }
}
val SubtractionLibrary: List<MathItemSource> by lazy {
    val Results = SubtractionInputRange.flatMap { x ->
        SubtractionInputRange.map { y -> (x - y).toFloat() }
    }.toSortedSet()
    Results.map { Value ->
        val DisplayText = if (Value % 1f == 0f) Value.toInt().toString() else Value.toString()
        MathItemSource(Display = DisplayText, Value = Value.toString())
    }
}
val MultiplicationLibrary: List<MathItemSource> by lazy {
    val Results = MultiplicationInputRange.flatMap { x ->
        MultiplicationInputRange.map { y -> (x * y).toFloat() }
    }.toSortedSet()
    Results.map { Value ->
        val DisplayText = if (Value % 1f == 0f) Value.toInt().toString() else Value.toString()
        MathItemSource(Display = DisplayText, Value = Value.toString())
    }
}
val DivisionLibrary: List<MathItemSource> by lazy {
    val MErr = MathItemSource(Display = "?", Value = "?", TextColor = JustWrong)
    val Results = mutableSetOf<Float>()
    for (x in DivisionInputRange) {
        for (y in DivisionInputRange) {
            if (y == 0) continue
            val RawDiv = x.toFloat() / y.toFloat()
            val RoundedDiv = (RawDiv * 100f).roundToInt() / 100f
            Results.add(RoundedDiv)
        }
    }
    val GenList = Results.sorted().map { Value ->
        val DisplayText = if (Value % 1f == 0f) Value.toInt().toString() else Value.toString()
        MathItemSource(Display = DisplayText, Value = Value.toString())
    }
    listOf(MErr) + GenList
}
val ScoreLibrary: List<MathItemSource> by lazy {
    (0..5000).map { value ->
        MathItemSource(
            Display = value.toString(),
            Value = value.toString()
        )
    }
}
val OperationLibraries: List<List<MathItemSource>> = listOf(
    AdditionLibrary,
    SubtractionLibrary,
    MultiplicationLibrary,
    DivisionLibrary
)
/** Unique averages reachable from non-empty subsets of the 1–10 toggle pool. */
val AverageToggleNumberItems: List<MathItemSource> = (1..10).map { value ->
    MathItemSource(Display = value.toString(), Value = value.toString())
}
val AverageToggleSumItems: List<MathItemSource> = (0..55).map { value ->
    MathItemSource(Display = value.toString(), Value = value.toString())
}
val AverageToggleCountItems: List<MathItemSource> = (0..10).map { value ->
    MathItemSource(Display = value.toString(), Value = value.toString())
}
val AverageToggleTargetPairs: List<GeneratedTargetPair> = run {
    (1 until (1 shl AverageToggleNumberItems.size)).map { mask ->
        val selected = AverageToggleNumberItems.mapIndexedNotNull { index, item ->
            if (mask and (1 shl index) != 0) item.Value.toInt() else null
        }
        val average = formatAverageToggleAverage(selected.sum().toFloat() / selected.size)
        val count = selected.size.toString()
        GeneratedTargetPair(
            TargetPercent = MathItemSource(Display = average, Value = average),
            TargetNumber = MathItemSource(Display = count, Value = count)
        )
    }
        .distinctBy { "${it.TargetPercent.Value}:${it.TargetNumber.Value}" }
}
val AverageToggleAnswerLibrary: List<MathItemSource> =
    (listOf(MathItemSource(Display = "0", Value = "0")) +
        AverageToggleTargetPairs.map { it.TargetPercent })
        .distinctBy { it.Value }
        .sortedBy { it.Value.toFloatOrNull() ?: 0f }
fun formatAverageToggleAverage(value: Float): String =
    value.toAverageToggleDisplay()
private fun Float.toAverageToggleDisplay(): String =
    java.math.BigDecimal.valueOf(toDouble()).setScale(2, java.math.RoundingMode.HALF_UP)
        .stripTrailingZeros().toPlainString()
fun formatElapsedTime(totalSeconds: Int): String =
    String.format(
        java.util.Locale.ROOT,
        "%d:%02d",
        totalSeconds.coerceAtLeast(0) / 60,
        totalSeconds.coerceAtLeast(0) % 60
    )
val SmoothColorEasing = CubicBezierEasing(0.22f, 0.61f, 0.36f, 1f)
val Interpolation = CubicBezierEasing(0.30f, 0.65f, 0f, 1f)
val OnboardingMotionEasing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
fun motionEasing(reduceMotion: Boolean): Easing {
    return if (reduceMotion) {
        LinearEasing
    } else {
        Interpolation
    }
}
fun motionDuration(
    durationMillis: Int,
    reduceMotion: Boolean
): Int {
    return if (reduceMotion) {
        0
    } else {
        durationMillis
    }
}
@Composable
fun LoadIndicator(
    modifier: Modifier = Modifier,
    deck: List<PagesProfiles>,
    isCommitted: Boolean,
    isLoading: Boolean = false,
    refreshState: PullToRefreshState,
    onAnimationComplete: (() -> Unit)? = null,
    onEpicRarityShown: (() -> Unit)? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val previewShape = remember { GACHA_SHAPE_POOL.random() }
    val previewColor = remember { ScreenRarity.COMMON.color }
    val shapes = remember(deck) {
        if (deck.isEmpty()) {
            listOf(previewShape)
        } else {
            deck.map { it.displayShape }
        }
    }
    val colors = remember(deck) {
        if (deck.isEmpty()) {
            listOf(previewColor)
        } else {
            deck.map { it.rarity.color }
        }
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    var epicSoundPlayed by remember { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        if (!isLoading) epicSoundPlayed = false
    }
    val stepAnimatable = remember { Animatable(0f) }
    LaunchedEffect(isCommitted, deck, reduceMotion, isLoading) {
        if (!isCommitted) {
            currentIndex = 0
            stepAnimatable.snapTo(0f)
            return@LaunchedEffect
        }
        if (isLoading && deck.size == 1 && deck.firstOrNull()?.rarity == ScreenRarity.EPIC) {
            epicSoundPlayed = true
            onEpicRarityShown?.invoke()
        }
        if (shapes.size > 1) {
            for (i in 0 until shapes.size - 1) {
                currentIndex = i
                if (isLoading && !epicSoundPlayed &&
                    deck.getOrNull(i)?.rarity == ScreenRarity.EPIC
                ) {
                    epicSoundPlayed = true
                    onEpicRarityShown?.invoke()
                }
                stepAnimatable.snapTo(0f)
                stepAnimatable.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = motionDuration(450, reduceMotion),
                        easing = motionEasing(reduceMotion)
                    )
                )
                if (isLoading && !epicSoundPlayed &&
                    deck.getOrNull(i + 1)?.rarity == ScreenRarity.EPIC
                ) {
                    epicSoundPlayed = true
                    onEpicRarityShown?.invoke()
                }
            }
        }
        onAnimationComplete?.invoke()
    }
    val currentShape = if (!isCommitted) {
        previewShape
    } else {
        shapes[currentIndex.coerceIn(0, shapes.lastIndex)]
    }
    val nextShape = if (!isCommitted) {
        previewShape
    } else {
        shapes[(currentIndex + 1).coerceAtMost(shapes.lastIndex)]
    }
    val activeMorph = remember(currentShape, nextShape) {
        Morph(currentShape, nextShape)
    }
    val easedProgress = if (isCommitted && reduceMotion) {
        1f
    } else if (isCommitted) {
        motionEasing(false).transform(stepAnimatable.value)
    } else {
        0f
    }
    val currentColor = if (!isCommitted) {
        previewColor
    } else {
        colors[currentIndex.coerceIn(0, colors.lastIndex)]
    }
    val nextColor = if (!isCommitted) {
        previewColor
    } else {
        colors[(currentIndex + 1).coerceAtMost(colors.lastIndex)]
    }
    val animatedColor = lerp(currentColor, nextColor, easedProgress)
    Box(
        modifier = modifier.size(100.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0f)
                .graphicsLayer {
                    rotationZ = easedProgress * 180f
                    clip = false
                }
                .drawWithCache {
                val path = activeMorph.toPath(progress = easedProgress).asComposePath()
                val bounds = path.getBounds()

                val scaleX = size.width / bounds.width
                val scaleY = size.height / bounds.height
                val scale = minOf(scaleX, scaleY)

                val translateX = (size.width - bounds.width * scale) / 2f - bounds.left * scale
                val translateY = (size.height - bounds.height * scale) / 2f - bounds.top * scale

                val matrix = Matrix().apply {
                    translate(x = translateX, y = translateY)
                    scale(x = scale, y = scale)
                }
                path.transform(matrix)

                onDrawBehind {
                    drawPath(path = path, color = animatedColor as Color)
                }
            }
        )
        if (isLoading) {
            CircularProgressIndicator(
                color = BackgroundColor,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(20.dp)
                    .zIndex(1f)
            )
        } else if (refreshState.distanceFraction > 0f) {
            CircularProgressIndicator(
                progress = { refreshState.distanceFraction.coerceIn(0f, 1f) },
                color = BackgroundColor,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(20.dp)
                    .zIndex(1f)
                    .graphicsLayer {
                        rotationZ = refreshState.distanceFraction * 180f
                    }
            )
        }
    }
}
val GACHA_SHAPE_POOL = listOf(
    RoundedPolygon.star(numVerticesPerRadius = 4, innerRadius = 0.5f, rounding = CornerRounding(0.1f)),
    RoundedPolygon.pill(),
    RoundedPolygon.star(numVerticesPerRadius = 8, innerRadius = 0.5f, rounding = CornerRounding(0.03f)),
    RoundedPolygon(numVertices = 4, rounding = CornerRounding(0.1f)),
    RoundedPolygon.star(numVerticesPerRadius = 5, innerRadius = 0.3f, rounding = CornerRounding(0.03f)),
    RoundedPolygon(numVertices = 3, rounding = CornerRounding(0.4f)),
    RoundedPolygon.star(numVerticesPerRadius = 4, innerRadius = 0.5f, rounding = CornerRounding(0.1f)),
    RoundedPolygon(numVertices = 6, rounding = CornerRounding(0.05f), radius = 0.3f),
    RoundedPolygon.pill(),
    RoundedPolygon.circle()
)
abstract class PagesProfiles(
    val rarity: ScreenRarity,
    open val displayShape: RoundedPolygon =
        GACHA_SHAPE_POOL.random(),
    val assessmentType: AssessmentType? = null,
    val assessmentConfig: ProbGenConf? = null,
    val grade: AssessmentGrade? = null
) {
    @Composable
    abstract fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    )
}
object PageRegistry {
    // Keep each variant explicit here so its odds can be tuned independently.
    // Repeating an entry increases its relative chance of appearing.
    val COMMON_POOL: List<() -> PagesProfiles> = listOf(
        { TargetScreenE(AssessmentType.ADDITION, GradeLevel.SIXTH) },
        { TargetScreenE(AssessmentType.SUBTRACTION, GradeLevel.SIXTH) },
        { TargetScreenE(AssessmentType.MULTIPLICATION, GradeLevel.SIXTH) },
        { TargetScreenE(AssessmentType.ADDITION, GradeLevel.SIXTH) },
        { TargetScreenE(AssessmentType.SUBTRACTION, GradeLevel.SIXTH) },
        { TargetScreenE(AssessmentType.MULTIPLICATION, GradeLevel.SIXTH) },
        { TargetScreenE(AssessmentType.DIVISION, GradeLevel.SIXTH) },
        { TargetPercent() },
        { TargetExponent() },
        { AverageTogglePuzzle() },
        { TargetScreenM() }
    )
    val RARE_POOL: List<() -> PagesProfiles> =
        listOf({ GridPuzzle() }, { BonusPoints() })
    val EPIC_POOL: List<() -> PagesProfiles> =
        listOf { GridPuzzle() }
}
enum class AssessmentType {
    ADDITION,
    SUBTRACTION,
    MULTIPLICATION,
    DIVISION,
    RANDOM
}
enum class GradeLevel(val label: String) {
    FIRST("1st Grade"),
    THIRD("3rd Grade"),
    FIFTH("5th Grade"),
    SIXTH("6th Grade"),
}
data class AssessmentGrade(val level: GradeLevel)
enum class ScreenRarity { COMMON, RARE, EPIC }                                  
val ScreenRarity.color: Color                                                   
    get() = when (this) {
        ScreenRarity.COMMON -> Color(0xFF81D4FA)
        ScreenRarity.RARE -> Color(0xFFB388FF)
        ScreenRarity.EPIC -> Color(0xFFFFD54F)
    }
/* SCREEN LOGIC SENTINELS */
class AssessmentHistory{
    private val UsedCombinations = mutableSetOf<Triple<String, String, String>>()
    private fun combinationKey(
        XValue: String,
        OPValue: String,
        YValue: String
    ): Triple<String, String, String> {
        val isCommutative = OPValue == "+" || OPValue == "*" || OPValue == "×"
        val (first, second) = if (isCommutative && XValue > YValue) {
            YValue to XValue
        } else {
            XValue to YValue
        }
        return Triple(first, OPValue, second)
    }
    fun AlreadyUsed(XValue: String, OPValue: String, YValue: String): Boolean {
        return combinationKey(XValue, OPValue, YValue) in UsedCombinations
    }
    fun Record (XValue: String, OPValue: String, YValue: String) {
        UsedCombinations.add(combinationKey(XValue, OPValue, YValue))
    }
}
data class ProbGenConf(
    val RandomizeX: Boolean = true,
    val RandomizeY: Boolean = true,
    val RandomizeOP: Boolean = false,
    val RandomizeAns: Boolean = false,
    val RandomizeTargetA: Boolean = false,
    val TargetAType: AssessmentType = AssessmentType.RANDOM,
    val OverrideX: MathItemSource? = null,
    val OverrideY: MathItemSource? = null,
    val OverrideOP: MathItemSource? = null,
    val OverrideAns: MathItemSource? = null,
    val OverrideTargetA: MathItemSource? = null,
    val AllowTrivial: Boolean = true,
    val NumberRange: IntRange = 0..10,
    val NumberRangesByOperation: Map<String, IntRange> = emptyMap(),
    val XNumberItems: List<MathItemSource>? = null,
    val YNumberItems: List<MathItemSource>? = null,
    val AnswerItemsByOperation: Map<String, List<MathItemSource>> = emptyMap(),
    val TargetPairs: List<GeneratedTargetPair>? = null,
    val EvaluateAsTargetPercent: Boolean = false,
    val MaxGeneratedSourcePercent: Int? = null,
    val InteractiveSourcePercentCap: Int? = null,
    val InteractiveCoercionDelayMillis: Long = 1_000L
) {
    init {
        require(MaxGeneratedSourcePercent == null || MaxGeneratedSourcePercent >= 0) {
            "MaxGeneratedSourcePercent cannot be negative."
        }
        require(InteractiveSourcePercentCap == null || InteractiveSourcePercentCap >= 0) {
            "InteractiveSourcePercentCap cannot be negative."
        }
        require(InteractiveCoercionDelayMillis >= 0L) {
            "InteractiveCoercionDelayMillis cannot be negative."
        }
    }
}
data class GeneratedTargetPair(
    val TargetPercent: MathItemSource,
    val TargetNumber: MathItemSource
)
fun buildAnswerLibraries(
    numbers: List<MathItemSource>,
    allowTrivial: Boolean
): List<List<MathItemSource>> = OperationList.map { operation ->
    buildAnswerLibrary(numbers, operation.Value, allowTrivial)
}
fun buildAnswerLibrariesByOperation(
    numbersByOperation: Map<String, List<MathItemSource>>,
    fallbackNumbers: List<MathItemSource>,
    allowTrivial: Boolean
): List<List<MathItemSource>> = OperationList.map { operation ->
    val numbers = numbersByOperation[operation.Value] ?: fallbackNumbers
    buildAnswerLibrary(numbers, operation.Value, allowTrivial)
}
private fun buildAnswerLibrary(
    numbers: List<MathItemSource>,
    operation: String,
    allowTrivial: Boolean
): List<MathItemSource> {
    val values = numbers.flatMap { x ->
        numbers.mapNotNull { y ->
            val xValue = x.Value.toFloatOrNull()?.takeIf(Float::isFinite)
                ?: return@mapNotNull null
            val yValue = y.Value.toFloatOrNull()?.takeIf(Float::isFinite)
                ?: return@mapNotNull null
            if (!allowTrivial && MathEngine.IsTrivial(xValue, operation, yValue)) {
                return@mapNotNull null
            }
            MathEngine.Calculate(xValue, operation, yValue)
        }
    }.toSortedSet()
    return values.map { value ->
        val display = if (value % 1f == 0f) value.toInt().toString() else value.toString()
        MathItemSource(Display = display, Value = value.toString())
    }
}
fun buildDisplayAnswerLibraries(
    numbers: List<MathItemSource>,
    configuredLibraries: List<List<MathItemSource>>
): List<List<MathItemSource>> {
    val completeLibraries = buildAnswerLibraries(numbers, allowTrivial = true)
    return mergeDisplayAnswerLibraries(completeLibraries, configuredLibraries)
}
fun buildDisplayAnswerLibraries(
    numbersByOperation: Map<String, List<MathItemSource>>,
    fallbackNumbers: List<MathItemSource>,
    configuredLibraries: List<List<MathItemSource>>
): List<List<MathItemSource>> {
    val completeLibraries = buildAnswerLibrariesByOperation(
        numbersByOperation = numbersByOperation,
        fallbackNumbers = fallbackNumbers,
        allowTrivial = true
    )
    return mergeDisplayAnswerLibraries(completeLibraries, configuredLibraries)
}
private fun mergeDisplayAnswerLibraries(
    completeLibraries: List<List<MathItemSource>>,
    configuredLibraries: List<List<MathItemSource>>
): List<List<MathItemSource>> = configuredLibraries.mapIndexed { index, configuredLibrary ->
        val completeLibrary = completeLibraries.getOrElse(index) { emptyList() }
        val divisionError = if (OperationList.getOrNull(index)?.Value == "/") {
            listOf(MathItemSource(Display = "?", Value = "?"))
        } else {
            emptyList()
        }
        (divisionError + completeLibrary + configuredLibrary).distinctBy { it.Value }
    }
