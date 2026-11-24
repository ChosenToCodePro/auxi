package com.shine.auxi.remote
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.flow.first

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
    suspend fun SignUp(
        email: String,
        password: String
    ) {
        Connect.client.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }
    suspend fun SignIn(
        email: String,
        password: String
    ) {
        Connect.client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }
    suspend fun SignOut() {
        Connect.client.auth.signOut()
    }
    fun UserId(): String? {
        return Connect.client.auth.currentUserOrNull()?.id
    }
    fun UserEmail(): String? {
        return Connect.client.auth.currentUserOrNull()?.email
    }
    fun IsSignedIn(): Boolean {
        return UserId() != null
    }
    suspend fun AwaitSession() {
        Connect.client.auth.sessionStatus.first {
            it !is SessionStatus.Initializing
        }
    }
}
fun MaskEmail(email: String): String {
    val atIndex = email.indexOf('@')

    if (atIndex <= 0) return email

    val localPart = email.substring(0, atIndex)
    val domain = email.substring(atIndex)
    val visibleCount = (localPart.length * 2) / 5
    return localPart.take(visibleCount) +
            "*".repeat(localPart.length - visibleCount) +
            domain
}