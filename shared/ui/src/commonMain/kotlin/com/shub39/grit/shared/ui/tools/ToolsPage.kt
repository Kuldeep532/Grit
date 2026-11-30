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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ToolsPage(modifier: Modifier = Modifier) {
    var openDecisionLens by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Nexus Tools", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Small, thoughtful tools for clearer decisions and better everyday progress.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("All three tools are free during early access.", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        if (openDecisionLens) {
            DecisionLensContent(onBack = { openDecisionLens = false })
        } else {
            ToolCard(
                number = "01",
                title = "Nexus Decision Lens",
                description = "Compare two choices using impact, personal fit and ease. Get a clear view before you decide.",
                status = "Available now",
                enabled = true,
                onClick = { openDecisionLens = true },
            )
            ToolCard(
                number = "02",
                title = "Nexus Daily Reset",
                description = "A guided reset to clear mental clutter and choose what deserves your attention next.",
                status = "Planned",
                enabled = false,
                onClick = {},
            )
            ToolCard(
                number = "03",
                title = "Nexus Focus Environment",
                description = "Build a distraction-aware focus setup around your time, energy and work style.",
                status = "Planned",
                enabled = false,
                onClick = {},
            )
            Text(
                "The first tool works on your device. Your entries are used only while this screen is open; nothing is sent to an online service.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
                if (enabled) {
                    Button(onClick = onClick) { Text("Open tool") }
                }
            }
        }
    }
}

@Composable
private fun DecisionLensContent(onBack: () -> Unit) {
    var question by rememberSaveable { mutableStateOf("") }
    var optionA by rememberSaveable { mutableStateOf("") }
    var optionB by rememberSaveable { mutableStateOf("") }
    var impactA by rememberSaveable { mutableFloatStateOf(3f) }
    var fitA by rememberSaveable { mutableFloatStateOf(3f) }
    var easeA by rememberSaveable { mutableFloatStateOf(3f) }
    var impactB by rememberSaveable { mutableFloatStateOf(3f) }
    var fitB by rememberSaveable { mutableFloatStateOf(3f) }
    var easeB by rememberSaveable { mutableFloatStateOf(3f) }
    var showResult by rememberSaveable { mutableStateOf(false) }

    val scoreA = impactA + fitA + easeA
    val scoreB = impactB + fitB + easeB

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedButton(onClick = onBack) { Text("Back to tools") }
        Text("Nexus Decision Lens", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "When two choices compete for your attention, compare them calmly. Rate each one from 1 (low) to 5 (high). The score is a guide, not a decision made for you.",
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
                    Text("Take a moment to check whether the result feels right. Your judgement matters more than the score.", style = MaterialTheme.typography.bodySmall)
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
