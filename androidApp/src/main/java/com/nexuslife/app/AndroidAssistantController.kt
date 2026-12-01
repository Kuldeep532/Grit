/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.nexuslife.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import com.nexuslife.core.habits.HabitRepo
import com.nexuslife.shared.ui.assistant.AssistantChatMessage
import com.nexuslife.shared.ui.assistant.AssistantController
import com.nexuslife.shared.ui.assistant.AssistantModelState
import com.nexuslife.shared.ui.assistant.LocalDatasetFile
import com.nexuslife.shared.ui.assistant.LocalDatasetResponseGenerator
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import java.io.File
import java.io.InputStream
import java.net.URLEncoder
import java.util.zip.ZipInputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.json.JSONArray
import org.json.JSONObject

class AndroidAssistantController(
    context: Context,
    private val habitRepo: HabitRepo,
) : AssistantController {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val generator = LocalDatasetResponseGenerator()
    private val datasetLock = Any()
    private val json = Json { ignoreUnknownKeys = true }
    private val httpClientDelegate = lazy {
        HttpClient(Android) {
            expectSuccess = false
            install(HttpTimeout) {
                requestTimeoutMillis = 8_000
                connectTimeoutMillis = 5_000
                socketTimeoutMillis = 8_000
            }
        }
    }
    private val httpClient by httpClientDelegate
    private var variation = 0
    private var nextMessageId = 1L
    @Volatile private var quoteRefreshStarted = false
    private val wikiRequestTimes = mutableListOf<Long>()

    private val conversationFile: File by lazy {
        File(appContext.filesDir, "assistant-cache/conversation.json")
    }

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
                generating = true,
                status = "Preparing your offline knowledge files.",
                error = null,
                datasetFolderPath = datasetDirectory.absolutePath,
            )
        }
        scope.launch {
            installStarterDataset()
            restoreConversation()
            refreshDatasets()
            mutableState.update {
                it.copy(
                    generating = false,
                    status = "Your offline knowledge is ready.",
                )
            }
            refreshDailyQuote()
        }
    }

    private fun installStarterDataset() {
        datasetDirectory.mkdirs()

        val starterFile = File(datasetDirectory, "nexus-life-basics.json")
        if (!starterFile.exists()) {
            runCatching {
                appContext.assets.open("nexus-life-basics.json").use { source ->
                    starterFile.outputStream().use { destination -> source.copyTo(destination) }
                }
            }
        }

        val medicalDirectory = File(datasetDirectory, "medical").apply { mkdirs() }
        val medicalFile = File(medicalDirectory, "medical_qa_part_02.csv")
        if (!medicalFile.exists()) {
            runCatching {
                appContext.assets.open("medical_qa_part_02.csv").use { source ->
                    medicalFile.outputStream().use { destination -> source.copyTo(destination) }
                }
            }
        }
    }

    override fun importDatasetFiles(uris: List<String>) {
        if (uris.isEmpty()) return
        mutableState.update {
            it.copy(
                generating = true,
                status = "Adding your knowledge files.",
                error = null,
            )
        }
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
                    generating = false,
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
                persistConversation()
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
                    persistConversation()
                    return@launch
                }

                val localResult = synchronized(datasetLock) {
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
                val webResult = if (!localResult.matched && isSuitableForWikipedia(cleanedQuestion)) {
                    fetchWikipediaAnswer(cleanedQuestion)
                } else {
                    null
                }
                val result = localResult
                if (result.matched || webResult != null) {
                    val localAnswer = result.text
                    val isMedicalFile = result.sourceFile.orEmpty().contains("medical", ignoreCase = true)
                    val isMedQuadFile = result.sourceFile.orEmpty().contains("medical_qa_part_", ignoreCase = true)
                    val answerText = when {
                        webResult != null -> webResult.first
                        result.matched && isMedicalFile ->
                            "$localAnswer\n\nThis is general educational information, not a diagnosis or treatment plan. Please consult a qualified healthcare professional for personal medical advice. For an emergency, contact local emergency services."
                        else -> localAnswer
                    }
                    val assistantMessage = AssistantChatMessage(
                        id = nextMessageId++,
                        text = answerText,
                        fromAssistant = true,
                        sourceFile = result.sourceFile,
                        sourceLabel = when {
                            webResult != null -> "Wikipedia"
                            isMedQuadFile -> "MedQuAD"
                            else -> result.sourceLabel
                        },
                        sourceUrl = webResult?.second
                            ?: if (isMedQuadFile) "https://github.com/abachaa/MedQuAD" else result.sourceUrl,
                    )
                    mutableState.update {
                        it.copy(
                            generating = false,
                            reply = answerText,
                            answerSourceFile = result.sourceFile,
                            status = if (webResult != null) "A reference answer is ready." else "A local answer is ready.",
                            error = null,
                            chatMessages = it.chatMessages + assistantMessage,
                        )
                    }
                    persistConversation()
                } else {
                    val conversationalReply = personalConversationFallback(cleanedQuestion)
                    val fallback = conversationalReply ?: if (mutableState.value.datasetEntries == 0) {
                        "I don't have a reliable answer for that yet. You can add a knowledge file, or tell me a little more so I can help you think through the next step."
                    } else {
                        "I couldn't find a reliable match in the files stored on this phone, so I won't make up an answer. Try asking in a different way or tell me a little more about what you need."
                    }
                    mutableState.update {
                        it.copy(
                            generating = false,
                            status = if (conversationalReply != null) "Ready to continue the conversation." else "No reliable local answer was found.",
                            error = if (conversationalReply == null) fallback else null,
                            chatMessages = it.chatMessages + AssistantChatMessage(
                                id = nextMessageId++,
                                text = fallback,
                                fromAssistant = true,
                            ),
                        )
                    }
                    persistConversation()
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
                persistConversation()
            }
        }
    }

    private fun restoreConversation() {
        runCatching {
            if (!conversationFile.exists()) return
            val stored = JSONArray(conversationFile.readText(Charsets.UTF_8))
            val messages = buildList {
                for (index in 0 until stored.length()) {
                    val item = stored.optJSONObject(index) ?: continue
                    val text = item.optString("text").takeIf { it.isNotBlank() } ?: continue
                    add(
                        AssistantChatMessage(
                            id = item.optLong("id", index.toLong() + 1L),
                            text = text,
                            fromAssistant = item.optBoolean("fromAssistant"),
                            sourceFile = item.optString("sourceFile").takeIf { it.isNotBlank() },
                            sourceLabel = item.optString("sourceLabel").takeIf { it.isNotBlank() },
                            sourceUrl = item.optString("sourceUrl").takeIf { it.isNotBlank() },
                        )
                    )
                }
            }.takeLast(MAX_SAVED_MESSAGES)
            nextMessageId = (messages.maxOfOrNull { it.id } ?: 0L) + 1L
            mutableState.update { it.copy(chatMessages = messages) }
        }
    }

    private fun persistConversation() {
        runCatching {
            val messages = mutableState.value.chatMessages.takeLast(MAX_SAVED_MESSAGES)
            val stored = JSONArray()
            messages.forEach { message ->
                stored.put(
                    JSONObject().apply {
                        put("id", message.id)
                        put("text", message.text.take(MAX_SAVED_MESSAGE_LENGTH))
                        put("fromAssistant", message.fromAssistant)
                        message.sourceFile?.let { put("sourceFile", it) }
                        message.sourceLabel?.let { put("sourceLabel", it) }
                        message.sourceUrl?.let { put("sourceUrl", it) }
                    }
                )
            }
            conversationFile.parentFile?.mkdirs()
            conversationFile.writeText(stored.toString(), Charsets.UTF_8)
        }
    }

    private fun personalConversationFallback(question: String): String? {
        val text = question.lowercase()
        val isHindi = question.any { it in '\u0900'..'\u097F' }
        val simpleMessage = text.trim().trimEnd('!', '.', ',', ' ')
        return when {
            simpleMessage in listOf("hi", "hello", "hey", "namaste", "नमस्ते", "नमस्कार", "राम राम") ->
                if (isHindi) {
                    "नमस्ते। बताइए, आज किस काम या योजना में आपकी मदद करूँ?"
                } else {
                    "Hello. What would you like help with today?"
                }
            listOf("thank you", "thanks", "धन्यवाद", "शुक्रिया").any { it in text } ->
                if (isHindi) "आपका स्वागत है। जब चाहें, हम अगला कदम साथ में तय कर सकते हैं।"
                else "You're welcome. Whenever you're ready, we can work through the next step."
            listOf("what can you do", "how can you help", "आप क्या कर सकते", "आप मेरी मदद").any { it in text } ->
                if (isHindi) {
                    "मैं आपकी आदतों की स्थानीय प्रगति देख सकता हूँ, दिन की योजना बनाने में मदद कर सकता हूँ और अपने ज्ञान-संग्रह से पढ़ाई, फोकस तथा काम से जुड़े सवालों के जवाब खोज सकता हूँ। तथ्यात्मक जानकारी के लिए इंटरनेट उपलब्ध होने पर Wikipedia का स्रोत भी दिखा सकता हूँ।"
                } else {
                    "I can review your locally saved habit progress, help plan your day, and find answers about study, focus and productivity in the knowledge files on your phone. For suitable factual questions, I can also show a Wikipedia source when you're online."
                }
            listOf("what next", "what should i do next", "next step", "अब क्या", "आगे क्या").any { it in text } ->
                if (isHindi) {
                    "अभी एक छोटा और स्पष्ट कदम चुनें। पिछली बात में जो काम सबसे ज़रूरी लगा, उसका पहला कदम क्या हो सकता है?"
                } else {
                    "Choose one small, clear action for now. What is the first step toward the most important thing we just discussed?"
                }
            listOf("my work", "मेरा काम", "मेरे काम").any { it in text } ->
                if (isHindi) {
                    "मैं आपकी मदद कर सकता हूँ, लेकिन अभी मुझे यह नहीं पता कि आपके काम में क्या हुआ। आप किस काम को पूरा करना चाह रहे थे?"
                } else {
                    "I can help you work it out, but I don't know what happened from this message alone. What were you trying to finish?"
                }
            listOf("unmotivated", "no motivation", "lazy", "can't start", "cannot start", "मन नहीं", "मन नहीं लग", "आलस").any { it in text } ->
                if (isHindi) {
                    "ऐसा कभी-कभी हो सकता है। अभी पूरे दिन का दबाव न लें। कौन-सा एक छोटा काम है जिसे आप आगे बढ़ाना चाहते हैं?"
                } else {
                    "That can happen. You don't have to solve the whole day right now. What is one small task you would like to move forward?"
                }
            listOf("overwhelmed", "too many tasks", "बहुत सारे काम", "घबरा").any { it in text } ->
                if (isHindi) {
                    "पहले सभी काम एक जगह लिख लें। उनमें से आज का सबसे ज़रूरी एक काम कौन-सा है?"
                } else {
                    "Let's make it manageable. Write the tasks in one place, then choose just one that matters most today. Which task is that?"
                }
            listOf("missed my routine", "missed my habit", "दिनचर्या छूट", "आदत छूट").any { it in text } ->
                if (isHindi) {
                    "एक दिनचर्या छूट जाने का मतलब यह नहीं कि सब बिगड़ गया। आज उसका सबसे छोटा आसान रूप क्या हो सकता है?"
                } else {
                    "Missing a routine once doesn't erase your progress. What is the smallest version of that routine you could restart today?"
                }
            else -> null
        }
    }

    private fun isHabitQuestion(question: String): Boolean {
        val text = question.lowercase()
        val personalPatterns = listOf(
            "my habit", "my habits", "my routine", "my consistency", "my streak",
            "my daily progress", "my sleep", "analyse my habit", "analyze my habit",
            "analyse my sleep", "analyze my sleep", "मेरी आदत", "मेरी दिनचर्या",
            "मेरी नियमितता", "मेरी प्रगति", "मेरी नींद", "मेरे स्ट्रीक", "मेरी streak",
        )
        return personalPatterns.any { it in text }
    }

    private suspend fun createHabitInsight(question: String): String {
        val records = habitRepo.getHabitsWithAnalytics().first()
        val isHindi = question.any { it in '\u0900'..'\u097F' }
        val lowerQuestion = question.lowercase()
        val isSleepQuestion = listOf("my sleep", "analyse my sleep", "analyze my sleep", "मेरी नींद").any { it in lowerQuestion }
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
        val overallConsistency = (relevantRecords.map { it.consistency.coerceIn(0f, 1f) }.average() * 100).roundToInt()
        val strongest = relevantRecords.maxByOrNull { it.consistency }
        val details = weakestFirst.joinToString(separator = "\n") { item ->
            val percentage = (item.consistency.coerceIn(0f, 1f) * 100).roundToInt()
            val mostLoggedDays = item.weekDayFrequencyData.entries
                .filter { it.value > 0 }
                .sortedByDescending { it.value }
                .take(2)
                .joinToString(", ") { day ->
                    val name = if (isHindi) {
                        mapOf(
                            "Mon" to "सोमवार", "Tue" to "मंगलवार", "Wed" to "बुधवार",
                            "Thu" to "गुरुवार", "Fri" to "शुक्रवार", "Sat" to "शनिवार",
                            "Sun" to "रविवार",
                        )[day.key] ?: day.key
                    } else {
                        day.key
                    }
                    "$name (${day.value})"
                }
            val scheduledTime = item.habit.time.toString().substringAfter('T', "").take(5)
            val reminderState = if (item.habit.reminder) {
                if (isHindi) "रिमाइंडर चालू" else "reminder on"
            } else {
                if (isHindi) "रिमाइंडर बंद" else "reminder off"
            }
            val weeklyTarget = item.measurableTargets.weeklyTarget
            val weeklyTargetLine = if (item.habit.isMeasurable && weeklyTarget.target > 0.0) {
                val progress = weeklyTarget.progress.roundToInt()
                val target = weeklyTarget.target.roundToInt()
                if (isHindi) "साप्ताहिक लक्ष्य: $progress/$target ${item.habit.targetUnit}"
                else "weekly target: $progress/$target ${item.habit.targetUnit}"
            } else {
                ""
            }
            if (isHindi) {
                "• ${item.habit.title}: नियमितता ${percentage}%, वर्तमान क्रम ${item.currentStreak} दिन, सबसे लंबा क्रम ${item.bestStreak} दिन, तय समय ${scheduledTime.ifBlank { "उपलब्ध नहीं" }}, $reminderState, सबसे अधिक दर्ज दिन: ${mostLoggedDays.ifBlank { "अभी पर्याप्त रिकॉर्ड नहीं" }}. $weeklyTargetLine"
            } else {
                "• ${item.habit.title}: ${percentage}% consistency, current streak ${item.currentStreak} days, best streak ${item.bestStreak} days, scheduled time ${scheduledTime.ifBlank { "not available" }}, $reminderState, most recorded weekdays: ${mostLoggedDays.ifBlank { "not enough records yet" }}. $weeklyTargetLine"
            }
        }
        val strongestLine = strongest?.let { item ->
            val percentage = (item.consistency.coerceIn(0f, 1f) * 100).roundToInt()
            if (isHindi) "सबसे नियमित आदत: ${item.habit.title} (${percentage}%)।"
            else "Your most consistent habit: ${item.habit.title} (${percentage}%)."
        }.orEmpty()

        return if (isHindi) {
            "मैंने इस फोन में सेव की गई आपकी आदतों का विश्लेषण किया है। कुल नियमितता ${overallConsistency}% है। जिन आदतों पर थोड़ा अधिक ध्यान दिया जा सकता है, उनका सार यह है:\n\n$details\n\n$strongestLine\nयह आपकी दर्ज की गई प्रगति का सार है, कोई निर्णय नहीं। इस सप्ताह एक आदत चुनें और उसे निभाना थोड़ा आसान बनाएं।"
        } else {
            "I analysed the habit records saved in Nexus Life on this phone. Your overall consistency is ${overallConsistency}%. These are the habits that may benefit from a little more attention:\n\n$details\n\n$strongestLine\nThis is a summary of your recorded progress, not a judgement. Choose one habit this week and make it a little easier to follow."
        }
    }

    override fun openSource(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }
    }

    private fun isSuitableForWikipedia(question: String): Boolean {
        val text = question.lowercase().trim()
        val queryTokens = text.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotBlank() }.toSet()
        val personalTokens = setOf(
            "my", "me", "i", "our", "we", "मेरा", "मेरी", "मेरे", "मुझे", "मैं", "हमारा",
        )
        val sensitiveTerms = listOf(
            "health", "medical", "medicine", "medication", "symptom", "diagnosis", "treatment",
            "disease", "illness", "infection", "diabetes", "cancer", "blood pressure",
            "heart disease", "pregnancy", "pregnant", "doctor", "hospital", "fever", "pain",
            "depression", "anxiety", "mental health", "mental illness", "mental disorder",
            "psychological", "therapy", "prescription", "blood sugar", "cholesterol", "obesity",
            "दवा", "औषधि", "बीमारी", "रोग", "चिकित्सा", "चिकित्सक", "इलाज", "उपचार",
            "लक्षण", "मधुमेह", "कैंसर", "ब्लड प्रेशर", "अवसाद", "चिंता", "मानसिक",
            "थेरेपी", "शुगर", "कोलेस्ट्रॉल", "मोटापा", "गर्भावस्था",
            "डॉक्टर", "अस्पताल", "बुखार", "दर्द", "स्वास्थ्य", "नींद", "sleep",
            "habit", "routine", "आदत", "password", "bank account", "bank balance",
            "account balance", "account number", "private", "personal data",
        )
        val hasSensitiveTopic = sensitiveTerms.any { term ->
            if (term.contains(' ')) term in text else term in queryTokens
        }
        if (queryTokens.any { it in personalTokens } || hasSensitiveTopic) return false
        val factualStarts = listOf(
            "what is ", "what are ", "what was ", "what were ", "who is ", "who was ",
            "where is ", "where are ", "when was ", "when did ", "why is ", "why did ",
            "how does ", "how do ", "which is ", "explain ", "define ", "meaning of ",
            "कौन है", "कौन थे", "क्या है", "क्या होते", "कहाँ है", "कहाँ स्थित",
            "कब हुआ", "किसने", "समझाइए", "समझाएं", "का अर्थ",
        )
        return factualStarts.any { text.startsWith(it) } && text.split(Regex("\\s+")).size >= 2
    }

    private suspend fun fetchWikipediaAnswer(question: String): Pair<String, String>? {
        if (!canRequestWikipedia()) return null
        return runCatching {
            val languageHost = if (question.any { it in '\u0900'..'\u097F' }) "hi" else "en"
            val searchTerms = question.trim()
                .replace(
                    Regex("(?i)^(what is|what are|what was|what were|who is|who was|where is|where are|when was|when did|why is|why did|how does|how do|which is|explain|define|meaning of)\\s+"),
                    "",
                )
                .replace(Regex("^(क्या है|कौन है|कौन थे|कहाँ है|कहाँ स्थित|समझाइए|समझाएं)\\s+"), "")
                .replace(Regex("[?？.!]+$"), "")
                .replace(Regex("\\s+(क्या है|कौन है|कहाँ है|कब हुआ|का अर्थ)$"), "")
                .trim()
                .ifBlank { question.trim() }
            val query = URLEncoder.encode(searchTerms, "UTF-8")
            val searchUrl = "https://$languageHost.wikipedia.org/w/api.php?action=opensearch&search=$query&limit=1&namespace=0&format=json"
            val searchResponse = httpClient.get(searchUrl) {
                header(HttpHeaders.UserAgent, USER_AGENT)
            }
            if (searchResponse.status.value !in 200..299) return@runCatching null
            val search = json.parseToJsonElement(searchResponse.bodyAsText()).jsonArray
            val title = search.getOrNull(1)?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull
                ?: return@runCatching null
            val encodedTitle = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
            val summaryUrl = "https://$languageHost.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"
            val summaryResponse = httpClient.get(summaryUrl) {
                header(HttpHeaders.UserAgent, USER_AGENT)
            }
            if (summaryResponse.status.value !in 200..299) return@runCatching null
            val article = json.parseToJsonElement(summaryResponse.bodyAsText()).jsonObject
            val extract = article["extract"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (extract.length < 80) return@runCatching null
            val articleTitle = article["title"]?.jsonPrimitive?.contentOrNull ?: title
            val articleUrl = article["content_urls"]?.jsonObject
                ?.get("desktop")?.jsonObject?.get("page")?.jsonPrimitive?.contentOrNull
                ?: "https://$languageHost.wikipedia.org/wiki/$encodedTitle"
            val concise = extract.take(900).let { text ->
                if (text.length < extract.length) text.substringBeforeLast(' ').plus("…") else text
            }
            val introduction = if (languageHost == "hi") {
                "$articleTitle के बारे में संक्षिप्त जानकारी:"
            } else {
                "Here is a short reference summary about $articleTitle:"
            }
            "$introduction\n\n$concise" to articleUrl
        }.getOrNull()
    }

    private fun canRequestWikipedia(): Boolean = synchronized(wikiRequestTimes) {
        val now = System.currentTimeMillis()
        wikiRequestTimes.removeAll { now - it > 30_000 }
        if (wikiRequestTimes.size >= 2) {
            false
        } else {
            wikiRequestTimes += now
            true
        }
    }

    private fun refreshDailyQuote() {
        if (quoteRefreshStarted) return
        quoteRefreshStarted = true
        scope.launch {
            val today = java.time.LocalDate.now().toString()
            val cacheFile = File(appContext.filesDir, "assistant-cache/quote-$today.txt")
            val cached = runCatching { cacheFile.readLines(Charsets.UTF_8) }.getOrNull()
            if (cached != null && cached.size >= 2 && cached[0].isNotBlank()) {
                mutableState.update {
                    it.copy(
                        quoteText = cached[0],
                        quoteAuthor = cached[1],
                        quoteSourceUrl = "https://zenquotes.io/",
                        quoteAttribution = "Inspirational quote provided by ZenQuotes.",
                    )
                }
                return@launch
            }

            runCatching {
                val response = httpClient.get("https://zenquotes.io/api/today") {
                    header(HttpHeaders.UserAgent, USER_AGENT)
                }
                if (response.status.value !in 200..299) return@runCatching
                val quote = json.parseToJsonElement(response.bodyAsText()).jsonArray.firstOrNull()?.jsonObject
                    ?: return@runCatching
                val text = quote["q"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val author = quote["a"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (text.isBlank() || author.isBlank()) return@runCatching
                cacheFile.parentFile?.mkdirs()
                cacheFile.writeText("$text\n$author", Charsets.UTF_8)
                mutableState.update {
                    it.copy(
                        quoteText = text,
                        quoteAuthor = author,
                        quoteSourceUrl = "https://zenquotes.io/",
                        quoteAttribution = "Inspirational quote provided by ZenQuotes.",
                    )
                }
            }
            quoteRefreshStarted = false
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
        scope.launch { runCatching { conversationFile.delete() } }
    }

    fun release() {
        scope.cancel()
        if (httpClientDelegate.isInitialized()) runCatching { httpClient.close() }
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
        private const val USER_AGENT = "NexusLife/6.5 (Android; https://github.com/Kuldeep532/Grit)"
        private const val MAX_SAVED_MESSAGES = 80
        private const val MAX_SAVED_MESSAGE_LENGTH = 4_000
        private const val MAX_FILE_BYTES = 10L * 1024L * 1024L
        private const val MAX_FILE_COUNT = 500
        private const val MAX_TOTAL_DATASET_BYTES = 50L * 1024L * 1024L
        private const val MAX_TOTAL_EXTRACTED_BYTES = 50L * 1024L * 1024L
    }
}
