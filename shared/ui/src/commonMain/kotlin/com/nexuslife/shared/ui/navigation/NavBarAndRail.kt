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
package com.nexuslife.shared.ui.navigation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import grit.shared.ui.generated.resources.Res
import grit.shared.ui.generated.resources.alarm
import grit.shared.ui.generated.resources.check_list
import grit.shared.ui.generated.resources.habits
import grit.shared.ui.generated.resources.tools
import grit.shared.ui.generated.resources.momentum
import grit.shared.ui.generated.resources.settings
import grit.shared.ui.generated.resources.sprint
import grit.shared.ui.generated.resources.more
import grit.shared.ui.generated.resources.tasks
import grit.shared.ui.generated.resources.target
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private data class NavItem(val route: Routes, val title: StringResource, val icon: DrawableResource)

private val NAV_ITEMS =
    listOf(
        NavItem(Tasks, Res.string.tasks, Res.drawable.check_list),
        NavItem(Habits, Res.string.habits, Res.drawable.alarm),
        NavItem(Momentum, Res.string.momentum, Res.drawable.target),
        NavItem(Tools, Res.string.tools, Res.drawable.sprint),
        NavItem(Settings, Res.string.more, Res.drawable.settings),
    )

@Composable
fun NavBar(modifier: Modifier = Modifier, currentRoute: Routes?, onNavigate: (Routes) -> Unit) {
    if (currentRoute?.getTopLevelRoute() == null) return

    NavigationBar(
        modifier = modifier,
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        tonalElevation = 0.dp,
    ) {
        NAV_ITEMS.fastForEach { item ->
            val selected = currentRoute.getTopLevelRoute() == item.route
            val title = stringResource(item.title)

            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (selected) return@NavigationBarItem

                    when (item.route) {
                        Tasks -> onNavigate(TaskList)
                        Habits -> onNavigate(HabitsList)
                        Momentum -> onNavigate(Momentum)
                        Tools -> onNavigate(Tools)
                        Settings -> onNavigate(SettingsHome)
                        else -> Unit
                    }
                },
                icon = {
                    Icon(
                        painter = painterResource(item.icon),
                        contentDescription = null,
                    )
                },
                label = { Text(text = title) },
                alwaysShowLabel = true,
                colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = colorScheme.onSecondaryContainer,
                        selectedTextColor = colorScheme.onSurface,
                        indicatorColor = colorScheme.secondaryContainer,
                        unselectedIconColor = colorScheme.onSurfaceVariant,
                        unselectedTextColor = colorScheme.onSurfaceVariant,
                    ),
            )
        }
    }
}

@Composable
fun NavRail(modifier: Modifier = Modifier, currentRoute: Routes?, onNavigate: (Routes) -> Unit) {
    if (currentRoute?.getTopLevelRoute() == null) return

    NavigationRail(modifier = modifier) {
        Spacer(modifier = Modifier.height(16.dp))
        NAV_ITEMS.forEach { item ->
            val selected = currentRoute.getTopLevelRoute() == item.route

            NavigationRailItem(
                selected = selected,
                onClick = {
                    if (selected) return@NavigationRailItem

                    when (item.route) {
                        Tasks -> onNavigate(TaskList)
                        Habits -> onNavigate(HabitsList)
                        Tools -> onNavigate(Tools)
                        Settings -> onNavigate(SettingsHome)
                        else -> Unit
                    }
                },
                icon = { Icon(imageVector = vectorResource(item.icon), contentDescription = null) },
                label = { Text(text = stringResource(item.title)) },
                alwaysShowLabel = true,
            )
        }
    }
}
