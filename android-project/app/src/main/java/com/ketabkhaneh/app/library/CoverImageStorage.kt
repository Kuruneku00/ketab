package com.ketabkhaneh.app.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Manages book cover images and profile avatars inside private internal storage.
 * Uses Android Photo Picker URIs without requesting broad external storage permissions.
 */
class CoverImageStorage(private val context: Context) {

    private val coversDir: File
        get() = File(context.filesDir, "covers").apply { if (!exists()) mkdirs() }

    private val avatarsDir: File
        get() = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }

    suspend fun saveCompressedCover(sourceUri: Uri, quality: Int = 85): String? =
        saveCompressedImageToDir(sourceUri, coversDir, "cover_", maxDimension = 1024, quality = quality)

    suspend fun saveProfileAvatar(sourceUri: Uri, quality: Int = 85): String? =
        saveCompressedImageToDir(sourceUri, avatarsDir, "avatar_", maxDimension = 640, quality = quality)

    private suspend fun saveCompressedImageToDir(
        sourceUri: Uri,
        dir: File,
        prefix: String,
        maxDimension: Int,
        quality: Int
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(sourceUri) ?: return@withContext null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val scaled = scaleDownIfNeeded(original, maxDimension = maxDimension)
            val file = File(dir, "$prefix${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(50, 95), out)
            }
            if (scaled !== original) scaled.recycle()
            original.recycle()
            file.absolutePath
        }.getOrNull()
    }

    suspend fun deleteCover(path: String?) = deleteFile(path)

    suspend fun deleteAvatar(path: String?) = deleteFile(path)

    private suspend fun deleteFile(path: String?) = withContext(Dispatchers.IO) {
        if (!path.isNullOrBlank()) {
            runCatching { File(path).takeIf { it.exists() }?.delete() }
        }
    }

    fun calculateCoversStorageBytes(): Long {
        val covers = coversDir.listFiles()?.sumOf { it.length() } ?: 0L
        val avatars = avatarsDir.listFiles()?.sumOf { it.length() } ?: 0L
        return covers + avatars
    }

    fun clearUnusedCache(): Long {
        var freed = 0L
        context.cacheDir.listFiles()?.forEach { file ->
            freed += file.length()
            file.deleteRecursively()
        }
        return freed
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = minOf(maxDimension.toFloat() / width, maxDimension.toFloat() / height)
        return Bitmap.createScaledBitmap(
            bitmap,
            (width * ratio).toInt().coerceAtLeast(1),
            (height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
