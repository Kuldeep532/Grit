package com.shub39.grit.app

import com.shub39.grit.BuildConfig
import com.shub39.grit.shared.ui.account.AccountState
import com.shub39.grit.shared.ui.account.AuthController
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AndroidAuthController : AuthController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val supabase = createSupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_PUBLISHABLE_KEY) {
        install(Auth)
    }
    private val mutableState = MutableStateFlow(AccountState())
    override val state: StateFlow<AccountState> = mutableState.asStateFlow()

    init {
        scope.launch {
            supabase.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> mutableState.update {
                        it.copy(initializing = false, isAuthenticated = true, email = status.session.user?.email, busy = false, error = null)
                    }
                    is SessionStatus.NotAuthenticated -> mutableState.update {
                        it.copy(initializing = false, isAuthenticated = false, email = null)
                    }
                    SessionStatus.Initializing -> mutableState.update { it.copy(initializing = true) }
                    is SessionStatus.RefreshFailure -> mutableState.update {
                        it.copy(initializing = false, isAuthenticated = false, email = null, error = "Your sign-in session has expired. Please sign in again.")
                    }
                }
            }
        }
    }

    override fun signIn(email: String, password: String) {
        scope.launch {
            mutableState.update { it.copy(busy = true, error = null, message = null) }
            try {
                supabase.auth.signInWith(Email) { this.email = email; this.password = password }
                mutableState.update { it.copy(busy = false, message = "You are signed in.") }
            } catch (error: Exception) {
                mutableState.update { it.copy(busy = false, error = friendlyMessage(error)) }
            }
        }
    }

    override fun signUp(email: String, password: String) {
        scope.launch {
            mutableState.update { it.copy(busy = true, error = null, message = null) }
            try {
                val user = supabase.auth.signUpWith(Email) { this.email = email; this.password = password }
                mutableState.update {
                    it.copy(busy = false, message = if (user == null) "Your account is ready. You are signed in." else "Check your email and confirm your account before signing in.")
                }
            } catch (error: Exception) {
                mutableState.update { it.copy(busy = false, error = friendlyMessage(error)) }
            }
        }
    }

    override fun signOut() {
        scope.launch {
            mutableState.update { it.copy(busy = true, error = null, message = null) }
            try {
                supabase.auth.signOut()
                mutableState.update { it.copy(busy = false, message = "You have signed out.") }
            } catch (_: Exception) {
                mutableState.update { it.copy(busy = false, error = "We could not sign you out. Please try again.") }
            }
        }
    }

    override fun accessToken(): String? = supabase.auth.currentAccessTokenOrNull()

    override fun clearFeedback() { mutableState.update { it.copy(message = null, error = null) } }

    override fun release() { scope.cancel() }

    private fun friendlyMessage(error: Exception): String {
        val message = error.message.orEmpty().lowercase()
        return when {
            "invalid login credentials" in message -> "The email address or password is incorrect. Please try again."
            "already registered" in message || "user already exists" in message -> "An account with this email already exists. Please sign in."
            "email not confirmed" in message -> "Please confirm your email address using the message we sent you."
            "password" in message && ("weak" in message || "short" in message) -> "Please choose a stronger password with at least 8 characters."
            else -> "We could not complete this request. Check your internet connection and try again."
        }
    }
}
