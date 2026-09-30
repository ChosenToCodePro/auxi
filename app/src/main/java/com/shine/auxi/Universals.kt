package com.shine.auxi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Interpolatable.Companion.lerp
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.shine.auxi.screens.AddAssesment
import com.shine.auxi.screens.GridPuzzleScreenPreview
import com.shine.auxi.ui.theme.JustWrong
import kotlin.math.abs
import kotlin.math.roundToInt

/* MATHEMATICAL CONFIGURATIONS */
data class AnswerPosition(
    val HorizontalIndex: Int,
    val VerticalIndex: Int
)
object MathEngine {
    fun IsTrivial(V1: Float, OpVal: String, V2: Float): Boolean {
        return when (OpVal) {
            "+", "-" -> V1 == 0f || V2 == 0f
            "*", "×" -> V1 == 0f || V2 == 0f || V1 == 1f || V2 == 1f
            "/", "÷" -> V1 == 0f || V2 == 1f || V1 == V2
            else -> false
        }
    }
    fun Calculate(V1: Float, OpVal: String, V2: Float): Float? {
        if ((OpVal == "/" || OpVal == "÷") && V2 == 0f) return null
        return when (OpVal) {
            "+" -> V1 + V2
            "-" -> V1 - V2
            "*", "×" -> V1 * V2
            "/", "÷" -> (V1 / V2 * 100f).roundToInt() / 100f
            else -> null
        }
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
        HorizIdx: Int = CoerceHorizontalIndex(OpVal)
    ): Int {
        if (HorizIdx == -1) return -1
        val V1 = XVal.toFloatOrNull() ?: return -1
        val V2 = YVal.toFloatOrNull() ?: return -1

        val TargetMap = OperationLookupMaps[HorizIdx]

        if ((OpVal == "/" || OpVal == "÷") && V2 == 0f) {
            return TargetMap["?"] ?: -1
        }
        val ActualValue = Calculate(V1, OpVal, V2) ?: return -1
        val TargetDisplay = if (ActualValue % 1f == 0f) {
            ActualValue.toInt().toString()
        } else {
            ActualValue.toString()
        }
        return TargetMap[TargetDisplay] ?: -1
    }
    fun CoercePosition(XVal: String, OpVal: String, YVal: String): AnswerPosition {
        val HorizIdx = CoerceHorizontalIndex(OpVal)
        val VertIdx = CoerceVerticalIndex(XVal, OpVal, YVal, HorizIdx)
        return AnswerPosition(
            HorizontalIndex = HorizIdx,
            VerticalIndex = VertIdx
        )
    }
}
enum class Anstate {
    VALID, INVALID, PERCH, TRIVIAL, MATHERR;
    companion object {
        fun Evaluate(
            x: String,
            op: String,
            y: String,
            ans: String
        ): Anstate {
            val V1 = x.toFloatOrNull() ?: return INVALID
            val V2 = y.toFloatOrNull() ?: return INVALID
            val Ans = ans.toFloatOrNull() ?: return INVALID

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
    }
}
enum class BlockRole{
    NUMBER, NLOCKED, OPLOCKED, OPERATION, ANSWER, PRIMARYFOREGROUND, SECONDARYBACK
}
data class VisualState(
    val Role: BlockRole,
    val ActiveIndex: Int,
    val NumberState: Anstate = Anstate.INVALID,
    val Spinning: Boolean = false
)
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
    val Results = (0..10).flatMap { x -> (0..10).map { y -> (x + y).toFloat() } }.toSortedSet()
    Results.map { Value ->
        val DisplayText = if (Value % 1f == 0f) Value.toInt().toString() else Value.toString()
        MathItemSource(Display = DisplayText, Value = Value.toString())
    }
}
val SubtractionLibrary: List<MathItemSource> by lazy {
    val Results = (0..10).flatMap { x -> (0..10).map { y -> (x - y).toFloat() } }.toSortedSet()
    Results.map { Value ->
        val DisplayText = if (Value % 1f == 0f) Value.toInt().toString() else Value.toString()
        MathItemSource(Display = DisplayText, Value = Value.toString())
    }
}
val MultiplicationLibrary: List<MathItemSource> by lazy {
    val Results = (0..10).flatMap { x -> (0..10).map { y -> (x * y).toFloat() } }.toSortedSet()
    Results.map { Value ->
        val DisplayText = if (Value % 1f == 0f) Value.toInt().toString() else Value.toString()
        MathItemSource(Display = DisplayText, Value = Value.toString())
    }
}
val DivisionLibrary: List<MathItemSource> by lazy {
    val MErr = MathItemSource(Display = "?", Value = "?", TextColor = JustWrong)
    val Results = mutableSetOf<Float>()
    for (x in 0..10) {
        for (y in 1..10) {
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
val OperationLookupMaps: List<Map<String, Int>> by lazy {
    OperationLibraries.map { Lib ->
        Lib.mapIndexed { Index, Item -> Item.Display to Index }.toMap()
    }
}
@Composable
fun LoadIndicator(
    deck: List<PagesProfiles>,
    modifier: Modifier = Modifier,
    onAnimationComplete: (() -> Unit)? = null
) {
    val defaultCircle = remember { RoundedPolygon.circle() }
    val customEasing = remember { CubicBezierEasing(0.20f, 0.5f, 0f, 1f) }
    val shapes = remember(deck) {
        if (deck.isEmpty()) listOf(defaultCircle) else deck.map { it.displayShape }
    }
    val colors = remember(deck) {
        if (deck.isEmpty()) listOf(Color.Gray) else deck.map { it.rarity.color }
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    val stepAnimatable = remember { Animatable(0f) }

    LaunchedEffect(deck) {
        if (shapes.size > 1) {
            for (i in 0 until shapes.size - 1) {
                currentIndex = i
                stepAnimatable.snapTo(0f)
                stepAnimatable.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 450)
                )
            }
            onAnimationComplete?.invoke()
        } else {
            onAnimationComplete?.invoke()
        }
    }
    val currentShape = if (currentIndex == 0 && stepAnimatable.value == 0f) defaultCircle else shapes[currentIndex]
    val nextShape = shapes[(currentIndex + 1).coerceAtMost(shapes.size - 1)]

    val activeMorph = remember(currentShape, nextShape) { Morph(currentShape, nextShape) }
    val easedProgress = customEasing.transform(stepAnimatable.value)

    val currentColor = colors[currentIndex]
    val nextColor = colors[(currentIndex + 1).coerceAtMost(colors.size - 1)]
    val animatedColor = lerp(currentColor, nextColor, easedProgress)
    Box(
        modifier = modifier
            .size(100.dp)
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
}
interface AuxiTheme {
    val Name: String
    @Composable
    fun DrawBackground(
        state: VisualState,
        modifier: Modifier
    )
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
sealed class PagesProfiles(
    val rarity: ScreenRarity,
    open val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
) {
    @Composable
    abstract fun Content(onEarnPoints: (Float) -> Unit)
    data class AdditionAssessment(
        override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
    ) : PagesProfiles(ScreenRarity.COMMON, displayShape) {
        @Composable
        override fun Content(onEarnPoints: (Float) -> Unit) {
            AddAssesment(OnAssessmentCompleted = { score, _ -> onEarnPoints(score) })
        }
    }
    data class SubtractionAssessment(
        override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
    ) : PagesProfiles(ScreenRarity.RARE, displayShape) {
        @Composable
        override fun Content(onEarnPoints: (Float) -> Unit) {
            // SubtractionAssesment(OnAssessmentCompleted = { score, _ -> onEarnPoints(score) })
        }
    }

    // 3. Grid Puzzle
    data class GridPuzzle(
        override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
    ) : PagesProfiles(ScreenRarity.EPIC, displayShape) {
        @Composable
        override fun Content(onEarnPoints: (Float) -> Unit) {
            GridPuzzleScreenPreview()
        }
    }
    companion object {
        val COMMON_POOL: List<() -> PagesProfiles> = listOf { AdditionAssessment() }
        val RARE_POOL: List<() -> PagesProfiles> = listOf { SubtractionAssessment() }
        val EPIC_POOL: List<() -> PagesProfiles> = listOf { GridPuzzle() }
    }
}
enum class ScreenRarity { COMMON, RARE, EPIC }
val ScreenRarity.color: Color
    get() = when (this) {
        ScreenRarity.COMMON -> Color(0xFF81D4FA)
        ScreenRarity.RARE -> Color(0xFFB388FF)
        ScreenRarity.EPIC -> Color(0xFFFFD54F) 
    }
/* SCREEN LOGIC SENTINELS */
class AssessmentHistory{
    private val UsedCombinations = mutableSetOf<String>()
    fun AlreadyUsed(XValue: String, OPValue: String, YValue: String): Boolean {
        val Key = "$XValue$OPValue$YValue"
        return Key in UsedCombinations
    }
    fun Record (XValue: String, OPValue: String, YValue: String) {
        val Key = "$XValue$OPValue$YValue"
        UsedCombinations.add(Key)
    }
}
data class ProblemSeed(
    val XItem: MathItemSource,
    val OPItem: MathItemSource,
    val YItem: MathItemSource,
    val AnsItem: MathItemSource
)
data class ProbGenConf(
    val RandomizeX: Boolean = true,
    val RandomizeY: Boolean = true,
    val RandomizeOP: Boolean = false,
    val RandomizeAns: Boolean = false,
    val OverrideX: MathItemSource? = null,
    val OverrideY: MathItemSource? = null,
    val OverrideOP: MathItemSource? = null,
    val OverrideAns: MathItemSource? = null,
    val AllowTrivial: Boolean = true
)
object ProblemGenerator {
    fun GenerateProblem(
        Config: ProbGenConf = ProbGenConf(),
        AvailableNumbers: List<MathItemSource> = NumberList,
        AvailableOperations: List<MathItemSource> = OperationList,
        AvailableAnswerLibraries: List<List<MathItemSource>> = OperationLibraries,
        History: AssessmentHistory? = null,
        MaxAttempts: Int = 200
    ): ProblemSeed {
        var FinalX: MathItemSource
        var FinalY: MathItemSource
        var FinalOP: MathItemSource
        var FinalAns: MathItemSource
        var Attempts = 0

        do {
            Attempts++

            // 1. Pick X, Y, and OP first
            FinalX = if (Config.RandomizeX) AvailableNumbers.random()
            else (Config.OverrideX ?: AvailableNumbers[0])

            FinalY = if (Config.RandomizeY) AvailableNumbers.random()
            else (Config.OverrideY ?: AvailableNumbers[0])

            FinalOP = if (Config.RandomizeOP) AvailableOperations.random()
            else (Config.OverrideOP ?: AvailableOperations[0])

            // 2. Determine the matching answer library for FinalOP
            val OpIndex = MathEngine.CoerceHorizontalIndex(FinalOP.Value).coerceAtLeast(0)
            val CurrentOpAnswers = AvailableAnswerLibraries.getOrElse(OpIndex) {
                AvailableAnswerLibraries.firstOrNull() ?: emptyList()
            }
            FinalAns = if (Config.RandomizeAns) {
                CurrentOpAnswers.random()
            } else {
                Config.OverrideAns ?: CurrentOpAnswers.firstOrNull() ?: MathItemSource("0", "0")
            }
            val FloatX = FinalX.Value.toFloatOrNull() ?: 0f
            val FloatY = FinalY.Value.toFloatOrNull() ?: 0f
            val IsTrivial = MathEngine.IsTrivial(FloatX, FinalOP.Value, FloatY)
            if (!Config.AllowTrivial && IsTrivial) continue

            val IsDuplicate = History?.AlreadyUsed(FinalX.Value, FinalOP.Value, FinalY.Value) ?: false
            if (IsDuplicate) continue

            break
        } while (Attempts < MaxAttempts)

        History?.Record(FinalX.Value, FinalOP.Value, FinalY.Value)

        return ProblemSeed(
            XItem = FinalX,
            YItem = FinalY,
            OPItem = FinalOP,
            AnsItem = FinalAns
        )
    }
}
class GachaManager {
    var totalPoints by mutableFloatStateOf(0f)
        private set
    var totalPulls by mutableIntStateOf(0)
        private set
    var rarePityCounter by mutableIntStateOf(0)
        private set
    var epicPityCounter by mutableIntStateOf(0)
        private set
    var activeDeck by mutableStateOf(generateInitialDeck())
        private set
    fun addPoints(amount: Float) {
        totalPoints += amount
    }
    val currentRareRate: Float
        get() {
            val baseRate = 0.08f
            val bonusRate = (totalPulls / 500f) * 0.02f
            return (baseRate + bonusRate).coerceAtMost(0.30f)
        }
    val currentEpicRate: Float
        get() {
            val baseRate = 0.01f
            val bonusRate = (totalPulls / 1000f) * 0.01f
            return (baseRate + bonusRate).coerceAtMost(0.10f)
        }
    fun executePull(): Boolean {
        activeDeck = List(10) { drawSingleScreen() }
        return true
    }
    private fun drawSingleScreen(): PagesProfiles {
        if (totalPoints <= 0f) {
            return PagesProfiles.COMMON_POOL.random()()
        }
        totalPoints = (totalPoints - 1f).coerceAtLeast(0f)
        totalPulls += 1
        val roll = (1..10000).random() / 10000f
        val isEpicHardPity = epicPityCounter >= 49
        val isRareHardPity = rarePityCounter >= 9
        val pageFactory = when {
            isEpicHardPity || roll <= currentEpicRate -> {
                epicPityCounter = 0
                rarePityCounter++
                PagesProfiles.EPIC_POOL.random()
            }
            isRareHardPity || roll <= (currentEpicRate + currentRareRate) -> {
                rarePityCounter = 0
                epicPityCounter++
                PagesProfiles.RARE_POOL.random()
            }
            else -> {
                rarePityCounter++
                epicPityCounter++
                PagesProfiles.COMMON_POOL.random()
            }
        }
        return pageFactory()
    }
    private fun generateInitialDeck(): List<PagesProfiles> {
        return List(10) { PagesProfiles.COMMON_POOL.random()() }
    }
}