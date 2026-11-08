package com.shine.auxi.remote
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
@Serializable
data class PendingAssessmentReward(
    val eventId: String,
    val amount: Float,
    val userId: String
)
@Serializable
data class AccountNicknameResponse(
    val nickname: String
)
@Serializable
data class GachaProgress(
    @SerialName("user_id")
    val userId: String,
    @SerialName("current_points")
    val currentPoints: Double = 0.0,
    @SerialName("lifetime_points")
    val lifetimePoints: Double = 0.0,
    @SerialName("total_pulls")
    val totalPulls: Long = 0L,
    @SerialName("rare_pity_counter")
    val rarePityCounter: Double = 0.0,
    @SerialName("epic_pity_counter")
    val epicPityCounter: Double = 0.0,
    @SerialName("gacha_version")
    val gachaVersion: Int = 1,
    val nickname: String = "Your Account"
)
@Serializable
data class AssessmentRewardResponse(
    @SerialName("user_id")
    val userId: String,
    @SerialName("current_points")
    val currentPoints: Double,
    @SerialName("lifetime_points")
    val lifetimePoints: Double,
    @SerialName("total_pulls")
    val totalPulls: Long,
    @SerialName("rare_pity_counter")
    val rarePityCounter: Double,
    @SerialName("epic_pity_counter")
    val epicPityCounter: Double,
    @SerialName("gacha_version")
    val gachaVersion: Int
)
@Serializable
data class GachaPullResult(
    val rarity: String,
    @SerialName("current_points")
    val currentPoints: Double,
    @SerialName("lifetime_points")
    val lifetimePoints: Double,
    @SerialName("total_pulls")
    val totalPulls: Long,
    @SerialName("rare_pity_counter")
    val rarePityCounter: Double,
    @SerialName("epic_pity_counter")
    val epicPityCounter: Double
)
@Serializable
data class LocalGachaSlotResult(
    val slot: Int,
    val rarity: String,
    val paid: Boolean
)
@Serializable
data class GachaRefreshResponse(
    @SerialName("current_points")
    val currentPoints: Double,
    @SerialName("lifetime_points")
    val lifetimePoints: Double,
    @SerialName("total_pulls")
    val totalPulls: Long,
    @SerialName("rare_pity_counter")
    val rarePityCounter: Double,
    @SerialName("epic_pity_counter")
    val epicPityCounter: Double,
    @SerialName("gacha_version")
    val gachaVersion: Int
)
