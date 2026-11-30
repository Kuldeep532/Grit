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
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shub39.grit.shared.ui.viewmodel.ToolsState

@Composable
fun ToolsPage(
    state: ToolsState,
    onAddActNow: (String) -> Unit,
    onAddPlanLater: (String) -> Unit,
    onAddRelease: (String) -> Unit,
    onRemoveActNow: (Int) -> Unit,
    onRemovePlanLater: (Int) -> Unit,
    onRemoveRelease: (Int) -> Unit,
    onCompleteActNow: (Int) -> Unit,
    onRestoreCompleted: (Int) -> Unit,
    onSaveNextStep: (String) -> Unit,
    onSaveFocusGoal: (String) -> Unit,
    onSaveFocusStepOne: (String) -> Unit,
    onSaveFocusStepTwo: (String) -> Unit,
    onSaveFocusStepThree: (String) -> Unit,
    onSaveFocusNextNote: (String) -> Unit,
    onSaveFocusEnergy: (String) -> Unit,
    onSaveFocusDuration: (Int) -> Unit,
    onOpenChargingFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var openTool by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Tools", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Practical tools to help you think clearly, reset your day and focus.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("All tools are free right now.", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        when (openTool) {
            "decision" -> DecisionLensContent(onBack = { openTool = "" })
            "focus" -> FocusEnvironmentContent(
                state = state,
                onBack = { openTool = "" },
                onSaveGoal = onSaveFocusGoal,
                onSaveStepOne = onSaveFocusStepOne,
                onSaveStepTwo = onSaveFocusStepTwo,
                onSaveStepThree = onSaveFocusStepThree,
                onSaveNextNote = onSaveFocusNextNote,
                onSaveEnergy = onSaveFocusEnergy,
                onSaveDuration = onSaveFocusDuration,
            )
            "reset" -> DailyResetContent(
                state = state,
                onBack = { openTool = "" },
                onAddActNow = onAddActNow,
                onAddPlanLater = onAddPlanLater,
                onAddRelease = onAddRelease,
                onRemoveActNow = onRemoveActNow,
                onRemovePlanLater = onRemovePlanLater,
                onRemoveRelease = onRemoveRelease,
                onCompleteActNow = onCompleteActNow,
                onRestoreCompleted = onRestoreCompleted,
                onSaveNextStep = onSaveNextStep,
            )
            else -> {
                ToolCard(
                    number = "01",
                    title = "Decision Lens",
                    description = "Compare two choices using impact, personal fit and ease. See which option better matches your priorities.",
                    status = "Ready to use",
                    enabled = true,
                    onClick = { openTool = "decision" },
                )
                ToolCard(
                    number = "02",
                    title = "Daily Reset",
                    description = "Clear your head, sort what is on your mind and choose one useful next step.",
                    status = "Ready to use",
                    enabled = true,
                    onClick = { openTool = "reset" },
                )
                ToolCard(
                    number = "03",
                    title = "Focus Environment",
                    description = "Create a focus setup around your time, energy and work style.",
                    status = "Ready to use",
                    enabled = true,
                    onClick = { openTool = "focus" },
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Charging Focus", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            "A quiet screen while your phone is charging. You can choose to pin the screen until you are ready to leave.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text("Available while your phone is connected to a charger.", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = onOpenChargingFocus, modifier = Modifier.fillMaxWidth()) {
                            Text("Open Charging Focus")
                        }
                    }
                }
                Text(
                    "Your Daily Reset notes stay on this device. They are not sent to an online service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ToolCard(
    number: String,
    title: String,
    description: String,
    status: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("TOOL $number", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(status, style = MaterialTheme.typography.labelLarge)
                if (enabled) Button(onClick = onClick) { Text("Open tool") }
            }
        }
    }
}

@Composable
private fun DecisionLensContent(onBack: () -> Unit) {
    var question by rememberSaveable { mutableStateOf("") }
    var optionA by rememberSaveable { mutableStateOf("") }
    var optionB by rememberSaveable { mutableStateOf("") }
    var impactA by rememberSaveable { mutableStateOf(3f) }
    var fitA by rememberSaveable { mutableStateOf(3f) }
    var easeA by rememberSaveable { mutableStateOf(3f) }
    var impactB by rememberSaveable { mutableStateOf(3f) }
    var fitB by rememberSaveable { mutableStateOf(3f) }
    var easeB by rememberSaveable { mutableStateOf(3f) }
    var showResult by rememberSaveable { mutableStateOf(false) }

    val scoreA = impactA + fitA + easeA
    val scoreB = impactB + fitB + easeB

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedButton(onClick = onBack) { Text("Back to tools") }
        Text("Decision Lens", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Compare two choices calmly. Rate each one from 1 (low) to 5 (high). The result is a guide, not a decision made for you.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = question,
            onValueChange = { question = it; showResult = false },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("What decision are you making?") },
            placeholder = { Text("For example: which project should I focus on?") },
            minLines = 2,
            maxLines = 3,
        )
        OutlinedTextField(
            value = optionA,
            onValueChange = { optionA = it; showResult = false },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Choice A") },
            singleLine = true,
        )
        ScoreCard(
            title = "Choice A ratings",
            impact = impactA, onImpact = { impactA = it; showResult = false },
            fit = fitA, onFit = { fitA = it; showResult = false },
            ease = easeA, onEase = { easeA = it; showResult = false },
        )
        OutlinedTextField(
            value = optionB,
            onValueChange = { optionB = it; showResult = false },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Choice B") },
            singleLine = true,
        )
        ScoreCard(
            title = "Choice B ratings",
            impact = impactB, onImpact = { impactB = it; showResult = false },
            fit = fitB, onFit = { fitB = it; showResult = false },
            ease = easeB, onEase = { easeB = it; showResult = false },
        )
        Button(
            onClick = { showResult = true },
            modifier = Modifier.fillMaxWidth(),
            enabled = question.isNotBlank() && optionA.isNotBlank() && optionB.isNotBlank(),
        ) { Text("Compare choices") }

        if (showResult) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your comparison", style = MaterialTheme.typography.titleLarge)
                    Text(question, style = MaterialTheme.typography.bodyMedium)
                    Text("$optionA: ${scoreA.toInt()} out of 15", style = MaterialTheme.typography.bodyLarge)
                    Text("$optionB: ${scoreB.toInt()} out of 15", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        when {
                            scoreA > scoreB -> "Based on your ratings, Choice A currently fits your priorities better."
                            scoreB > scoreA -> "Based on your ratings, Choice B currently fits your priorities better."
                            else -> "Both choices are evenly matched. Consider which one is easier to reverse or test first."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text("Check whether the result feels right. Your judgement matters more than the score.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun ScoreCard(
    title: String,
    impact: Float,
    onImpact: (Float) -> Unit,
    fit: Float,
    onFit: (Float) -> Unit,
    ease: Float,
    onEase: (Float) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text("Expected impact: ${impact.toInt()} out of 5")
            Slider(value = impact, onValueChange = onImpact, valueRange = 1f..5f, steps = 3)
            Text("Fits what matters to me: ${fit.toInt()} out of 5")
            Slider(value = fit, onValueChange = onFit, valueRange = 1f..5f, steps = 3)
            Text("Ease of getting started: ${ease.toInt()} out of 5")
            Slider(value = ease, onValueChange = onEase, valueRange = 1f..5f, steps = 3)
        }
    }
}

@Composable
private fun DailyResetContent(
    state: ToolsState,
    onBack: () -> Unit,
    onAddActNow: (String) -> Unit,
    onAddPlanLater: (String) -> Unit,
    onAddRelease: (String) -> Unit,
    onRemoveActNow: (Int) -> Unit,
    onRemovePlanLater: (Int) -> Unit,
    onRemoveRelease: (Int) -> Unit,
    onCompleteActNow: (Int) -> Unit,
    onRestoreCompleted: (Int) -> Unit,
    onSaveNextStep: (String) -> Unit,
) {
    var thought by rememberSaveable { mutableStateOf("") }
    val actNow = state.actNow.split('\n').filter { it.isNotBlank() }
    val planLater = state.planLater.split('\n').filter { it.isNotBlank() }
    val release = state.release.split('\n').filter { it.isNotBlank() }
    val completed = state.completed.split('\n').filter { it.isNotBlank() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedButton(onClick = onBack) { Text("Back to tools") }
        Text("Daily Reset", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Write down one thing at a time. Then decide whether to act on it, plan it for later, or let it go.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = thought,
            onValueChange = { thought = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("What is on your mind?") },
            placeholder = { Text("Write one task, thought or concern") },
            singleLine = true,
        )
        Text("Choose where it belongs", style = MaterialTheme.typography.titleMedium)
        Button(
            onClick = { onAddActNow(thought.trim()); thought = "" },
            modifier = Modifier.fillMaxWidth(),
            enabled = thought.isNotBlank(),
        ) { Text("Act on this") }
        OutlinedButton(
            onClick = { onAddPlanLater(thought.trim()); thought = "" },
            modifier = Modifier.fillMaxWidth(),
            enabled = thought.isNotBlank(),
        ) { Text("Plan for later") }
        OutlinedButton(
            onClick = { onAddRelease(thought.trim()); thought = "" },
            modifier = Modifier.fillMaxWidth(),
            enabled = thought.isNotBlank(),
        ) { Text("Let this go") }

        ResetListCard("Act on this", actNow, onRemoveActNow, "Nothing to act on yet.", onComplete = onCompleteActNow)
        ResetListCard("Plan for later", planLater, onRemovePlanLater, "Nothing planned for later.")
        ResetListCard("Let this go", release, onRemoveRelease, "Nothing here yet.")
        CompletedResetCard(entries = completed, onRestore = onRestoreCompleted)

        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("One next step", style = MaterialTheme.typography.titleLarge)
                Text("Choose one small action you can take next.", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = state.nextStep,
                    onValueChange = onSaveNextStep,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("My next step") },
                    placeholder = { Text("For example: spend 10 minutes on the first task") },
                    minLines = 2,
                    maxLines = 3,
                )
                Text("Saved automatically on this device.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ResetListCard(
    title: String,
    entries: List<String>,
    onRemove: (Int) -> Unit,
    emptyMessage: String,
    actionLabel: String = "Remove",
    onComplete: ((Int) -> Unit)? = null,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$title (${entries.size})", style = MaterialTheme.typography.titleMedium)
            if (entries.isEmpty()) {
                Text(emptyMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                entries.forEachIndexed { index, entry ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(entry, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        if (onComplete != null) TextButton(onClick = { onComplete(index) }) { Text("Mark done") }
                        TextButton(onClick = { onRemove(index) }) { Text(actionLabel) }
                    }
                }
            }
        }
    }
}



@Composable
private fun CompletedResetCard(
    entries: List<String>,
    onRestore: (Int) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Completed (${entries.size})", style = MaterialTheme.typography.titleMedium)
            if (entries.isEmpty()) {
                Text("Completed items will appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                entries.forEachIndexed { index, entry ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(entry, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { onRestore(index) }) { Text("Move back") }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusEnvironmentContent(
    state: ToolsState,
    onBack: () -> Unit,
    onSaveGoal: (String) -> Unit,
    onSaveStepOne: (String) -> Unit,
    onSaveStepTwo: (String) -> Unit,
    onSaveStepThree: (String) -> Unit,
    onSaveNextNote: (String) -> Unit,
    onSaveEnergy: (String) -> Unit,
    onSaveDuration: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedButton(onClick = onBack) { Text("Back to tools") }
        Text("Focus Environment", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Prepare a simple, realistic work session. Choose one goal, break it into small steps and set a pace that suits your energy.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("What do you want to focus on?", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.focusGoal,
                    onValueChange = onSaveGoal,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("One main goal") },
                    placeholder = { Text("For example: finish the first draft") },
                    minLines = 2,
                    maxLines = 3,
                )
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Break it into small steps", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = state.focusStepOne, onValueChange = onSaveStepOne, modifier = Modifier.fillMaxWidth(), label = { Text("Step 1") }, singleLine = true)
                OutlinedTextField(value = state.focusStepTwo, onValueChange = onSaveStepTwo, modifier = Modifier.fillMaxWidth(), label = { Text("Step 2") }, singleLine = true)
                OutlinedTextField(value = state.focusStepThree, onValueChange = onSaveStepThree, modifier = Modifier.fillMaxWidth(), label = { Text("Step 3") }, singleLine = true)
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose your energy level", style = MaterialTheme.typography.titleMedium)
                Text("Pick the pace that feels comfortable. You can change it at any time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Low", "Steady", "High").forEach { level ->
                        FilterChip(selected = state.focusEnergy == level, onClick = { onSaveEnergy(level) }, label = { Text(level) })
                    }
                }
                Text("Suggested focus time", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45).forEach { minutes ->
                        FilterChip(selected = state.focusDuration == minutes, onClick = { onSaveDuration(minutes) }, label = { Text("$minutes minutes") })
                    }
                }
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("A note for later", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.focusNextNote,
                    onValueChange = onSaveNextNote,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("What should you remember?") },
                    minLines = 2,
                    maxLines = 3,
                )
                Text("Your focus setup is saved automatically on this device. It works offline.", style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(
            "Your plan is a guide, not a strict schedule. Start with the next small step and adjust when needed.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
