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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun LocalAssistantPage(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var question by rememberSaveable { mutableStateOf("") }
    var answer by remember { mutableStateOf<AssistantAnswer?>(null) }
    var answerCount by rememberSaveable { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val scrollState = rememberScrollState()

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
            text = "Ask in Hindi or English. Nexus Assistant searches Wikipedia when internet is available and uses its built-in guidance if the search is unavailable. No account or large AI model is needed.",
            style = MaterialTheme.typography.bodyMedium,
        )

        OutlinedTextField(
            value = question,
            onValueChange = { question = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Your question") },
            placeholder = { Text("For example: How can I build a daily habit?") },
            minLines = 3,
            maxLines = 5,
        )

        Button(
            onClick = {
                scope.launch {
                    isLoading = true
                    answer = LocalAssistantLibrary.answerOnline(question, answerCount)
                    answerCount += 1
                    isLoading = false
                }
            },
            enabled = question.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (isLoading) "Searching..." else "Get answer")
        }

        if (isLoading) {
            Text("Searching trusted reference information. Please wait.")
        }

        answer?.let { result ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (result.sourceUrl != null) "Information from Wikipedia" else if (result.matched) "Answer from the built-in guidance" else "No verified match yet",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(text = result.text, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = if (result.matched) "Related references" else "You can check these trusted websites",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (result.sourceUrl != null) {
                        TextButton(onClick = { uriHandler.openUri(result.sourceUrl) }) {
                            Text(result.sourceNames.firstOrNull() ?: "Open Wikipedia article")
                        }
                    } else {
                        result.sourceNames.forEach { sourceName ->
                            val source = LocalAssistantLibrary.sources.firstOrNull { it.name == sourceName }
                            if (source != null) {
                                TextButton(onClick = { uriHandler.openUri(source.url) }) {
                                    Text(source.name)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Trusted reference websites",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Wikipedia search needs an internet connection. If it is unavailable or no useful article is found, the assistant falls back to its small built-in guidance. The app does not download a Wikipedia database.",
            style = MaterialTheme.typography.bodySmall,
        )

        LocalAssistantLibrary.sources.forEach { source ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TextButton(onClick = { uriHandler.openUri(source.url) }) {
                        Text(source.name)
                    }
                    Text(
                        text = source.description,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
                    )
                }
            }
        }

        Text(
            text = "This assistant retrieves information; it is not a generative AI and may not understand every question. Wikipedia content can be incomplete or outdated. For medical, legal, financial or time-sensitive questions, verify information with a qualified professional or official source.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
