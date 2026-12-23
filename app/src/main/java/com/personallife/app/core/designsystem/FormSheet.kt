package com.personallife.app.core.designsystem

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId

@Composable
fun FormSheet(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    LifeSheet(close) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(Spacing.margin).semantics { testTagsAsResourceId = true },
            verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            body()
        }
    }
}

@Composable
fun NumberInput(label: String, tag: String, value: String, digits: Int = 5, change: (String) -> Unit) {
    OutlinedTextField(value, { change(it.filter(Char::isDigit).take(digits)) },
        Modifier.fillMaxWidth().testTag(tag), singleLine = true, label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}
