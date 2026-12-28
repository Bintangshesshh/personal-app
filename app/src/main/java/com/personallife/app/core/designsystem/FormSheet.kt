@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.personallife.app.core.designsystem

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.Alignment
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FormSheet(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    FormSheet(title, close, null, body)
}

@Composable
fun FormSheet(title: String, close: () -> Unit, state: androidx.compose.material3.SheetState?, body: @Composable ColumnScope.() -> Unit) {
    LifeSheet(close, state) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.margin).padding(bottom = Spacing.unit).semantics { testTagsAsResourceId = true },
            verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            Row(Modifier.fillMaxWidth().heightIn(min = Spacing.action), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                SheetClose(close)
            }
            body()
        }
    }
}

@Composable
fun NumberInput(label: String, tag: String, value: String, digits: Int = 5, hint: String = "", change: (String) -> Unit) {
    FormInput(label, tag, value, hint, numeric = true) { change(it.filter(Char::isDigit).take(digits)) }
}

@Composable
fun FormInput(
    label: String, tag: String, value: String, hint: String, numeric: Boolean = false,
    multiline: Boolean = false, change: (String) -> Unit,
) {
    val palette = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraSmall
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceVariant)
        BasicTextField(
            value, change,
            Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = label }
                .onFocusChanged { focused = it.isFocused },
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.onSurface),
            singleLine = !multiline, cursorBrush = SolidColor(palette.primary),
            keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text),
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = Spacing.action)
                    .background(palette.surface, shape)
                    .border(if (focused) 2.dp else 1.dp, if (focused) palette.primary else palette.outlineVariant, shape)
                    .padding(Spacing.gap), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant)
                    field()
                }
            },
        )
    }
}
