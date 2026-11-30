/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.app

import android.content.Context
import android.os.Environment
import android.provider.OpenableColumns
import com.shub39.grit.shared.ui.assistant.AssistantController
import com.shub39.grit.shared.ui.assistant.AssistantModelState
import com.shub39.grit.shared.ui.assistant.LocalDatasetFile
import com.shub39.grit.shared.ui.assistant.LocalDatasetResponseGenerator
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AndroidAssistantController(context: Context) : AssistantController {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val generator = LocalDatasetResponseGenerator()
    private var variation = 0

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
        scope.launch { refreshDatasets() }
    }

    override fun importDatasetFiles(uris: List<String>) {
        if (uris.isEmpty()) return
        scope.launch {
            datasetDirectory.mkdirs()
            var imported = 0
            uris.forEach { value ->
                runCatching {
                    val uri = Uri.parse(value)
                    val displayName = appContext.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null,
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    } ?: "knowledge-file-${imported + 1}"
                    val safeName = displayName.substringAfterLast('/').substringAfterLast('\\\\')
                    var target = File(datasetDirectory, safeName.ifBlank { "knowledge-file-${imported + 1}" })
                    if (target.exists()) {
                        val base = target.nameWithoutExtension
                        val extension = target.extension
                        var suffix = 2
                        do {
                            val candidate = if (extension.isBlank()) "${base}_${suffix}" else "${base}_${suffix}.${extension}"
                            target = File(datasetDirectory, candidate)
                            suffix++
                        } while (target.exists())
                    }
                    val input = appContext.contentResolver.openInputStream(uri) ?: error("File could not be opened")
                    input.use { source ->
                        target.outputStream().use { destination -> source.copyTo(destination) }
                    }
                    imported++
                }
            }
            refreshDatasets()
            mutableState.update {
                it.copy(
                    status = if (imported > 0) "${imported} dataset files added." else "No files were added.",
                    error = if (imported > 0) null else "Please choose readable CSV, JSON, JSONL or text files.",
                )
            }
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
                    status = "Looking through your offline knowledge files.",
                )
            }

            try {
                refreshDatasets()
                val result = generator.answer(cleanedQuestion, variation++)
                if (result.matched) {
                    mutableState.update {
                        it.copy(
                            generating = false,
                            reply = result.text,
                            answerSourceFile = result.sourceFile,
                            status = "A local answer is ready.",
                            error = null,
                        )
                    }
                } else {
                    mutableState.update {
                        it.copy(
                            generating = false,
                            status = "No matching local solution was found.",
                            error = if (it.datasetEntries == 0) {
                                "No Q&A datasets have been added yet. Add your files to the folder shown below, then try again."
                            } else {
                                "I could not find a close enough answer in your local datasets. I will not guess. Add a matching question and answer to your files, then try again."
                            },
                        )
                    }
                }
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(
                        generating = false,
                        status = "Your local files could not be read.",
                        error = "Please check that the knowledge files are readable and try again.",
                    )
                }
            }
        }
    }

    override fun clearReply() {
        mutableState.update { it.copy(reply = "", answerSourceFile = null, error = null) }
    }

    fun release() {
        scope.cancel()
    }

    private fun refreshDatasets() {
        datasetDirectory.mkdirs()
        val documents = datasetDirectory.walkTopDown()
            .filter { it.isFile && it.length() in 1..MAX_FILE_BYTES }
            .take(MAX_FILE_COUNT)
            .mapNotNull { file ->
                runCatching {
                    LocalDatasetFile(
                        name = file.relativeTo(datasetDirectory).invariantSeparatorsPath,
                        content = file.readText(Charsets.UTF_8),
                    )
                }.getOrNull()
            }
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
    }
}
