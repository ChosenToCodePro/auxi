package com.shine.auxi.screens
import androidx.compose.runtime.Composable
import androidx.graphics.shapes.RoundedPolygon
import com.shine.auxi.AssessmentDifficulty
import com.shine.auxi.AssessmentType
import com.shine.auxi.AdditionInputRange
import com.shine.auxi.DivisionInputRange
import com.shine.auxi.MultiplicationInputRange
import com.shine.auxi.SubtractionInputRange
import com.shine.auxi.DifficultyLevel
import com.shine.auxi.GACHA_SHAPE_POOL
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ProbGenConf
import com.shine.auxi.ScreenRarity
import com.shine.auxi.algorithms.AssessmentSession
import com.shine.auxi.algorithms.PreparedAssessment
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
        NumberRange = 1..10,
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
    val targetDifficulty: DifficultyLevel,
    override val displayShape: RoundedPolygon = GACHA_SHAPE_POOL.random()
) : PagesProfiles(
    rarity = ScreenRarity.COMMON,
    displayShape = displayShape,
    assessmentType = AssessmentType.RANDOM,
    assessmentConfig = targetScreenEVariantConfig(targetAnswerOperation),
    difficulty = AssessmentDifficulty(targetDifficulty)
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
            DifficultyContent = { DifficultyPill(AssessmentDifficulty(targetDifficulty)) },
            BlockState = blockState,
            NumberItems = assessment.numberItems,
            NumberItemsByOperation = assessment.numberItemsByOperation,
            AnswerLibraries = assessment.answerLibraries,
            Config = requireNotNull(assessmentConfig)
        )
    }
}

val TargetScreenEVariantFactories: List<() -> PagesProfiles> = listOf(
    {
        TargetScreenE(
            targetAnswerOperation = AssessmentType.ADDITION,
            targetDifficulty = DifficultyLevel.EASY
        )
    },
    {
        TargetScreenE(
            targetAnswerOperation = AssessmentType.SUBTRACTION,
            targetDifficulty = DifficultyLevel.EASY
        )
    },
    {
        TargetScreenE(
            targetAnswerOperation = AssessmentType.MULTIPLICATION,
            targetDifficulty = DifficultyLevel.EASY
        )
    },
    {
        TargetScreenE(
            targetAnswerOperation = AssessmentType.DIVISION,
            targetDifficulty = DifficultyLevel.DIFFICULT
        )
    }
)
