/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.nexuslife.shared.ui.assistant

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class LocalDatasetFile(val name: String, val content: String)

data class LocalQuestionAnswer(
    val question: String,
    val answer: String,
    val keywords: List<String> = emptyList(),
    val hindiQuestion: String? = null,
    val hindiAnswer: String? = null,
    val sourceFile: String = "",
    val sourceLabel: String? = null,
    val sourceUrl: String? = null,
)

data class DatasetLoadSummary(
    val filesRead: Int,
    val filesWithQuestions: Int,
    val entriesLoaded: Int,
    val ignoredFiles: List<String>,
)

data class LocalDatasetReply(
    val text: String,
    val matched: Boolean,
    val sourceFile: String? = null,
    val confidence: Double = 0.0,
    val sourceLabel: String? = null,
    val sourceUrl: String? = null,
)

class LocalDatasetResponseGenerator {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private var entries: List<LocalQuestionAnswer> = emptyList()
    private var variationCounter = 0

    val entryCount: Int get() = entries.size

    fun load(files: List<LocalDatasetFile>): DatasetLoadSummary {
        val loaded = mutableListOf<LocalQuestionAnswer>()
        val ignored = mutableListOf<String>()
        var acceptedFiles = 0

        files.forEach { file ->
            val parsed = parseFile(file)
            if (parsed.isEmpty()) {
                ignored += file.name
            } else {
                acceptedFiles++
                loaded += parsed
            }
        }

        entries = loaded.distinctBy {
            normalize(it.question) + "|" + normalize(it.answer)
        }
        return DatasetLoadSummary(
            filesRead = files.size,
            filesWithQuestions = acceptedFiles,
            entriesLoaded = entries.size,
            ignoredFiles = ignored,
        )
    }

    fun answer(question: String, variation: Int? = null): LocalDatasetReply {
        val cleaned = question.trim()
        if (cleaned.isEmpty() || entries.isEmpty()) return LocalDatasetReply("", false)

        val queryTokens = tokens(cleaned)
        if (queryTokens.isEmpty()) return LocalDatasetReply("", false)
        val expandedQuery = expandConcepts(queryTokens).toSet()

        val ranked = entries.map { entry ->
            val questionTokens = tokens(
                listOf(entry.question, entry.hindiQuestion.orEmpty()).joinToString(" ")
            ).toSet()
            val searchable = expandConcepts(
                tokens(
                    listOf(
                        entry.question,
                        entry.hindiQuestion.orEmpty(),
                        entry.keywords.joinToString(" "),
                    ).joinToString(" ")
                )
            ).toSet()
            val overlap = expandedQuery.count { it in searchable }
            val questionOverlap = queryTokens.count { it in questionTokens }
            val coverage = overlap.toDouble() / expandedQuery.size.coerceAtLeast(1)
            val exactPhraseBonus = if (normalize(entry.question).contains(normalize(cleaned))) 0.45 else 0.0
            val questionFocusBonus = questionOverlap.toDouble() / queryTokens.size.coerceAtLeast(1) * 0.25
            val score = coverage + exactPhraseBonus + questionFocusBonus
            Triple(entry, score, coverage)
        }.maxByOrNull { it.second } ?: return LocalDatasetReply("", false)

        val (match, _, confidence) = ranked
        if (confidence < MINIMUM_MATCH) return LocalDatasetReply("", false)

        val hindi = cleaned.any { it in '\u0900'..'\u097F' }
        val sourceAnswer = if (hindi) match.hindiAnswer?.takeIf { it.isNotBlank() } ?: match.answer else match.answer
        val safeAnswer = ReadabilityFilter.clean(sourceAnswer)
        if (!ReadabilityFilter.isReadable(safeAnswer)) return LocalDatasetReply("", false)

        val selectedVariation = variation ?: variationCounter++
        val pattern = ResponseTemplateSelector.choose(selectedVariation, hindi)
        val body = SentenceSequenceSelector.select(safeAnswer)
        val result = buildString {
            append(pattern.opening)
            append("\n\n")
            append(body)
            if (pattern.closing.isNotBlank()) {
                append("\n\n")
                append(pattern.closing)
            }
        }.trim()

        return LocalDatasetReply(
            text = ReadabilityFilter.clean(result),
            matched = true,
            sourceFile = match.sourceFile,
            confidence = confidence,
            sourceLabel = match.sourceLabel,
            sourceUrl = match.sourceUrl,
        )
    }


    private fun parseFile(file: LocalDatasetFile): List<LocalQuestionAnswer> {
        val text = file.content.removePrefix("\uFEFF").trim()
        if (text.isBlank()) return emptyList()

        val first = text.first()
        if (first == '[' || first == '{') {
            parseJson(text, file.name).takeIf { it.isNotEmpty() }?.let { return it }
        }

        if (text.lineSequence().count() > 1 && text.lineSequence().first().contains(',')) {
            parseCsv(text, file.name).takeIf { it.isNotEmpty() }?.let { return it }
        }

        parseJsonLines(text, file.name).takeIf { it.isNotEmpty() }?.let { return it }
        return parseQuestionAnswerText(text, file.name)
    }

    private fun parseJson(text: String, source: String): List<LocalQuestionAnswer> =
        runCatching { fromJson(json.parseToJsonElement(text), source) }.getOrDefault(emptyList())

    private fun parseJsonLines(text: String, source: String): List<LocalQuestionAnswer> =
        text.lineSequence().mapNotNull { line ->
            runCatching { fromJson(json.parseToJsonElement(line), source) }.getOrNull()
        }.flatten().toList()

    private fun fromJson(element: JsonElement, source: String): List<LocalQuestionAnswer> =
        when (element) {
            is JsonArray -> element.flatMap { fromJson(it, source) }
            is JsonObject -> {
                val question = value(element, QUESTION_KEYS) ?: value(element, HINDI_QUESTION_KEYS)
                val answer = value(element, ANSWER_KEYS) ?: value(element, HINDI_ANSWER_KEYS)
                if (!question.isNullOrBlank() && !answer.isNullOrBlank()) {
                    listOf(
                        LocalQuestionAnswer(
                            question = question,
                            answer = answer,
                            keywords = value(element, KEYWORD_KEYS).orEmpty().split(',', ';', '|').map { it.trim() }.filter { it.isNotBlank() },
                            hindiQuestion = value(element, HINDI_QUESTION_KEYS),
                            hindiAnswer = value(element, HINDI_ANSWER_KEYS),
                            sourceFile = source,
                            sourceLabel = value(element, SOURCE_KEYS),
                            sourceUrl = safeHttpUrl(value(element, SOURCE_URL_KEYS)),
                        )
                    )
                } else {
                    element.values.flatMap { child ->
                        if (child is JsonArray || child is JsonObject) fromJson(child, source) else emptyList()
                    }
                }
            }
            else -> emptyList()
        }

    private fun value(obj: JsonObject, keys: Set<String>): String? {
        val entry = obj.entries.firstOrNull { normalizeKey(it.key) in keys } ?: return null
        return when (val field = entry.value) {
            is JsonPrimitive -> field.contentOrNull
            is JsonArray -> field.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.joinToString(" ").takeIf { it.isNotBlank() }
            else -> null
        }
    }

    private fun parseCsv(text: String, source: String): List<LocalQuestionAnswer> {
        val rows = readCsv(text)
        if (rows.size < 2) return emptyList()
        val headers = rows.first().map(::normalizeKey)
        val questionIndex = headers.indexOfFirst { it in QUESTION_KEYS }.takeIf { it >= 0 }
            ?: headers.indexOfFirst { it in HINDI_QUESTION_KEYS }
        val answerIndex = headers.indexOfFirst { it in ANSWER_KEYS }.takeIf { it >= 0 }
            ?: headers.indexOfFirst { it in HINDI_ANSWER_KEYS }
        if (questionIndex < 0 || answerIndex < 0) return emptyList()
        val keywordIndex = headers.indexOfFirst { it in KEYWORD_KEYS }
        val hindiQuestionIndex = headers.indexOfFirst { it in HINDI_QUESTION_KEYS }
        val hindiAnswerIndex = headers.indexOfFirst { it in HINDI_ANSWER_KEYS }
        val sourceIndex = headers.indexOfFirst { it in SOURCE_KEYS }
        val sourceUrlIndex = headers.indexOfFirst { it in SOURCE_URL_KEYS }

        return rows.drop(1).mapNotNull { row ->
            val question = row.getOrNull(questionIndex)?.trim().orEmpty()
            val answer = row.getOrNull(answerIndex)?.trim().orEmpty()
            if (question.isBlank() || answer.isBlank()) null
            else LocalQuestionAnswer(
                question = question,
                answer = answer,
                keywords = row.getOrNull(keywordIndex).orEmpty().split(',', ';', '|').map { it.trim() }.filter { it.isNotBlank() },
                hindiQuestion = row.getOrNull(hindiQuestionIndex)?.trim()?.takeIf { it.isNotBlank() },
                hindiAnswer = row.getOrNull(hindiAnswerIndex)?.trim()?.takeIf { it.isNotBlank() },
                sourceFile = source,
                sourceLabel = row.getOrNull(sourceIndex)?.trim()?.takeIf { it.isNotBlank() },
                sourceUrl = safeHttpUrl(row.getOrNull(sourceUrlIndex)),
            )
        }
    }

    private fun safeHttpUrl(value: String?): String? =
        value?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }

    private fun readCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var index = 0
        while (index < text.length) {
            val char = text[index]
            when {
                char == '"' && quoted && index + 1 < text.length && text[index + 1] == '"' -> {
                    cell.append('"'); index++
                }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> {
                    row += cell.toString(); cell.clear()
                }
                (char == '\n' || char == '\r') && !quoted -> {
                    row += cell.toString(); cell.clear()
                    if (row.any { it.isNotBlank() }) rows += row
                    row = mutableListOf()
                    if (char == '\r' && index + 1 < text.length && text[index + 1] == '\n') index++
                }
                else -> cell.append(char)
            }
            index++
        }
        row += cell.toString()
        if (row.any { it.isNotBlank() }) rows += row
        return rows
    }

    private fun parseQuestionAnswerText(text: String, source: String): List<LocalQuestionAnswer> {
        val records = mutableListOf<LocalQuestionAnswer>()
        var question = StringBuilder()
        var answer = StringBuilder()
        var readingAnswer = false

        fun save() {
            val q = question.toString().trim()
            val a = answer.toString().trim()
            if (q.isNotBlank() && a.isNotBlank()) records += LocalQuestionAnswer(q, a, sourceFile = source)
            question = StringBuilder()
            answer = StringBuilder()
        }

        text.lineSequence().forEach { raw ->
            val line = raw.trim()
            val qMatch = QUESTION_LINE.matchEntire(line)
            val aMatch = ANSWER_LINE.matchEntire(line)
            when {
                qMatch != null -> {
                    save()
                    question.append(qMatch.groupValues[1])
                    readingAnswer = false
                }
                aMatch != null -> {
                    readingAnswer = true
                    answer.append(aMatch.groupValues[1])
                }
                line.isNotBlank() && readingAnswer -> answer.append(' ').append(line)
                line.isNotBlank() && question.isNotEmpty() -> question.append(' ').append(line)
            }
        }
        save()
        return records
    }

    private fun tokens(value: String): List<String> =
        TOKEN_REGEX.findAll(normalize(value)).map { it.value }.filter { it !in STOP_WORDS && it.length > 1 }.toList()

    private fun expandConcepts(source: List<String>): List<String> =
        source.flatMap { token -> listOf(token) + CONCEPT_SYNONYMS[token].orEmpty() }.distinct()

    private fun normalize(value: String): String = value.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    private fun normalizeKey(value: String): String = value.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")

    companion object {
        private const val MINIMUM_MATCH = 0.30
        private val TOKEN_REGEX = Regex("[\\p{L}\\p{N}]+")
        private val STOP_WORDS = setOf(
            "the", "and", "for", "with", "from", "that", "this", "what", "when", "where",
            "how", "can", "you", "your", "are", "was", "were", "have", "has", "had", "do",
            "does", "did", "not", "but", "about", "into", "then", "than", "want", "need",
            "मुझे", "मेरा", "मेरी", "मेरे", "आप", "आपका", "आपकी", "हो", "है", "का", "की",
            "के", "में", "और", "क्या", "कैसे", "क्यों", "कब", "कहाँ", "करूँ", "करें",
        )
        private val CONCEPT_SYNONYMS = mapOf(
            "consistent" to listOf("consistency", "habit", "routine", "regular"),
            "consistency" to listOf("consistent", "habit", "routine", "regular"),
            "regular" to listOf("consistent", "consistency", "routine"),
            "routine" to listOf("habit", "daily", "regular", "दिनचर्या", "आदत"),
            "habit" to listOf("routine", "consistency", "आदत", "नियमितता"),
            "procrastinating" to listOf("procrastination", "delay", "start", "टालना"),
            "procrastination" to listOf("delay", "start", "motivation", "टालना"),
            "lazy" to listOf("motivation", "procrastination", "start", "आलस"),
            "unmotivated" to listOf("motivation", "start", "आलस", "मन"),
            "motivation" to listOf("inspired", "start", "energy", "प्रेरणा"),
            "focus" to listOf("concentration", "attention", "ध्यान", "एकाग्रता"),
            "concentration" to listOf("focus", "attention", "एकाग्रता"),
            "productivity" to listOf("productive", "work", "efficiency", "काम"),
            "productive" to listOf("productivity", "focus", "काम"),
            "schedule" to listOf("timetable", "plan", "routine", "समय", "योजना"),
            "timetable" to listOf("schedule", "plan", "समय सारणी"),
            "plan" to listOf("planning", "schedule", "योजना"),
            "planning" to listOf("plan", "schedule", "योजना"),
            "stress" to listOf("pressure", "overwhelmed", "तनाव"),
            "overwhelmed" to listOf("stress", "pressure", "घबराहट"),
            "आदत" to listOf("habit", "routine", "नियमितता"),
            "नियमित" to listOf("regular", "consistent", "consistency"),
            "नियमितता" to listOf("consistency", "consistent", "habit"),
            "दिनचर्या" to listOf("routine", "habit", "schedule"),
            "टालना" to listOf("procrastination", "delay", "procrastinating"),
            "आलस" to listOf("lazy", "motivation", "unmotivated"),
            "एकाग्रता" to listOf("focus", "concentration"),
            "ध्यान" to listOf("focus", "concentration"),
            "प्रेरणा" to listOf("motivation", "inspired"),
            "योजना" to listOf("plan", "planning", "schedule"),
            "तनाव" to listOf("stress", "pressure"),
        )
        private val QUESTION_KEYS = setOf("question", "questions", "questionen", "questionenglish", "q", "prompt", "query", "input", "instruction", "प्रश्न")
        private val ANSWER_KEYS = setOf("answer", "answers", "answeren", "answerenglish", "a", "response", "output", "solution", "completion", "उत्तर")
        private val KEYWORD_KEYS = setOf("keywords", "keyword", "tags", "topic", "topics", "category")
        private val HINDI_QUESTION_KEYS = setOf("questionhi", "questionhindi", "hindiquestion", "hindiprompt", "प्रश्नहिंदी")
        private val HINDI_ANSWER_KEYS = setOf("answerhi", "answerhindi", "hindianswer", "उत्तरहिंदी")
        private val SOURCE_KEYS = setOf("source", "sourcename", "publisher", "organization")
        private val SOURCE_URL_KEYS = setOf("sourceurl", "url", "referenceurl", "citationurl")
        private val QUESTION_LINE = Regex("(?i)^(?:q|question|प्रश्न)\\s*[:：]\\s*(.*)$")
        private val ANSWER_LINE = Regex("(?i)^(?:a|answer|उत्तर|समाधान)\\s*[:：]\\s*(.*)$")
    }
}

private data class ResponsePattern(val opening: String, val closing: String)

private object ResponseTemplateSelector {
    private val english = listOf(
        ResponsePattern("Let's make this practical:", "Start with one step that feels manageable."),
        ResponsePattern("A useful place to begin is:", "Keep the next step small and realistic."),
        ResponsePattern("Here is a simple approach:", "Adjust it to what works in your situation."),
        ResponsePattern("You could try this:", "Review how it goes and change the plan if needed."),
    )
    private val hindi = listOf(
        ResponsePattern("चलिए इसे व्यावहारिक बनाते हैं:", "पहले एक छोटा और आसान कदम उठाएँ।"),
        ResponsePattern("शुरुआत के लिए यह तरीका उपयोगी हो सकता है:", "अपनी परिस्थिति के अनुसार इसमें बदलाव करें।"),
        ResponsePattern("इसे छोटे चरणों में समझें:", "योजना को सरल रखें और अनुभव के अनुसार आगे बढ़ें।"),
        ResponsePattern("आप यह तरीका आज़मा सकते हैं:", "जितना सहज लगे, उतनी ही गति से आगे बढ़ें।"),
    )

    fun choose(seed: Int, isHindi: Boolean): ResponsePattern {
        val patterns = if (isHindi) hindi else english
        val transitions = patterns.indices.map { index ->
            listOf((index + 1) % patterns.size, (index + 2) % patterns.size)
        }
        val first = (seed.toLong().and(0x7fffffffL) % patterns.size).toInt()
        val next = transitions[first][(seed ushr 1) and 1]
        return patterns[next]
    }
}

private object SentenceSequenceSelector {
    fun select(answer: String): String {
        val sentences = mutableListOf<String>()
        val current = StringBuilder()
        answer.forEach { character ->
            current.append(character)
            if (character == '.' || character == '!' || character == '?' || character == '।') {
                current.toString().trim().takeIf { it.isNotBlank() }?.let(sentences::add)
                current.clear()
            }
        }
        current.toString().trim().takeIf { it.isNotBlank() }?.let(sentences::add)
        if (sentences.size <= 2) return answer
        // The chain follows only observed sentence-to-sentence transitions from this answer.
        // It never invents words or joins unrelated records.
        val selected = mutableListOf<String>()
        var state = 0
        while (state < sentences.size) {
            selected += sentences[state]
            val observedNext = state + 1
            if (observedNext >= sentences.size) break
            state = observedNext
        }
        val candidate = selected.joinToString(" ")
        return if (ReadabilityFilter.isReadable(candidate)) candidate else answer
    }
}

private object ReadabilityFilter {
    fun clean(value: String): String =
        value.replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]"), "")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex(" *\\n *"), "\n")
            .trim()

    fun isReadable(value: String): Boolean {
        val text = clean(value)
        if (text.length < 12 || text.length > 2200) return false
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size < 3 || words.size > 360) return false
        val letters = text.count { it.isLetter() }
        return letters.toDouble() / text.length.coerceAtLeast(1) >= 0.45
    }
}
