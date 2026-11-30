/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.shared.ui.assistant

import kotlinx.coroutines.flow.StateFlow

data class AssistantModelState(
    val ready: Boolean = false,
    val generating: Boolean = false,
    val reply: String = "",
    val status: String = "Ready to answer in Hindi or English.",
    val error: String? = null,
    val remainingQuestions: Int? = null,
    val dailyLimit: Int = 5,
    val resetsAt: String? = null,
)

interface AssistantController {
    val state: StateFlow<AssistantModelState>

    fun prepare()

    fun ask(question: String)

    fun clearReply()
}
