package com.shub39.grit.shared.ui.account

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MorePage(state: AccountState, onNavigateToLogin: () -> Unit, onNavigateToProfile: () -> Unit, onNavigateToSettings: () -> Unit, onNavigateToPrivacy: () -> Unit, onNavigateToTerms: () -> Unit, onNavigateToAbout: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("More", style = MaterialTheme.typography.headlineMedium)
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            if (state.isAuthenticated) {
                ListItem(content = { Text("Your profile") }, supportingContent = { Text(state.email ?: "Signed in") }, trailingContent = { Text("Open") }, modifier = Modifier.clickable(onClick = onNavigateToProfile))
            } else {
                ListItem(content = { Text(if (state.initializing) "Getting your account ready..." else "You are using Guest Mode") }, supportingContent = { Text("You can use tasks, habits and Momentum without an account. Sign in only if you want to use Nexus Assistant.") })
                ListItem(content = { Text("Sign in or create an account") }, supportingContent = { Text("Use your email address to access Nexus Assistant") }, trailingContent = { Text("Open") }, modifier = Modifier.clickable(onClick = onNavigateToLogin))
            }
        }
        Text("APP", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Card(modifier = Modifier.fillMaxWidth()) { ListItem(content = { Text("Settings") }, supportingContent = { Text("Theme, reminders, language and app preferences") }, trailingContent = { Text("Open") }, modifier = Modifier.clickable(onClick = onNavigateToSettings)) }
        Text("INFORMATION", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column {
                ListItem(content = { Text("Privacy Policy") }, trailingContent = { Text("Open") }, modifier = Modifier.clickable(onClick = onNavigateToPrivacy))
                ListItem(content = { Text("Terms and Conditions") }, trailingContent = { Text("Open") }, modifier = Modifier.clickable(onClick = onNavigateToTerms))
                ListItem(content = { Text("About Us") }, supportingContent = { Text("Version, credits and open-source acknowledgements") }, trailingContent = { Text("Open") }, modifier = Modifier.clickable(onClick = onNavigateToAbout))
            }
        }
        Text("You can use Nexus Life without an account. Your tasks, habits and focus plan stay on this device. Sign in only to use Nexus Assistant.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
