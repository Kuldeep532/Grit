/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.shared.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shub39.grit.core.interfaces.SettingsDatastore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

data class ToolsState(
    val actNow: String = "",
    val planLater: String = "",
    val release: String = "",
    val nextStep: String = "",
    val focusGoal: String = "",
    val focusStepOne: String = "",
    val focusStepTwo: String = "",
    val focusStepThree: String = "",
    val focusNextNote: String = "",
    val focusEnergy: String = "Steady",
    val focusDuration: Int = 25,
)

@KoinViewModel
class ToolsViewModel(
    @Provided private val datastore: SettingsDatastore,
) : ViewModel() {
    val state: StateFlow<ToolsState> =
        combine(
            datastore.getDailyResetActNowFlow(),
            datastore.getDailyResetPlanLaterFlow(),
            datastore.getDailyResetReleaseFlow(),
            datastore.getDailyResetNextStepFlow(),
            datastore.getSessionGoalFlow(),
            datastore.getSessionStepOneFlow(),
            datastore.getSessionStepTwoFlow(),
            datastore.getSessionStepThreeFlow(),
            datastore.getNextSessionNoteFlow(),
            datastore.getSessionEnergyFlow(),
            datastore.getSessionDurationFlow(),
        ) { values ->
            ToolsState(
                actNow = values[0], planLater = values[1], release = values[2], nextStep = values[3],
                focusGoal = values[4], focusStepOne = values[5], focusStepTwo = values[6],
                focusStepThree = values[7], focusNextNote = values[8], focusEnergy = values[9],
                focusDuration = values[10],
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ToolsState())

    fun addActNow(value: String) = appendEntry(state.value.actNow, value, datastore::setDailyResetActNow)
    fun addPlanLater(value: String) = appendEntry(state.value.planLater, value, datastore::setDailyResetPlanLater)
    fun addRelease(value: String) = appendEntry(state.value.release, value, datastore::setDailyResetRelease)

    fun removeActNow(index: Int) = removeEntry(state.value.actNow, index, datastore::setDailyResetActNow)
    fun removePlanLater(index: Int) = removeEntry(state.value.planLater, index, datastore::setDailyResetPlanLater)
    fun removeRelease(index: Int) = removeEntry(state.value.release, index, datastore::setDailyResetRelease)

    fun saveNextStep(value: String) {
        viewModelScope.launch { datastore.setDailyResetNextStep(value) }
    }

    fun saveFocusGoal(value: String) { viewModelScope.launch { datastore.setSessionGoal(value) } }
    fun saveFocusStepOne(value: String) { viewModelScope.launch { datastore.setSessionStepOne(value) } }
    fun saveFocusStepTwo(value: String) { viewModelScope.launch { datastore.setSessionStepTwo(value) } }
    fun saveFocusStepThree(value: String) { viewModelScope.launch { datastore.setSessionStepThree(value) } }
    fun saveFocusNextNote(value: String) { viewModelScope.launch { datastore.setNextSessionNote(value) } }
    fun saveFocusEnergy(value: String) { viewModelScope.launch { datastore.setSessionEnergy(value) } }
    fun saveFocusDuration(value: Int) { viewModelScope.launch { datastore.setSessionDuration(value) } }

    private fun appendEntry(current: String, value: String, save: suspend (String) -> Unit) {
        val cleaned = value.trim().replace("\n", " ")
        if (cleaned.isBlank()) return
        val updated = listOf(current, cleaned).filter { it.isNotBlank() }.joinToString("\n")
        viewModelScope.launch { save(updated) }
    }

    private fun removeEntry(current: String, index: Int, save: suspend (String) -> Unit) {
        val updated = current.split('\n').filter { it.isNotBlank() }.toMutableList()
        if (index !in updated.indices) return
        updated.removeAt(index)
        viewModelScope.launch { save(updated.joinToString("\n")) }
    }
}
