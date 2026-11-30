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
package com.nexuslife.logic.tasks

import com.nexuslife.core.tasks.Category
import com.nexuslife.core.tasks.SubTask
import com.nexuslife.core.tasks.Task
import com.nexuslife.logic.tasks.database.CategoryEntity
import com.nexuslife.logic.tasks.database.SubTaskEntity
import com.nexuslife.logic.tasks.database.TaskEntity

fun Task.toTaskEntity(): TaskEntity {
    return TaskEntity(
        id = id,
        categoryId = categoryId,
        title = title,
        index = index,
        status = status,
        reminder = reminder,
    )
}

fun TaskEntity.toTask(): Task {
    return Task(
        id = id,
        categoryId = categoryId,
        title = title,
        index = index,
        status = status,
        reminder = reminder,
    )
}

fun CategoryEntity.toCategory(): Category {
    return Category(id = id, name = name, index = index, color = color)
}

fun Category.toCategoryEntity(): CategoryEntity {
    return CategoryEntity(id = id, name = name, color = color, index = index)
}

fun SubTask.toSubTaskEntity(): SubTaskEntity {
    return SubTaskEntity(
        id = id,
        taskId = taskId,
        title = title,
        status = status,
        index = index,
        reminder = reminder,
    )
}

fun SubTaskEntity.toSubTask(): SubTask {
    return SubTask(
        id = id,
        taskId = taskId,
        title = title,
        status = status,
        index = index,
        reminder = reminder,
    )
}
