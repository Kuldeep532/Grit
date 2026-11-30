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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp

@Composable
fun LocalAssistantPage(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var question by rememberSaveable { mutableStateOf("") }
    var answer by remember { mutableStateOf<AssistantAnswer?>(null) }
    var answerCount by rememberSaveable { mutableIntStateOf(0) }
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
            text = "Ask in Hindi or English. Nexus Assistant first checks its small built-in guidance. If it cannot answer, choose a trusted website to search your question. No AI account or API is needed.",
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
                answer = LocalAssistantLibrary.answer(question, answerCount)
                answerCount += 1
            },
            enabled = question.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Get answer")
        }

        answer?.let { result ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (result.matched) "Answer from the built-in guidance" else "No built-in answer found",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(text = result.text, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = if (result.matched) "Related references" else "You can check these trusted websites",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    result.sourceNames.forEach { sourceName ->
                        val source = LocalAssistantLibrary.sources.firstOrNull { it.name == sourceName }
                        if (source != null) {
                            TextButton(onClick = {
                                uriHandler.openUri(LocalAssistantLibrary.searchUrl(source, question))
                            }) {
                                Text("Search ${source.name} for this question")
                            }
                        }
                    }
                    Text(
                        text = "Your question is sent to the selected website or search provider only when you tap one of these links.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Trusted reference websites",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "External search is optional. The app makes no automatic web request. When you tap a source, your question opens in that website's search page or a site-specific web search.",
            style = MaterialTheme.typography.bodySmall,
        )

        LocalAssistantLibrary.sources.forEach { source ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TextButton(
                        onClick = { uriHandler.openUri(LocalAssistantLibrary.searchUrl(source, question)) },
                        enabled = question.isNotBlank(),
                    ) {
                        Text("Search ${source.name}")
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
            text = "This assistant is not a generative AI. External search opens a website; it does not guarantee that the website will provide a direct answer. Check the source, date and reliability. For medical, legal, financial or time-sensitive questions, use qualified professionals or official sources.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
