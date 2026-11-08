package com.shine.auxi.remote
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
object Receive {
    suspend inline fun <reified T : @Serializable Any> One(
        table: String,
        columns: List<String>,
        idColumn: String,
        idValue: String
    ): T {
        return Connect.client
            .from(table)
            .select(columns = Columns.list(*columns.toTypedArray())) {
                filter {
                    eq(idColumn, idValue)
                }
            }
            .decodeSingle<T>()
    }
    suspend inline fun <reified T : @Serializable Any> Many(
        table: String,
        columns: List<String>
    ): List<T> {
        return Connect.client
            .from(table)
            .select(columns = Columns.list(*columns.toTypedArray()))
            .decodeList<T>()
    }
    suspend fun initializeGachaProgress(): GachaProgress {
        return Connect.client
            .postgrest
            .rpc("initialize_gacha_progress")
            .decodeAs<GachaProgress>()
    }
    suspend fun accountNickname(): AccountNicknameResponse = Connect.client
        .postgrest
        .rpc("get_account_nickname")
        .decodeAs<AccountNicknameResponse>()
}
