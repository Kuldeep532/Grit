package com.shub39.grit.shared.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun AccountPage(state: AccountState, authController: AuthController?, onNavigateBack: () -> Unit, onContinueAsGuest: () -> Unit, onAuthenticated: () -> Unit, modifier: Modifier = Modifier) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var createAccount by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.isAuthenticated) { if (state.isAuthenticated) onAuthenticated() }
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Your Nexus account", style = MaterialTheme.typography.headlineMedium)
        Text("You can keep using Nexus Life without signing in. An account is only required for Nexus Assistant.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (createAccount) "Create your account" else "Sign in", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = email, onValueChange = { email = it; authController?.clearFeedback() }, modifier = Modifier.fillMaxWidth(), label = { Text("Email address") }, singleLine = true)
                OutlinedTextField(value = password, onValueChange = { password = it; authController?.clearFeedback() }, modifier = Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }
                Button(onClick = { if (createAccount) authController?.signUp(email.trim(), password) else authController?.signIn(email.trim(), password) }, modifier = Modifier.fillMaxWidth(), enabled = !state.busy && email.contains("@") && password.length >= (if (createAccount) 8 else 1) && authController != null) { Text(if (state.busy) "Please wait..." else if (createAccount) "Create account" else "Sign in") }
                TextButton(onClick = { createAccount = !createAccount; authController?.clearFeedback() }, modifier = Modifier.fillMaxWidth()) { Text(if (createAccount) "Already have an account? Sign in" else "New to Nexus Life? Create an account") }
            }
        }
        OutlinedButton(onClick = onContinueAsGuest, modifier = Modifier.fillMaxWidth()) { Text("Continue as guest") }
        TextButton(onClick = onNavigateBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
}

@Composable
fun ProfilePage(state: AccountState, authController: AuthController?, onNavigateToLogin: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Profile", style = MaterialTheme.typography.headlineMedium)
        if (state.isAuthenticated) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Signed in", style = MaterialTheme.typography.titleMedium)
                    Text(state.email ?: "Nexus Life account", style = MaterialTheme.typography.bodyLarge)
                    Text("Your account is used to unlock Nexus Assistant. Your tasks and habits remain stored on this device.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(onClick = { authController?.signOut() }, modifier = Modifier.fillMaxWidth(), enabled = !state.busy) { Text(if (state.busy) "Please wait..." else "Sign out") }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } else {
            Text("You are using Nexus Life as a guest.", style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onNavigateToLogin, modifier = Modifier.fillMaxWidth()) { Text("Sign in") }
        }
    }
}
