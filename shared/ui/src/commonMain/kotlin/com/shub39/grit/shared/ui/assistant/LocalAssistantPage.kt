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
            text = "Ask in Hindi or English. Answers appear here inside Nexus Life. The assistant checks its built-in offline guidance first. It does not open a website unless it cannot find a suitable answer and you choose a source.",
            style = MaterialTheme.typography.bodyMedium,
        )

        OutlinedTextField(
            value = question,
            onValueChange = {
                question = it
                answer = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Your question") },
            placeholder = { Text("Ask a question in Hindi or English") },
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
                        text = if (result.matched) "Answer" else "I could not find a reliable answer",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(text = result.text, style = MaterialTheme.typography.bodyLarge)

                    if (result.matched) {
                        if (result.sourceNames.isNotEmpty()) {
                            Text(
                                text = "Reference: ${result.sourceNames.joinToString()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Text(
                            text = "If you want, you can check a trusted source. Your question is shared only after you choose one.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        result.sourceNames.take(4).forEach { sourceName ->
                            val source = LocalAssistantLibrary.sources.firstOrNull { it.name == sourceName }
                            if (source != null) {
                                TextButton(
                                    onClick = {
                                        uriHandler.openUri(LocalAssistantLibrary.searchUrl(source, question))
                                    },
                                ) {
                                    Text("Search ${source.name}")
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Offline guidance is available without an account or AI service. A full generative AI model is not connected yet. The assistant will not guess when it cannot find a reliable answer.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
