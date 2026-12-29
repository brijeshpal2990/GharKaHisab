package com.gharkahisab.app.export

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
 * Stores compact offline proof photos (payment screenshots / parchi slips) safely inside
 * app-private storage (max 1280px JPEG) — zero cloud upload, zero OOM risk.
 */
object ProofPhotoStore {
    suspend fun saveFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "proofs").apply { mkdirs() }
            val temp = File(dir, "tmp_${UUID.randomUUID()}.img")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(temp).use { out -> input.copyTo(out) }
            } ?: return@runCatching null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temp.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeFile(
                temp.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
            temp.delete()
            if (decoded == null) return@runCatching null

            val filename = "proof_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val dest = File(dir, filename)
            FileOutputStream(dest).use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            decoded.recycle()
            filename
        }.getOrNull()
    }

    fun loadBitmap(context: Context, relativeName: String?, maxDim: Int = 1280): Bitmap? {
        if (relativeName.isNullOrBlank()) return null
        val file = File(File(context.filesDir, "proofs"), relativeName)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }
}
