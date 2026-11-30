/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.logic.recommendations

import JsonLogicEngine
import JsonLogicResult
import com.shub39.grit.core.habits.Habit
import com.shub39.grit.core.habits.HabitStatus
import com.shub39.grit.core.tasks.Task
import kotlinx.datetime.LocalDateTime

/**
 * Transparent, offline-first suggestions assembled from information the user already entered.
 * JsonLogic evaluates the priority rules locally. The guide never changes task or habit status.
 */
data class LifeGuideSuggestion(
    val title: String,
    val reason: String,
    val source: String,
)

object LifeGuideEngine {
    private val rulesEngine = JsonLogicEngine.Builder().build()

    fun suggest(
        tasks: List<Task>,
        habitsForToday: List<Pair<Habit, HabitStatus?>>,
        actNow: String,
        nextStep: String,
        planLater: String,
        focusGoal: String,
        focusEnergy: String,
        focusDuration: Int,
        now: LocalDateTime,
    ): List<LifeGuideSuggestion> {
        val suggestions = mutableListOf<LifeGuideSuggestion>()
        val paceGuidance = when (focusEnergy.lowercase()) {
            "low" -> "You selected a low-energy pace. Choose one small part to work on during your ${focusDuration}-minute session."
            "high" -> "You selected a high-energy pace. Use your ${focusDuration}-minute session for one focused block of work."
            else -> "You selected a steady pace. Work through one manageable part during your ${focusDuration}-minute session."
        }

        val rankedTasks = tasks
            .filterNot { it.status }
            .sortedByDescending { taskPriority(it, now) }

        rankedTasks.take(2).forEach { task ->
            if (suggestions.none { it.title == task.title }) {
                val reason = when (taskPriority(task, now)) {
                    100 -> "Its reminder time has passed. If it is still important, consider handling or rescheduling it."
                    80 -> "You scheduled this task for today. It may help to give it attention before the day ends."
                    20 -> "This task has a future reminder. Keep it in view without letting it interrupt more immediate work."
                    else -> "This task is still open. Choose it if it matters most to you right now."
                }
                suggestions += LifeGuideSuggestion(task.title, "$reason $paceGuidance", "Task")
            }
        }

        val next = nextStep.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        if (!next.isNullOrBlank() && suggestions.none { it.title == next }) {
            suggestions += LifeGuideSuggestion(
                title = next,
                reason = "You already chose this as your next small step in Daily Reset. $paceGuidance",
                source = "Daily Reset",
            )
        }

        val actNowItem = actNow.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        if (!actNowItem.isNullOrBlank() && suggestions.none { it.title == actNowItem }) {
            suggestions += LifeGuideSuggestion(
                title = actNowItem,
                reason = "You placed this in Act on this. Start with a manageable part of it. $paceGuidance",
                source = "Daily Reset",
            )
        }

        val pendingHabit = habitsForToday
            .filter { (habit, status) -> status == null && habit.days.contains(now.date.dayOfWeek) }
            .minByOrNull { it.first.time.time }
        if (pendingHabit != null && suggestions.none { it.title == pendingHabit.first.title }) {
            suggestions += LifeGuideSuggestion(
                title = pendingHabit.first.title,
                reason = "This habit is scheduled for today and has not been marked complete yet. $paceGuidance",
                source = "Habit",
            )
        }

        val goal = focusGoal.trim()
        if (goal.isNotBlank() && suggestions.none { it.title == goal }) {
            suggestions += LifeGuideSuggestion(
                title = goal,
                reason = "You have already prepared this goal in Focus Environment. You can continue from there. $paceGuidance",
                source = "Focus Environment",
            )
        }

        val later = planLater.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        if (!later.isNullOrBlank() && suggestions.none { it.title == later }) {
            suggestions += LifeGuideSuggestion(
                title = later,
                reason = "You saved this for later. Review it when today's important work is under control. $paceGuidance",
                source = "Plan for later",
            )
        }

        return suggestions.take(4)
    }

    private fun taskPriority(task: Task, now: LocalDateTime): Int {
        val reminder = task.reminder
        val facts = mapOf(
            "overdue" to (reminder != null && reminder < now),
            "dueToday" to (reminder != null && reminder.date == now.date),
            "hasReminder" to (reminder != null),
        )
        val priorityRules = mapOf(
            "if" to listOf(
                mapOf("==" to listOf(mapOf("var" to "overdue"), true)),
                100,
                mapOf(
                    "if" to listOf(
                        mapOf("==" to listOf(mapOf("var" to "dueToday"), true)),
                        80,
                        mapOf(
                            "if" to listOf(
                                mapOf("==" to listOf(mapOf("var" to "hasReminder"), true)),
                                20,
                                40,
                            )
                        ),
                    )
                ),
            )
        )
        return when (val result = rulesEngine.evaluate(priorityRules, facts)) {
            is JsonLogicResult.Success -> (result.value as? Number)?.toInt() ?: 40
            else -> 40
        }
    }
}
