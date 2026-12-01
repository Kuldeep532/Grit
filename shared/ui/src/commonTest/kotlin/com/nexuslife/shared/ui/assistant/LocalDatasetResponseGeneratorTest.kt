package com.nexuslife.shared.ui.assistant

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LocalDatasetResponseGeneratorTest {
    @Test
    fun loadsCsvRegardlessOfFileName() {
        val generator = LocalDatasetResponseGenerator()
        val summary = generator.load(
            listOf(
                LocalDatasetFile(
                    name = "whatever-name-v7.data",
                    content = "question,answer,keywords\nHow can I improve focus?,Choose one task and remove distractions.,focus;concentration",
                )
            )
        )
        assertEquals(1, summary.entriesLoaded)
        assertEquals(1, summary.filesWithQuestions)
        assertTrue(generator.answer("How can I improve focus?").matched)
    }

    @Test
    fun loadsJsonQuestionAndAnswerRecords() {
        val generator = LocalDatasetResponseGenerator()
        val summary = generator.load(
            listOf(
                LocalDatasetFile(
                    "my-private-dataset.json",
                    """[{"prompt":"How can I sleep better?","response":"Keep a regular sleep schedule and reduce bright screens before bedtime."}]""",
                )
            )
        )
        assertEquals(1, summary.entriesLoaded)
        assertTrue(generator.answer("How can I sleep better?").matched)
    }

    @Test
    fun loadsQuestionAndAnswerTextFiles() {
        val generator = LocalDatasetResponseGenerator()
        val summary = generator.load(
            listOf(
                LocalDatasetFile(
                    "no-fixed-name.txt",
                    "Question: How do I plan my day?\nAnswer: List your important tasks and choose one realistic priority.",
                )
            )
        )
        assertEquals(1, summary.entriesLoaded)
        assertTrue(generator.answer("How do I plan my day?").matched)
    }

    @Test
    fun ignoresTabularDataWithoutQuestionAndAnswerColumns() {
        val generator = LocalDatasetResponseGenerator()
        val summary = generator.load(
            listOf(
                LocalDatasetFile(
                    "lifestyle-observations.csv",
                    "sleep_hours,steps,stress_score\n7,6000,3\n8,8000,2",
                )
            )
        )
        assertEquals(0, summary.entriesLoaded)
        assertEquals(listOf("lifestyle-observations.csv"), summary.ignoredFiles)
        assertFalse(generator.answer("How can I sleep better?").matched)
    }

    @Test
    fun loadsHindiOnlyQuestionAndAnswerFields() {
        val generator = LocalDatasetResponseGenerator()
        val summary = generator.load(
            listOf(
                LocalDatasetFile(
                    "hindi-answers.anything",
                    """[{"question_hi":"नींद कैसे बेहतर करें","answer_hi":"रोज़ एक नियमित समय पर सोने और उठने की कोशिश करें।"}]""",
                )
            )
        )

        assertEquals(1, summary.entriesLoaded)
        assertTrue(generator.answer("नींद कैसे बेहतर करें", variation = 2).matched)
    }

    @Test
    fun changesPresentationWithoutChangingTheDatasetAnswer() {
        val generator = LocalDatasetResponseGenerator()
        generator.load(
            listOf(
                LocalDatasetFile(
                    "answers.json",
                    """[{"question":"How can I improve focus?","answer":"Choose one task. Remove one major distraction. Work for a short focused period."}]""",
                )
            )
        )
        val first = generator.answer("How can I improve focus?", variation = 0)
        val second = generator.answer("How can I improve focus?", variation = 1)
        assertTrue(first.matched)
        assertTrue(second.matched)
        assertNotEquals(first.text, second.text)
        assertTrue(first.text.contains("Choose one task"))
        assertTrue(second.text.contains("Choose one task"))
    }

    @Test
    fun matchesNaturalEnglishParaphrasesUsingRelatedConcepts() {
        val generator = LocalDatasetResponseGenerator()
        generator.load(
            listOf(
                LocalDatasetFile(
                    "habits.csv",
                    "question,answer,keywords\\nHow do I build a new habit?,Choose one small action and repeat it daily.,habit;consistency;routine",
                )
            )
        )

        val result = generator.answer("I want to become more regular", variation = 1)
        assertTrue(result.matched)
        assertTrue(result.text.contains("small action"))
    }

    @Test
    fun matchesHindiHabitQuestionsToEnglishKnowledge() {
        val generator = LocalDatasetResponseGenerator()
        generator.load(
            listOf(
                LocalDatasetFile(
                    "habits.csv",
                    "question,answer,keywords\\nHow do I build a new habit?,Choose one small action and repeat it daily.,habit;consistency;routine",
                )
            )
        )

        assertTrue(generator.answer("मैं नियमितता कैसे बढ़ाऊँ", variation = 1).matched)
    }

    @Test
    fun doesNotReturnAnUnrelatedAnswerForAnUnmatchedQuestion() {
        val generator = LocalDatasetResponseGenerator()
        generator.load(
            listOf(
                LocalDatasetFile(
                    "focus.csv",
                    "question,answer\\nHow can I improve focus?,Choose one task and remove distractions.",
                )
            )
        )

        assertFalse(generator.answer("What is the capital of Japan?").matched)
    }

    @Test
    fun preservesSafeSourceLinksFromKnowledgeFiles() {
        val generator = LocalDatasetResponseGenerator()
        generator.load(
            listOf(
                LocalDatasetFile(
                    "reference.csv",
                    "question,answer,source,source_url\\nWhat is photosynthesis?,Plants use light to make sugars.,Botany Reference,https://example.org/photosynthesis",
                )
            )
        )

        val result = generator.answer("What is photosynthesis?", variation = 0)
        assertTrue(result.matched)
        assertEquals("Botany Reference", result.sourceLabel)
        assertEquals("https://example.org/photosynthesis", result.sourceUrl)
    }

    @Test
    fun rejectsNonWebSourceLinks() {
        val generator = LocalDatasetResponseGenerator()
        generator.load(
            listOf(
                LocalDatasetFile(
                    "unsafe-reference.json",
                    """[{"question":"What is photosynthesis?","answer":"Plants use light to make sugars.","source_url":"javascript:alert(1)"}]""",
                )
            )
        )

        val result = generator.answer("What is photosynthesis?", variation = 0)
        assertTrue(result.matched)
        assertEquals(null, result.sourceUrl)
    }
}
