package com.personallife.app.core.designsystem

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import com.personallife.app.R

private val LocalPlay = staticCompositionLocalOf<(Boolean) -> Unit> { {} }
private fun Context.preferences() = getSharedPreferences("feedback", Context.MODE_PRIVATE)

@Composable
fun FeedbackHost(content: @Composable () -> Unit) {
    val app = LocalContext.current.applicationContext
    val prefs = remember { app.preferences() }
    val audio = remember { app.getSystemService(AudioManager::class.java) }
    var play by remember { mutableStateOf<(Boolean) -> Unit>({}) }
    DisposableEffect(app) {
        val pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        ).build()
        val tick = pool.load(app, R.raw.task_tick, 1)
        val finish = pool.load(app, R.raw.focus_end, 1)
        play = { timer ->
            if (prefs.getBoolean("sounds", true) && audio?.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                pool.play(if (timer) finish else tick, 1f, 1f, 1, 0, 1f)
            }
        }
        onDispose { pool.release() }
    }
    CompositionLocalProvider(LocalPlay provides play, content = content)
}

@Composable
fun completionFeedback(): (Boolean) -> Unit {
    val view = LocalView.current
    val play = LocalPlay.current
    return { timer ->
        if (timer) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        play(timer)
    }
}

@Composable
fun SoundSetting() {
    val prefs = LocalContext.current.preferences()
    var enabled by remember { mutableStateOf(prefs.getBoolean("sounds", true)) }
    Row(Modifier.fillMaxWidth().toggleable(enabled, role = Role.Switch) {
        enabled = it
        prefs.edit().putBoolean("sounds", it).apply()
    }.padding(Spacing.gap), verticalAlignment = Alignment.CenterVertically) {
        Text("Bunyi tugas dan timer selesai", Modifier.weight(1f))
        Switch(enabled, onCheckedChange = null)
    }
}
