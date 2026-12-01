/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.nexuslife.shared.ui.assistant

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow

private val assistantSuggestions = listOf(
    "Tell me what happened to my work.",
    "How can I become more consistent?",
    "Help me plan my day.",
    "I am feeling unmotivated. What should I do?",
    "How can I improve my productivity?",
    "Analyse my habits and consistency.",
    "मुझे अपना काम समय पर पूरा करने में मदद करें।",
    "मैं नियमित कैसे बन सकता हूँ?",
    "आज का दिन कैसे व्यवस्थित करूँ?",
    "मेरा मन काम में नहीं लग रहा, क्या करूँ?",
    "मेरी आदतों की प्रगति और नियमितता बताएं।",
)

@Composable
fun LocalAssistantPage(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    assistantController: AssistantController? = null,
    onAddDatasetFiles: () -> Unit = {},
) {
    var question by rememberSaveable { mutableStateOf("") }
    val fallbackState = remember { MutableStateFlow(AssistantModelState()) }
    val assistantStateFlow = assistantController?.state ?: fallbackState
    val assistantState by assistantStateFlow.collectAsState()
    val scrollState = rememberScrollState()

    LaunchedEffect(assistantController) {
        assistantController?.prepare()
    }

    LaunchedEffect(assistantState.chatMessages.size, assistantState.generating) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(scrollState).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            TextButton(onClick = onNavigateBack) { Text("Back") }
            Text(
                text = "Nexus Life Assistant",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = 8.dp, top = 10.dp),
            )
        }

        Text(
            text = "Talk naturally about your plans, habits, focus, study and everyday challenges. Ask a follow-up question in the same conversation. Answers are created from the knowledge files stored on your phone; this is an offline assistant, not a general-purpose online AI model.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("A little inspiration", style = MaterialTheme.typography.titleMedium)
                Text(assistantState.quoteText, style = MaterialTheme.typography.bodyLarge)
                if (assistantState.quoteAuthor.isNotBlank()) {
                    Text("— ${assistantState.quoteAuthor}", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    assistantState.quoteAttribution,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                assistantState.quoteSourceUrl?.let { sourceUrl ->
                    TextButton(onClick = { assistantController?.openSource(sourceUrl) }) {
                        Text("Quote source: ZenQuotes")
                    }
                }
            }
        }

        if (assistantState.chatMessages.isEmpty()) {
            Text("You can start with one of these questions", style = MaterialTheme.typography.titleMedium)
            assistantSuggestions.forEach { suggestion ->
                TextButton(
                    onClick = { question = suggestion },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(suggestion, modifier = Modifier.fillMaxWidth())
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Conversation", style = MaterialTheme.typography.titleMedium)
                TextButton(
                    onClick = { assistantController?.clearConversation() },
                    enabled = !assistantState.generating,
                ) { Text("Clear conversation") }
            }
            assistantState.chatMessages.forEach { message ->
                val sourceUrl = message.sourceUrl
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            if (message.fromAssistant) "Nexus Life Assistant" else "You",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(message.text, style = MaterialTheme.typography.bodyLarge)
                        message.sourceFile?.let { source ->
                            Text(
                                "Knowledge file: $source",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (sourceUrl != null) {
                            TextButton(
                                onClick = { assistantController?.openSource(sourceUrl) },
                            ) {
                                Text("Source: ${message.sourceLabel ?: "Reference"}")
                            }
                        } else {
                            message.sourceLabel?.let { source ->
                                Text(
                                    "Source: $source",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (assistantState.generating) {
            Text("Checking your offline knowledge files. Please wait.", style = MaterialTheme.typography.bodyMedium)
        }

        OutlinedTextField(
            value = question,
            onValueChange = { question = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Your message") },
            placeholder = { Text("Tell me what you need help with...") },
            minLines = 2,
            maxLines = 6,
            enabled = !assistantState.generating,
        )

        Button(
            onClick = {
                assistantController?.ask(question)
                question = ""
            },
            enabled = question.isNotBlank() && !assistantState.generating && assistantController != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (assistantState.generating) "Thinking..." else "Send message")
        }

        Text(
            assistantState.status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Your offline knowledge files", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${assistantState.datasetFiles} supported files and ${assistantState.datasetEntries} question-and-answer entries are ready.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text("Folder location", style = MaterialTheme.typography.labelLarge)
                Text(
                    assistantState.datasetFolderPath.ifBlank { "Preparing your folder..." },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Add CSV, JSON, JSONL, plain-text question-and-answer files, or a ZIP archive. The file name does not matter; the app checks the file contents.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (assistantState.ignoredFiles > 0) {
                    Text(
                        "${assistantState.ignoredFiles} files were skipped because they did not contain a supported question-and-answer structure.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onAddDatasetFiles,
                    enabled = !assistantState.generating,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Add knowledge files")
                }
                TextButton(
                    onClick = { assistantController?.prepare() },
                    enabled = !assistantState.generating,
                ) { Text("Scan files again") }
            }
        }

        Text(
            "Your conversation history, knowledge files and personal habit records stay on this phone. Only suitable factual reference questions may be sent to Wikipedia when you are online. Chat and personal habit analysis work offline; no account or paid AI service is required.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(4.dp))
    }
}
