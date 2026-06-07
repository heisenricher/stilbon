package com.stilbon.app.data.storage

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /**
     * Creates a temporary file in the application cache directory.
     * This is secure and doesn't require any permissions.
     */
    fun createTempFile(prefix: String, suffix: String): File {
        return File.createTempFile(prefix, suffix, context.cacheDir)
    }

    /**
     * Copy an input stream (e.g. from SAF Uri) to a temporary file for processing.
     */
    fun copyUriToTempFile(uri: Uri, tempFile: File): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Saves a temporary PDF file to the public Stilbon directory.
     * On Android 10+ (API 29+), it uses MediaStore to write to 'Download/Stilbon'.
     * On Android 9 and below, it writes to the physical '/sdcard/Download/Stilbon' directory.
     * Returns a string representing the Content URI or File URI of the saved file.
     */
    fun savePdfToPublic(tempFile: File, displayName: String): Result<String> {
        return try {
            val finalName = if (displayName.endsWith(".pdf")) displayName else "$displayName.pdf"
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/Stilbon")
                }
                
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                    ?: return Result.failure(Exception("Failed to insert document into MediaStore"))
                
                resolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                } ?: return Result.failure(Exception("Failed to open MediaStore output stream"))
                
                Result.success(uri.toString())
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val stilbonDir = File(downloadsDir, "Stilbon")
                if (!stilbonDir.exists()) {
                    stilbonDir.mkdirs()
                }
                val destFile = File(stilbonDir, finalName)
                tempFile.copyTo(destFile, overwrite = true)
                
                // Get FileProvider URI for older versions
                val providerUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    destFile
                )
                Result.success(providerUri.toString())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Saves a list of Bitmap pages as individual files in a subfolder in 'Download/Stilbon/PdfToImage_[timestamp]'.
     * Returns a list of Uri strings of the saved files.
     */
    fun saveImagesToPublic(bitmaps: List<Bitmap>, baseName: String, format: String): Result<List<String>> {
        return try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val folderName = "PdfToImage_${baseName}_$timestamp"
            val mimeType = when (format.uppercase()) {
                "PNG" -> "image/png"
                "WEBP" -> "image/webp"
                else -> "image/jpeg"
            }
            val ext = format.lowercase()
            val uriStrings = mutableListOf<String>()

            bitmaps.forEachIndexed { index, bitmap ->
                val fileName = "Page_${String.format(Locale.US, "%03d", index + 1)}.$ext"
                val relativePath = "Download/Stilbon/$folderName"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolver = context.contentResolver
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    }

                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                        ?: return Result.failure(Exception("Failed to insert image into MediaStore at page ${index + 1}"))

                    resolver.openOutputStream(uri)?.use { out ->
                        val compressFormat = when (format.uppercase()) {
                            "PNG" -> Bitmap.CompressFormat.PNG
                            "WEBP" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
                            else -> Bitmap.CompressFormat.JPEG
                        }
                        bitmap.compress(compressFormat, 90, out)
                    } ?: return Result.failure(Exception("Failed to open MediaStore image stream at page ${index + 1}"))
                    
                    uriStrings.add(uri.toString())
                } else {
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    val targetDir = File(File(downloadsDir, "Stilbon"), folderName)
                    if (!targetDir.exists()) {
                        targetDir.mkdirs()
                    }
                    val destFile = File(targetDir, fileName)
                    FileOutputStream(destFile).use { out ->
                        val compressFormat = when (format.uppercase()) {
                            "PNG" -> Bitmap.CompressFormat.PNG
                            "WEBP" -> Bitmap.CompressFormat.WEBP
                            else -> Bitmap.CompressFormat.JPEG
                        }
                        bitmap.compress(compressFormat, 90, out)
                    }
                    
                    val providerUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.provider",
                        destFile
                    )
                    uriStrings.add(providerUri.toString())
                }
            }
            Result.success(uriStrings)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Gets the content Resolver's input stream for a given Uri.
     */
    fun openInputStream(uriString: String): InputStream? {
        return try {
            context.contentResolver.openInputStream(Uri.parse(uriString))
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Intent to open a saved PDF or image file.
     */
    fun getOpenFileIntent(uriString: String): Intent {
        val uri = Uri.parse(uriString)
        val mimeType = context.contentResolver.getType(uri) ?: "application/pdf"
        
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Intent to share a saved PDF or image file.
     */
    fun getShareFileIntent(uriString: String): Intent {
        val uri = Uri.parse(uriString)
        val mimeType = context.contentResolver.getType(uri) ?: "application/pdf"
        
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Intent to view the output folder.
     */
    fun getOpenFolderIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Opens the Download files view
            Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val stilbonDir = File(downloadsDir, "Stilbon")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                stilbonDir
            )
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "resource/folder")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
