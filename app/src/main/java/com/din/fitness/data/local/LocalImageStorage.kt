package com.din.fitness.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * 将 Android Photo Picker 返回的临时内容 Uri 拷贝到应用私有目录，确保重启 App 后头像和社区配图永不失效
 */
object LocalImageStorage {
    suspend fun persistImage(context: Context, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val imagesDir = File(context.filesDir, "images").apply {
                if (!exists()) mkdirs()
            }
            val destFile = File(imagesDir, "din_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            Uri.fromFile(destFile).toString()
        } catch (_: Exception) {
            null
        }
    }
}
