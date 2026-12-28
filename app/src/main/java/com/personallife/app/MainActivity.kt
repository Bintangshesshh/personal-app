package com.personallife.app

import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
        const val ACTION_QUICK_NOTE = "com.personallife.app.QUICK_NOTE"
        const val ACTION_QUICK_TASK = "com.personallife.app.QUICK_TASK"
    }

    private var captureRequest by mutableStateOf<String?>(null)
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
        captureRequest = captureAction(intent)
        enableEdgeToEdge()
        lifecycleScope.launch(Dispatchers.IO) { publishCaptureShortcuts() }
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
                LifeTheme(dark, materialMode = state.material) { LifeNavigation(tasks, pillars, home, openSteps, ::consumeOpenSteps, launcher, homeRequest,
                    onHomeShown = { homeRequest = 0 }, captureRequest = captureRequest, onCaptureOpened = ::consumeCapture) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureRequest = captureAction(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            launcher = true
            openSteps = false
            homeRequest++
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_STEPS, false)) openSteps = true
    }

    private fun captureAction(intent: Intent?): String? =
        intent?.action?.takeIf { it == ACTION_QUICK_NOTE || it == ACTION_QUICK_TASK }

    private fun consumeCapture() {
        captureRequest = null
        intent?.action = Intent.ACTION_MAIN
    }

    private fun publishCaptureShortcuts() {
        val manager = getSystemService(ShortcutManager::class.java) ?: return
        fun shortcut(id: String, label: String, action: String, icon: Int) =
            ShortcutInfo.Builder(this, id)
                .setShortLabel(label)
                .setIcon(Icon.createWithResource(this, icon))
                .setIntent(Intent(this, MainActivity::class.java).setAction(action))
                .build()
        runCatching {
            manager.addDynamicShortcuts(listOf(
                shortcut("quick_note", "Catatan cepat", ACTION_QUICK_NOTE, R.drawable.tab_jurnal_on),
                shortcut("quick_task", "Tambah tugas", ACTION_QUICK_TASK, R.drawable.tab_task_on),
            ))
        }
    }

    private fun consumeOpenSteps() {
        openSteps = false
        intent?.removeExtra(EXTRA_OPEN_STEPS)
    }
}
