package com.personallife.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
    companion object {
        const val EXTRA_OPEN_STEPS = "open_steps"
    }

    private var launcher by mutableStateOf(false)
    private var homeRequest by mutableStateOf(0)
    private var openSteps by mutableStateOf(false)
    private val viewModel by viewModels<AppViewModel>()
    private val tasks by viewModels<TaskViewModel>()
    private val pillars by viewModels<PillarViewModel>()
    private val home by viewModels<HomeViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launcher = intent?.hasCategory(Intent.CATEGORY_HOME) == true
        openSteps = intent?.getBooleanExtra(EXTRA_OPEN_STEPS, false) == true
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
                LifeTheme(dark, materialMode = state.material) { LifeNavigation(tasks, pillars, home, openSteps, ::consumeOpenSteps, launcher, homeRequest) { homeRequest = 0 } }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            launcher = true
            openSteps = false
            homeRequest++
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_STEPS, false)) openSteps = true
    }

    private fun consumeOpenSteps() {
        openSteps = false
        intent?.removeExtra(EXTRA_OPEN_STEPS)
    }
}
