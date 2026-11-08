package com.shine.auxi.algorithms
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shine.auxi.PageRegistry
import com.shine.auxi.PagesProfiles
import com.shine.auxi.remote.AuthManager
import com.shine.auxi.remote.LocalGachaSlotResult
import com.shine.auxi.remote.PendingAssessmentReward
import com.shine.auxi.remote.Receive
import com.shine.auxi.remote.Send
import com.shine.auxi.screens.TargetScreenMPreparation
import com.shine.auxi.settings.ScoreStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random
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
                return
            }
            totalPoints += amount
            if (amount > 0f) {
                lifetimePoints += amount
            }
            return
        }
        if (eventId.isBlank() || !amount.isFinite() || amount < 0f) {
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
            } catch (_: Exception) {
            }
        }
    }
    fun retryPendingAssessmentRewards() {
        val userId = AuthManager.UserId() ?: return
        scope.launch {
            val pendingRewards = try {
                ScoreStorage.observePendingAssessmentRewards(context).first()
            } catch (_: Exception) {
                return@launch
            }
            for ((eventId, amount, userId1) in pendingRewards) {
                if (userId1 != userId) continue
                try {
                    val progress = Send.awardAssessmentReward(
                        eventId = eventId,
                        amount = amount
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
                        eventId = eventId,
                        userId = userId
                    )
                } catch (_: Exception) {
                }
            }
        }
    }
    private fun persistScore() {
        scope.launch {
            ScoreStorage.saveScore(context, totalPoints)
        }
    }
    data class GachaSnapshot(
        val points: Float,
        val pulls: Int,
        val rarePity: Float,
        val epicPity: Float,
        val nextEntryId: Long,
        val nextAssessmentId: Long
    )
    data class SlotPullResult(
        val slot: Int,
        val rarity: String,
        val paid: Boolean
    )
    data class PullResult(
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
        val prepared = when {
            profile is TargetScreenMPreparation ->
                profile.prepareTargetScreenMAssessment(assessmentId)
            type != null && config != null ->
            AssessmentPreparer.Prepare(
                id = assessmentId,
                type = type,
                config = config,
                pageCount = 3,
                blocksPerPage = 3
            )
            else -> null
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
                    val roll = Random.nextFloat()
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
