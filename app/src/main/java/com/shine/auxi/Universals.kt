package com.shine.auxi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlin.math.abs
import kotlin.math.roundToInt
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

            if ((op == "/" || op == "÷") && V2 == 0f) return MATHERR

            val Actual = when (op) {
                "+" -> V1 + V2
                "-" -> V1 - V2
                "*", "×" -> V1 * V2
                "/", "÷" -> (V1 / V2 * 100f).roundToInt() / 100f
                else -> return INVALID
            }
            val Diff = abs(Actual - Ans)
            val isCorrect = Diff < 0.01f

            if (!isCorrect){
                return if (Diff <= 2.0f) PERCH else INVALID
            }

            val isTrivial = when (op) {
                "+", "-" -> V1 == 0f || V2 == 0f
                "*", "×" -> V1 == 0f || V2 == 0f || V1 == 1f || V2 == 1f
                "/", "÷" -> V1 == 0f || V2 == 1f || V1 == V2
                else -> false
            }
            return if (isTrivial) TRIVIAL else VALID
        }
    }
}
enum class BlockRole{
    NUMBER, OPERATION, ANSWER, PRIMARYFOREGROUND, SECONDARYBACK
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
data class MathItemSource(
    val Display : String,
    val Value  :String,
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
    val MErr = MathItemSource (Display = "?", Value = "?")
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