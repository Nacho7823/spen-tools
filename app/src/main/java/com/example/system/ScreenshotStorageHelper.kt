package com.example.system

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CaptureSaveResult(
    val galleryUri: Uri?,
    val clipboardCopied: Boolean,
)

object ScreenshotStorageHelper {

    fun saveAndCopyBitmap(
        context: Context,
        bitmap: Bitmap,
        copyToClipboard: Boolean = true,
    ): CaptureSaveResult {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "SPenRadial_$timestamp.png"

        val galleryUri = saveToMediaStore(context, bitmap, fileName)
        val clipboardCopied = if (copyToClipboard) {
            this.copyToClipboard(context, bitmap, fileName)
        } else {
            false
        }
        return CaptureSaveResult(galleryUri = galleryUri, clipboardCopied = clipboardCopied)
    }

    private fun saveToMediaStore(context: Context, bitmap: Bitmap, fileName: String): Uri? {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/Screenshots",
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: return null

        return try {
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IllegalStateException("Bitmap compression failed")
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }
            uri
        } catch (_: Throwable) {
            resolver.delete(uri, null, null)
            null
        }
    }

    private fun copyToClipboard(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        return try {
            val cacheFolder = File(context.cacheDir, "screenshots").apply { mkdirs() }
            cleanupOldCacheFiles(cacheFolder)
            val clipFile = File(cacheFolder, fileName)
            FileOutputStream(clipFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val authority = "${context.packageName}.fileprovider"
            val clipUri = FileProvider.getUriForFile(context, authority, clipFile)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newUri(context.contentResolver, "Captura S Pen", clipUri)
            clipboard.setPrimaryClip(clip)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun cleanupOldCacheFiles(folder: File) {
        val files = folder.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        files.drop(4).forEach { runCatching { it.delete() } }
    }
}
