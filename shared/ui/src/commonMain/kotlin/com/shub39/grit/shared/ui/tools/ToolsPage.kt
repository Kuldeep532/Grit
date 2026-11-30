/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.shared.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shub39.grit.shared.ui.viewmodel.ToolsState
import kotlinx.coroutines.delay

@Composable
fun ToolsPage(
    state: ToolsState,
    onSaveGoal: (String) -> Unit,
    onSaveStepOne: (String) -> Unit,
    onSaveStepTwo: (String) -> Unit,
    onSaveStepThree: (String) -> Unit,
    onSaveNextSessionNote: (String) -> Unit,
    onSaveEnergy: (String) -> Unit,
    onSaveDuration: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var secondsRemaining by rememberSaveable { mutableStateOf(25 * 60) }
    var completed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.duration) {
        if (!isRunning) secondsRemaining = state.duration * 60
    }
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Nexus Tools", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "A simple loop that helps you decide what matters, make progress, and know exactly where to restart.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Set your direction", style = MaterialTheme.typography.titleMedium)
                Text("Choose one meaningful result for today. Keep it small enough to begin.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = state.goal,
                    onValueChange = onSaveGoal,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("My main goal") },
                    placeholder = { Text("What would make today meaningful?") },
                    minLines = 2,
                    maxLines = 3,
                    enabled = !isRunning,
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("2. Make the first moves clear", style = MaterialTheme.typography.titleMedium)
                Text("Break the goal into up to three small actions. You do not need a perfect plan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = state.stepOne, onValueChange = onSaveStepOne, modifier = Modifier.fillMaxWidth(), label = { Text("First small step") }, singleLine = true, enabled = !isRunning)
                OutlinedTextField(value = state.stepTwo, onValueChange = onSaveStepTwo, modifier = Modifier.fillMaxWidth(), label = { Text("Second small step") }, singleLine = true, enabled = !isRunning)
                OutlinedTextField(value = state.stepThree, onValueChange = onSaveStepThree, modifier = Modifier.fillMaxWidth(), label = { Text("Third small step") }, singleLine = true, enabled = !isRunning)
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("3. Match your energy", style = MaterialTheme.typography.titleMedium)
                Text("Choose a pace that feels realistic. There is no score and no pressure.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Low", "Steady", "High").forEach { option ->
                        FilterChip(selected = state.energy == option, onClick = { onSaveEnergy(option) }, label = { Text(option) }, enabled = !isRunning)
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("4. Focus session", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45).forEach { minutes ->
                        FilterChip(selected = state.duration == minutes, onClick = { onSaveDuration(minutes); secondsRemaining = minutes * 60; completed = false }, label = { Text("$minutes min") }, enabled = !isRunning)
                    }
                }
                Text(
                    text = "${secondsRemaining / 60}:${(secondsRemaining % 60).toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    when {
                        isRunning -> "Stay with this one step. You can pause whenever you need."
                        completed -> "Session complete. Take a short break, then decide what comes next."
                        else -> "Start when you are ready. Your plan stays on this device."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (completed) {
                                secondsRemaining = state.duration * 60
                                completed = false
                            }
                            isRunning = !isRunning
                        },
                        enabled = state.goal.isNotBlank() && (state.stepOne.isNotBlank() || state.stepTwo.isNotBlank() || state.stepThree.isNotBlank() || isRunning),
                    ) {
                        Text(if (isRunning) "Pause session" else if (completed) "Start again" else "Start focus")
                    }
                    OutlinedButton(onClick = { isRunning = false; secondsRemaining = state.duration * 60; completed = false }) {
                        Text("Reset timer")
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("5. Leave a clear restart point", style = MaterialTheme.typography.titleMedium)
                Text("Before you leave, write the very next action. When you return, you will not have to remember where you stopped.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = state.nextSessionNote,
                    onValueChange = onSaveNextSessionNote,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Next time, I will start by…") },
                    placeholder = { Text("Write one clear next action") },
                    minLines = 2,
                    maxLines = 4,
                )
                if (state.nextSessionNote.isNotBlank()) {
                    Text("Your saved restart point", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(state.nextSessionNote, style = MaterialTheme.typography.bodyLarge)
                    Button(
                        onClick = {
                            onSaveGoal(state.nextSessionNote)
                            onSaveNextSessionNote("")
                            isRunning = false
                            secondsRemaining = state.duration * 60
                            completed = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Use this as my next goal")
                    }
                }
            }
        }

        Text(
            "Your goal, steps, energy choice and restart note are saved on this device. Nexus Tools works offline and does not need an account.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
