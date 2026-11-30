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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun LocalAssistantPage(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    assistantController: AssistantController? = null,
) {
    var question by rememberSaveable { mutableStateOf("") }
    var localAnswer by remember { mutableStateOf<AssistantAnswer?>(null) }
    var answerCount by rememberSaveable { mutableIntStateOf(0) }
    val fallbackState = remember { MutableStateFlow(AssistantModelState()) }
    val assistantStateFlow = assistantController?.state ?: fallbackState
    val assistantState by assistantStateFlow.collectAsState()
    val uriHandler = LocalUriHandler.current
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
            text = "Ask in Hindi or English. When the offline AI model is ready, answers are generated on this phone. Your questions are not sent to an AI server.",
            style = MaterialTheme.typography.bodyMedium,
        )

        if (assistantController != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Offline AI model", style = MaterialTheme.typography.titleMedium)
                    Text(assistantState.status, style = MaterialTheme.typography.bodyMedium)
                    if (assistantState.downloading) {
                        Text(
                            "Download progress: ${assistantState.progressPercent} percent",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    assistantState.error?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = assistantController::ensureModelDownload) {
                            Text("Try again")
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = question,
            onValueChange = {
                question = it
                localAnswer = null
                assistantController?.clearReply()
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Your question") },
            placeholder = { Text("Ask a question in Hindi or English") },
            minLines = 3,
            maxLines = 5,
        )

        Button(
            onClick = {
                if (assistantController != null && assistantState.modelDownloaded && assistantState.error == null) {
                    localAnswer = null
                    assistantController.ask(question)
                } else {
                    localAnswer = LocalAssistantLibrary.answer(question, answerCount)
                    answerCount += 1
                }
            },
            enabled = question.isNotBlank() && !assistantState.generating && !assistantState.preparing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (assistantState.modelDownloaded && assistantState.error == null) "Ask Nexus Assistant" else "Get offline answer")
        }

        if (assistantState.reply.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Nexus Assistant", style = MaterialTheme.typography.titleMedium)
                    Text(assistantState.reply, style = MaterialTheme.typography.bodyLarge)
                    if (assistantState.generating) {
                        Text("Preparing answer…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        localAnswer?.let { result ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (result.matched) "Offline answer" else "No matching offline answer",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(text = result.text, style = MaterialTheme.typography.bodyLarge)
                    if (result.sourceNames.isNotEmpty()) {
                        Text(
                            text = if (result.matched) {
                                "References: ${result.sourceNames.joinToString()}"
                            } else {
                                "If you need more detail, you can search a trusted source:"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!result.matched) {
                        result.sourceNames.take(4).forEach { sourceName ->
                            val source = LocalAssistantLibrary.sources.firstOrNull { it.name == sourceName }
                            if (source != null) {
                                TextButton(onClick = {
                                    uriHandler.openUri(LocalAssistantLibrary.searchUrl(source, question))
                                }) {
                                    Text("Search ${source.name}")
                                }
                            }
                        }
                    }
                }
            }
        }

        assistantState.error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "The 328 MiB AI model downloads once over Wi-Fi. After that, answers are generated offline on this phone. The model needs enough memory; built-in offline answers remain available on phones that cannot run it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
