/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.shared.ui.assistant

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
                text = "Nexus Assistant",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = 8.dp, top = 10.dp),
            )
        }

        Text(
            text = "Ask your questions in Hindi or English. Answers are generated using Google Gemini. An internet connection and a signed-in Nexus account are required. Other app features remain available in Guest Mode.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Text(
            text = "Free access includes 5 questions per day. Do not enter passwords, payment details or other sensitive personal information.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        assistantState.remainingQuestions?.let { remaining ->
            Text(
                text = "Free questions remaining today: $remaining of ${assistantState.dailyLimit}.",
                style = MaterialTheme.typography.labelLarge,
            )
        }

        OutlinedTextField(
            value = question,
            onValueChange = {
                question = it
                assistantController?.clearReply()
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Your question") },
            placeholder = { Text("Ask a question in Hindi or English") },
            minLines = 3,
            maxLines = 6,
            enabled = !assistantState.generating,
        )

        Button(
            onClick = { assistantController?.ask(question) },
            enabled = question.isNotBlank() && !assistantState.generating && assistantController != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (assistantState.generating) "Getting your answer..." else "Ask Nexus Assistant")
        }

        if (assistantState.generating) {
            Text(
                text = "Please wait while your answer is prepared.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        if (assistantState.reply.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Nexus Assistant", style = MaterialTheme.typography.titleMedium)
                    Text(assistantState.reply, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        assistantState.error?.let { message ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Unable to get an answer", style = MaterialTheme.typography.titleMedium)
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "After sign-in, your question is sent to Nexus Life's secure server and then to Google Gemini to prepare the answer. The app does not send your Gemini API key from the phone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
