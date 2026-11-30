/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.app

import android.app.ActivityManager
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.Role
import com.shub39.grit.shared.ui.assistant.AssistantController
import com.shub39.grit.shared.ui.assistant.AssistantModelState
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AndroidAssistantController(context: Context) : AssistantController {
    private val appContext = context.applicationContext
    private val downloadManager =
        appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val preferences =
        appContext.getSharedPreferences("nexus_assistant_model", Context.MODE_PRIVATE)
    private val modelDirectory =
        appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: appContext.filesDir
    private val modelFile = File(modelDirectory, MODEL_FILE)

    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val modelExecutor = Executors.newSingleThreadExecutor()
    private val modelDispatcher = modelExecutor.asCoroutineDispatcher()
    private val modelScope = CoroutineScope(SupervisorJob() + modelDispatcher)
    private val downloadStarted = AtomicBoolean(false)

    private var downloadJob: Job? = null
    private var engine: Engine? = null
    private var conversation: Conversation? = null
    @Volatile private var prepareRequested = false

    private val mutableState = MutableStateFlow(AssistantModelState())
    override val state: StateFlow<AssistantModelState> = mutableState.asStateFlow()

    override fun ensureModelDownload() {
        if (!hasEnoughMemory()) {
            mutableState.update {
                it.copy(
                    downloading = false,
                    preparing = false,
                    ready = false,
                    error = "This phone does not have enough memory for the offline AI model. The built-in offline answers are still available.",
                    status = "The offline AI model requires at least 5 GB of RAM.",
                    retryAllowed = false,
                )
            }
            return
        }
        if (mutableState.value.error != null) {
            downloadStarted.set(false)
        }
        if (!downloadStarted.compareAndSet(false, true)) return

        downloadJob = downloadScope.launch {
            if (modelFile.isFile && modelFile.length() == MODEL_SIZE_BYTES) {
                if (verifyModelFile()) {
                    onModelDownloaded()
                    return@launch
                }
                modelFile.delete()
            }

            val previousId = preferences.getLong(KEY_DOWNLOAD_ID, -1L)
            if (previousId >= 0L && hasActiveDownload(previousId)) {
                monitorDownload(previousId)
                return@launch
            }

            if (previousId >= 0L) {
                preferences.edit().remove(KEY_DOWNLOAD_ID).apply()
            }
            if (modelFile.exists()) modelFile.delete()
            enqueueDownload()
        }
    }

    override fun prepare() {
        prepareRequested = true
        ensureModelDownload()
        if (mutableState.value.modelDownloaded) {
            modelScope.launch { loadEngineIfNeeded() }
        }
    }

    override fun ask(question: String) {
        val cleaned = question.trim()
        if (cleaned.isEmpty()) return

        prepareRequested = true
        ensureModelDownload()
        modelScope.launch {
            if (!loadEngineIfNeeded()) return@launch

            mutableState.update {
                it.copy(
                    generating = true,
                    reply = "",
                    error = null,
                    status = "Preparing your answer on this device.",
                )
            }

            try {
                val activeConversation = conversation ?: return@launch
                activeConversation
                    .sendMessageAsync(
                        cleaned,
                        extraContext = mapOf("enable_thinking" to false),
                        maxOutputToken = 320,
                    )
                    .collect { message ->
                        if (message.role == Role.MODEL) {
                            mutableState.update { current ->
                                current.copy(reply = current.reply + message.toString())
                            }
                        }
                    }

                mutableState.update {
                    it.copy(
                        generating = false,
                        status = "Answer generated on this device. Your question was not uploaded.",
                    )
                }
            } catch (exception: Exception) {
                mutableState.update {
                    it.copy(
                        generating = false,
                        error = "The offline assistant could not prepare an answer. Please try again.",
                        status = "The offline assistant is temporarily unavailable.",
                    )
                }
            }
        }
    }

    override fun clearReply() {
        mutableState.update { it.copy(reply = "", error = null) }
    }

    fun release() {
        downloadScope.cancel()
        modelScope.launch {
            try {
                conversation?.close()
            } finally {
                conversation = null
                try {
                    engine?.close()
                } finally {
                    engine = null
                }
            }
        }.invokeOnCompletion {
            modelScope.cancel()
            modelDispatcher.close()
            modelExecutor.shutdown()
        }
    }

    private fun enqueueDownload() {
        if (appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) == null) {
            showDownloadError()
            return
        }
        if (!modelDirectory.exists() && !modelDirectory.mkdirs()) {
            showDownloadError()
            return
        }

        val request =
            DownloadManager.Request(Uri.parse(MODEL_URL))
                .setTitle("Nexus Life offline assistant")
                .setDescription("Downloading the Hindi and English AI model over Wi-Fi")
                .setMimeType("application/octet-stream")
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setAllowedOverMetered(false)
                .setAllowedOverRoaming(false)
                .setDestinationInExternalFilesDir(
                    appContext,
                    Environment.DIRECTORY_DOWNLOADS,
                    MODEL_FILE,
                )

        try {
            val id = downloadManager.enqueue(request)
            preferences.edit().putLong(KEY_DOWNLOAD_ID, id).apply()
            mutableState.update {
                it.copy(
                    downloading = true,
                    progressPercent = 0,
                    status = "Downloading the offline AI model. You can keep using the app.",
                    error = null,
                )
            }
            monitorDownload(id)
        } catch (exception: Exception) {
            showDownloadError()
        }
    }

    private suspend fun hasActiveDownload(id: Long): Boolean =
        withContext(Dispatchers.IO) {
            val cursor = downloadManager.query(DownloadManager.Query().setFilterById(id))
                ?: return@withContext false
            cursor.use {
                if (!it.moveToFirst()) return@withContext false
                val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                status == DownloadManager.STATUS_PENDING ||
                    status == DownloadManager.STATUS_RUNNING ||
                    status == DownloadManager.STATUS_PAUSED
            }
        }

    private suspend fun monitorDownload(id: Long) {
        while (true) {
            val snapshot =
                withContext(Dispatchers.IO) {
                    val cursor = downloadManager.query(DownloadManager.Query().setFilterById(id))
                        ?: return@withContext null
                    cursor.use {
                        if (!it.moveToFirst()) return@withContext null
                        DownloadSnapshot(
                            status = it.getInt(
                                it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                            ),
                            reason = it.getInt(
                                it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)
                            ),
                            downloaded = it.getLong(
                                it.getColumnIndexOrThrow(
                                    DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR
                                )
                            ),
                            total = it.getLong(
                                it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                            ),
                        )
                    }
                }

            if (snapshot == null) {
                showDownloadError()
                return
            }

            val progress =
                if (snapshot.total > 0L) {
                    ((snapshot.downloaded * 100L) / snapshot.total).toInt().coerceIn(0, 100)
                } else {
                    0
                }

            when (snapshot.status) {
                DownloadManager.STATUS_SUCCESSFUL -> {
                    if (verifyModelFile()) {
                        onModelDownloaded()
                    } else {
                        modelFile.delete()
                        showDownloadError()
                    }
                    return
                }

                DownloadManager.STATUS_FAILED -> {
                    preferences.edit().remove(KEY_DOWNLOAD_ID).apply()
                    showDownloadError()
                    return
                }

                DownloadManager.STATUS_PAUSED -> {
                    val waitingForWifi =
                        snapshot.reason == DownloadManager.PAUSED_WAITING_FOR_WIFI
                    mutableState.update {
                        it.copy(
                            downloading = true,
                            progressPercent = progress,
                            status = if (waitingForWifi) {
                                "Waiting for Wi-Fi. The rest of the app remains available."
                            } else {
                                "The model download is paused. Android will continue when possible."
                            },
                        )
                    }
                }

                else -> {
                    mutableState.update {
                        it.copy(
                            downloading = true,
                            progressPercent = progress,
                            status = "Downloading the offline AI model. You can keep using the app.",
                        )
                    }
                }
            }
            delay(1_000)
        }
    }

    private suspend fun verifyModelFile(): Boolean =
        withContext(Dispatchers.IO) {
            if (!modelFile.isFile || modelFile.length() != MODEL_SIZE_BYTES) return@withContext false

            val digest = MessageDigest.getInstance("SHA-256")
            modelFile.inputStream().buffered().use { input ->
                val buffer = ByteArray(1024 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            val actualHash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            actualHash.equals(MODEL_SHA256, ignoreCase = true)
        }

    private fun onModelDownloaded() {
        preferences.edit().remove(KEY_DOWNLOAD_ID).apply()
        mutableState.update {
            it.copy(
                modelDownloaded = true,
                downloading = false,
                progressPercent = 100,
                status = "The offline AI model is downloaded and verified.",
                error = null,
                retryAllowed = true,
            )
        }
        if (prepareRequested) {
            modelScope.launch { loadEngineIfNeeded() }
        }
    }

    private suspend fun loadEngineIfNeeded(): Boolean {
        if (conversation != null && engine != null) return true

        if (!modelFile.isFile || modelFile.length() != MODEL_SIZE_BYTES) {
            mutableState.update {
                it.copy(
                    modelDownloaded = false,
                    status = "The offline AI model is still downloading over Wi-Fi.",
                )
            }
            ensureModelDownload()
            return false
        }

        if (!hasEnoughMemory()) {
            mutableState.update {
                it.copy(
                    preparing = false,
                    ready = false,
                    error = "This phone does not have enough memory for the offline AI model. The built-in offline answers are still available.",
                    status = "The offline AI model requires at least 5 GB of RAM.",
                    retryAllowed = false,
                )
            }
            return false
        }

        mutableState.update {
            it.copy(
                preparing = true,
                error = null,
                status = "Preparing the offline AI model. This may take a few seconds.",
            )
        }

        return try {
            val candidate =
                Engine(
                    EngineConfig(
                        modelPath = modelFile.absolutePath,
                        backend = Backend.CPU(),
                        cacheDir = appContext.cacheDir.absolutePath,
                    )
                )
            candidate.initialize()
            engine = candidate
            conversation = candidate.createConversation(
                ConversationConfig(
                    systemInstruction = Contents.of(
                        "You are Nexus Assistant. Reply in the same language as the user, Hindi or English. " +
                            "Be clear, accurate and concise. If you are unsure, say so instead of inventing facts. " +
                            "Do not claim to have searched the internet. For medical, legal or financial topics, " +
                            "provide general information and recommend checking a qualified professional or official source."
                    ),
                    initialMessages = listOf(
                        Message.user("Start the conversation."),
                        Message.model("I am ready to help in Hindi or English.")
                    )
                )
            )
            mutableState.update {
                it.copy(
                    modelDownloaded = true,
                    preparing = false,
                    ready = true,
                    status = "The offline AI assistant is ready. Questions stay on this phone.",
                    error = null,
                    retryAllowed = true,
                )
            }
            true
        } catch (exception: Exception) {
            mutableState.update {
                it.copy(
                    preparing = false,
                    ready = false,
                    error = "The offline AI model could not start on this phone. You can still use the built-in answers.",
                    status = "The offline AI model could not start.",
                )
            }
            false
        }
    }

    private fun hasEnoughMemory(): Boolean {
        val activityManager =
            appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        return memoryInfo.totalMem >= MINIMUM_RAM_BYTES
    }

    private fun showDownloadError() {
        downloadStarted.set(false)
        mutableState.update {
            it.copy(
                downloading = false,
                error = "The AI model could not be downloaded. Check your Wi-Fi connection and try again.",
                status = "The built-in offline answers remain available.",
                retryAllowed = true,
            )
        }
    }

    private data class DownloadSnapshot(
        val status: Int,
        val reason: Int,
        val downloaded: Long,
        val total: Long,
    )

    companion object {
        private const val MODEL_URL =
            "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm"
        private const val MODEL_FILE = "nexus-qwen3-0.6b-int4.litertlm"
        private const val MODEL_SIZE_BYTES = 344_686_592L
        private const val MODEL_SHA256 =
            "96491bb0f78fa68098bf8f1d3628194c97041aff7894f8cc29303b3acdb877a9"
        private const val KEY_DOWNLOAD_ID = "model_download_id"
        private const val MINIMUM_RAM_BYTES = 5L * 1024L * 1024L * 1024L
    }
}
