/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.logic.recommendations

import com.shub39.grit.core.habits.Habit
import com.shub39.grit.core.habits.HabitStatus
import com.shub39.grit.core.tasks.Task
import kotlinx.datetime.LocalDateTime

/**
 * Transparent, offline-first suggestions assembled from information the user already entered.
 * This deliberately avoids a remote AI service and never changes task or habit status.
 */
data class LifeGuideSuggestion(
    val title: String,
    val reason: String,
    val source: String,
)

object LifeGuideEngine {
    fun suggest(
        tasks: List<Task>,
        habitsForToday: List<Pair<Habit, HabitStatus?>>,
        actNow: String,
        nextStep: String,
        planLater: String,
        focusGoal: String,
        now: LocalDateTime,
    ): List<LifeGuideSuggestion> {
        val suggestions = mutableListOf<LifeGuideSuggestion>()

        val overdueTask = tasks
            .filter { !it.status && it.reminder != null && it.reminder < now }
            .minByOrNull { it.reminder!! }
        if (overdueTask != null) {
            suggestions += LifeGuideSuggestion(
                title = overdueTask.title,
                reason = "Its reminder time has passed. If it is still important, consider handling or rescheduling it.",
                source = "Task",
            )
        }

        val dueTodayTask = tasks
            .filter { !it.status && it.reminder != null && it.reminder!!.date == now.date && it.reminder!! >= now }
            .minByOrNull { it.reminder!! }
        if (dueTodayTask != null && suggestions.none { it.title == dueTodayTask.title }) {
            suggestions += LifeGuideSuggestion(
                title = dueTodayTask.title,
                reason = "You scheduled this task for today. It may help to give it a little attention before the day ends.",
                source = "Task",
            )
        }

        val next = nextStep.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        if (!next.isNullOrBlank() && suggestions.none { it.title == next }) {
            suggestions += LifeGuideSuggestion(
                title = next,
                reason = "You already chose this as your next small step in Daily Reset.",
                source = "Daily Reset",
            )
        }

        val actNowItem = actNow.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        if (!actNowItem.isNullOrBlank() && suggestions.none { it.title == actNowItem }) {
            suggestions += LifeGuideSuggestion(
                title = actNowItem,
                reason = "You placed this in Act on this. Start with a manageable part of it.",
                source = "Daily Reset",
            )
        }

        val pendingHabit = habitsForToday
            .filter { (habit, status) -> status == null && habit.days.contains(now.date.dayOfWeek) }
            .minByOrNull { it.first.time }
        if (pendingHabit != null && suggestions.none { it.title == pendingHabit.first.title }) {
            suggestions += LifeGuideSuggestion(
                title = pendingHabit.first.title,
                reason = "This habit is scheduled for today and has not been marked complete yet.",
                source = "Habit",
            )
        }

        val pendingTask = tasks.firstOrNull { !it.status }
        if (pendingTask != null && suggestions.none { it.title == pendingTask.title }) {
            suggestions += LifeGuideSuggestion(
                title = pendingTask.title,
                reason = "This task is still open. Choose it if it matters more than the other options right now.",
                source = "Task",
            )
        }

        val goal = focusGoal.trim()
        if (goal.isNotBlank() && suggestions.none { it.title == goal }) {
            suggestions += LifeGuideSuggestion(
                title = goal,
                reason = "You have already prepared this goal in Focus Environment. You can continue from there.",
                source = "Focus Environment",
            )
        }

        val later = planLater.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        if (!later.isNullOrBlank() && suggestions.none { it.title == later }) {
            suggestions += LifeGuideSuggestion(
                title = later,
                reason = "You saved this for later. Review it when today's important work is under control.",
                source = "Plan for later",
            )
        }

        return suggestions.take(4)
    }
}
