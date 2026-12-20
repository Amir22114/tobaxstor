package com.example.tobax.data.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

/**
 * عکس فاکتورهای خرید را در حافظه‌ی داخلی برنامه نگه می‌دارد (filesDir/invoices).
 * هر عکس پس از گرفتن کوچک‌تر و چرخانده می‌شود تا حجمش کم بماند.
 */
@Singleton
class InvoiceImageStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dir: File
        get() = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    /** فایل خالی برای دوربین */
    fun newFile(): File = File(dir, "invoice_${UUID.randomUUID()}.jpg")

    fun uriFor(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    /** عکس گرفته‌شده را کوچک می‌کند و جهتش را اصلاح می‌کند */
    suspend fun compress(path: String) = withContext(Dispatchers.IO) {
        if (!isOwn(path)) return@withContext
        val bitmap = decode(path, MAX_SIDE) ?: return@withContext
        try {
            File(path).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        } finally {
            bitmap.recycle()
        }
    }

    /** عکس انتخاب‌شده از گالری را داخل برنامه کپی می‌کند؛ مسیر فایل جدید یا null */
    suspend fun importFrom(uri: Uri): String? = withContext(Dispatchers.IO) {
        val file = newFile()
        try {
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            stream.use { input -> file.outputStream().use { input.copyTo(it) } }
            compress(file.absolutePath)
            file.absolutePath
        } catch (e: Exception) {
            file.delete()
            null
        }
    }

    /** برای نمایش؛ maxSide بزرگ‌ترین ضلع خروجی است */
    suspend fun load(path: String, maxSide: Int = 1200): Bitmap? = withContext(Dispatchers.IO) {
        if (!isOwn(path)) null else decode(path, maxSide)
    }

    fun delete(path: String?) {
        if (path.isNullOrBlank() || !isOwn(path)) return
        File(path).delete()
    }

    private fun isOwn(path: String): Boolean = try {
        File(path).canonicalPath.startsWith(dir.canonicalPath + File.separator)
    } catch (e: IOException) {
        false
    }

    private fun decode(path: String, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2

        val raw = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        val rotation = rotationOf(path)
        val scale = min(1f, maxSide.toFloat() / max(raw.width, raw.height))
        if (rotation == 0 && scale >= 1f) return raw

        val matrix = Matrix().apply {
            postRotate(rotation.toFloat())
            postScale(scale, scale)
        }
        val result = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (result !== raw) raw.recycle()
        return result
    }

    private fun rotationOf(path: String): Int {
        val orientation = try {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (e: IOException) {
            ExifInterface.ORIENTATION_NORMAL
        }
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }

    private companion object {
        const val DIR_NAME = "invoices"
        const val MAX_SIDE = 1600
    }
}
