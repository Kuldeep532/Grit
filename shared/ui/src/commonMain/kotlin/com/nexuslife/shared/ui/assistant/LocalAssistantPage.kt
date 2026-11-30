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

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(scrollState).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            TextButton(onClick = onNavigateBack) { Text("Back") }
            Text(
                text = "Offline Solution Assistant",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = 8.dp, top = 10.dp),
            )
        }

        Text(
            text = "Ask about a practical, everyday problem in Hindi or English. Nexus Life includes a starter collection of local answers for planning, focus, habits, study and everyday productivity. You can add your own question-and-answer files at any time. It is designed for useful solutions, not general conversation.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Your local knowledge files", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${assistantState.datasetFiles} dataset files and ${assistantState.datasetEntries} question-and-answer entries found.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text("Folder location", style = MaterialTheme.typography.labelLarge)
                Text(
                    assistantState.datasetFolderPath.ifBlank { "Preparing your folder..." },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "The starter knowledge collection is added automatically on first use. You can add more CSV, JSON, JSONL or plain-text Q&A files to this folder or its subfolders, or select a ZIP archive. File names do not matter; the app checks file contents for question-and-answer fields.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (assistantState.ignoredFiles > 0) {
                    Text(
                        "${assistantState.ignoredFiles} files did not contain a supported question-and-answer structure and were skipped.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onAddDatasetFiles,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Add dataset files") }
                TextButton(
                    onClick = { assistantController?.prepare() },
                    enabled = !assistantState.generating,
                ) { Text("Scan files again") }
            }
        }

        Text(
            text = "Answers use the language available in the matching dataset. For both Hindi and English answers, include both language fields in your files.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = "Everything is processed on your phone. No online AI service, account or internet connection is needed.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = question,
            onValueChange = {
                question = it
                assistantController?.clearReply()
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Describe what you need help with") },
            placeholder = { Text("For example: How can I build a steady daily routine?") },
            minLines = 3,
            maxLines = 6,
            enabled = !assistantState.generating,
        )

        Button(
            onClick = { assistantController?.ask(question) },
            enabled = question.isNotBlank() && !assistantState.generating && assistantController != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (assistantState.generating) "Finding a local solution..." else "Find a solution")
        }

        Text(
            text = assistantState.status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (assistantState.generating) {
            Text("Please wait while your local files are checked.", style = MaterialTheme.typography.bodyMedium)
        }

        if (assistantState.reply.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Suggested solution", style = MaterialTheme.typography.titleMedium)
                    Text(assistantState.reply, style = MaterialTheme.typography.bodyLarge)
                    assistantState.answerSourceFile?.let { source ->
                        Text("Source file: $source", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        assistantState.error?.let { message ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("No local answer yet", style = MaterialTheme.typography.titleMedium)
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}
