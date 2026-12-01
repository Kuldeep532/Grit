/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.nexuslife.shared.ui.assistant

import kotlinx.coroutines.flow.StateFlow

data class AssistantChatMessage(
    val id: Long,
    val text: String,
    val fromAssistant: Boolean,
    val sourceFile: String? = null,
    val sourceLabel: String? = null,
    val sourceUrl: String? = null,
)

data class AssistantModelState(
    val ready: Boolean = false,
    val generating: Boolean = false,
    val reply: String = "",
    val status: String = "Checking your offline knowledge files.",
    val error: String? = null,
    val datasetFiles: Int = 0,
    val datasetEntries: Int = 0,
    val datasetFolderPath: String = "",
    val answerSourceFile: String? = null,
    val ignoredFiles: Int = 0,
    val chatMessages: List<AssistantChatMessage> = emptyList(),
    val quoteText: String = "You don't need to finish everything today. Just take the next meaningful step.",
    val quoteAuthor: String = "",
    val quoteSourceUrl: String? = null,
    val quoteAttribution: String = "A saved offline reminder.",
)

interface AssistantController {
    val state: StateFlow<AssistantModelState>

    fun prepare()

    fun ask(question: String)

    fun clearReply()

    fun clearConversation() {}

    fun importDatasetFiles(uris: List<String>) {}

    fun openSource(url: String) {}
}
