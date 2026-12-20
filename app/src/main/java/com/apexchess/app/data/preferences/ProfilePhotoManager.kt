package com.apexchess.app.data.preferences

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Safely imports a user-selected gallery image via Android Photo Picker,
 * center-crops it to a crisp 384x384 square avatar JPEG in private app storage,
 * and cleans up previous avatar files. Zero storage permissions required.
 */
object ProfilePhotoManager {

    private const val AVATAR_SIZE_PX = 384

    fun saveCroppedAvatar(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, sourceUri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val minSide = min(info.size.width, info.size.height).coerceAtLeast(1)
                    if (minSide > AVATAR_SIZE_PX * 2) {
                        val scale = (AVATAR_SIZE_PX * 2f) / minSide
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(AVATAR_SIZE_PX),
                            (info.size.height * scale).toInt().coerceAtLeast(AVATAR_SIZE_PX)
                        )
                    }
                }
            } else {
                context.contentResolver.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it) }
            } ?: return null

            val side = min(rawBitmap.width, rawBitmap.height)
            val x = (rawBitmap.width - side) / 2
            val y = (rawBitmap.height - side) / 2
            val square = Bitmap.createBitmap(rawBitmap, x, y, side, side)
            val scaled = Bitmap.createScaledBitmap(square, AVATAR_SIZE_PX, AVATAR_SIZE_PX, true)

            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val outFile = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }

            if (scaled !== square) scaled.recycle()
            if (square !== rawBitmap) square.recycle()
            rawBitmap.recycle()

            outFile.absolutePath
        }.getOrNull()
    }

    fun deleteAvatar(path: String) {
        if (path.isBlank()) return
        runCatching { File(path).delete() }
    }
}
