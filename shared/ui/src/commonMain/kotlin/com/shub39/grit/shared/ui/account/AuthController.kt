package com.shub39.grit.shared.ui.account

import kotlinx.coroutines.flow.StateFlow

data class AccountState(
    val initializing: Boolean = true,
    val isAuthenticated: Boolean = false,
    val email: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

interface AuthController {
    val state: StateFlow<AccountState>
    fun signIn(email: String, password: String)
    fun signUp(email: String, password: String)
    fun signOut()
    fun accessToken(): String?
    fun clearFeedback()
    fun release()
}
