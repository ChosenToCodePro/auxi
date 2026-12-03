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
import java.math.BigInteger
import kotlin.random.Random

data class ProblemSeed(
    val XItem: MathItemSource,
    val OPItem: MathItemSource,
    val YItem: MathItemSource,
    val AnsItem: MathItemSource,
    val TargetAItem: MathItemSource,
    val TargetSecondaryItem: MathItemSource? = null,
    val EvaluateAsTargetPercent: Boolean = false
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
                    iTargetA = seed.TargetAItem,
                    iTargetB = seed.TargetSecondaryItem,
                    evaluateAsTargetPercent = seed.EvaluateAsTargetPercent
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
        require(Config.TargetPairs == null || Config.TargetPairs.isNotEmpty()) {
            "TargetPairs must be null or contain at least one pair."
        }

        for (attempt in 0 until MaxAttempts) {
            val FinalOP = if (Config.RandomizeOP) AvailableOperations.random()
            else (Config.OverrideOP ?: AvailableOperations[0])
            val OpIndex = MathEngine.CoerceHorizontalIndex(FinalOP.Value)
            require(OpIndex >= 0) { "Unsupported operation '${FinalOP.Value}'." }
            require(AvailableOperations.any { it.Value == FinalOP.Value }) {
                "Operation '${FinalOP.Value}' is not present in AvailableOperations."
            }
            val IsDivision = FinalOP.Value == "/" || FinalOP.Value == "÷"
            val OperationNumbers = AvailableNumbersByOperation[FinalOP.Value]
                ?.takeIf { it.isNotEmpty() }
                ?: AvailableNumbers
            if (OperationNumbers.isEmpty()) {
                throw IllegalArgumentException("No input numbers are available for ${FinalOP.Value}.")
            }
            val XChoices = Config.XNumberItems?.takeIf { it.isNotEmpty() } ?: OperationNumbers
            val BaseYChoices = Config.YNumberItems?.takeIf { it.isNotEmpty() } ?: OperationNumbers
            val YChoices = if (!Config.AllowTrivial && IsDivision) {
                BaseYChoices.filter { (it.Value.toFloatOrNull() ?: 0f) != 0f }
            } else {
                BaseYChoices
            }
            if (
                !Config.AllowTrivial && IsDivision && !Config.RandomizeY &&
                ((Config.OverrideY ?: BaseYChoices[0]).Value.toFloatOrNull() ?: 0f) == 0f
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
            val FinalX = if (Config.RandomizeX) XChoices.random()
            else (Config.OverrideX ?: XChoices[0])
            val FinalY = if (Config.RandomizeY) YChoices.random()
            else (Config.OverrideY ?: BaseYChoices[0])
            require(XChoices.any { it.Value == FinalX.Value }) {
                "X value '${FinalX.Value}' is not present in the selected input range."
            }
            require(YChoices.any { it.Value == FinalY.Value }) {
                "Y value '${FinalY.Value}' is not present in the selected input range."
            }
            val CurrentOpAnswers = AvailableAnswerLibraries.getOrNull(OpIndex)
                ?: throw IllegalArgumentException("No answer library is configured for '${FinalOP.Value}'.")
            if (CurrentOpAnswers.isEmpty()) {
                throw IllegalArgumentException("The answer library for '${FinalOP.Value}' is empty.")
            }
            val FinalAns = if (Config.RandomizeAns) {
                CurrentOpAnswers.randomOrNull()
                    ?: Config.OverrideAns
                    ?: throw IllegalArgumentException("No answer is available for '${FinalOP.Value}'.")
            } else {
                Config.OverrideAns ?: CurrentOpAnswers.first()
            }
            val finalAnswerValue = FinalAns.Value.toFloatOrNull()?.takeIf(Float::isFinite)
            require(CurrentOpAnswers.any { candidate ->
                candidate.Value == FinalAns.Value || candidate.Value.toFloatOrNull()
                    ?.takeIf(Float::isFinite)
                    ?.let { candidateValue ->
                        finalAnswerValue?.let { kotlin.math.abs(candidateValue - it) < 0.0001f }
                    } == true
            }) {
                "Answer '${FinalAns.Value}' is not present in the '${FinalOP.Value}' answer library."
            }
            val FloatX = FinalX.Value.toFloatOrNull()?.takeIf(Float::isFinite) ?: continue
            val FloatY = FinalY.Value.toFloatOrNull()?.takeIf(Float::isFinite) ?: continue
            val SourceCoercedAnswer = MathEngine.Calculate(FloatX, FinalOP.Value, FloatY)
            val isDivisionByZero = IsDivision && FloatY == 0f
            if (SourceCoercedAnswer == null) {
                if (!Config.AllowTrivial || !isDivisionByZero || CurrentOpAnswers.none { it.Value == "?" }) {
                    continue
                }
            } else if (CurrentOpAnswers.none { answer ->
                    answer.Value.toFloatOrNull()?.let { kotlin.math.abs(it - SourceCoercedAnswer) < 0.0001f } == true
                }
            ) continue
            val maxGeneratedPercent = Config.MaxGeneratedSourcePercent
            if (Config.EvaluateAsTargetPercent &&
                SourceCoercedAnswer != null && SourceCoercedAnswer * 100f !in 0f..100f
            ) continue
            if (maxGeneratedPercent != null) {
                val sourceAnswer = SourceCoercedAnswer ?: continue
                if (sourceAnswer * 100f > maxGeneratedPercent) continue
            }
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
            val generatedTargetPair = Config.TargetPairs?.randomOrNull()
            val FinalTargetA = when {
                Config.OverrideTargetA != null -> Config.OverrideTargetA
                Config.TargetPairs != null -> generatedTargetPair?.TargetPercent ?: continue
                Config.RandomizeTargetA -> RandomTargetAChoices.randomOrNull() ?: continue
                else -> FinalAns
            }
            val targetValue = FinalTargetA.Value.toFloatOrNull()?.takeIf(Float::isFinite)
                ?: throw IllegalArgumentException("Target '${FinalTargetA.Value}' must be finite and numeric.")
            if (Config.EvaluateAsTargetPercent) {
                require(targetValue * 100f in 0f..100f) {
                    "Target percent must be between 0% and 100%, got ${FinalTargetA.Display}."
                }
            }
            require(TargetAAnswers.any { candidate ->
                candidate.Value.toFloatOrNull()?.let { kotlin.math.abs(it - targetValue) < 0.0001f } == true
            }) {
                "Target '${FinalTargetA.Value}' is not present in the target answer library."
            }
            if (generatedTargetPair != null) {
                val targetNumber = generatedTargetPair.TargetNumber.Value.toFloatOrNull()
                    ?.takeIf(Float::isFinite)
                require(targetNumber != null) {
                    "Secondary target '${generatedTargetPair.TargetNumber.Value}' must be finite and numeric."
                }
                if (Config.EvaluateAsTargetPercent) {
                    require(IsDivision) { "Target percent problems require division." }
                    val requestedPercent = targetValue * 100f
                    val targetIsSolvable = XChoices.any xLoop@ { xItem ->
                        val x = xItem.Value.toFloatOrNull()?.takeIf(Float::isFinite)
                            ?: return@xLoop false
                        YChoices.any yLoop@ { yItem ->
                            val y = yItem.Value.toFloatOrNull()?.takeIf(Float::isFinite)
                                ?: return@yLoop false
                            if (kotlin.math.abs(y - targetNumber) >= 0.001f) return@yLoop false
                            val percent = MathEngine.Calculate(x, FinalOP.Value, y)?.times(100f)
                                ?: return@yLoop false
                            kotlin.math.abs(percent - requestedPercent) < 0.001f
                        }
                    }
                    require(targetIsSolvable) {
                        "Target ${generatedTargetPair.TargetPercent.Value} of ${generatedTargetPair.TargetNumber.Value} cannot be made from the configured inputs."
                    }
                }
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
                TargetAItem = FinalTargetA,
                TargetSecondaryItem = generatedTargetPair?.TargetNumber,
                EvaluateAsTargetPercent = Config.EvaluateAsTargetPercent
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

interface CustomAssessmentPreparation {
    fun prepareAssessment(id: Long): PreparedAssessment
}

fun exponentiationItem(baseValue: String, exponentValue: String): MathItemSource? {
    val base = baseValue.toIntOrNull()?.takeIf { it in 1..10 } ?: return null
    val exponent = exponentValue.toIntOrNull()?.takeIf { it in 0..10 } ?: return null
    val result = BigInteger.valueOf(base.toLong()).pow(exponent)
    val display = result.toString()
    return MathItemSource(Display = display, Value = display)
}

fun generateExponentiationProblem(
    history: AssessmentHistory? = null,
    random: Random = Random.Default,
    maxAttempts: Int = 500
): ProblemSeed {
    require(maxAttempts > 0) { "maxAttempts must be positive." }
    val exponentItems = (0..5).map { MathItemSource(it.toString(), it.toString()) }
    repeat(maxAttempts) {
        val base = random.nextInt(1, 6)
        val targetExponentItem = exponentItems.random(random)
        val initialExponentChoices = if (base == 1) exponentItems else {
            exponentItems.filter { it.Value != targetExponentItem.Value }
        }
        if (initialExponentChoices.isEmpty()) return@repeat
        val initialExponent = initialExponentChoices.random(random)
        if (history?.AlreadyUsed(base.toString(), "^", initialExponent.Value) == true) {
            return@repeat
        }
        val target = exponentiationItem(base.toString(), targetExponentItem.Value)
            ?: return@repeat
        val initialAnswer = exponentiationItem(base.toString(), initialExponent.Value)
            ?: return@repeat
        history?.Record(base.toString(), "^", initialExponent.Value)
        return ProblemSeed(
            XItem = MathItemSource(base.toString(), base.toString()),
            OPItem = MathItemSource("^", "^"),
            YItem = initialExponent,
            AnsItem = initialAnswer,
            TargetAItem = target
        )
    }
    throw IllegalStateException("Unable to generate a distinct exponentiation problem after $maxAttempts attempts.")
}

fun prepareExponentiationAssessment(
    id: Long,
    pageCount: Int = 1,
    blocksPerPage: Int = 1,
    random: Random = Random.Default
): PreparedAssessment {
    require(pageCount > 0 && blocksPerPage > 0)
    val history = AssessmentHistory()
    val problems = List(pageCount) {
        List(blocksPerPage) { generateExponentiationProblem(history, random) }
    }
    val inputItems = (1..5).map { MathItemSource(it.toString(), it.toString()) }
    return PreparedAssessment(
        id = id,
        type = AssessmentType.RANDOM,
        problems = problems,
        numberItems = inputItems
    )
}

/** Generates a solvable average/count target from the 1–10 toggle pool. */
fun generateAverageToggleProblem(
    previousTargetKey: String? = null,
    random: Random = Random.Default
): ProblemSeed {
    val candidates = com.shine.auxi.AverageToggleTargetPairs
        .filterNot { "${it.TargetPercent.Value}:${it.TargetNumber.Value}" == previousTargetKey }
        .ifEmpty { com.shine.auxi.AverageToggleTargetPairs }
    val target = candidates.random(random)
    return ProblemSeed(
        XItem = MathItemSource(Display = "0", Value = "0"),
        OPItem = MathItemSource(Display = "÷", Value = "/"),
        YItem = MathItemSource(Display = "0", Value = "0"),
        AnsItem = MathItemSource(Display = "0", Value = "0"),
        TargetAItem = target.TargetPercent,
        TargetSecondaryItem = target.TargetNumber
    )
}

fun prepareAverageToggleAssessment(
    id: Long,
    previousTargetKey: String? = null,
    random: Random = Random.Default
): PreparedAssessment = PreparedAssessment(
    id = id,
    type = AssessmentType.RANDOM,
    problems = listOf(listOf(generateAverageToggleProblem(previousTargetKey, random))),
    numberItems = com.shine.auxi.AverageToggleNumberItems,
    answerLibraries = OperationLibraries.mapIndexed { index, library ->
        if (index == 3) com.shine.auxi.AverageToggleAnswerLibrary else library
    }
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
        val configuredInputItems = listOfNotNull(config.XNumberItems, config.YNumberItems)
            .flatten()
        val availableNumbers = (
            (
                config.NumberRange.asSequence() +
                config.NumberRangesByOperation.values.asSequence().flatMap { it.asSequence() }
            ).distinct().sorted().map { value ->
                MathItemSource(Display = value.toString(), Value = value.toString())
            }.toList() + configuredInputItems
        ).distinctBy { it.Value }.sortedBy { it.Value.toFloatOrNull() ?: 0f }
        val hasCompleteAnswerLibraryOverride = OperationList.all {
            it.Value in config.AnswerItemsByOperation
        }
        val generatedAnswerLibraries = if (hasCompleteAnswerLibraryOverride) {
            OperationList.map { operation -> config.AnswerItemsByOperation.getValue(operation.Value) }
        } else if (numbersByOperation.isEmpty()) {
            buildAnswerLibraries(numbers = availableNumbers, allowTrivial = config.AllowTrivial)
        } else {
            buildAnswerLibrariesByOperation(
                numbersByOperation = numbersByOperation,
                fallbackNumbers = availableNumbers,
                allowTrivial = config.AllowTrivial
            )
        }
        val availableAnswerLibraries = generatedAnswerLibraries.mapIndexed { index, library ->
            val operation = OperationList.getOrNull(index)?.Value
            operation?.let { config.AnswerItemsByOperation[it] } ?: library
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
