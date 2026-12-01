/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.nexuslife.app

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import com.nexuslife.core.habits.HabitRepo
import com.nexuslife.shared.ui.assistant.AssistantChatMessage
import com.nexuslife.shared.ui.assistant.AssistantController
import com.nexuslife.shared.ui.assistant.AssistantModelState
import com.nexuslife.shared.ui.assistant.LocalDatasetFile
import com.nexuslife.shared.ui.assistant.LocalDatasetResponseGenerator
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class AndroidAssistantController(
    context: Context,
    private val habitRepo: HabitRepo,
) : AssistantController {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val generator = LocalDatasetResponseGenerator()
    private val datasetLock = Any()
    private var variation = 0
    private var nextMessageId = 1L

    private val datasetDirectory: File by lazy {
        val documents = appContext.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: appContext.filesDir
        File(documents, "NexusLife/KnowledgeBase").apply { mkdirs() }
    }

    private val mutableState = MutableStateFlow(AssistantModelState())
    override val state: StateFlow<AssistantModelState> = mutableState.asStateFlow()

    override fun prepare() {
        mutableState.update {
            it.copy(
                ready = true,
                status = "Checking your offline knowledge files.",
                error = null,
                datasetFolderPath = datasetDirectory.absolutePath,
            )
        }
        scope.launch {
            installStarterDataset()
            refreshDatasets()
        }
    }

    private fun installStarterDataset() {
        val starterFile = File(datasetDirectory, "nexus-life-basics.json")
        if (starterFile.exists()) return
        runCatching {
            datasetDirectory.mkdirs()
            appContext.assets.open("nexus-life-basics.json").use { source ->
                starterFile.outputStream().use { destination -> source.copyTo(destination) }
            }
        }
    }

    override fun importDatasetFiles(uris: List<String>) {
        if (uris.isEmpty()) return
        scope.launch {
            datasetDirectory.mkdirs()
            var imported = 0
            uris.forEach { value ->
                val count = runCatching {
                    val uri = Uri.parse(value)
                    runCatching { appContext.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    val displayName = appContext.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null,
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    } ?: "knowledge-file-${imported + 1}"
                    val input = appContext.contentResolver.openInputStream(uri)
                        ?: error("File could not be opened")
                    input.use { source ->
                        if (displayName.endsWith(".zip", ignoreCase = true)) {
                            extractZip(source)
                        } else {
                            val target = uniqueTarget(displayName)
                            if (copyLimited(source, target)) 1 else 0
                        }
                    }
                }.getOrDefault(0)
                imported += count
            }
            refreshDatasets()
            mutableState.update {
                it.copy(
                    status = if (imported > 0) "${imported} dataset files added." else "No files were added.",
                    error = if (imported > 0) null else "Please choose readable CSV, JSON, JSONL, text, or ZIP files.",
                )
            }
        }
    }

    private fun uniqueTarget(relativeName: String): File {
        val safeParts = relativeName
            .replace(92.toChar(), '/')
            .split('/')
            .filter { it.isNotBlank() && it != "." && it != ".." }
            .map { it.replace(Regex("[<>:\"|?*]"), "_") }
        require(safeParts.isNotEmpty()) { "Invalid file name" }

        val root = datasetDirectory.canonicalFile
        val requested = File(root, safeParts.joinToString(File.separator)).canonicalFile
        require(requested.path.startsWith(root.path + File.separator)) { "Invalid file path" }
        requested.parentFile?.mkdirs()

        if (!requested.exists()) return requested
        val base = requested.nameWithoutExtension
        val extension = requested.extension
        var suffix = 2
        var candidate: File
        do {
            val candidateName = if (extension.isBlank()) "${base}_${suffix}" else "${base}_${suffix}.${extension}"
            candidate = File(requested.parentFile, candidateName)
            suffix++
        } while (candidate.exists())
        return candidate
    }

    private fun copyLimited(source: InputStream, target: File): Boolean {
        var copied = 0L
        val buffer = ByteArray(8_192)
        target.outputStream().use { destination ->
            while (true) {
                val count = source.read(buffer)
                if (count < 0) break
                copied += count
                if (copied > MAX_FILE_BYTES) {
                    target.delete()
                    return false
                }
                destination.write(buffer, 0, count)
            }
        }
        return true
    }

    private fun extractZip(source: InputStream): Int {
        var imported = 0
        var totalBytes = 0L
        var visited = 0
        ZipInputStream(source.buffered()).use { archive ->
            var entry = archive.nextEntry
            while (entry != null && visited < MAX_FILE_COUNT && totalBytes < MAX_TOTAL_EXTRACTED_BYTES) {
                if (!entry.isDirectory) {
                    val target = runCatching { uniqueTarget(entry.name) }.getOrNull()
                    if (target != null) {
                        var fileBytes = 0L
                        var tooLarge = false
                        val buffer = ByteArray(8_192)
                        target.outputStream().use { destination ->
                            while (true) {
                                val count = archive.read(buffer)
                                if (count < 0) break
                                fileBytes += count
                                totalBytes += count
                                if (fileBytes > MAX_FILE_BYTES || totalBytes > MAX_TOTAL_EXTRACTED_BYTES) {
                                    tooLarge = true
                                    break
                                }
                                destination.write(buffer, 0, count)
                            }
                        }
                        if (tooLarge) target.delete() else imported++
                    }
                    visited++
                }
                archive.closeEntry()
                entry = archive.nextEntry
            }
        }
        return imported
    }

    override fun ask(question: String) {
        val cleanedQuestion = question.trim()
        if (cleanedQuestion.isEmpty() || mutableState.value.generating) return

        val userMessage = AssistantChatMessage(
            id = nextMessageId++,
            text = cleanedQuestion,
            fromAssistant = false,
        )
        mutableState.update {
            it.copy(
                generating = true,
                reply = "",
                answerSourceFile = null,
                error = null,
                status = "Looking through your offline knowledge files.",
                chatMessages = it.chatMessages + userMessage,
            )
        }

        scope.launch {
            try {
                val habitInsight = if (isHabitQuestion(cleanedQuestion)) {
                    runCatching { createHabitInsight(cleanedQuestion) }.getOrNull()
                } else {
                    null
                }
                if (habitInsight != null) {
                    mutableState.update {
                        it.copy(
                            generating = false,
                            reply = habitInsight,
                            answerSourceFile = null,
                            status = "Your saved habit records have been analysed on this phone.",
                            error = null,
                            chatMessages = it.chatMessages + AssistantChatMessage(
                                id = nextMessageId++,
                                text = habitInsight,
                                fromAssistant = true,
                            ),
                        )
                    }
                    return@launch
                }

                val result = synchronized(datasetLock) {
                    refreshDatasets()
                    val direct = generator.answer(cleanedQuestion, variation++)
                    if (direct.matched) {
                        direct
                    } else {
                        val previousQuestion = mutableState.value.chatMessages
                            .dropLast(1)
                            .lastOrNull { !it.fromAssistant }
                            ?.text
                        if (previousQuestion.isNullOrBlank()) {
                            direct
                        } else {
                            generator.answer("$previousQuestion $cleanedQuestion", variation++)
                                .takeIf { it.matched } ?: direct
                        }
                    }
                }
                if (result.matched) {
                    val assistantMessage = AssistantChatMessage(
                        id = nextMessageId++,
                        text = result.text,
                        fromAssistant = true,
                        sourceFile = result.sourceFile,
                    )
                    mutableState.update {
                        it.copy(
                            generating = false,
                            reply = result.text,
                            answerSourceFile = result.sourceFile,
                            status = "A local answer is ready.",
                            error = null,
                            chatMessages = it.chatMessages + assistantMessage,
                        )
                    }
                } else {
                    val fallback = if (mutableState.value.datasetEntries == 0) {
                        "I don't have any question-and-answer files to search yet. Add a supported knowledge file, then ask me again."
                    } else {
                        "I couldn't find a reliable match in the files stored on this phone, so I won't make up an answer. Try asking in a different way or add a matching question and answer to your knowledge files."
                    }
                    mutableState.update {
                        it.copy(
                            generating = false,
                            status = "No matching local solution was found.",
                            error = fallback,
                            chatMessages = it.chatMessages + AssistantChatMessage(
                                id = nextMessageId++,
                                text = fallback,
                                fromAssistant = true,
                            ),
                        )
                    }
                }
            } catch (_: Exception) {
                val message = "I couldn't read the local knowledge files. Please check the files and try again."
                mutableState.update {
                    it.copy(
                        generating = false,
                        status = "Your local files could not be read.",
                        error = message,
                        chatMessages = it.chatMessages + AssistantChatMessage(
                            id = nextMessageId++,
                            text = message,
                            fromAssistant = true,
                        ),
                    )
                }
            }
        }
    }

    private fun isHabitQuestion(question: String): Boolean {
        val text = question.lowercase()
        val keywords = listOf(
            "habit", "routine", "consistency", "consistent", "streak", "daily progress",
            "sleep", "wake up", "नींद", "सोना", "जागना", "आदत", "नियमित", "दिनचर्या",
            "आदतों", "प्रगति", "रूटीन",
        )
        return keywords.any { it in text }
    }

    private suspend fun createHabitInsight(question: String): String {
        val records = habitRepo.getHabitsWithAnalytics().first()
        val isHindi = question.any { it in '\u0900'..'\u097F' }
        val lowerQuestion = question.lowercase()
        val isSleepQuestion = listOf("sleep", "नींद", "सोना").any { it in lowerQuestion }
        val relevantRecords = if (isSleepQuestion) {
            records.filter { habit ->
                val details = "${habit.habit.title} ${habit.habit.description}".lowercase()
                listOf("sleep", "नींद", "सोना", "bedtime").any { it in details }
            }
        } else {
            records
        }

        if (relevantRecords.isEmpty()) {
            return if (isSleepQuestion && records.isNotEmpty()) {
                if (isHindi) {
                    "मुझे आपके Habit Tracker में नींद से जुड़ी कोई दर्ज आदत नहीं मिली। नींद का रिकॉर्ड देखने के लिए पहले Habit Tracker में नींद से जुड़ी आदत जोड़ें और उसकी प्रगति दर्ज करें।"
                } else {
                    "I couldn't find a sleep-related habit in your tracker. Add a sleep habit and record it there before asking me to analyse your sleep routine."
                }
            } else if (isHindi) {
                "अभी Nexus Life में आपकी कोई आदत दर्ज नहीं है। पहले Habit Tracker में अपनी एक-दो आदतें जोड़ें और कुछ दिनों तक उनकी प्रगति दर्ज करें। उसके बाद मैं आपके रिकॉर्ड का सार बता सकूँगा।"
            } else {
                "You haven't added any habits to Nexus Life yet. Add one or two habits in Habit Tracker and record your progress for a few days. Then I can analyse the records saved on this phone."
            }
        }

        val weakestFirst = relevantRecords.sortedBy { it.consistency }.take(5)
        val details = weakestFirst.joinToString(separator = "\n") { item ->
            val percentage = (item.consistency.coerceIn(0f, 1f) * 100).roundToInt()
            if (isHindi) {
                "• ${item.habit.title}: नियमितता ${percentage}%, वर्तमान क्रम ${item.currentStreak} दिन, सबसे लंबा क्रम ${item.bestStreak} दिन।"
            } else {
                "• ${item.habit.title}: ${percentage}% consistency, current streak ${item.currentStreak} days, best streak ${item.bestStreak} days."
            }
        }

        return if (isHindi) {
            "मैंने इस फोन में सेव की गई आपकी आदतों का विश्लेषण किया है। जिन आदतों पर थोड़ा अधिक ध्यान दिया जा सकता है, उनका सार यह है:\n\n$details\n\nयह आपकी दर्ज की गई प्रगति का सार है, कोई निर्णय नहीं। इस सप्ताह एक आदत चुनें और उसे निभाना थोड़ा आसान बनाएं।"
        } else {
            "I analysed the habit records saved in Nexus Life on this phone. These are the habits that may benefit from a little more attention:\n\n$details\n\nThis is a summary of your recorded progress, not a judgement. Choose one habit this week and make it a little easier to follow."
        }
    }

    override fun clearReply() {
        mutableState.update { it.copy(reply = "", answerSourceFile = null, error = null) }
    }

    override fun clearConversation() {
        mutableState.update {
            it.copy(
                chatMessages = emptyList(),
                reply = "",
                answerSourceFile = null,
                error = null,
                status = "Conversation cleared. Your offline knowledge files are unchanged.",
            )
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun refreshDatasets() = synchronized(datasetLock) {
        datasetDirectory.mkdirs()
        var totalBytes = 0L
        val documents = datasetDirectory.walkTopDown()
            .filter { it.isFile && it.length() in 1..MAX_FILE_BYTES }
            .sortedBy { it.absolutePath }
            .mapNotNull { file ->
                val size = file.length()
                if (totalBytes + size > MAX_TOTAL_DATASET_BYTES) {
                    null
                } else {
                    totalBytes += size
                    runCatching {
                        LocalDatasetFile(
                            name = file.relativeTo(datasetDirectory).invariantSeparatorsPath,
                            content = file.readText(Charsets.UTF_8),
                        )
                    }.getOrNull()
                }
            }
            .take(MAX_FILE_COUNT)
            .toList()

        val summary = generator.load(documents)
        mutableState.update {
            it.copy(
                datasetFiles = summary.filesWithQuestions,
                datasetEntries = summary.entriesLoaded,
                datasetFolderPath = datasetDirectory.absolutePath,
                ignoredFiles = summary.ignoredFiles.size,
            )
        }
    }

    companion object {
        private const val MAX_FILE_BYTES = 10L * 1024L * 1024L
        private const val MAX_FILE_COUNT = 500
        private const val MAX_TOTAL_DATASET_BYTES = 50L * 1024L * 1024L
        private const val MAX_TOTAL_EXTRACTED_BYTES = 50L * 1024L * 1024L
    }
}
