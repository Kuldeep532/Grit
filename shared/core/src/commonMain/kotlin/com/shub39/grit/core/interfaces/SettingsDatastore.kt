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
package com.shub39.grit.core.interfaces

import com.shub39.grit.core.settings.Sections
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DayOfWeek

interface SettingsDatastore {
    fun getStartOfTheWeekPref(): Flow<DayOfWeek>

    suspend fun setStartOfWeek(day: DayOfWeek)

    fun getStartingSectionPref(): Flow<Sections>

    suspend fun setStartingPage(page: Sections)

    fun getIs24Hr(): Flow<Boolean>

    suspend fun setIs24Hr(pref: Boolean)

    fun getNotificationsFlow(): Flow<Boolean>

    suspend fun setNotifications(pref: Boolean)

    fun getVoiceAnnouncementsFlow(): Flow<Boolean>

    suspend fun setVoiceAnnouncements(pref: Boolean)

    fun getChargingFocusFlow(): Flow<Boolean>

    suspend fun setChargingFocus(pref: Boolean)

    fun getBiometricLockPref(): Flow<Boolean>

    suspend fun setBiometricPref(pref: Boolean)

    fun getTaskReorderPref(): Flow<Boolean>

    suspend fun setTaskReorderPref(pref: Boolean)

    fun getCompactViewPref(): Flow<Boolean>

    suspend fun setCompactView(pref: Boolean)

    fun getSessionGoalFlow(): Flow<String>
    suspend fun setSessionGoal(value: String)
    fun getSessionStepOneFlow(): Flow<String>
    suspend fun setSessionStepOne(value: String)
    fun getSessionStepTwoFlow(): Flow<String>
    suspend fun setSessionStepTwo(value: String)
    fun getSessionStepThreeFlow(): Flow<String>
    suspend fun setSessionStepThree(value: String)
    fun getNextSessionNoteFlow(): Flow<String>
    suspend fun setNextSessionNote(value: String)
    fun getSessionEnergyFlow(): Flow<String>
    suspend fun setSessionEnergy(value: String)
    fun getSessionDurationFlow(): Flow<Int>
    suspend fun setSessionDuration(value: Int)
    fun getFocusSessionEndAtFlow(): Flow<Long>
    fun getFocusSessionRemainingSecondsFlow(): Flow<Int>
    fun getFocusSessionCompletedFlow(): Flow<Boolean>
    suspend fun setFocusSessionState(endAt: Long, remainingSeconds: Int, completed: Boolean)

    fun getDailyResetActNowFlow(): Flow<String>
    suspend fun setDailyResetActNow(value: String)
    fun getDailyResetPlanLaterFlow(): Flow<String>
    suspend fun setDailyResetPlanLater(value: String)
    fun getDailyResetReleaseFlow(): Flow<String>
    suspend fun setDailyResetRelease(value: String)
    fun getDailyResetNextStepFlow(): Flow<String>
    suspend fun setDailyResetNextStep(value: String)
    fun getDailyResetCompletedFlow(): Flow<String>
    suspend fun setDailyResetCompleted(value: String)
}
