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
package com.shub39.grit.shared.ui.navigation

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.shub39.grit.core.settings.Sections
import com.shub39.grit.shared.ui.LocalWindowSizeClass
import com.shub39.grit.shared.ui.WindowSize.Companion.isWidthCompact
import com.shub39.grit.shared.ui.app.MainAppState
import com.shub39.grit.shared.ui.assistant.AssistantController
import com.shub39.grit.shared.ui.account.AccountPage
import com.shub39.grit.shared.ui.account.AccountState
import com.shub39.grit.shared.ui.account.AuthController
import com.shub39.grit.shared.ui.account.MorePage
import com.shub39.grit.shared.ui.account.ProfilePage
import com.shub39.grit.shared.ui.assistant.LocalAssistantPage
import com.shub39.grit.shared.ui.momentum.MomentumPage
import com.shub39.grit.shared.ui.tools.ToolsPage
import com.shub39.grit.shared.ui.habit.HabitsAction
import com.shub39.grit.shared.ui.habit.ui.sections.AnalyticsPage
import com.shub39.grit.shared.ui.habit.ui.sections.Calendar
import com.shub39.grit.shared.ui.habit.ui.sections.CalendarHeatMap
import com.shub39.grit.shared.ui.habit.ui.sections.HabitsList
import com.shub39.grit.shared.ui.habit.ui.sections.OverallAnalytics
import com.shub39.grit.shared.ui.setting.ui.section.About
import com.shub39.grit.shared.ui.setting.ui.section.BackupPage
import com.shub39.grit.shared.ui.setting.ui.section.Changelog
import com.shub39.grit.shared.ui.setting.ui.section.LookAndFeelPage
import com.shub39.grit.shared.ui.setting.ui.section.LegalInfoPage
import com.shub39.grit.shared.ui.setting.ui.section.RootPage
import com.shub39.grit.shared.ui.task.ui.TasksPage
import com.shub39.grit.shared.ui.theme.GritTheme
import com.shub39.grit.shared.ui.viewmodel.HabitViewModel
import com.shub39.grit.shared.ui.viewmodel.MainViewModel
import com.shub39.grit.shared.ui.viewmodel.SettingsViewModel
import com.shub39.grit.shared.ui.viewmodel.TasksViewModel
import com.shub39.grit.shared.ui.viewmodel.ToolsViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GritNavDisplay(
    modifier: Modifier = Modifier,
    paywall: @Composable (Boolean, () -> Unit) -> Unit,
    onOpenChargingFocus: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    assistantController: AssistantController? = null,
    authController: AuthController? = null,
) {
    val globalVM = koinViewModel<MainViewModel>()
    val globalState by globalVM.state.collectAsStateWithLifecycle()
    val authStateFlow = remember(authController) {
        authController?.state ?: MutableStateFlow(AccountState(initializing = false))
    }
    val authState by authStateFlow.collectAsStateWithLifecycle()

    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val topLevelBackStack =
        retain(globalState.startingSection) {
            TopLevelBackStack(
                startKey =
                    when (globalState.startingSection) {
                        Sections.Tasks -> TaskList
                        Sections.Habits -> HabitsList
                    }
            )
        }

    CompositionLocalProvider(LocalWindowSizeClass provides adaptiveInfo.windowSizeClass) {
        GritTheme(theme = globalState.theme) {
            SharedTransitionLayout(modifier = modifier.background(colorScheme.background)) {
                val windowSizeClass = LocalWindowSizeClass.current

                val listDetailSceneStrategy =
                    remember(windowSizeClass) { ListDetailSceneStrategy<Routes>(windowSizeClass) }
                val twoPaneSceneStrategy =
                    remember(windowSizeClass) { TwoPaneSceneStrategy<Routes>(windowSizeClass) }
                val responsiveNavigationSceneDecoratorStrategy =
                    rememberResponsiveNavigationSceneDecoratorStrategy<Routes>(
                        navBar = {
                            NavBar(
                                currentRoute = topLevelBackStack.backStack.lastOrNull(),
                                onNavigate = { topLevelBackStack.add(it) },
                            )
                        },
                        navRail = {
                            NavRail(
                                currentRoute = topLevelBackStack.backStack.lastOrNull(),
                                onNavigate = { topLevelBackStack.add(it) },
                            )
                        },
                        sharedTransitionScope = this,
                    )

                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    NavDisplay(
                        backStack = topLevelBackStack.backStack,
                        sharedTransitionScope = this,
                        sceneDecoratorStrategies =
                            listOf(responsiveNavigationSceneDecoratorStrategy),
                        sceneStrategies = listOf(twoPaneSceneStrategy, listDetailSceneStrategy),
                        onBack = { topLevelBackStack.removeLast() },
                        entryProvider =
                            entryProvider {
                                entry<TaskList>(metadata = fadeTransitionMetadata()) {
                                    val viewModel = koinViewModel<TasksViewModel>()
                                    val state by viewModel.state.collectAsStateWithLifecycle()

                                    TasksPage(
                                        state = state,
                                        onAction = viewModel::onAction,
                                        isPlusUser = globalState.isUserSubscribed,
                                        onOpenPaywall = { topLevelBackStack.add(Paywall) },
                                    )
                                }

                                entry<Momentum>(metadata = fadeTransitionMetadata()) {
                                    MomentumPage(modifier = Modifier.background(colorScheme.background))
                                }

                                entry<Tools>(metadata = fadeTransitionMetadata()) {
                                    val toolsViewModel = koinViewModel<ToolsViewModel>()
                                    val toolsState by toolsViewModel.state.collectAsStateWithLifecycle()

                                    ToolsPage(
                                        state = toolsState,
                                        onAddActNow = toolsViewModel::addActNow,
                                        onAddPlanLater = toolsViewModel::addPlanLater,
                                        onAddRelease = toolsViewModel::addRelease,
                                        onRemoveActNow = toolsViewModel::removeActNow,
                                        onRemovePlanLater = toolsViewModel::removePlanLater,
                                        onRemoveRelease = toolsViewModel::removeRelease,
                                        onCompleteActNow = toolsViewModel::completeActNow,
                                        onRestoreCompleted = toolsViewModel::restoreCompleted,
                                        onSaveNextStep = toolsViewModel::saveNextStep,
                                        onSaveFocusGoal = toolsViewModel::saveFocusGoal,
                                        onSaveFocusStepOne = toolsViewModel::saveFocusStepOne,
                                        onSaveFocusStepTwo = toolsViewModel::saveFocusStepTwo,
                                        onSaveFocusStepThree = toolsViewModel::saveFocusStepThree,
                                        onSaveFocusNextNote = toolsViewModel::saveFocusNextNote,
                                        onSaveFocusEnergy = toolsViewModel::saveFocusEnergy,
                                        onSaveFocusDuration = toolsViewModel::saveFocusDuration,
                                        onSaveFocusTimer = toolsViewModel::saveFocusTimer,
                                        onOpenChargingFocus = onOpenChargingFocus,
                                        onUseLifeGuideSuggestion = toolsViewModel::saveFocusGoal,
                                        modifier = Modifier.background(colorScheme.background),
                                    )
                                }

                                habitsScreens(
                                    topLevelBackStack = topLevelBackStack,
                                    globalState = globalState,
                                    isExpanded = !windowSizeClass.isWidthCompact(),
                                )

                                entry<Paywall>(metadata = verticalTransitionMetadata()) {
                                    LaunchedEffect(Unit) { globalVM.trackPaywallOpened() }
                                    paywall(globalState.isUserSubscribed) {
                                        globalVM.updateSubscription()
                                        topLevelBackStack.removeLast()
                                    }
                                }

                                settingsScreens(
                                    topLevelBackStack = topLevelBackStack,
                                    globalState = globalState,
                                    onOpenChargingFocus = onOpenChargingFocus,
                                    onRequestNotificationPermission = onRequestNotificationPermission,
                                    assistantController = assistantController,
                                    authController = authController,
                                    authState = authState,
                                )
                            },
                    )
                }
            }
        }
    }
}

private fun EntryProviderScope<Routes>.habitsScreens(
    topLevelBackStack: TopLevelBackStack,
    globalState: MainAppState,
    isExpanded: Boolean,
) {
    entry<HabitsList>(metadata = ListDetailScene.listPane() + fadeTransitionMetadata()) {
        val viewModel = koinViewModel<HabitViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { viewModel.onAction(OnHabitsOpened) }

        HabitsList(
            state = state,
            onAction = viewModel::onAction,
            onNavigateToAnalytics = { topLevelBackStack.add(HabitAnalytics) },
            onNavigateToPaywall = { topLevelBackStack.add(Paywall) },
            onNavigateToOverallAnalytics = { topLevelBackStack.add(OverallAnalytics) },
            isUserSubscribed = globalState.isUserSubscribed,
            modifier = Modifier.background(colorScheme.background),
        )
    }

    entry<HabitAnalytics>(
        metadata =
            TwoPaneScene.twoPane() + ListDetailScene.detailPane() + horizontalTransitionMetadata()
    ) {
        val viewModel = koinViewModel<HabitViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        AnalyticsPage(
            state = state,
            onAction = viewModel::onAction,
            onNavigateBack = { topLevelBackStack.removeLast() },
            onNavigateToPaywall = { topLevelBackStack.add(Paywall) },
            onNavigateToCalendar = { topLevelBackStack.add(Calendar) },
            isUserSubscribed = globalState.isUserSubscribed,
            modifier = Modifier.background(colorScheme.background),
        )
    }

    entry<Calendar>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        val viewModel = koinViewModel<HabitViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        Calendar(
            state = state,
            onNavigateBack = { topLevelBackStack.removeLast() },
            onDateClick = { habit, date, value ->
                if (value != null) {
                    viewModel.onAction(HabitsAction.InsertMeasuredStatus(habit, date, value))
                } else {
                    viewModel.onAction(HabitsAction.InsertStatus(habit, date))
                }
            },
            modifier = Modifier.background(colorScheme.background),
        )
    }

    entry<OverallAnalytics>(
        metadata =
            TwoPaneScene.twoPane() +
                ListDetailScene.detailPane() +
                if (isExpanded) {
                    horizontalTransitionMetadata()
                } else {
                    verticalTransitionMetadata()
                }
    ) {
        val viewModel = koinViewModel<HabitViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { viewModel.onAction(OnOverallAnalyticsViewed) }

        OverallAnalytics(
            state = state,
            onAction = viewModel::onAction,
            onNavigateBack = { topLevelBackStack.removeLast() },
            onNavigateToPaywall = { topLevelBackStack.add(Paywall) },
            isUserSubscribed = globalState.isUserSubscribed,
            onNavigateToCalendarHeatMap = { topLevelBackStack.add(CalendarHeatMap) },
            modifier = Modifier.background(colorScheme.background),
        )
    }

    entry<CalendarHeatMap>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        val viewModel = koinViewModel<HabitViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        CalendarHeatMap(
            state = state,
            onNavigateBack = { topLevelBackStack.removeLast() },
            onChangeSelectedDay = {
                viewModel.onAction(HabitsAction.FetchCompletedHabitsForDate(it))
            },
            modifier = Modifier.background(colorScheme.background),
        )
    }
}

private fun EntryProviderScope<Routes>.settingsScreens(
    topLevelBackStack: TopLevelBackStack,
    globalState: MainAppState,
    authController: AuthController?,
    authState: AccountState,
    onOpenChargingFocus: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    assistantController: AssistantController?,
) {
    entry<SettingsHome>(metadata = TwoPaneScene.twoPane() + fadeTransitionMetadata()) {
        MorePage(
            state = authState,
            onNavigateToLogin = { topLevelBackStack.add(Login) },
            onNavigateToProfile = { topLevelBackStack.add(Profile) },
            onNavigateToSettings = { topLevelBackStack.add(AppSettings) },
            onNavigateToPrivacy = { topLevelBackStack.add(PrivacyPolicy) },
            onNavigateToTerms = { topLevelBackStack.add(TermsAndConditions) },
            onNavigateToAbout = { topLevelBackStack.add(About) },
            modifier = Modifier.background(colorScheme.background),
        )
    }

    entry<Login>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        AccountPage(
            state = authState,
            authController = authController,
            onNavigateBack = { topLevelBackStack.removeLast() },
            onContinueAsGuest = { topLevelBackStack.add(SettingsHome) },
            onAuthenticated = { topLevelBackStack.add(SettingsHome) },
            modifier = Modifier.background(colorScheme.background),
        )
    }

    entry<Profile>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        ProfilePage(
            state = authState,
            authController = authController,
            onNavigateToLogin = { topLevelBackStack.add(Login) },
            modifier = Modifier.background(colorScheme.background),
        )
    }

    entry<AppSettings>(metadata = TwoPaneScene.twoPane() + fadeTransitionMetadata()) {
        val viewModel = koinViewModel<SettingsViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { viewModel.onAction(OnSettingsOpened) }

        RootPage(
            modifier = Modifier.background(colorScheme.background),
            state = state,
            onAction = viewModel::onAction,
            onNavigateToLookAndFeel = { topLevelBackStack.add(LookAndFeel) },
            onNavigateToBackup = { topLevelBackStack.add(Backup) },
            onNavigateToPaywall = { topLevelBackStack.add(Paywall) },
            onNavigateToChangelog = { topLevelBackStack.add(Changelog) },
            onNavigateToAppInfo = { topLevelBackStack.add(About) },
            onNavigateToChargingFocus = onOpenChargingFocus,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onNavigateToLocalAssistant = {
                if (authState.isAuthenticated) topLevelBackStack.add(LocalAssistant)
                else topLevelBackStack.add(Login)
            },
        )
    }

    entry<LocalAssistant>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        LocalAssistantPage(
            onNavigateBack = { topLevelBackStack.removeLast() },
            modifier = Modifier.background(colorScheme.background),
            assistantController = assistantController,
        )
    }

    entry<LookAndFeel>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        val viewModel = koinViewModel<SettingsViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        LookAndFeelPage(
            state = state,
            onAction = viewModel::onAction,
            isUserSubscribed = globalState.isUserSubscribed,
            onNavigateToPaywall = { topLevelBackStack.add(Paywall) },
            onNavigateBack = { topLevelBackStack.removeLast() },
            modifier = Modifier.background(colorScheme.background),
        )
    }

    entry<Backup>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        val viewModel = koinViewModel<SettingsViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        BackupPage(
            modifier = Modifier.background(colorScheme.background),
            state = state,
            onAction = viewModel::onAction,
            onNavigateBack = { topLevelBackStack.removeLast() },
        )
    }

    entry<About>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        val viewModel = koinViewModel<SettingsViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { viewModel.onAction(OnAboutViewed) }

        About(
            modifier = Modifier.background(colorScheme.background),
            versionName = state.currentVersion ?: "1.0.00-Demo",
            onNavigateBack = { topLevelBackStack.removeLast() },
            onNavigateToPrivacy = { topLevelBackStack.add(PrivacyPolicy) },
            onNavigateToTerms = { topLevelBackStack.add(TermsAndConditions) },
        )
    }

    entry<PrivacyPolicy>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        LegalInfoPage(
            title = "Privacy Policy",
            onNavigateBack = { topLevelBackStack.removeLast() },
            sections = listOf(
                "Who operates the app" to "Nexus Life is developed by Kuldeep Kumar Yadav and provided under the project name Kuldeep Digital Services.",
                "Your information and Assistant" to "Tasks, habits, reminders, preferences, Momentum plans and Daily Reset notes are stored on your device. If you use Assistant, your question is sent to the Nexus Life online service, which uses Supabase, and Google Gemini prepares the reply. An email and password account is required for Assistant. A random app installation reference and daily question count are used to apply the free limit. Google may process submitted prompts under the terms of its Gemini service. If you export a backup, it is saved or shared only through the destination you choose. Do not submit passwords, payment details or highly sensitive personal information.",
                "Reminders, voice announcements and Charging Focus" to "Reminders are scheduled on your phone. Voice Announcements use the speech service already installed on your device and do not need microphone access. You can open Charging Focus from Tools. If you turn on its reminder and allow notifications, your phone can show a reminder when the charger is connected. Charging Focus keeps its own screen in front only when you choose to start it; it does not lock the whole phone, and you can leave using your phone screen-pinning controls.",
                "App usage information" to "The Google Play edition may collect app usage information, app version and subscription status to help improve the experience. The free and open-source edition does not send these analytics events. The analytics provider handles this information under its own privacy policy.",
                "Subscriptions and payments" to "If subscriptions become available, purchases are handled through Google Play and its payment partners. Nexus Life does not store your payment card or bank details.",
                "Information sharing" to "Nexus Life does not sell your personal information. Data may be processed by the service providers described above when you use the corresponding Play version features. Your phone's Android system and installed text-to-speech provider may also process information needed to provide their services. Charging Focus uses Android's voluntary screen pinning; the phone user can always exit it through Android controls.",
                "Your choices" to "You can disable reminders and voice announcements in Settings. You can choose the Google Play edition or the free and open-source edition. You can avoid sharing exported backup files. Uninstalling the app removes its locally stored app data unless your device has separately backed it up.",
                "Children and sensitive information" to "Nexus Life is a general productivity app and is not designed to collect sensitive personal information. Please do not enter passwords, financial account details or other highly sensitive information into task or habit descriptions.",
                "Changes and contact" to "This policy may be updated when app features or service providers change. For privacy questions, use the contact or issue options on the official project page: https://github.com/Kuldeep532/Grit."
            ),
        )
    }

    entry<TermsAndConditions>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        LegalInfoPage(
            title = "Terms & Conditions",
            onNavigateBack = { topLevelBackStack.removeLast() },
            sections = listOf(
                "Acceptance" to "By installing or using Nexus Life, you agree to these terms. If you do not agree, please stop using the app.",
                "Who provides Nexus Life" to "Nexus Life is developed by Kuldeep Kumar Yadav and provided under the project name Kuldeep Digital Services.",
                "Purpose of the app" to "Nexus Life provides tools for personal task planning, habit tracking, reminders, analytics and backup. You are responsible for the accuracy of the information you enter and for deciding how to use reminders and other features.",
                "Assistant access" to "Assistant requires an email and password account. You can continue using tasks, habits, Tools, reminders and other local features without signing in. Questions sent to Assistant are processed by our online service and Google Gemini.",
                "No professional advice" to "Nexus Life is a personal organisation tool. It does not provide medical, mental health, legal, financial or emergency services. Do not rely on it as a substitute for professional advice or urgent assistance.",
                "Your data and backups" to "You are responsible for keeping your device secure and maintaining copies of important exported backups. The app cannot guarantee that data will remain available after device loss, app removal, operating system changes or storage failure.",
                "Reminders and Charging Focus" to "Reminder delivery depends on your phone settings and notification permission. Your phone may delay reminders to save battery. Charging Focus can keep its own screen in front when you choose to start it, but it does not lock the whole phone and can be left using your phone controls. Voice announcements depend on the speech voices installed on your device. Delivery cannot be guaranteed in every circumstance.",
                "Open-source license" to "Nexus Life is based on Grit by Shubham Gorai and is distributed under the GNU General Public License version 3. The applicable open-source license governs your rights to use, study, modify and redistribute the covered software. License notices and source credits must be preserved.",
                "Subscriptions" to "Where a paid subscription is offered, its price, renewal, cancellation and refund terms are presented by Google Play at the time of purchase. Google Play and the applicable payment providers process the transaction.",
                "Acceptable use" to "Do not use the app to violate laws, infringe another person's rights, interfere with the app or attempt to misuse its services.",
                "Availability and changes" to "Features may be changed, suspended or discontinued. The app is provided on an as-available basis, to the extent permitted by applicable law. Nothing in these terms excludes rights that cannot legally be excluded.",
                "Contact" to "For questions about these terms, use the contact or issue options on the official project page: https://github.com/Kuldeep532/Grit."
            ),
        )
    }

    entry<Changelog>(metadata = TwoPaneScene.twoPane() + horizontalTransitionMetadata()) {
        val viewModel = koinViewModel<SettingsViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { viewModel.onAction(OnChangelogViewed) }

        Changelog(
            modifier = Modifier.background(colorScheme.background),
            changelog = state.changelog,
            onNavigateBack = { topLevelBackStack.removeLast() },
        )
    }
}
