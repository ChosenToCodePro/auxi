package com.shine.auxi.remote
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
object Send {
    suspend inline fun <reified T : @Serializable Any> insert(
        table: String,
        data: T
    ) {
        SyncStatus.run { Connect.client
            .from(table)
            .insert(data) }
    }
    suspend inline fun <reified T : @Serializable Any> updateById(
        table: String,
        idColumn: String,
        idValue: String,
        data: T
    ) {
        SyncStatus.run { Connect.client
            .from(table)
            .update(data) {
                filter {
                    eq(idColumn, idValue)
                }
            } }
    }
    suspend fun awardAssessmentReward(
        eventId: String,
        amount: Float
    ): AssessmentRewardResponse {
        require(eventId.isNotBlank()) {
            "Reward event ID must not be blank."
        }
        require(amount.isFinite() && amount >= 0f) {
            "Reward amount must be finite and non-negative."
        }

        return SyncStatus.run { Connect.client
            .postgrest
            .rpc(
                "award_assessment_reward",
                buildJsonObject {
                    put("p_event_id", eventId)
                    put("p_amount", amount.toDouble())
                }
            )
            .decodeAs<AssessmentRewardResponse>() }
    }
    suspend fun commitLocalGachaRefresh(
        results: List<LocalGachaSlotResult>
    ): GachaRefreshResponse {
        require(results.size == 10) {
            "A refresh must contain exactly 10 slot results."
        }
        return SyncStatus.run { Connect.client
            .postgrest
            .rpc(
                "commit_local_gacha_refresh",
                buildJsonObject {
                    put(
                        "p_results",
                        Json.encodeToJsonElement(results)
                    )
                }
            )
            .decodeAs<GachaRefreshResponse>() }
    }
    suspend fun updateAccountNickname(nickname: String): AccountNicknameResponse {
        return SyncStatus.run { Connect.client
            .postgrest
            .rpc(
                "set_account_nickname",
                buildJsonObject { put("p_nickname", nickname) }
            )
            .decodeAs<AccountNicknameResponse>() }
    }
}
