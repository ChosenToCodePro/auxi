package com.shine.auxi.screens
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.AdditionInputRange
import com.shine.auxi.AssessmentGrade
import com.shine.auxi.AssessmentType
import com.shine.auxi.DivisionInputRange
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.GeneratedTargetPair
import com.shine.auxi.GradeLevel
import com.shine.auxi.MathItemSource
import com.shine.auxi.MultiplicationInputRange
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ProbGenConf
import com.shine.auxi.ScreenRarity
import com.shine.auxi.SubtractionInputRange
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.PreparedAssessment
import com.shine.auxi.vertarc.DifficultyChip
import java.util.Locale
import kotlin.math.roundToInt

private val TargetPercentXItems = (0..50).map { value ->
    MathItemSource(Display = value.toString(), Value = value.toString())
}
private val TargetPercentYItems = (0..50).map { value ->
    MathItemSource(Display = value.toString(), Value = value.toString())
}
private val TargetPercentAnswerLibrary = (0..300).map { percent ->
    val decimalResult = percent / 100f
    MathItemSource(
        Display = "${percent}%",
        Value = "%.2f".format(Locale.ROOT, decimalResult)
    )
}
private val TargetPercentTargetPairs = (1..50).flatMap { denominator ->
    (0..denominator).map { numerator ->
        val percent = (numerator.toFloat() / denominator * 100f).roundToInt()
        GeneratedTargetPair(
            TargetPercent = MathItemSource(
                Display = "${percent}%",
                Value = "%.2f".format(Locale.ROOT, percent / 100f)
            ),
            TargetNumber = MathItemSource(
                Display = denominator.toString(),
                Value = denominator.toString()
            )
        )
    }
}.distinctBy { "${it.TargetPercent.Value}:${it.TargetNumber.Value}" }
private val TargetPercentConfiguration = ProbGenConf(
    RandomizeX = true,
    RandomizeY = true,
    RandomizeOP = false,
    RandomizeAns = true,
    RandomizeTargetA = false,
    TargetAType = AssessmentType.DIVISION,
    OverrideOP = MathItemSource(Display = "÷", Value = "/"),
    AllowTrivial = false,
    NumberRange = 0..50,
    XNumberItems = TargetPercentXItems,
    YNumberItems = TargetPercentYItems,
    AnswerItemsByOperation = mapOf("/" to TargetPercentAnswerLibrary),
    TargetPairs = TargetPercentTargetPairs,
    EvaluateAsTargetPercent = true,
    MaxGeneratedSourcePercent = 100,
    InteractiveSourcePercentCap = 300,
    InteractiveCoercionDelayMillis = 1_000L
)
private val TargetScreenEVariantConfigurations = listOf(
    AssessmentType.ADDITION,
    AssessmentType.SUBTRACTION,
    AssessmentType.MULTIPLICATION,
    AssessmentType.DIVISION
).associateWith { TargetAnswerOperation ->
    ProbGenConf(
        RandomizeX = true,
        RandomizeY = true,
        RandomizeOP = true,
        RandomizeAns = false,
        RandomizeTargetA = true,
        TargetAType = TargetAnswerOperation,
        OverrideTargetA = null,
        AllowTrivial = false,
        NumberRange = 0..10,
        NumberRangesByOperation = mapOf(
            "+" to AdditionInputRange,
            "-" to SubtractionInputRange,
            "*" to MultiplicationInputRange,
            "/" to DivisionInputRange
        )
    )
}
internal fun targetScreenEVariantConfig(
    TargetAnswerOperation: AssessmentType
): ProbGenConf = TargetScreenEVariantConfigurations.getValue(TargetAnswerOperation)

data class TargetScreenE(
    val targetAnswerOperation: AssessmentType,
    val targetGrade: GradeLevel,
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random(),
    val targetTitle: String = "Target Number:",
    val targetSubtitle: ((MathBlockState) -> String)? = null,
    val targetDescription: ((MathBlockState) -> String)? = null,
    val targetConfig: ProbGenConf? = null,
    val operatorInputEnabled: Boolean = true,
    val targetAnswerTextSize: TextUnit = MathEntityTextSize
) : PagesProfiles(
    rarity = ScreenRarity.COMMON,
    displayShape = displayShape,
    assessmentType = AssessmentType.RANDOM,
    assessmentConfig = targetConfig ?: targetScreenEVariantConfig(targetAnswerOperation),
    grade = AssessmentGrade(targetGrade)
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
            GradeContent = { state, interactionKey ->
                DifficultyChip(state, useDayNightTextColor = true)
            },
            BlockState = blockState,
            NumberItems = assessment.numberItems,
            NumberItemsByOperation = assessment.numberItemsByOperation,
            AnswerLibraries = assessment.answerLibraries,
            Config = requireNotNull(assessmentConfig),
            Title = targetTitle,
            Subtitle = targetSubtitle,
            OPScrolling = operatorInputEnabled,
            TargetDescription = targetDescription,
            TargetAnswerTextSize = targetAnswerTextSize
        )
    }
}

fun TargetPercent(): TargetScreenE = TargetScreenE(
    targetAnswerOperation = AssessmentType.DIVISION,
    targetGrade = GradeLevel.FIFTH,
    targetTitle = "Target Percent",
    targetSubtitle = { "Total decimal answer is multiplied to 100%" },
    targetDescription = { block ->
        "${block.TargetValue.Display} of ${block.TargetSecondaryValue?.Display ?: ""}"
    },
    targetConfig = TargetPercentConfiguration,
    operatorInputEnabled = false,
    targetAnswerTextSize = 36.sp
)

val TargetScreenEVariantFactories: List<() -> PagesProfiles> = listOf(
    {
        TargetScreenE(
            targetAnswerOperation = AssessmentType.ADDITION,
            targetGrade = GradeLevel.SIXTH
        )
    },
    {
        TargetScreenE(
            targetAnswerOperation = AssessmentType.SUBTRACTION,
            targetGrade = GradeLevel.SIXTH
        )
    },
    {
        TargetScreenE(
            targetAnswerOperation = AssessmentType.MULTIPLICATION,
            targetGrade = GradeLevel.SIXTH
        )
    },
    {
        TargetScreenE(
            targetAnswerOperation = AssessmentType.DIVISION,
            targetGrade = GradeLevel.SIXTH
        )
    },
    { TargetPercent() },
    { TargetExponent() }
)
