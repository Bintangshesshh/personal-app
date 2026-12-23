package com.personallife.app.core.designsystem

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.personallife.app.R

@Composable
fun ProfileAvatar(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.v3_avatar), "Avatar", modifier.size(50.dp)
        .clip(CircleShape).border(2.dp, Color.White, CircleShape))
}

@Composable
fun V3Glyph(id: Int, description: String? = null, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    Icon(painterResource(id), description, modifier.size(Spacing.iconSmall), tint = color)
}

@Composable
fun SearchPill(query: String, placeholder: String, tag: String, clear: String, modifier: Modifier, change: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier, shape = CircleShape, color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = .5f))) {
        BasicTextField(query, change, Modifier.heightIn(min = Spacing.action).testTag(tag), singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary), decorationBox = { inner ->
                Row(Modifier.padding(horizontal = Spacing.gap), verticalAlignment = Alignment.CenterVertically) {
                    SymbolIcon(Symbol.SEARCH, tint = colors.onSurfaceVariant)
                    Spacer(Modifier.width(Spacing.unit))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        inner()
                    }
                    if (query.isNotEmpty()) IconButton({ change("") }, Modifier.testTag(clear)) {
                        SymbolIcon(Symbol.CANCEL, description = "Bersihkan pencarian")
                    }
                }
            })
    }
}
