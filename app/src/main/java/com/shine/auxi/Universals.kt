package com.shine.auxi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.shine.auxi.ui.theme.JustWrong
import kotlin.math.abs
import kotlin.math.roundToInt
object MathEngine{
    fun IsTrivial(v1: Float, op: String, v2: Float): Boolean {
        return when (op) {
            "+", "-" -> v1 == 0f || v2 == 0f
            "*", "×" -> v1 == 0f || v2 == 0f || v1 == 1f || v2 == 1f
            "/", "÷" -> v1 == 0f || v2 == 1f || v1 == v2
            else -> false
        }
    }
    fun Calculate(v1: Float, op: String, v2: Float): Float? {
        if ((op == "/" || op == "÷") && v2 == 0f) return null
        return when (op) {
            "+" -> v1 + v2
            "-" -> v1 - v2
            "*", "×" -> v1 * v2
            "/", "÷" -> (v1 / v2 * 100f).roundToInt() / 100f
            else -> null
        }
    }
    fun CoerceIndex(XVal: String, OpVal: String, YVal: String): Int {
        val V1 = XVal.toFloatOrNull() ?: return -1
        val V2 = YVal.toFloatOrNull() ?: return -1
        if ((OpVal == "/" || OpVal == "÷") && V2 == 0f) {
            return AnswerLookupMap["?"] ?: -1
        }
        val ActualValue = Calculate(V1, OpVal, V2) ?: return -1
        val TargetDisplay = if (ActualValue % 1f == 0f) {
            ActualValue.toInt().toString()
        } else {
            ActualValue.toString()
        }
        return AnswerLookupMap[TargetDisplay] ?: -1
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
interface AuxiTheme {
    val Name: String
    @Composable
    fun DrawBackground(
        state: VisualState,
        modifier: Modifier
    )
}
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
    fun Clear() {
        UsedCombinations.clear()
    }
}
data class ProblemSeed(
    val XItem: MathItemSource,
    val OPItem: MathItemSource,
    val YItem: MathItemSource,
    val AnsItem: MathItemSource
)
data class ProblemGenerationConfig(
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
        Config: ProblemGenerationConfig = ProblemGenerationConfig(),
        AvailableNumbers: List<MathItemSource> = NumberList,
        AvailableOperations: List<MathItemSource> = OperationList,
        AvailableAnswers: List<MathItemSource> = AnswerLibrary,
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
            FinalX =
                if (Config.RandomizeX) AvailableNumbers.random()
                else (Config.OverrideX ?: AvailableNumbers[0])
            FinalY =
                if (Config.RandomizeY) AvailableNumbers.random()
                else (Config.OverrideY ?: AvailableNumbers[0])
            FinalOP =
                if (Config.RandomizeOP) AvailableOperations.random()
                else (Config.OverrideOP ?: OperationList[0])
            FinalAns =
                if (Config.RandomizeAns) AvailableAnswers.random()
                else (Config.OverrideAns ?: AnswerLibrary[0])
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
val AnswerLibrary: List<MathItemSource> by lazy {
    val MErr = MathItemSource (Display = "?", Value = "?", TextColor = JustWrong)
    val Results = mutableSetOf<Float>()
    for (x in 0..10) {
        for (y in 0..10) {
            Results.add((x + y).toFloat())
            Results.add((x - y).toFloat())
            Results.add((x * y).toFloat())
            if (y != 0) {
                val RawDiv = x.toFloat() / y.toFloat()
                val RoundedDiv = (RawDiv * 100f).roundToInt() / 100f
                Results.add(RoundedDiv)
            }
        }
    }
    val GenList = Results.sorted().map { Value ->
        val DisplayText = if (Value % 1f == 0f) {
            Value.toInt().toString()
        } else {
            Value.toString()
        }
        MathItemSource(
            Display = DisplayText,
            Value = Value.toString()
        )
    }
    listOf(MErr) + GenList
}
val AnswerLookupMap: Map<String, Int> by lazy {
    AnswerLibrary.mapIndexed { index, item -> item.Display to index }.toMap()
}