package com.shine.auxi.algorithms
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shine.auxi.AssessmentHistory
import com.shine.auxi.AssessmentType
import com.shine.auxi.MathEngine
import com.shine.auxi.MathItemSource
import com.shine.auxi.NumberList
import com.shine.auxi.OperationLibraries
import com.shine.auxi.OperationList
import com.shine.auxi.PagesProfiles
import com.shine.auxi.ProbGenConf
import com.shine.auxi.buildAnswerLibraries
import com.shine.auxi.buildAnswerLibrariesByOperation
import com.shine.auxi.screens.MathBlockState

data class ProblemSeed(
    val XItem: MathItemSource,
    val OPItem: MathItemSource,
    val YItem: MathItemSource,
    val AnsItem: MathItemSource,
    val TargetAItem: MathItemSource
)
data class DeckEntry(
    val id: Long,
    val profile: PagesProfiles,
    val assessment: PreparedAssessment?
)
class AssessmentSession(
    prepared: PreparedAssessment
) {
    val id: String = java.util.UUID.randomUUID().toString()
    val pageStates: List<List<MathBlockState>> =
        prepared.problems.map { page ->
            page.map { seed ->
                MathBlockState(
                    iX = seed.XItem,
                    iY = seed.YItem,
                    iOP = seed.OPItem,
                    iAns = seed.AnsItem,
                    iTargetA = seed.TargetAItem
                )
            }
        }
    var currentPage by mutableIntStateOf(0)
    var isCompleted by mutableStateOf(false)
    var scoreAwarded by mutableStateOf(false)
}
object ProblemGenerator {
    fun GenerateProblem(
        Config: ProbGenConf = ProbGenConf(),
        AvailableNumbers: List<MathItemSource> = NumberList,
        AvailableNumbersByOperation: Map<String, List<MathItemSource>> = emptyMap(),
        AvailableOperations: List<MathItemSource> = OperationList,
        AvailableAnswerLibraries: List<List<MathItemSource>> = OperationLibraries,
        History: AssessmentHistory? = null,
        MaxAttempts: Int = 500
    ): ProblemSeed {
        require(MaxAttempts > 0) { "MaxAttempts must be positive." }
        require(AvailableNumbers.isNotEmpty()) { "AvailableNumbers must not be empty." }
        require(AvailableOperations.isNotEmpty()) { "AvailableOperations must not be empty." }

        for (attempt in 0 until MaxAttempts) {
            val FinalOP = if (Config.RandomizeOP) AvailableOperations.random()
            else (Config.OverrideOP ?: AvailableOperations[0])
            val IsDivision = FinalOP.Value == "/" || FinalOP.Value == "÷"
            val OperationNumbers = AvailableNumbersByOperation[FinalOP.Value]
                ?.takeIf { it.isNotEmpty() }
                ?: AvailableNumbers
            if (OperationNumbers.isEmpty()) {
                throw IllegalArgumentException("No input numbers are available for ${FinalOP.Value}.")
            }
            val FinalX = if (Config.RandomizeX) OperationNumbers.random()
            else (Config.OverrideX ?: OperationNumbers[0])
            val YChoices = if (!Config.AllowTrivial && IsDivision) {
                OperationNumbers.filter { (it.Value.toFloatOrNull() ?: 0f) != 0f }
            } else {
                OperationNumbers
            }
            if (
                !Config.AllowTrivial && IsDivision && !Config.RandomizeY &&
                ((Config.OverrideY ?: OperationNumbers[0]).Value.toFloatOrNull() ?: 0f) == 0f
            ) {
                throw IllegalArgumentException(
                    "Division with AllowTrivial=false cannot use a fixed zero divisor."
                )
            }
            if (Config.RandomizeY && YChoices.isEmpty()) {
                throw IllegalArgumentException(
                    "Division with AllowTrivial=false requires a non-zero divisor choice."
                )
            }
            val FinalY = if (Config.RandomizeY) YChoices.random()
            else (Config.OverrideY ?: OperationNumbers[0])
            val OpIndex = MathEngine.CoerceHorizontalIndex(FinalOP.Value).coerceAtLeast(0)
            val CurrentOpAnswers = AvailableAnswerLibraries.getOrElse(OpIndex) {
                AvailableAnswerLibraries.firstOrNull() ?: emptyList()
            }
            val FinalAns = if (Config.RandomizeAns) {
                CurrentOpAnswers.randomOrNull()
                    ?: Config.OverrideAns
                    ?: MathItemSource("0", "0")
            } else {
                Config.OverrideAns ?: CurrentOpAnswers.firstOrNull() ?: MathItemSource("0", "0")
            }
            val FloatX = FinalX.Value.toFloatOrNull() ?: 0f
            val FloatY = FinalY.Value.toFloatOrNull() ?: 0f
            val SourceCoercedAnswer = MathEngine.Calculate(FloatX, FinalOP.Value, FloatY)
            val SourceAnswerValues = listOfNotNull(
                FinalAns.Value.toFloatOrNull(),
                SourceCoercedAnswer
            ).toSet()
            val TargetAOpIndex = when (Config.TargetAType) {
                AssessmentType.ADDITION -> 0
                AssessmentType.SUBTRACTION -> 1
                AssessmentType.MULTIPLICATION -> 2
                AssessmentType.DIVISION -> 3
                AssessmentType.RANDOM -> OpIndex
            }
            val TargetAAnswers = AvailableAnswerLibraries.getOrNull(TargetAOpIndex)
                ?.takeIf { it.isNotEmpty() }
                ?: CurrentOpAnswers
            val RandomTargetAChoices = TargetAAnswers
                .distinctBy { it.Value }
                .filterNot { TargetValue ->
                    val NumericValue = TargetValue.Value.toFloatOrNull()
                    NumericValue != null && NumericValue in SourceAnswerValues
                }
            val FinalTargetA = when {
                Config.OverrideTargetA != null -> Config.OverrideTargetA
                Config.RandomizeTargetA -> RandomTargetAChoices.randomOrNull() ?: continue
                else -> FinalAns
            }
            val IsTrivial = MathEngine.IsTrivial(FloatX, FinalOP.Value, FloatY)
            if (!Config.AllowTrivial && IsTrivial) continue
            val IsDuplicate = History?.AlreadyUsed(FinalX.Value, FinalOP.Value, FinalY.Value) ?: false
            if (IsDuplicate) continue
            History?.Record(FinalX.Value, FinalOP.Value, FinalY.Value)
            return ProblemSeed(
                XItem = FinalX,
                YItem = FinalY,
                OPItem = FinalOP,
                AnsItem = FinalAns,
                TargetAItem = FinalTargetA
            )
        }
        throw IllegalStateException(
            "Unable to generate a valid, unused problem after $MaxAttempts attempts."
        )
    }
}
data class PreparedAssessment(
    val id: Long,
    val type: AssessmentType,
    val problems: List<List<ProblemSeed>>,
    val numberItems: List<MathItemSource> = NumberList,
    val answerLibraries: List<List<MathItemSource>> = OperationLibraries,
    val numberItemsByOperation: Map<String, List<MathItemSource>> = emptyMap()
)
object AssessmentPreparer {
    fun Prepare(
        id: Long,
        type: AssessmentType,
        config: ProbGenConf,
        pageCount: Int = 3,
        blocksPerPage: Int = 3
    ): PreparedAssessment {
        val history = AssessmentHistory()
        val numbersByOperation = config.NumberRangesByOperation.mapValues { (_, range) ->
            range.map { value ->
                MathItemSource(Display = value.toString(), Value = value.toString())
            }
        }
        val availableNumbers = (
            config.NumberRange.asSequence() +
                config.NumberRangesByOperation.values.asSequence().flatMap { it.asSequence() }
            ).distinct().sorted().map { value ->
                MathItemSource(Display = value.toString(), Value = value.toString())
            }.toList()
        val availableAnswerLibraries = if (numbersByOperation.isEmpty()) {
            buildAnswerLibraries(numbers = availableNumbers, allowTrivial = config.AllowTrivial)
        } else {
            buildAnswerLibrariesByOperation(
                numbersByOperation = numbersByOperation,
                fallbackNumbers = availableNumbers,
                allowTrivial = config.AllowTrivial
            )
        }
        val problems = List(pageCount) {
            List(blocksPerPage) {
                ProblemGenerator.GenerateProblem(
                    Config = config,
                    AvailableNumbers = availableNumbers,
                    AvailableNumbersByOperation = numbersByOperation,
                    AvailableAnswerLibraries = availableAnswerLibraries,
                    History = history
                )
            }
        }
        return PreparedAssessment(
            id = id,
            type = type,
            problems = problems,
            numberItems = availableNumbers,
            answerLibraries = availableAnswerLibraries,
            numberItemsByOperation = numbersByOperation
        )
    }
}
