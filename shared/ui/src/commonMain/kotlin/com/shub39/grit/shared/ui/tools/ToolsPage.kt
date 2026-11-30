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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import com.shub39.grit.logic.recommendations.LifeGuideSuggestion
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
    onSaveFocusTimer: (Long, Int, Boolean) -> Unit,
    onOpenChargingFocus: () -> Unit,
    onUseLifeGuideSuggestion: (String) -> Unit,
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
            Text("All four tools are free to use.", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        when (openTool) {
            "guide" -> LifeGuideContent(
                suggestions = state.lifeGuideSuggestions,
                focusEnergy = state.focusEnergy,
                focusDuration = state.focusDuration,
                onBack = { openTool = "" },
                onUseSuggestion = { title -> onUseLifeGuideSuggestion(title); openTool = "focus" },
            )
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
                onSaveTimer = onSaveFocusTimer,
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
                ToolCard(
                    number = "04",
                    title = "Life Guide",
                    description = "Get a practical next-step suggestion using your open tasks, today's habits and plans. Suggestions stay on your device.",
                    status = "Ready to use",
                    enabled = true,
                    onClick = { openTool = "guide" },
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
                if (enabled) Button(onClick = onClick) { Text("Open $title") }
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
                    OutlinedButton(
                        onClick = {
                            question = ""
                            optionA = ""
                            optionB = ""
                            impactA = 3f
                            fitA = 3f
                            easeA = 3f
                            impactB = 3f
                            fitB = 3f
                            easeB = 3f
                            showResult = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Start a new comparison") }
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
            Slider(value = impact, onValueChange = onImpact, valueRange = 1f..5f, steps = 3, modifier = Modifier.semantics { contentDescription = "Expected impact, ${impact.toInt()} out of 5" })
            Text("Fits what matters to me: ${fit.toInt()} out of 5")
            Slider(value = fit, onValueChange = onFit, valueRange = 1f..5f, steps = 3, modifier = Modifier.semantics { contentDescription = "Fit with personal priorities, ${fit.toInt()} out of 5" })
            Text("Ease of getting started: ${ease.toInt()} out of 5")
            Slider(value = ease, onValueChange = onEase, valueRange = 1f..5f, steps = 3, modifier = Modifier.semantics { contentDescription = "Ease of getting started, ${ease.toInt()} out of 5" })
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
                        if (onComplete != null) {
                            TextButton(
                                onClick = { onComplete(index) },
                                modifier = Modifier.semantics { contentDescription = "Mark $entry as done" },
                            ) { Text("Mark done") }
                        }
                        TextButton(
                            onClick = { onRemove(index) },
                            modifier = Modifier.semantics { contentDescription = "$actionLabel $entry" },
                        ) { Text(actionLabel) }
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
                        TextButton(
                            onClick = { onRestore(index) },
                            modifier = Modifier.semantics { contentDescription = "Move $entry back to active items" },
                        ) { Text("Move back") }
                    }
                }
            }
        }
    }
}

@Composable
private fun LifeGuideContent(
    suggestions: List<LifeGuideSuggestion>,
    focusEnergy: String,
    focusDuration: Int,
    onBack: () -> Unit,
    onUseSuggestion: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedButton(onClick = onBack) { Text("Back to tools") }
        Text("Life Guide", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "A practical guide to help you decide what may be useful next. It looks at your open tasks, habits planned for today and the plans you have already written.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your next helpful steps", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Your current pace: $focusEnergy energy · $focusDuration minutes", style = MaterialTheme.typography.labelLarge)
                Text(
                    "These are suggestions, not instructions. Choose what makes sense for your day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (suggestions.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Let's make today easier", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Add a task, plan a habit for today, or write one small next step in Daily Reset. Life Guide will use that information to offer practical suggestions.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        } else {
            suggestions.forEachIndexed { index, suggestion ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Suggestion ${index + 1} · ${suggestion.source}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(suggestion.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(suggestion.reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = { onUseSuggestion(suggestion.title) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Use as my focus goal") }
                    }
                }
            }
        }
        Text(
            "How suggestions are chosen: urgent reminders first, then the next step you chose, today's unfinished habits and open tasks. Life Guide does not mark anything complete or change your plans.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Suggestions are created on your device. No AI account, internet connection or external suggestion service is needed.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
    onSaveTimer: (Long, Int, Boolean) -> Unit,
) {
    var remainingSeconds by rememberSaveable {
        mutableStateOf(state.focusSessionRemainingSeconds.takeIf { it > 0 } ?: state.focusDuration * 60)
    }
    var isRunning by rememberSaveable { mutableStateOf(state.focusSessionEndAt > 0L) }
    var activeEndAt by rememberSaveable { mutableStateOf(state.focusSessionEndAt) }
    var hasStarted by rememberSaveable {
        mutableStateOf(state.focusSessionEndAt > 0L || state.focusSessionRemainingSeconds > 0 || state.focusSessionCompleted)
    }
    var sessionCompleted by rememberSaveable { mutableStateOf(state.focusSessionCompleted) }

    LaunchedEffect(state.focusSessionEndAt, state.focusSessionRemainingSeconds, state.focusSessionCompleted, state.focusDuration) {
        sessionCompleted = state.focusSessionCompleted
        if (state.focusSessionEndAt > 0L) {
            activeEndAt = state.focusSessionEndAt
            hasStarted = true
            isRunning = true
            while (true) {
                val remaining = (
                    (state.focusSessionEndAt - Clock.System.now().toEpochMilliseconds() + 999L) / 1_000L
                ).coerceAtLeast(0L).toInt()
                remainingSeconds = remaining
                if (remaining == 0) {
                    isRunning = false
                    hasStarted = false
                    sessionCompleted = true
                    onSaveTimer(0L, 0, true)
                    break
                }
                delay(1_000)
            }
        } else {
            activeEndAt = 0L
            isRunning = false
            remainingSeconds = state.focusSessionRemainingSeconds.takeIf { it > 0 }
                ?: if (state.focusSessionCompleted) 0 else state.focusDuration * 60
            hasStarted = state.focusSessionRemainingSeconds > 0
        }
    }

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeLabel = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedButton(onClick = onBack) { Text("Back to tools") }
        Text("Focus Environment", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Make room for one useful piece of work. Set a clear goal, choose a comfortable pace and take it one step at a time.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your main goal", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.focusGoal,
                    onValueChange = onSaveGoal,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("What would you like to finish?") },
                    placeholder = { Text("For example: prepare the first draft") },
                    minLines = 2,
                    maxLines = 3,
                    enabled = !isRunning,
                )
                Text("A small, clear goal is easier to begin.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Break the goal into small steps", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = state.focusStepOne, onValueChange = onSaveStepOne, modifier = Modifier.fillMaxWidth(), label = { Text("First step") }, singleLine = true, enabled = !isRunning)
                OutlinedTextField(value = state.focusStepTwo, onValueChange = onSaveStepTwo, modifier = Modifier.fillMaxWidth(), label = { Text("Second step") }, singleLine = true, enabled = !isRunning)
                OutlinedTextField(value = state.focusStepThree, onValueChange = onSaveStepThree, modifier = Modifier.fillMaxWidth(), label = { Text("Third step") }, singleLine = true, enabled = !isRunning)
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose a comfortable pace", style = MaterialTheme.typography.titleMedium)
                Text("Energy level", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Low", "Steady", "High").forEach { level ->
                        FilterChip(
                            selected = state.focusEnergy == level,
                            onClick = { onSaveEnergy(level) },
                            enabled = !isRunning && !hasStarted,
                            label = { Text(level) },
                        )
                    }
                }
                Text("Focus time", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45).forEach { duration ->
                        FilterChip(
                            selected = state.focusDuration == duration,
                            onClick = {
                                onSaveDuration(duration)
                                remainingSeconds = duration * 60
                                sessionCompleted = false
                                hasStarted = false
                                onSaveTimer(0L, remainingSeconds, false)
                            },
                            enabled = !isRunning && !hasStarted,
                            label = { Text("$duration minutes") },
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Focus session", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    if (sessionCompleted) "Session complete. Take a breath and decide what would help next."
                    else if (isRunning) "Your session is in progress. Stay with the current step."
                    else if (hasStarted) "Your session is paused. Continue whenever you are ready."
                    else "When you are ready, begin your focus session.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    timeLabel,
                    modifier = Modifier.semantics {
                        contentDescription = "$minutes minutes and $seconds seconds remaining"
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text("Time remaining", style = MaterialTheme.typography.labelLarge)
                Text(
                    "The timer keeps its end time if you leave this screen. When you return, the remaining time is updated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (sessionCompleted) {
                    Text("You have completed this focus session.", style = MaterialTheme.typography.bodyMedium)
                }
                if (isRunning) {
                    Button(
                        onClick = {
                            val remaining = (
                                (activeEndAt - Clock.System.now().toEpochMilliseconds() + 999L) / 1_000L
                            ).coerceAtLeast(0L).toInt()
                            activeEndAt = 0L
                            isRunning = false
                            hasStarted = remaining > 0
                            sessionCompleted = remaining == 0
                            remainingSeconds = remaining
                            onSaveTimer(0L, remaining, remaining == 0)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Pause session")
                    }
                    OutlinedButton(
                        onClick = {
                            activeEndAt = 0L
                            isRunning = false
                            activeEndAt = 0L
                            hasStarted = false
                            sessionCompleted = false
                            remainingSeconds = state.focusDuration * 60
                            onSaveTimer(0L, remainingSeconds, false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("End session") }
                } else if (hasStarted && remainingSeconds > 0) {
                    Button(
                        onClick = {
                            val endAt = Clock.System.now().toEpochMilliseconds() + remainingSeconds * 1_000L
                            activeEndAt = endAt
                            isRunning = true
                            onSaveTimer(endAt, remainingSeconds, false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Resume session")
                    }
                    OutlinedButton(
                        onClick = {
                            hasStarted = false
                            sessionCompleted = false
                            remainingSeconds = state.focusDuration * 60
                            onSaveTimer(0L, remainingSeconds, false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Start again") }
                } else {
                    Button(
                        onClick = {
                            if (remainingSeconds <= 0 || sessionCompleted) remainingSeconds = state.focusDuration * 60
                            hasStarted = true
                            sessionCompleted = false
                            isRunning = true
                            val endAt = Clock.System.now().toEpochMilliseconds() + remainingSeconds * 1_000L
                            activeEndAt = endAt
                            onSaveTimer(endAt, remainingSeconds, false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.focusGoal.isNotBlank(),
                    ) { Text(if (sessionCompleted) "Start another session" else "Start focus session") }
                }
                if (state.focusGoal.isBlank()) {
                    Text("Add a main goal before starting.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("What comes next?", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.focusNextNote,
                    onValueChange = onSaveNextNote,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("A reminder for your next session") },
                    placeholder = { Text("For example: continue from the second step") },
                    minLines = 2,
                    maxLines = 3,
                )
                Text("Your goal, steps and preferences are saved on this device and work offline.", style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(
            "You do not need to finish everything at once. One meaningful step is progress.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
