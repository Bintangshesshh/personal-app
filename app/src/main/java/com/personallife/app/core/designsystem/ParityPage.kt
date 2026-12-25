package com.personallife.app.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun ParityBack(back: () -> Unit, label: String = "You", legacy: String? = null) {
    Box(if (legacy != null) Modifier.testTag(legacy) else Modifier) {
        TextButton(back, Modifier.testTag("nav_back"), colors = ButtonDefaults.textButtonColors(
            containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface)) {
            SymbolIcon(Symbol.CHEVRON_LEFT, size = 18.dp)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun ParityPage(title: String, back: () -> Unit, tag: String, action: @Composable RowScope.() -> Unit = {}, legacyBack: String = "you_back",
               content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().testTag(tag).padding(horizontal = Spacing.margin).padding(top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ParityBack(back, legacy = legacyBack)
            Spacer(Modifier.weight(1f))
            action()
        }
        Text(title, style = MaterialTheme.typography.headlineLarge)
        content()
    }
}

@Composable
fun SheetClose(close: () -> Unit, legacy: String = "form_close") {
    Box(Modifier.testTag(legacy)) {
        RoundIconButton(Symbol.CLOSE, "Tutup", "sheet_close", onClick = close)
    }
}
