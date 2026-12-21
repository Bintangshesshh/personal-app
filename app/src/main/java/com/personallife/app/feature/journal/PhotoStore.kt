package com.personallife.app.feature.journal

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.InputStream
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PhotoStore internal constructor(
    private val root: File,
    private val open: (String) -> InputStream,
    private val isImage: (File) -> Boolean,
) {
    @Inject constructor(@ApplicationContext context: Context) : this(
        context.filesDir,
        { value ->
            val uri = Uri.parse(value)
            require(uri.scheme == "content")
            requireNotNull(context.contentResolver.openInputStream(uri))
        },
        { file ->
            decode(file)?.let {
                it.recycle()
                true
            } ?: false
        },
    )

    private fun resolve(path: String): File {
        require(path.matches(Regex("journal/[a-f0-9-]{36}\\.img")))
        return File(root, path)
    }

    suspend fun copy(uri: String): String = withContext(Dispatchers.IO) {
        val path = "journal/${UUID.randomUUID()}.img"
        val file = resolve(path)
        file.parentFile?.mkdirs()
        check(file.createNewFile())
        var accepted = false
        try {
            open(uri).use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= 32L * 1024 * 1024)
                        output.write(buffer, 0, count)
                    }
                }
            }
            require(isImage(file))
            accepted = true
            path
        } finally {
            if (!accepted) file.delete()
        }
    }

    suspend fun remove(path: String) = withContext(Dispatchers.IO) {
        val file = resolve(path)
        if (file.exists() && !file.delete()) {
            android.util.Log.w("PhotoStore", "Gagal membersihkan berkas foto lokal")
        }
    }

    suspend fun preview(path: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = runCatching { resolve(path) }.getOrNull() ?: return@withContext null
        decode(file)
    }

    private companion object {
        fun decode(file: File): Bitmap? {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, options)
            if (options.outWidth <= 0 || options.outHeight <= 0 ||
                options.outMimeType !in setOf("image/png", "image/jpeg", "image/webp")
            ) return null
            val largest = maxOf(options.outWidth, options.outHeight)
            options.inSampleSize = 1
            while (largest / options.inSampleSize > 1024) {
                options.inSampleSize *= 2
            }
            options.inJustDecodeBounds = false
            return BitmapFactory.decodeFile(file.path, options)
        }
    }
}
