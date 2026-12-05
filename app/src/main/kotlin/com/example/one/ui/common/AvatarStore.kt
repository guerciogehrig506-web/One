package com.example.one.ui.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/** 头像本地存储：保存到应用私有目录，避免依赖三方图片库 */
object AvatarStore {
    private const val FILE_NAME = "avatar.png"
    private const val MAX_SIZE = 512

    private fun file(context: Context) = File(context.filesDir, FILE_NAME)

    fun hasAvatar(context: Context): Boolean = file(context).exists()

    fun load(context: Context): Bitmap? {
        val f = file(context)
        if (!f.exists()) return null
        return try {
            val bytes = f.readBytes()
            decode(bytes)
        } catch (e: Exception) {
            null
        }
    }

    fun save(context: Context, uri: Uri): Boolean {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return false
            val bitmap = decode(bytes) ?: return false
            val scaled = scaleDown(bitmap)
            FileOutputStream(file(context)).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun clear(context: Context) {
        file(context).delete()
    }

    private fun decode(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > MAX_SIZE * 2 || bounds.outHeight / sample > MAX_SIZE * 2) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val max = maxOf(bitmap.width, bitmap.height)
        if (max <= MAX_SIZE) return bitmap
        val ratio = MAX_SIZE.toFloat() / max
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
