package com.personallife.app.core.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.personallife.app.core.designsystem.AppBottomBar
import com.personallife.app.feature.fitness.FitnessScreen
import com.personallife.app.feature.home.HomeScreen
import com.personallife.app.feature.journal.JournalScreen
import com.personallife.app.feature.task.TaskScreen
import com.personallife.app.feature.you.YouScreen

@Composable
fun LifeNavigation() {
    val nav = rememberNavController()
    val current by nav.currentBackStackEntryAsState()
    val selected = Tab.entries.find { it.route == current?.destination?.route } ?: Tab.HOME
    Scaffold(
        bottomBar = {
            AppBottomBar(selected) { tab ->
                if (tab != selected) nav.navigate(tab.route) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    restoreState = true
                    launchSingleTop = true
                }
            }
        },
    ) { insets ->
        NavHost(
            nav, startDestination = Tab.HOME.route,
            modifier = Modifier.padding(insets).consumeWindowInsets(insets),
        ) {
            composable(Tab.HOME.route) { HomeScreen() }
            composable(Tab.JOURNAL.route) { JournalScreen() }
            composable(Tab.TASK.route) { TaskScreen() }
            composable(Tab.FITNESS.route) { FitnessScreen() }
            composable(Tab.YOU.route) { YouScreen() }
        }
    }
}
