/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.nexuslife.shared.ui.momentum

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import grit.shared.ui.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun MomentumPage(modifier: Modifier = Modifier) {
    var intention by rememberSaveable { mutableStateOf("") }
    var energy by rememberSaveable { mutableStateOf("Steady") }
    var selectedMinutes by rememberSaveable { mutableStateOf(25) }
    var secondsRemaining by rememberSaveable { mutableStateOf(25 * 60) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var completed by rememberSaveable { mutableStateOf(false) }

    val timerDescription = stringResource(Res.string.focus_timer_accessibility, secondsRemaining / 60, secondsRemaining % 60)

    LaunchedEffect(isRunning, secondsRemaining) {
        if (isRunning && secondsRemaining > 0) {
            delay(1_000)
            secondsRemaining -= 1
        } else if (isRunning && secondsRemaining == 0) {
            isRunning = false
            completed = true
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Momentum", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("A small daily ritual to turn intention into progress. Works offline and does not need an account.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose what matters today", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = intention,
                    onValueChange = { intention = it; completed = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("My one important thing") },
                    placeholder = { Text("For example: finish one important task") },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isRunning,
                )
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Check your energy", style = MaterialTheme.typography.titleMedium)
                Text("Choose a pace that feels right. There is no score and no pressure.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Low", "Steady", "High").forEach { option ->
                        FilterChip(selected = energy == option, onClick = { energy = option }, label = { Text(option) }, enabled = !isRunning)
                    }
                }
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Focus session", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45).forEach { minutes ->
                        FilterChip(
                            selected = selectedMinutes == minutes,
                            onClick = { selectedMinutes = minutes; secondsRemaining = minutes * 60; completed = false },
                            label = { Text("$minutes min") },
                            enabled = !isRunning,
                        )
                    }
                }
                Text(
                    "${secondsRemaining / 60}:${(secondsRemaining % 60).toString().padStart(2, '0')}",
                    modifier = Modifier.semantics {
                        contentDescription = timerDescription
                    },
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    when {
                        isRunning -> "Focus session in progress. You can pause whenever you need."
                        completed -> "Session complete. Take a breath before your next step."
                        else -> "Ready when you are."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (completed) { secondsRemaining = selectedMinutes * 60; completed = false }
                            isRunning = !isRunning
                        },
                        enabled = intention.isNotBlank() || isRunning,
                    ) { Text(if (isRunning) "Pause session" else if (completed) "Start again" else "Start focus") }
                    OutlinedButton(onClick = { isRunning = false; secondsRemaining = selectedMinutes * 60; completed = false }) {
                        Text("Reset timer")
                    }
                }
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Your Momentum plan", style = MaterialTheme.typography.titleMedium)
                Text(if (intention.isBlank()) "Choose one important thing to begin." else "Today: $intention", style = MaterialTheme.typography.bodyLarge)
                Text("Your pace: $energy. One focused session is enough to make a start.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text("Your focus choice and timer stay on this screen. This version works on your device and does not send your plan anywhere.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
    }
}
