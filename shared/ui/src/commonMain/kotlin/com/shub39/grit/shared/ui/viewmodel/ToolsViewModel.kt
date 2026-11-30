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
    val goal: String = "",
    val stepOne: String = "",
    val stepTwo: String = "",
    val stepThree: String = "",
    val nextSessionNote: String = "",
    val energy: String = "Steady",
    val duration: Int = 25,
)

@KoinViewModel
class ToolsViewModel(
    @Provided private val datastore: SettingsDatastore,
) : ViewModel() {
    val state: StateFlow<ToolsState> =
        combine(
            combine(
                datastore.getSessionGoalFlow(),
                datastore.getSessionStepOneFlow(),
                datastore.getSessionStepTwoFlow(),
                datastore.getSessionStepThreeFlow(),
            ) { goal, one, two, three -> listOf(goal, one, two, three) },
            combine(
                datastore.getNextSessionNoteFlow(),
                datastore.getSessionEnergyFlow(),
                datastore.getSessionDurationFlow(),
            ) { note, energy, duration -> Triple(note, energy, duration) },
        ) { plan, preferences ->
            ToolsState(
                goal = plan[0],
                stepOne = plan[1],
                stepTwo = plan[2],
                stepThree = plan[3],
                nextSessionNote = preferences.first,
                energy = preferences.second,
                duration = preferences.third,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ToolsState())

    fun saveGoal(value: String) { viewModelScope.launch { datastore.setSessionGoal(value) } }
    fun saveStepOne(value: String) { viewModelScope.launch { datastore.setSessionStepOne(value) } }
    fun saveStepTwo(value: String) { viewModelScope.launch { datastore.setSessionStepTwo(value) } }
    fun saveStepThree(value: String) { viewModelScope.launch { datastore.setSessionStepThree(value) } }
    fun saveNextSessionNote(value: String) { viewModelScope.launch { datastore.setNextSessionNote(value) } }
    fun saveEnergy(value: String) { viewModelScope.launch { datastore.setSessionEnergy(value) } }
    fun saveDuration(value: Int) { viewModelScope.launch { datastore.setSessionDuration(value) } }
}
