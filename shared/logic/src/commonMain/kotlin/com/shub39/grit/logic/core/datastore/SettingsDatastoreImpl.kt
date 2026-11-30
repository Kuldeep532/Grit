/*
 * Copyright (C) 2026  Shubham Gorai
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.shub39.grit.logic.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.shub39.grit.core.interfaces.SettingsDatastore
import com.shub39.grit.core.settings.Sections
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
import org.koin.core.annotation.Single

@Single(binds = [SettingsDatastore::class])
class SettingsDatastoreImpl(private val datastore: DataStore<Preferences>) : SettingsDatastore {

    companion object {
        private val startOfWeekKey = stringPreferencesKey("start_of_week")
        private val startingSectionKey = stringPreferencesKey("starting_page")
        private val is24HrKey = booleanPreferencesKey("is_24Hr")
        private val notificationsKey = booleanPreferencesKey("notifications")
        private val voiceAnnouncementsKey = booleanPreferencesKey("voice_announcements")
        private val chargingFocusKey = booleanPreferencesKey("charging_focus")
        private val biometricLockKey = booleanPreferencesKey("biometric")
        private val taskReorderKey = booleanPreferencesKey("task_reorder")
        private val compactHabitView = booleanPreferencesKey("compact_habit_view")
        private val sessionGoalKey = stringPreferencesKey("nexus_session_goal")
        private val sessionStepOneKey = stringPreferencesKey("nexus_session_step_one")
        private val sessionStepTwoKey = stringPreferencesKey("nexus_session_step_two")
        private val sessionStepThreeKey = stringPreferencesKey("nexus_session_step_three")
        private val nextSessionNoteKey = stringPreferencesKey("nexus_next_session_note")
        private val sessionEnergyKey = stringPreferencesKey("nexus_session_energy")
        private val sessionDurationKey = androidx.datastore.preferences.core.intPreferencesKey("nexus_session_duration")
        private val focusSessionEndAtKey = androidx.datastore.preferences.core.longPreferencesKey("nexus_focus_session_end_at")
        private val focusSessionRemainingSecondsKey = androidx.datastore.preferences.core.intPreferencesKey("nexus_focus_session_remaining_seconds")
        private val focusSessionCompletedKey = booleanPreferencesKey("nexus_focus_session_completed")
        private val dailyResetActNowKey = stringPreferencesKey("daily_reset_act_now")
        private val dailyResetPlanLaterKey = stringPreferencesKey("daily_reset_plan_later")
        private val dailyResetReleaseKey = stringPreferencesKey("daily_reset_release")
        private val dailyResetNextStepKey = stringPreferencesKey("daily_reset_next_step")
        private val dailyResetCompletedKey = stringPreferencesKey("daily_reset_completed")
    }

    override fun getStartOfTheWeekPref(): Flow<DayOfWeek> =
        datastore.data.map { prefs ->
            val dayOfWeek = prefs[startOfWeekKey] ?: DayOfWeek.MONDAY.name
            return@map DayOfWeek.valueOf(dayOfWeek)
        }

    override suspend fun setStartOfWeek(day: DayOfWeek) {
        datastore.edit { prefs -> prefs[startOfWeekKey] = day.name }
    }

    override fun getStartingSectionPref(): Flow<Sections> =
        datastore.data.map { pref ->
            val page = pref[startingSectionKey] ?: Sections.Tasks.name
            return@map Sections.valueOf(page)
        }

    override suspend fun setStartingPage(page: Sections) {
        datastore.edit { prefs -> prefs[startingSectionKey] = page.name }
    }

    override fun getIs24Hr(): Flow<Boolean> =
        datastore.data.map { prefs -> prefs[is24HrKey] == true }

    override suspend fun setIs24Hr(pref: Boolean) {
        datastore.edit { prefs -> prefs[is24HrKey] = pref }
    }

    override fun getNotificationsFlow(): Flow<Boolean> =
        datastore.data.map { prefs -> prefs[notificationsKey] == true }

    override suspend fun setNotifications(pref: Boolean) {
        datastore.edit { prefs -> prefs[notificationsKey] = pref }
    }

    override fun getVoiceAnnouncementsFlow(): Flow<Boolean> =
        datastore.data.map { prefs -> prefs[voiceAnnouncementsKey] == true }

    override suspend fun setVoiceAnnouncements(pref: Boolean) {
        datastore.edit { prefs -> prefs[voiceAnnouncementsKey] = pref }
    }

    override fun getChargingFocusFlow(): Flow<Boolean> =
        datastore.data.map { prefs -> prefs[chargingFocusKey] == true }

    override suspend fun setChargingFocus(pref: Boolean) {
        datastore.edit { prefs -> prefs[chargingFocusKey] = pref }
    }

    override fun getBiometricLockPref(): Flow<Boolean> =
        datastore.data.map { prefs -> prefs[biometricLockKey] == true }

    override suspend fun setBiometricPref(pref: Boolean) {
        datastore.edit { prefs -> prefs[biometricLockKey] = pref }
    }

    override fun getTaskReorderPref(): Flow<Boolean> =
        datastore.data.map { prefs -> prefs[taskReorderKey] ?: true }

    override suspend fun setTaskReorderPref(pref: Boolean) {
        datastore.edit { prefs -> prefs[taskReorderKey] = pref }
    }

    override fun getCompactViewPref(): Flow<Boolean> =
        datastore.data.map { pref -> pref[compactHabitView] ?: true }

    override suspend fun setCompactView(pref: Boolean) {
        datastore.edit { prefs -> prefs[compactHabitView] = pref }
    }

    override fun getSessionGoalFlow(): Flow<String> = datastore.data.map { it[sessionGoalKey] ?: "" }
    override suspend fun setSessionGoal(value: String) { datastore.edit { it[sessionGoalKey] = value } }
    override fun getSessionStepOneFlow(): Flow<String> = datastore.data.map { it[sessionStepOneKey] ?: "" }
    override suspend fun setSessionStepOne(value: String) { datastore.edit { it[sessionStepOneKey] = value } }
    override fun getSessionStepTwoFlow(): Flow<String> = datastore.data.map { it[sessionStepTwoKey] ?: "" }
    override suspend fun setSessionStepTwo(value: String) { datastore.edit { it[sessionStepTwoKey] = value } }
    override fun getSessionStepThreeFlow(): Flow<String> = datastore.data.map { it[sessionStepThreeKey] ?: "" }
    override suspend fun setSessionStepThree(value: String) { datastore.edit { it[sessionStepThreeKey] = value } }
    override fun getNextSessionNoteFlow(): Flow<String> = datastore.data.map { it[nextSessionNoteKey] ?: "" }
    override suspend fun setNextSessionNote(value: String) { datastore.edit { it[nextSessionNoteKey] = value } }
    override fun getSessionEnergyFlow(): Flow<String> = datastore.data.map { it[sessionEnergyKey] ?: "Steady" }
    override suspend fun setSessionEnergy(value: String) { datastore.edit { it[sessionEnergyKey] = value } }
    override fun getSessionDurationFlow(): Flow<Int> = datastore.data.map { it[sessionDurationKey] ?: 25 }
    override suspend fun setSessionDuration(value: Int) { datastore.edit { it[sessionDurationKey] = value.coerceIn(5, 90) } }
    override fun getFocusSessionEndAtFlow(): Flow<Long> = datastore.data.map { it[focusSessionEndAtKey] ?: 0L }
    override fun getFocusSessionRemainingSecondsFlow(): Flow<Int> = datastore.data.map { it[focusSessionRemainingSecondsKey] ?: 0 }
    override fun getFocusSessionCompletedFlow(): Flow<Boolean> = datastore.data.map { it[focusSessionCompletedKey] ?: false }
    override suspend fun setFocusSessionState(endAt: Long, remainingSeconds: Int, completed: Boolean) {
        datastore.edit {
            it[focusSessionEndAtKey] = endAt.coerceAtLeast(0L)
            it[focusSessionRemainingSecondsKey] = remainingSeconds.coerceIn(0, 5400)
            it[focusSessionCompletedKey] = completed
        }
    }

    override fun getDailyResetActNowFlow(): Flow<String> = datastore.data.map { it[dailyResetActNowKey] ?: "" }
    override suspend fun setDailyResetActNow(value: String) { datastore.edit { it[dailyResetActNowKey] = value } }
    override fun getDailyResetPlanLaterFlow(): Flow<String> = datastore.data.map { it[dailyResetPlanLaterKey] ?: "" }
    override suspend fun setDailyResetPlanLater(value: String) { datastore.edit { it[dailyResetPlanLaterKey] = value } }
    override fun getDailyResetReleaseFlow(): Flow<String> = datastore.data.map { it[dailyResetReleaseKey] ?: "" }
    override suspend fun setDailyResetRelease(value: String) { datastore.edit { it[dailyResetReleaseKey] = value } }
    override fun getDailyResetNextStepFlow(): Flow<String> = datastore.data.map { it[dailyResetNextStepKey] ?: "" }
    override suspend fun setDailyResetNextStep(value: String) { datastore.edit { it[dailyResetNextStepKey] = value } }
    override fun getDailyResetCompletedFlow(): Flow<String> = datastore.data.map { it[dailyResetCompletedKey] ?: "" }
    override suspend fun setDailyResetCompleted(value: String) { datastore.edit { it[dailyResetCompletedKey] = value } }
}
