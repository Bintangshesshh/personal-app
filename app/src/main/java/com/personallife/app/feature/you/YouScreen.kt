package com.personallife.app.feature.you

import android.content.Intent
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.personallife.app.core.designsystem.LargeTitleScaffold
import com.personallife.app.core.ui.Destination
import com.personallife.app.core.ui.DestinationLink
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags

@Composable
fun YouScreen(open: (Destination) -> Unit) {
    val context = LocalContext.current
    val probe = Intent().setClassName(context, "com.personallife.app.probe.ProbeActivity")
    LargeTitleScaffold(Tab.YOU.label, TestTags.screen(Tab.YOU)) {
        listOf(Destination.BANK_INSIGHT, Destination.CHAT, Destination.APPS, Destination.SETTINGS).forEach { DestinationLink(it, open) }
        if (probe.resolveActivityInfo(context.packageManager, 0) != null) {
            TextButton({ context.startActivity(probe) }, Modifier.testTag(TestTags.PROBE)) { Text("Uji Xiaomi") }
        }
    }
}
