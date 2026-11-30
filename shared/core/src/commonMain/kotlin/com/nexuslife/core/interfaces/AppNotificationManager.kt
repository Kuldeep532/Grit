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
package com.nexuslife.core.interfaces

import com.nexuslife.core.habits.Habit
import com.nexuslife.core.tasks.SubTask
import com.nexuslife.core.tasks.Task

interface AppNotificationManager {
    fun habitNotification(habit: Habit)

    fun taskNotification(task: Task)

    fun subTaskNotification(subTask: SubTask)

    fun cancelNotification(habitId: Int)

    fun cancelNotification(task: Task)

    fun cancelNotification(subTask: SubTask)
}
