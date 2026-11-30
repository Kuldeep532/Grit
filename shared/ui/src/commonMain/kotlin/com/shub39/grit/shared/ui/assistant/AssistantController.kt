/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.shared.ui.assistant

import kotlinx.coroutines.flow.StateFlow

data class AssistantModelState(
    val modelDownloaded: Boolean = false,
    val downloading: Boolean = false,
    val progressPercent: Int = 0,
    val preparing: Boolean = false,
    val ready: Boolean = false,
    val generating: Boolean = false,
    val reply: String = "",
    val status: String = "The offline AI model will download over Wi-Fi.",
    val error: String? = null,
    val retryAllowed: Boolean = true,
)

interface AssistantController {
    val state: StateFlow<AssistantModelState>

    fun ensureModelDownload()

    fun prepare()

    fun ask(question: String)

    fun clearReply()
}
