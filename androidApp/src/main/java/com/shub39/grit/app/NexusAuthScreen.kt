/* Copyright (C) 2026 Kuldeep Kumar Yadav. Licensed under GPL-3.0-or-later. */
package com.shub39.grit.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.jan.supabase.auth.providers.builtin.Email
import android.content.Context
import kotlinx.coroutines.launch

@Composable
fun NexusAuthScreen(
    allowGuest: Boolean,
    onAuthenticated: () -> Unit,
    onGuest: () -> Unit,
) {
    val auth = remember { NexusSupabase.client.auth }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var createAccount by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var accountEmail by remember { mutableStateOf(auth.currentSessionOrNull()?.user?.email) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Nexus Life",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (accountEmail == null) {
                "Sign in to use your account features. Your tasks and habits can still be used without an account."
            } else {
                "Your Nexus Life account"
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(24.dp))

        if (accountEmail != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("You are signed in", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(accountEmail.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(20.dp))
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                runCatching { auth.logout() }
                                accountEmail = null
                                message = "You have signed out."
                                busy = false
                                if (allowGuest) onGuest()
                            }
                        },
                    ) {
                        Text("Sign out")
                    }
                }
            }
            if (allowGuest) {
                TextButton(onClick = onGuest) { Text("Continue to Nexus Life") }
            }
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text(
                        text = if (createAccount) "Create your account" else "Welcome back",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Email address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Use a password with at least 8 characters.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy && email.contains("@") && password.length >= 8,
                        onClick = {
                            scope.launch {
                                busy = true
                                message = null
                                val cleanEmail = email.trim().lowercase()
                                runCatching {
                                    if (createAccount) {
                                        auth.signUpWith(
                                            Email,
                                            redirectUrl = NexusSupabase.AUTH_REDIRECT_URL,
                                        ) {
                                            this.email = cleanEmail
                                            this.password = password
                                        }
                                    } else {
                                        auth.loginWith(Email) {
                                            this.email = cleanEmail
                                            this.password = password
                                        }
                                    }
                                }.onSuccess {
                                    val signedInEmail = auth.currentSessionOrNull()?.user?.email
                                    if (signedInEmail != null) {
                                        accountEmail = signedInEmail
                                        onAuthenticated()
                                    } else {
                                        message = "Your account has been created. Please confirm your email using the message we sent, then sign in."
                                        createAccount = false
                                    }
                                }.onFailure {
                                    message = friendlyAuthMessage(it)
                                }
                                busy = false
                            }
                        },
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(if (createAccount) "Create account" else "Sign in")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                        onClick = {
                            createAccount = !createAccount
                            message = null
                        },
                    ) {
                        Text(
                            if (createAccount) "Already have an account? Sign in"
                            else "New to Nexus Life? Create an account"
                        )
                    }
                    if (!createAccount) {
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy,
                            onClick = {
                                val cleanEmail = email.trim().lowercase()
                                if (!cleanEmail.contains("@")) {
                                    message = "Enter your email address first."
                                } else {
                                    scope.launch {
                                        busy = true
                                        message = null
                                        runCatching {
                                            auth.resetPasswordForEmail(
                                                email = cleanEmail,
                                                redirectUrl = NexusSupabase.AUTH_REDIRECT_URL,
                                            )
                                        }.onSuccess {
                                            context.getSharedPreferences("nexus_life_auth", Context.MODE_PRIVATE)
                                                .edit().putBoolean("password_reset_pending", true).apply()
                                            message = "If this email has a Nexus Life account, a reset link has been sent. Open that link on this phone."
                                        }.onFailure {
                                            message = "We could not send the reset link. Check your connection and try again."
                                        }
                                        busy = false
                                    }
                                }
                            },
                        ) { Text("Forgot password?") }
                    }
                    if (allowGuest) {
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy,
                            onClick = onGuest,
                        ) {
                            Text("Continue without an account")
                        }
                    }
                }
            }
        }

        message?.let {
            Spacer(Modifier.height(16.dp))
            Text(
                text = it,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Your account is optional. Local app features remain available without signing in.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
    }
}

private fun friendlyAuthMessage(error: Throwable): String {
    val message = error.message.orEmpty().lowercase()
    return when {
        "invalid login" in message || "invalid credentials" in message ->
            "The email address or password is incorrect. Please check and try again."
        "already registered" in message || "user already exists" in message ->
            "An account with this email already exists. Please sign in instead."
        "password" in message && ("weak" in message || "short" in message || "length" in message) ->
            "Please choose a stronger password with at least 8 characters."
        "network" in message || "connect" in message || "timeout" in message ->
            "We could not connect. Please check your internet connection and try again."
        else -> "We could not complete that request. Please check your details and try again."
    }
}
