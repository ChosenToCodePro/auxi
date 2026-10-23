package com.shine.auxi.remote
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
object Connect {
    private const val SUPABASE_URL = "https://qhyflxnijkzuidzarvgy.supabase.co"
    private const val SUPABASE_KEY = "sb_publishable_n7zP5SALmo4BDAHXxhPZ6w_Z5PNs7Zz"
    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_KEY
    ) {
        install(Auth)
        install(Postgrest)
    }
}
object AuthManager {
    suspend fun signUp(
        email: String,
        password: String
    ) {
        Connect.client.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }
    suspend fun signIn(
        email: String,
        password: String
    ) {
        Connect.client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }
    suspend fun signOut() {
        Connect.client.auth.signOut()
    }
    fun currentUserId(): String? {
        return Connect.client.auth.currentUserOrNull()?.id
    }
    fun isSignedIn(): Boolean {
        return currentUserId() != null
    }
}