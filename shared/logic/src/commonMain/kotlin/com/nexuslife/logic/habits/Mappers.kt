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
package com.nexuslife.logic.habits

import com.nexuslife.core.habits.Habit
import com.nexuslife.core.habits.HabitCategory
import com.nexuslife.core.habits.HabitStatus
import com.nexuslife.logic.habits.database.HabitCategoryEntity
import com.nexuslife.logic.habits.database.HabitEntity
import com.nexuslife.logic.habits.database.HabitStatusEntity

fun HabitEntity.toHabit(): Habit {
    return Habit(
        id = id,
        title = title,
        description = description,
        time = time,
        days = days,
        index = index,
        reminder = reminder,
        targetValue = targetValue,
        targetUnit = targetUnit,
        categoryId = categoryId,
    )
}

fun HabitStatusEntity.toHabitStatus(): HabitStatus {
    return HabitStatus(id = id, habitId = habitId, date = date, value = value)
}

fun Habit.toHabitEntity(): HabitEntity {
    return HabitEntity(
        id = id,
        title = title,
        description = description,
        time = time,
        index = index,
        days = days,
        reminder = reminder,
        targetValue = targetValue,
        targetUnit = targetUnit,
        categoryId = categoryId,
    )
}

fun HabitCategoryEntity.toHabitCategory(): HabitCategory {
    return HabitCategory(id = id, name = name, index = index, color = color)
}

fun HabitCategory.toHabitCategoryEntity(): HabitCategoryEntity {
    return HabitCategoryEntity(id = id, name = name, index = index, color = color)
}

fun HabitStatus.toHabitStatusEntity(): HabitStatusEntity {
    return HabitStatusEntity(id = id, habitId = habitId, date = date, value = value)
}
