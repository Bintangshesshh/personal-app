package com.personallife.app.core.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.personallife.app.core.designsystem.AppBottomBar
import com.personallife.app.core.designsystem.LifeTheme
import com.personallife.app.core.designsystem.lifeDarkMode
import com.personallife.app.feature.fitness.FitnessScreen
import com.personallife.app.feature.fitness.Section
import com.personallife.app.feature.focus.FocusScreen
import com.personallife.app.feature.focus.PillarViewModel
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.feature.home.HomeScreen
import com.personallife.app.feature.home.HomeViewModel
import com.personallife.app.feature.home.BankInsightScreen
import com.personallife.app.feature.journal.EditorScreen
import com.personallife.app.feature.journal.JournalScreen
import com.personallife.app.feature.task.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.feature.you.YouScreen
import com.personallife.app.feature.you.YouViewModel
import com.personallife.app.feature.you.AppsScreen
import com.personallife.app.feature.you.ChatScreen
import com.personallife.app.feature.you.SettingsScreen
import com.personallife.app.feature.you.BackupScreen

@Composable
fun LifeNavigation(
    tasks: TaskViewModel,
    pillars: PillarViewModel,
    home: HomeViewModel,
    openSteps: Boolean = false,
    onStepsOpened: () -> Unit = {},
) {
    val state by tasks.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val current by nav.currentBackStackEntryAsState()
    val route = current?.destination?.route
    val selected = Tab.entries.find { it.route == route?.substringBefore('/') } ?: Tab.HOME
    var requestedFitness by rememberSaveable { mutableStateOf<Section?>(null) }
    fun open(page: Destination, id: Long? = null) = nav.navigate(page.route(id)) { launchSingleTop = true }
    fun select(tab: Tab) {
        if (tab == selected && route != tab.route) {
            nav.popBackStack(tab.route, false)
        } else if (tab != selected) nav.navigate(tab.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            restoreState = true
            launchSingleTop = true
        }
    }
    LaunchedEffect(openSteps) {
        if (openSteps) {
            requestedFitness = Section.ACTIVITY
            select(Tab.FITNESS)
            onStepsOpened()
        }
    }
    LifeTheme(darkMode = lifeDarkMode, tab = selected) {
        state.editor?.let { TaskEditor(it, state, tasks::onEvent) }
        Scaffold(bottomBar = {
            if (route == selected.route) AppBottomBar(selected) { select(it) }
        }) { insets ->
            NavHost(
                nav, startDestination = Tab.HOME.route,
                modifier = Modifier.padding(insets).consumeWindowInsets(insets),
            ) {
                composable(Tab.HOME.route) {
                    HomeScreen(state, tasks::onEvent, { open(Destination.FOCUS, it.id) }, onPillar = { pillar ->
                        if (pillar == Pillar.OLAHRAGA) {
                            requestedFitness = Section.WORKOUT
                            select(Tab.FITNESS)
                        } else {
                            nav.navigate("${Destination.FOCUS.path}?pillar=${pillar.name}") { launchSingleTop = true }
                        }
                    }, pillarModel = pillars, homeModel = home, openBank = { open(Destination.BANK_INSIGHT) }, openYou = { select(Tab.YOU) }) {
                        tasks.onEvent(TaskEvent.Filter(null, null))
                        tasks.onEvent(TaskEvent.Search(""))
                        tasks.onEvent(TaskEvent.Group(TaskGroup.TODAY))
                        select(Tab.TASK)
                    }
                }
                composable(Tab.JOURNAL.route) { JournalScreen { open(Destination.NOTE, it) } }
                composable(Tab.TASK.route) { TaskScreen(state, tasks::onEvent) { open(Destination.FOCUS, it.id) } }
                composable(Tab.FITNESS.route) { FitnessScreen(::open, requestedFitness, pillars) { requestedFitness = null } }
                composable(Tab.YOU.route) { YouScreen(::open) }
                composable(Destination.NOTE.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType
                    defaultValue = 0L
                })) { entry ->
                    EditorScreen(
                        id = entry.arguments?.getLong("id") ?: 0L,
                        back = { nav.popBackStack() },
                    )
                }
                composable(Destination.FOCUS.pattern, arguments = listOf(
                    navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("pillar") { type = NavType.StringType; defaultValue = Pillar.AKADEMIK.name },
                )) {
                    FocusScreen(back = { nav.popBackStack() })
                }
                composable(Destination.BANK_INSIGHT.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { BankInsightScreen(home) { nav.popBackStack() } }
                composable(Destination.APPS.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { AppsScreen(hiltViewModel<YouViewModel>(), { nav.popBackStack() }) }
                composable(Destination.CHAT.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { ChatScreen(hiltViewModel<YouViewModel>(), { nav.popBackStack() }) }
                composable(Destination.SETTINGS.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { SettingsScreen(hiltViewModel<YouViewModel>(), { nav.popBackStack() }, { open(Destination.BACKUP) }) }
                composable(Destination.PROFILE.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { SettingsScreen(hiltViewModel<YouViewModel>(), { nav.popBackStack() }, { open(Destination.BACKUP) }) }
                composable(Destination.BACKUP.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { BackupScreen(hiltViewModel<YouViewModel>(), { nav.popBackStack() }) }
                Destination.entries.filterNot { it in listOf(Destination.NOTE, Destination.FOCUS, Destination.BANK_INSIGHT, Destination.APPS, Destination.CHAT, Destination.SETTINGS, Destination.PROFILE, Destination.BACKUP) }.forEach { page ->
                    composable(page.pattern, arguments = listOf(navArgument("id") {
                        type = NavType.LongType
                        defaultValue = 0L
                    })) {
                        Placeholder(page, { open(it) }) { nav.popBackStack() }
                    }
                }
            }
        }
    }
}
