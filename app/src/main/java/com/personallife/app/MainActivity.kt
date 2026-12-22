package com.personallife.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.ui.AppViewModel
import com.personallife.app.feature.task.TaskViewModel
import com.personallife.app.feature.focus.PillarViewModel
import com.personallife.app.feature.home.HomeViewModel
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.personallife.app.core.designsystem.LifeTheme
import com.personallife.app.core.ui.LifeNavigation
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<AppViewModel>()
    private val tasks by viewModels<TaskViewModel>()
    private val pillars by viewModels<PillarViewModel>()
    private val home by viewModels<HomeViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Box(Modifier.semantics { testTagsAsResourceId = true }) {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val dark = state.theme.isDark(isSystemInDarkTheme())
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
                LifeTheme(dark) { LifeNavigation(tasks, pillars, home) }
            }
        }
    }
}
