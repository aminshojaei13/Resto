package com.braveboy.resto.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class ImageStorageStats(
    val receiptsAndChequesCount: Int = 0,
    val totalFilesCount: Int = 0,
    val totalBytes: Long = 0L,
    val internalRootPath: String = ""
)

/**
 * مدیریت هوشمند ذخیرهٔ تصاویر فیش‌ها، چک‌ها و کالاها:
 * - فشرده‌سازی بهینه با فرمت WebP (کاهش حدود ۹۰٪ حجم با حفظ خوانایی ارقام و متن فیش)
 * - اصلاح چرخش خودکار EXIF دوربین
 * - نگهداری نسخهٔ سریع در حافظهٔ داخلی برنامه + همگام‌سازی خودکار با پوشهٔ انتخابی کاربر (SAF)
 */
object ImageStorageManager {

    private const val PREF_NAME = "resto_image_storage_cache"
    private const val KEY_TREE_URI = "tree_uri"
    private const val RECEIPT_MAX_DIM = 1400
    private const val GENERAL_MAX_DIM = 960
    private const val COMPRESS_QUALITY = 78

    private val MANAGED_FOLDERS = listOf("receipts", "cheques", "products", "avatars")

    fun setCachedStorageTreeUri(context: Context, treeUri: Uri?) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (treeUri == null) {
            prefs.edit().remove(KEY_TREE_URI).apply()
        } else {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            prefs.edit().putString(KEY_TREE_URI, treeUri.toString()).apply()
        }
    }

    fun getCachedStorageTreeUri(context: Context): Uri? {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TREE_URI, null)
            ?.takeIf { it.isNotBlank() } ?: return null
        return runCatching { Uri.parse(raw) }.getOrNull()
    }

    fun getTreeDisplayName(context: Context, treeUri: Uri): String {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val clean = docId.substringAfter(':', docId).ifBlank { docId }
            clean
        }.getOrElse { treeUri.lastPathSegment ?: "پوشه انتخابی" }
    }

    fun saveImageLocally(
        context: Context,
        uri: Uri,
        folderName: String,
        fileName: String
    ): String? {
        return try {
            val dir = File(context.filesDir, folderName)
            if (!dir.exists()) dir.mkdirs()

            val cleanBase = fileName.replace(Regex("[^A-Za-z0-9_\\-]"), "_")
            val maxDim = if (folderName == "receipts" || folderName == "cheques") {
                RECEIPT_MAX_DIM
            } else {
                GENERAL_MAX_DIM
            }

            val compressedBytes = compressUriToWebp(context, uri, maxDim)
            val finalFile: File
            val mimeType: String

            if (compressedBytes != null) {
                finalFile = File(dir, "$cleanBase.webp")
                mimeType = "image/webp"
                FileOutputStream(finalFile).use { it.write(compressedBytes) }
            } else {
                finalFile = File(dir, "$cleanBase.jpg")
                mimeType = "image/jpeg"
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(finalFile).use { output -> input.copyTo(output) }
                } ?: return null
            }

            // در صورت تعیین پوشهٔ اختصاصی توسط کاربر، همزمان یک کپی در آن پوشه نیز ذخیره کن
            getCachedStorageTreeUri(context)?.let { treeUri ->
                runCatching {
                    val bytesToMirror = compressedBytes ?: finalFile.readBytes()
                    writeFileToSafFolder(
                        context = context,
                        treeUri = treeUri,
                        subFolder = folderName,
                        displayName = finalFile.name,
                        mimeType = mimeType,
                        bytes = bytesToMirror
                    )
                }
            }

            finalFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * فشرده‌سازی فایل تصویر موجود (برای بکاپ کم‌حجم فایل‌های قدیمی بدون کاهش خوانایی).
     */
    fun loadOptimizedBytesForBackup(file: File): Pair<String, ByteArray>? {
        if (!file.exists() || !file.isFile) return null
        if (file.extension.equals("webp", ignoreCase = true) || file.length() <= 140_000L) {
            return file.name to file.readBytes()
        }
        return runCatching {
            val maxDim = if (file.parentFile?.name in setOf("receipts", "cheques")) {
                RECEIPT_MAX_DIM
            } else {
                GENERAL_MAX_DIM
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                ?: return file.name to file.readBytes()
            val scaled = scaleBitmapIfNeeded(bmp, maxDim)
            val out = ByteArrayOutputStream()
            val format = webpFormat()
            scaled.compress(format, COMPRESS_QUALITY, out)
            if (scaled != bmp) scaled.recycle()
            bmp.recycle()
            val bytes = out.toByteArray()
            if (bytes.size < file.length()) file.name to bytes else file.name to file.readBytes()
        }.getOrElse {
            file.name to file.readBytes()
        }
    }

    fun getStorageStats(context: Context): ImageStorageStats {
        var rcCount = 0
        var totalCount = 0
        var totalBytes = 0L

        for (folder in MANAGED_FOLDERS) {
            val dir = File(context.filesDir, folder)
            if (!dir.exists() || !dir.isDirectory) continue
            dir.listFiles()?.forEach { f ->
                if (f.isFile) {
                    totalCount++
                    totalBytes += f.length()
                    if (folder == "receipts" || folder == "cheques") {
                        rcCount++
                    }
                }
            }
        }
        return ImageStorageStats(
            receiptsAndChequesCount = rcCount,
            totalFilesCount = totalCount,
            totalBytes = totalBytes,
            internalRootPath = context.filesDir.absolutePath
        )
    }

    suspend fun syncInternalImagesToTreeUri(context: Context, treeUri: Uri): Int =
        withContext(Dispatchers.IO) {
            var copied = 0
            for (folder in listOf("receipts", "cheques")) {
                val dir = File(context.filesDir, folder)
                if (!dir.exists() || !dir.isDirectory) continue
                dir.listFiles()?.forEach { f ->
                    if (f.isFile) {
                        val mime = if (f.extension.equals("webp", true)) "image/webp" else "image/jpeg"
                        val ok = runCatching {
                            writeFileToSafFolder(
                                context = context,
                                treeUri = treeUri,
                                subFolder = folder,
                                displayName = f.name,
                                mimeType = mime,
                                bytes = f.readBytes()
                            )
                        }.getOrDefault(false)
                        if (ok) copied++
                    }
                }
            }
            copied
        }

    fun formatReadableBytes(bytes: Long): String {
        if (bytes <= 0L) return "۰ کیلوبایت"
        return when {
            bytes < 1024L -> "${PersianFormatter.toPersianDigits(bytes)} بایت"
            bytes < 1024L * 1024L -> "${PersianFormatter.toPersianDigits((bytes / 1024L).coerceAtLeast(1L))} کیلوبایت"
            else -> {
                val mb = String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0))
                "${PersianFormatter.toPersianDigits(mb)} مگابایت"
            }
        }
    }

    private fun compressUriToWebp(context: Context, uri: Uri, maxDim: Int): ByteArray? {
        return runCatching {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val upright = applyExifRotation(rawBitmap, orientation)
            if (upright != rawBitmap) rawBitmap.recycle()

            val scaled = scaleBitmapIfNeeded(upright, maxDim)
            if (scaled != upright) upright.recycle()

            val out = ByteArrayOutputStream()
            scaled.compress(webpFormat(), COMPRESS_QUALITY, out)
            scaled.recycle()
            out.toByteArray()
        }.getOrNull()
    }

    private fun webpFormat(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val longest = maxOf(width, height)
        if (longest > maxDim) {
            val half = longest / 2
            while (half / inSampleSize >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = maxOf(w, h)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun writeFileToSafFolder(
        context: Context,
        treeUri: Uri,
        subFolder: String,
        displayName: String,
        mimeType: String,
        bytes: ByteArray
    ): Boolean {
        val resolver = context.contentResolver
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)

        val appRootUri = findOrCreateSubdir(resolver, treeUri, rootUri, "RestoReceipts") ?: return false
        val subUri = findOrCreateSubdir(resolver, treeUri, appRootUri, subFolder) ?: return false

        // اگر فایل همنام وجود دارد حذف کن تا نسخه جدید جایگزین شود
        findChildByName(resolver, treeUri, DocumentsContract.getDocumentId(subUri), displayName)?.let { existingUri ->
            runCatching { DocumentsContract.deleteDocument(resolver, existingUri) }
        }

        val createdUri = DocumentsContract.createDocument(resolver, subUri, mimeType, displayName)
            ?: return false
        resolver.openOutputStream(createdUri, "w")?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: return false
        return true
    }

    private fun findOrCreateSubdir(
        resolver: android.content.ContentResolver,
        treeUri: Uri,
        parentDocUri: Uri,
        dirName: String
    ): Uri? {
        val parentDocId = DocumentsContract.getDocumentId(parentDocUri)
        findChildByName(resolver, treeUri, parentDocId, dirName)?.let { return it }
        return DocumentsContract.createDocument(
            resolver,
            parentDocUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            dirName
        )
    }

    private fun findChildByName(
        resolver: android.content.ContentResolver,
        treeUri: Uri,
        parentDocId: String,
        targetName: String
    ): Uri? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                if (name == targetName && idIdx >= 0) {
                    val docId = cursor.getString(idIdx)
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                }
            }
        }
        return null
    }
}
