package com.shine.auxi
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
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
import com.shine.auxi.remote.AuthManager
import com.shine.auxi.remote.LocalGachaSlotResult
import com.shine.auxi.remote.PendingAssessmentReward
import com.shine.auxi.remote.Receive
import com.shine.auxi.remote.Send
import com.shine.auxi.screens.AdditionAssessment
import com.shine.auxi.screens.GridPuzzle
import com.shine.auxi.settings.ScoreStorage
import com.shine.auxi.ui.theme.JustWrong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    NUMBER,
    NLOCKED,
    OPLOCKED,
    OPERATION,
    ANSWER,
    SCORE,
    PRIMARYFOREGROUND,
    SECONDARYBACK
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
val Interpolation = CubicBezierEasing(0.14f, 0.77f, 0f, 1f)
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
    deck: List<PagesProfiles>,
    isCommitted: Boolean,
    modifier: Modifier = Modifier,
    onAnimationComplete: (() -> Unit)? = null
) {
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
    val stepAnimatable = remember { Animatable(0f) }
    LaunchedEffect(isCommitted, deck) {
        if (!isCommitted) {
            currentIndex = 0
            stepAnimatable.snapTo(0f)
            return@LaunchedEffect
        }
        if (shapes.size > 1) {
            for (i in 0 until shapes.size - 1) {
                currentIndex = i
                stepAnimatable.snapTo(0f)
                stepAnimatable.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 450)
                )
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
    val easedProgress = if (isCommitted) {
        Interpolation.transform(stepAnimatable.value)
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
    val assessmentConfig: ProbGenConf? = null
) {
    @Composable
    abstract fun Content(
        Prepared: PreparedAssessment?,
        Session: AssessmentSession?,
        onEarnPoints: (String, Float) -> Unit
    )
}
object PageRegistry {
    val COMMON_POOL: List<() -> PagesProfiles> =
        listOf(
            { AdditionAssessment() },
            { GridPuzzle() }
        )
    val RARE_POOL: List<() -> PagesProfiles> =
        listOf { GridPuzzle() }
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
        MaxAttempts: Int = 50
    ): ProblemSeed {
        var FinalX: MathItemSource
        var FinalY: MathItemSource
        var FinalOP: MathItemSource
        var FinalAns: MathItemSource
        var Attempts = 0
        do {
            Attempts++
            FinalX = if (Config.RandomizeX) AvailableNumbers.random()
            else (Config.OverrideX ?: AvailableNumbers[0])
            FinalY = if (Config.RandomizeY) AvailableNumbers.random()
            else (Config.OverrideY ?: AvailableNumbers[0])
            FinalOP = if (Config.RandomizeOP) AvailableOperations.random()
            else (Config.OverrideOP ?: AvailableOperations[0])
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
class GachaManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    var lifetimePoints by mutableFloatStateOf(0f)
        private set
    var totalPoints by mutableFloatStateOf(0f)
        private set
    var totalPulls by mutableIntStateOf(0)
        private set
    var rarePityCounter by mutableFloatStateOf(0f)
        private set
    var epicPityCounter by mutableFloatStateOf(0f)
        private set
    private var nextEntryId = 0L
    private var nextAssessmentId = 0L
    var activeDeck by mutableStateOf(emptyList<DeckEntry>())
        private set
    suspend fun loadAccountProgress(): Boolean {
        val userId = AuthManager.UserId() ?: return false
        val progress = Receive.initializeGachaProgress()
        if (AuthManager.UserId() != userId) {
            return false
        }
        totalPoints = progress.currentPoints.toFloat()
        lifetimePoints = progress.lifetimePoints.toFloat()
        totalPulls = progress.totalPulls.toInt()
        rarePityCounter = progress.rarePityCounter.toFloat()
        epicPityCounter = progress.epicPityCounter.toFloat()
        ScoreStorage.saveScore(context, totalPoints)
        ScoreStorage.saveLifetimeScore(context, lifetimePoints)
        return true
    }
    fun resetProgress() {
        totalPoints = 0f
        lifetimePoints = 0f
        totalPulls = 0
        rarePityCounter = 0f
        epicPityCounter = 0f
        nextEntryId = 0L
        nextAssessmentId = 0L
        activeDeck = emptyList()
        scope.launch {
            ScoreStorage.saveScore(context, 0f)
            ScoreStorage.saveLifetimeScore(context, 0f)
        }
    }
    private fun calculateRareRate(pity: Float): Float =
        0.05f + pity * 0.03f
    private fun calculateEpicRate(pity: Float): Float =
        0.0003f + pity * 0.01f
    fun addPoints(eventId: String, amount: Float) {
        val userId = AuthManager.UserId()
        if (userId == null) {
            if (!amount.isFinite() || amount < 0f) {
                android.util.Log.e(
                    "GachaManager",
                    "Rejected invalid guest reward: amount=$amount"
                )
                return
            }
            totalPoints += amount
            if (amount > 0f) {
                lifetimePoints += amount
            }
            return
        }
        if (eventId.isBlank() || !amount.isFinite() || amount < 0f) {
            android.util.Log.e(
                "GachaManager",
                "Rejected invalid assessment reward: $eventId, amount=$amount"
            )
            return
        }
        scope.launch {
            val reward = PendingAssessmentReward(
                eventId = eventId,
                amount = amount,
                userId = userId
            )
            try {
                ScoreStorage.savePendingAssessmentReward(context, reward)
                val progress = Send.awardAssessmentReward(
                    eventId = eventId,
                    amount = amount
                )
                if (AuthManager.UserId() != userId) {
                    android.util.Log.w(
                        "GachaManager",
                        "Account changed while saving reward: $eventId"
                    )
                    return@launch
                }
                totalPoints = progress.currentPoints.toFloat()
                lifetimePoints = progress.lifetimePoints.toFloat()
                totalPulls = progress.totalPulls.toInt()
                rarePityCounter = progress.rarePityCounter.toFloat()
                epicPityCounter = progress.epicPityCounter.toFloat()
                ScoreStorage.saveScore(context, totalPoints)
                ScoreStorage.saveLifetimeScore(context, lifetimePoints)
                ScoreStorage.removePendingAssessmentReward(
                    context = context,
                    eventId = eventId,
                    userId = userId
                )
            } catch (e: Exception) {
                android.util.Log.e(
                    "GachaManager",
                    "Assessment reward remains pending for retry: $eventId",
                    e
                )
            }
        }
    }
    fun retryPendingAssessmentRewards() {
        val userId = AuthManager.UserId() ?: return
        scope.launch {
            val pendingRewards = try {
                ScoreStorage.observePendingAssessmentRewards(context).first()
            } catch (e: Exception) {
                android.util.Log.e(
                    "GachaManager",
                    "Failed to read pending assessment rewards",
                    e
                )
                return@launch
            }
            for (reward in pendingRewards) {
                if (reward.userId != userId) continue
                try {
                    val progress = Send.awardAssessmentReward(
                        eventId = reward.eventId,
                        amount = reward.amount
                    )
                    if (AuthManager.UserId() != userId) {
                        return@launch
                    }
                    totalPoints = progress.currentPoints.toFloat()
                    lifetimePoints = progress.lifetimePoints.toFloat()
                    totalPulls = progress.totalPulls.toInt()
                    rarePityCounter = progress.rarePityCounter.toFloat()
                    epicPityCounter = progress.epicPityCounter.toFloat()

                    ScoreStorage.saveScore(context, totalPoints)
                    ScoreStorage.saveLifetimeScore(context, lifetimePoints)

                    ScoreStorage.removePendingAssessmentReward(
                        context = context,
                        eventId = reward.eventId,
                        userId = userId
                    )
                } catch (e: Exception) {
                    android.util.Log.e(
                        "GachaManager",
                        "Pending reward retry failed: ${reward.eventId}",
                        e
                    )
                }
            }
        }
    }
    private fun persistScore() {
        scope.launch {
            ScoreStorage.saveScore(context, totalPoints)
        }
    }
    private data class GachaSnapshot(
        val points: Float,
        val pulls: Int,
        val rarePity: Float,
        val epicPity: Float,
        val nextEntryId: Long,
        val nextAssessmentId: Long
    )
    private data class SlotPullResult(
        val slot: Int,
        val rarity: String,
        val paid: Boolean
    )
    private data class PullResult(
        val deck: List<DeckEntry>,
        val slotResults: List<SlotPullResult>,
        val points: Float,
        val pulls: Int,
        val rarePity: Float,
        val epicPity: Float,
        val nextEntryId: Long,
        val nextAssessmentId: Long
    )
    private fun createEntry(
        profile: PagesProfiles,
        entryId: Long,
        assessmentId: Long
    ): DeckEntry {
        val type = profile.assessmentType
        val config = profile.assessmentConfig
        val prepared = if (type != null && config != null) {
            AssessmentPreparer.Prepare(
                id = assessmentId,
                type = type,
                config = config,
                pageCount = 3,
                blocksPerPage = 3
            )
        } else {
            null
        }
        return DeckEntry(
            id = entryId,
            profile = profile,
            assessment = prepared
        )
    }
    suspend fun initialize() {
        if (activeDeck.isNotEmpty()) return

        val firstEntryId = nextEntryId
        val firstAssessmentId = nextAssessmentId

        val result = withContext(Dispatchers.Default) {
            var entryId = firstEntryId
            var assessmentId = firstAssessmentId

            val deck = List(10) {
                val profile = PageRegistry.COMMON_POOL.random()()
                val needsAssessment = profile.assessmentType != null

                createEntry(
                    profile = profile,
                    entryId = ++entryId,
                    assessmentId = if (needsAssessment) {
                        ++assessmentId
                    } else {
                        assessmentId
                    }
                )
            }
            Triple(deck, entryId, assessmentId)
        }
        nextEntryId = result.second
        nextAssessmentId = result.third
        activeDeck = result.first
    }
    suspend fun executePull(): Boolean {
        val snapshot = GachaSnapshot(
            points = totalPoints,
            pulls = totalPulls,
            rarePity = rarePityCounter,
            epicPity = epicPityCounter,
            nextEntryId = nextEntryId,
            nextAssessmentId = nextAssessmentId
        )
        val result = withContext(Dispatchers.Default) {
            preparePull(snapshot)
        }
        if (AuthManager.IsSignedIn()) {
            val cloudProgress = Send.commitLocalGachaRefresh(
                result.slotResults.map { slot ->
                    LocalGachaSlotResult(
                        slot = slot.slot,
                        rarity = slot.rarity,
                        paid = slot.paid
                    )
                }
            )
            totalPoints = cloudProgress.currentPoints.toFloat()
            lifetimePoints = cloudProgress.lifetimePoints.toFloat()
            totalPulls = cloudProgress.totalPulls.toInt()
            rarePityCounter = cloudProgress.rarePityCounter.toFloat()
            epicPityCounter = cloudProgress.epicPityCounter.toFloat()
        } else {
            totalPoints = result.points
            totalPulls = result.pulls
            rarePityCounter = result.rarePity
            epicPityCounter = result.epicPity
        }
        nextEntryId = result.nextEntryId
        nextAssessmentId = result.nextAssessmentId
        activeDeck = result.deck
        return true
    }
    private fun preparePull(initial: GachaSnapshot): PullResult {
        var points = initial.points
        var pulls = initial.pulls
        var rarePity = initial.rarePity
        var epicPity = initial.epicPity
        var entryId = initial.nextEntryId
        var assessmentId = initial.nextAssessmentId
        val deck = mutableListOf<DeckEntry>()
        val slotResults = mutableListOf<SlotPullResult>()
        repeat(10) { index ->
            val profile: PagesProfiles
            var rarity: String
            var paid = false
            when {
                points < 0f -> {
                    rarePity += 0.25f
                    epicPity += 0.25f

                    rarity = "COMMON"
                    profile = PageRegistry.COMMON_POOL.random()()
                }
                points < 1f -> {
                    rarePity += 0.5f
                    epicPity += 0.5f

                    rarity = "COMMON"
                    profile = PageRegistry.COMMON_POOL.random()()
                }
                else -> {
                    points -= 1f
                    pulls++
                    paid = true
                    val roll = kotlin.random.Random.nextFloat()
                    val epicRate = calculateEpicRate(epicPity)
                    val rareRate = calculateRareRate(rarePity)
                    val factory = when {
                        epicPity >= 49f || roll < epicRate -> {
                            rarity = "EPIC"
                            rarePity = 0f
                            epicPity = 0f
                            PageRegistry.EPIC_POOL.random()
                        }
                        rarePity >= 9f || roll < epicRate + rareRate -> {
                            rarity = "RARE"
                            rarePity = 0f
                            epicPity += 1f
                            PageRegistry.RARE_POOL.random()
                        }
                        else -> {
                            rarity = "COMMON"
                            rarePity += 1f
                            epicPity += 1f
                            PageRegistry.COMMON_POOL.random()
                        }
                    }
                    profile = factory()
                }
            }
            val needsAssessment = profile.assessmentType != null
            deck.add(
                createEntry(
                    profile = profile,
                    entryId = ++entryId,
                    assessmentId = if (needsAssessment) {
                        ++assessmentId
                    } else {
                        assessmentId
                    }
                )
            )
            slotResults.add(
                SlotPullResult(
                    slot = index + 1,
                    rarity = rarity,
                    paid = paid
                )
            )
        }
        return PullResult(
            deck = deck,
            slotResults = slotResults,
            points = points,
            pulls = pulls,
            rarePity = rarePity,
            epicPity = epicPity,
            nextEntryId = entryId,
            nextAssessmentId = assessmentId
        )
    }
}
data class PreparedAssessment(
    val id: Long,
    val type: AssessmentType,
    val problems: List<List<ProblemSeed>>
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

        val problems = List(pageCount) {
            List(blocksPerPage) {
                ProblemGenerator.GenerateProblem(
                    Config = config,
                    History = history
                )
            }
        }
        return PreparedAssessment(
            id = id,
            type = type,
            problems = problems
        )
    }
}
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
                    iAns = seed.AnsItem
                )
            }
        }
    var currentPage by mutableIntStateOf(0)
    var isCompleted by mutableStateOf(false)
    var scoreAwarded by mutableStateOf(false)
}