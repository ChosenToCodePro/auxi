package com.shine.auxi.remote
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement

object Send {
    suspend inline fun <reified T : @Serializable Any> insert(
        table: String,
        data: T
    ) {
        Connect.client
            .from(table)
            .insert(data)
    }
    suspend inline fun <reified T : @Serializable Any> updateById(
        table: String,
        idColumn: String,
        idValue: String,
        data: T
    ) {
        Connect.client
            .from(table)
            .update(data) {
                filter {
                    eq(idColumn, idValue)
                }
            }
    }
    suspend fun commitLocalGachaRefresh(
        results: List<LocalGachaSlotResult>
    ): GachaRefreshResponse {
        require(results.size == 10) {
            "A refresh must contain exactly 10 slot results."
        }
        return Connect.client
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
            .decodeAs<GachaRefreshResponse>()
    }
}
