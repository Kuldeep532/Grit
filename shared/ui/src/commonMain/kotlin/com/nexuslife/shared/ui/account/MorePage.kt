/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.nexuslife.shared.ui.account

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
fun MorePage(
    onNavigateToProfile: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToTerms: () -> Unit,
    onNavigateToAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("More", style = MaterialTheme.typography.headlineMedium)
        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onNavigateToProfile),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            ListItem(
                content = { Text("My Space") },
                supportingContent = { Text("Your local profile, privacy and personal data") },
                trailingContent = { Text("Open") },
            )
        }
        Text("APP", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                content = { Text("Settings") },
                supportingContent = { Text("Theme, reminders, language and app preferences") },
                trailingContent = { Text("Open") },
                modifier = Modifier.clickable(onClick = onNavigateToSettings),
            )
        }
        Text("INFORMATION", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column {
                ListItem(
                    content = { Text("Privacy Policy") },
                    trailingContent = { Text("Open") },
                    modifier = Modifier.clickable(onClick = onNavigateToPrivacy),
                )
                ListItem(
                    content = { Text("Terms and Conditions") },
                    trailingContent = { Text("Open") },
                    modifier = Modifier.clickable(onClick = onNavigateToTerms),
                )
                ListItem(
                    content = { Text("About Nexus Life") },
                    supportingContent = { Text("Version, credits and open-source acknowledgements") },
                    trailingContent = { Text("Open") },
                    modifier = Modifier.clickable(onClick = onNavigateToAbout),
                )
            }
        }
        Text(
            "Nexus Life works without an account. Your tasks, habits, focus plans and assistant questions stay on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
