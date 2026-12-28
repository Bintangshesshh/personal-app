package com.personallife.app.core.designsystem

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import android.graphics.BitmapFactory
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.net.Uri
import com.personallife.app.R

@Composable
fun ProfileAvatar(modifier: Modifier = Modifier, photoUri: String? = null, name: String, size: Dp = 50.dp) {
    val context = LocalContext.current.applicationContext
    val pixels = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx() }.coerceAtLeast(1)
    val bitmap = produceState<android.graphics.Bitmap?>(null, photoUri, pixels) {
        value = null
        value = photoUri?.let { uri ->
            withContext(Dispatchers.IO) {
                runCatching {
                    val source = Uri.parse(uri)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    val options = BitmapFactory.Options().apply {
                        var sample = 1
                        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > pixels * 2) sample *= 2
                        inSampleSize = sample
                    }
                    context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
                }.getOrNull()
            }
        }
    }.value
    val imageModifier = modifier.size(size).clip(CircleShape).border(2.dp, Color.White, CircleShape)
    if (bitmap == null) Initials(name, imageModifier)
    else Image(bitmap.asImageBitmap(), "Foto profil", imageModifier, contentScale = ContentScale.Crop)
}

@Composable
fun ProfilePhoto(photoUri: String?, modifier: Modifier = Modifier, name: String) {
    val context = LocalContext.current.applicationContext
    val bitmap = produceState<android.graphics.Bitmap?>(null, photoUri) {
        value = photoUri?.let { uri ->
            withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(Uri.parse(uri))?.use(BitmapFactory::decodeStream) }.getOrNull()
            }
        }
    }.value
    if (bitmap == null) Initials(name, modifier)
    else Image(bitmap.asImageBitmap(), "Foto profil", modifier, contentScale = ContentScale.Fit)
}

@Composable
fun V3Glyph(id: Int, description: String? = null, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    Icon(painterResource(id), description, modifier.size(Spacing.iconSmall).offset(y = (-1).dp), tint = color)
}

@Composable
fun SearchPill(query: String, placeholder: String, tag: String, clear: String, modifier: Modifier, change: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier, shape = MaterialTheme.shapes.extraSmall, color = colors.surface,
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

@Composable
private fun Initials(name: String, modifier: Modifier) {
    androidx.compose.material3.Surface(modifier, color = lifePalette.action, contentColor = lifePalette.onAction) {
        androidx.compose.foundation.layout.Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
            androidx.compose.material3.Text(name.trim().split(' ').filter { it.isNotEmpty() }.take(2)
                .joinToString("") { it.take(1).uppercase() }, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
        }
    }
}
