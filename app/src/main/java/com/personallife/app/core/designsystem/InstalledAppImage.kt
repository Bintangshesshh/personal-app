package com.personallife.app.core.designsystem

import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class IconKey(val packageName: String, val updatedAt: Long, val pixels: Int)
private val icons = LruCache<IconKey, ImageBitmap>(96)

@Composable
fun installedAppImage(packageName: String): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val pixels = with(LocalDensity.current) { 52.dp.roundToPx() }.coerceIn(48, 256)
    return produceState<ImageBitmap?>(null, packageName, pixels) {
        value = null
        value = withContext(Dispatchers.IO) {
            runCatching {
                val manager = context.packageManager
                val key = IconKey(packageName, manager.getPackageInfo(packageName, 0).lastUpdateTime, pixels)
                icons.get(key) ?: manager.getApplicationIcon(packageName)
                    .toBitmap(pixels, pixels).asImageBitmap().also { icons.put(key, it) }
            }.getOrNull()
        }
    }.value
}
