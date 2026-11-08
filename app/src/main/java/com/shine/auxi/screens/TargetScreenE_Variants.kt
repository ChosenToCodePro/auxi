package com.shine.auxi.screens
import com.shine.auxi.AssessmentType
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ProbGenConf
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
        AllowTrivial = false
    )
}
internal fun targetScreenEVariantConfig(
    TargetAnswerOperation: AssessmentType
): ProbGenConf = TargetScreenEVariantConfigurations.getValue(TargetAnswerOperation)
val TargetScreenEVariantFactories: List<() -> PagesProfiles> = listOf(
    { TargetScreenE(targetAnswerOperation = AssessmentType.ADDITION) },
    { TargetScreenE(targetAnswerOperation = AssessmentType.SUBTRACTION) },
    { TargetScreenE(targetAnswerOperation = AssessmentType.MULTIPLICATION) },
    { TargetScreenE(targetAnswerOperation = AssessmentType.DIVISION) }
)