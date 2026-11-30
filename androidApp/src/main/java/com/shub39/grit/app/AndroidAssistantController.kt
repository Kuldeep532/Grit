/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.app

import android.app.DownloadManager
import android.content.Context
import android.os.Environment
import com.shub39.grit.BuildConfig
import com.shub39.grit.shared.ui.assistant.AssistantController
import com.shub39.grit.shared.ui.assistant.AssistantModelState
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

class AndroidAssistantController(
    context: Context,
    private val authAccessToken: () -> String?,
) : AssistantController {
    private val appContext = context.applicationContext
    private val preferences =
        appContext.getSharedPreferences("nexus_assistant", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        removeLegacyLocalModel()
    }

    private val mutableState = MutableStateFlow(AssistantModelState())
    override val state: StateFlow<AssistantModelState> = mutableState.asStateFlow()

    override fun prepare() {
        mutableState.update {
            it.copy(
                ready = true,
                status = "Ready to answer in Hindi or English.",
                error = null,
            )
        }
    }

    override fun ask(question: String) {
        val cleanedQuestion = question.trim()
        if (cleanedQuestion.isEmpty() || mutableState.value.generating) return

        scope.launch {
            mutableState.update {
                it.copy(
                    generating = true,
                    reply = "",
                    error = null,
                    status = "Getting your answer from Nexus Assistant.",
                )
            }

            try {
                val result = requestAnswer(cleanedQuestion)
                mutableState.update {
                    it.copy(
                        generating = false,
                        reply = result.text,
                        remainingQuestions = result.remainingQuestions,
                        dailyLimit = result.dailyLimit,
                        resetsAt = result.resetsAt,
                        status = "Your answer is ready.",
                        error = null,
                    )
                }
            } catch (exception: AssistantRequestException) {
                mutableState.update {
                    it.copy(
                        generating = false,
                        error = exception.userMessage,
                        status = "The assistant could not complete this request.",
                    )
                }
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(
                        generating = false,
                        error = "Please check your internet connection and try again.",
                        status = "The assistant is temporarily unavailable.",
                    )
                }
            }
        }
    }

    override fun clearReply() {
        mutableState.update { it.copy(reply = "", error = null) }
    }

    fun release() {
        scope.cancel()
    }

    private fun requestAnswer(question: String): AssistantResponse {
        val accessToken = authAccessToken() ?: throw AssistantRequestException("LOGIN_REQUIRED")
        val endpoint = BuildConfig.SUPABASE_URL.trimEnd('/') + "/functions/v1/nexus-ai-chat"
        val connection = URL(endpoint).openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            connection.doOutput = true
            connection.setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            connection.setRequestProperty("Authorization", "Bearer $accessToken")
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Cache-Control", "no-store")
            connection.setRequestProperty("x-install-id", installationId())

            val requestBody =
                JSONObject()
                    .put("provider", "gemini")
                    .put("message", question)
                    .toString()

            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(requestBody)
            }

            val statusCode = connection.responseCode
            val responseStream =
                if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val responseBody =
                responseStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val response = JSONObject(responseBody.ifBlank { "{}" })

            if (statusCode !in 200..299) {
                throw AssistantRequestException(
                    code = response.optString("error", "AI_REQUEST_FAILED"),
                )
            }

            val answer = response.optString("text").trim()
            if (answer.isBlank()) throw AssistantRequestException("AI_REQUEST_FAILED")

            return AssistantResponse(
                text = answer,
                remainingQuestions = response.optInt("remaining", -1).takeIf { it >= 0 },
                dailyLimit = response.optInt("dailyLimit", 5).coerceAtLeast(1),
                resetsAt = response.optString("resetsAt").takeIf { it.isNotBlank() },
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun removeLegacyLocalModel() {
        try {
            val oldPreferences =
                appContext.getSharedPreferences("nexus_assistant_model", Context.MODE_PRIVATE)
            val oldDownloadId = oldPreferences.getLong("model_download_id", -1L)
            if (oldDownloadId >= 0L) {
                val downloadManager =
                    appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                downloadManager?.remove(oldDownloadId)
            }

            val oldDirectory =
                appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: appContext.filesDir
            File(oldDirectory, "nexus-qwen3-0.6b-int4.litertlm").delete()
            oldPreferences.edit().clear().apply()
        } catch (_: Exception) {
            // Cleanup is best-effort; the online assistant does not depend on the old model.
        }
    }

    private fun installationId(): String {
        val saved = preferences.getString(KEY_INSTALLATION_ID, null)
        if (!saved.isNullOrBlank()) return saved

        val created = UUID.randomUUID().toString()
        preferences.edit().putString(KEY_INSTALLATION_ID, created).apply()
        return created
    }

    private data class AssistantResponse(
        val text: String,
        val remainingQuestions: Int?,
        val dailyLimit: Int,
        val resetsAt: String?,
    )

    private class AssistantRequestException(
        code: String,
    ) : Exception(code) {
        val userMessage: String =
            when (code) {
                "LOGIN_REQUIRED" ->
                    "Please sign in to your Nexus account before using Nexus Assistant."
                "DAILY_LIMIT_REACHED" ->
                    "You have used all 5 free questions for today. Please try again after the daily reset."
                "AI_TEMPORARILY_UNAVAILABLE" ->
                    "The AI service is busy right now. Your question has not used a free question. Please try again later."
                "AI_NOT_CONFIGURED", "AI_SERVICE_NOT_READY" ->
                    "The assistant service is being prepared. Please try again later."
                "MESSAGE_TOO_LONG" ->
                    "Please shorten your question and try again."
                else ->
                    "We could not get an answer right now. Please try again in a moment."
            }
    }

    companion object {
        private const val KEY_INSTALLATION_ID = "installation_id"
    }
}
