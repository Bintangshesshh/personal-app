package com.personallife.app.core.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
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

private fun AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.direction(back: Boolean): AnimatedContentTransitionScope.SlideDirection {
    val from = Tab.entries.indexOfFirst { it.route == initialState.destination.route }
    val to = Tab.entries.indexOfFirst { it.route == targetState.destination.route }
    val reverse = if (from >= 0 && to >= 0) to < from else back
    return if (reverse) AnimatedContentTransitionScope.SlideDirection.Right else AnimatedContentTransitionScope.SlideDirection.Left
}

private fun androidx.navigation.NavGraphBuilder.tabScreen(tab: Tab, content: @Composable () -> Unit) {
    composable(tab.route) {
        LifeTheme(darkMode = lifeDarkMode, tab = tab,
            materialMode = com.personallife.app.core.designsystem.lifeMaterialMode, content = content)
    }
}

@Composable
fun LifeNavigation(
    tasks: TaskViewModel,
    pillars: PillarViewModel,
    home: HomeViewModel,
    openSteps: Boolean = false,
    onStepsOpened: () -> Unit = {},
    launcher: Boolean = false,
    homeRequest: Int = 0,
    onHomeShown: () -> Unit = {},
    captureRequest: String? = null,
    onCaptureOpened: () -> Unit = {},
) {
    val state by tasks.state.collectAsStateWithLifecycle()
    var launchPlan by rememberSaveable { mutableStateOf(false) }
    var readingOpen by rememberSaveable { mutableStateOf(false) }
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
    fun startPillar(pillar: Pillar) {
        if (pillar == Pillar.OLAHRAGA) {
            requestedFitness = Section.WORKOUT
            select(Tab.FITNESS)
        } else nav.navigate("${Destination.FOCUS.path}?pillar=${pillar.name}") { launchSingleTop = true }
    }
    val error by pillars.error.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(error) {
        error?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
            pillars.error.value = null
        }
    }
    LaunchedEffect(captureRequest, route) {
        if (captureRequest != null && route != null) {
            when (captureRequest) {
                com.personallife.app.MainActivity.ACTION_QUICK_NOTE -> open(Destination.NOTE, 0)
                com.personallife.app.MainActivity.ACTION_QUICK_TASK -> if (state.editor == null) tasks.onEvent(TaskEvent.Edit(null))
            }
            onCaptureOpened()
        }
    }
    LaunchedEffect(openSteps) {
        if (openSteps) {
            requestedFitness = Section.ACTIVITY
            select(Tab.FITNESS)
            onStepsOpened()
        }
    }
    com.personallife.app.core.designsystem.FeedbackHost {
    LifeTheme(darkMode = lifeDarkMode, tab = selected,
        materialMode = com.personallife.app.core.designsystem.lifeMaterialMode) {
        androidx.activity.compose.BackHandler(launcher && route == Tab.HOME.route) { }
        LaunchedEffect(homeRequest) {
            if (homeRequest > 0) {
                if (route != Tab.HOME.route) nav.popBackStack(Tab.HOME.route, false)
                onHomeShown()
            }
        }
        state.editor?.let { TaskEditor(it, state, tasks::onEvent) }
        val layer = rememberGraphicsLayer()
        val glass = route == selected.route && android.os.Build.VERSION.SDK_INT >= 31 &&
            androidx.compose.ui.platform.LocalView.current.isHardwareAccelerated &&
            com.personallife.app.core.designsystem.lifeMaterialMode == com.personallife.app.core.data.you.MaterialMode.CLEAR
        Scaffold(bottomBar = {
            if (route == selected.route) AppBottomBar(selected, backdrop = if (glass) layer else null) { select(it) }
        }) { insets ->
            NavHost(
                nav, startDestination = Tab.HOME.route,
                enterTransition = {
                    fadeIn(tween(180)) + slideIntoContainer(
                        direction(false),
                        tween(220, easing = FastOutSlowInEasing),
                    ) { it / 12 }
                },
                exitTransition = {
                    fadeOut(tween(150)) + slideOutOfContainer(
                        direction(false),
                        tween(190, easing = FastOutSlowInEasing),
                    ) { it / 12 }
                },
                popEnterTransition = {
                    fadeIn(tween(180)) + slideIntoContainer(
                        direction(true),
                        tween(220, easing = FastOutSlowInEasing),
                    ) { it / 12 }
                },
                popExitTransition = {
                    fadeOut(tween(150)) + slideOutOfContainer(
                        direction(true),
                        tween(190, easing = FastOutSlowInEasing),
                    ) { it / 12 }
                },
                modifier = Modifier.padding(insets).consumeWindowInsets(insets).then(if (!glass) Modifier else
                    Modifier.drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    }),
            ) {
                tabScreen(Tab.HOME) {
                    if (readingOpen) com.personallife.app.feature.journal.ReadingSheet(pillars, "log",
                        { readingOpen = false }, { readingOpen = false; startPillar(Pillar.BACA) })
                    HomeScreen(state, tasks::onEvent, { open(Destination.FOCUS, it.id) }, onPillar = { pillar ->
                        if (pillar == Pillar.BACA) readingOpen = true else startPillar(pillar)
                    }, read = { startPillar(Pillar.BACA) }, pillarModel = pillars, homeModel = home, openBank = { open(Destination.BANK_INSIGHT) },
                        openProfile = { open(Destination.PROFILE_PHOTO) }, quickNote = { open(Destination.NOTE, 0) }) {
                        tasks.onEvent(TaskEvent.Filter(null, null))
                        tasks.onEvent(TaskEvent.Search(""))
                        tasks.onEvent(TaskEvent.Group(TaskGroup.TODAY))
                        select(Tab.TASK)
                    }
                }
                tabScreen(Tab.JOURNAL) { JournalScreen(pillars, { startPillar(Pillar.BACA) }) { open(Destination.NOTE, it) } }
                tabScreen(Tab.TASK) { TaskScreen(state, tasks::onEvent, pillars, { pillar ->
                    launchPlan = pillar == Pillar.OLAHRAGA
                    startPillar(pillar)
                }) { open(Destination.FOCUS, it.id) } }
                tabScreen(Tab.FITNESS) { FitnessScreen(::open, requestedFitness, pillars, launchPlan, { launchPlan = false }) { requestedFitness = null } }
                tabScreen(Tab.YOU) { YouScreen(pillars, ::open, { startPillar(Pillar.BACA) }) }
                composable(Destination.NOTE.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType
                    defaultValue = 0L
                })) { entry ->
                    EditorScreen(
                        pillars = pillars,
                        showTask = { taskId -> state.tasks.find { it.id == taskId }?.let { tasks.onEvent(TaskEvent.Edit(it)) } },
                        id = entry.arguments?.getLong("id") ?: 0L,
                        back = { nav.popBackStack() },
                    )
                }
                composable(Destination.FOCUS.pattern, arguments = listOf(
                    navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("pillar") { type = NavType.StringType; defaultValue = Pillar.AKADEMIK.name },
                )) {
                    FocusScreen(back = { nav.popBackStack() }, pillars = pillars)
                }
                composable(Destination.BANK_INSIGHT.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { BankInsightScreen(home) { nav.popBackStack() } }
                composable(Destination.APPS.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { AppsScreen(hiltViewModel<YouViewModel>(), pillars, { nav.popBackStack() }) }
                composable(Destination.CHAT.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { ChatScreen(hiltViewModel<YouViewModel>(), { nav.popBackStack() }) }
                composable(Destination.SETTINGS.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { SettingsScreen(hiltViewModel<YouViewModel>(), { nav.popBackStack() }, { open(Destination.PROFILE_EDIT) }, { open(Destination.BACKUP) }) }
                composable(Destination.PROFILE_PHOTO.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { com.personallife.app.feature.you.ProfilePhotoPage(hiltViewModel<YouViewModel>()) { nav.popBackStack() } }
                composable(Destination.PROFILE_EDIT.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { com.personallife.app.feature.you.EditProfilePage(hiltViewModel<YouViewModel>()) { nav.popBackStack() } }
                composable(Destination.BACKUP.pattern, arguments = listOf(navArgument("id") {
                    type = NavType.LongType; defaultValue = 0L
                })) { BackupScreen(hiltViewModel<YouViewModel>(), { nav.popBackStack() }) }
                Destination.entries.filterNot { it in listOf(Destination.NOTE, Destination.FOCUS, Destination.BANK_INSIGHT, Destination.APPS, Destination.CHAT, Destination.SETTINGS, Destination.PROFILE_PHOTO, Destination.PROFILE_EDIT, Destination.BACKUP) }.forEach { page ->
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
}
