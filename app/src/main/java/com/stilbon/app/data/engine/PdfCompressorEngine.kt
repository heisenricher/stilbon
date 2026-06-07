package com.stilbon.app.data.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import com.stilbon.app.domain.model.CompressionConfig
import com.stilbon.app.domain.model.CompressionProgress
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PdfCompressorEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /**
     * Compresses the source PDF file and writes it to the destination file.
     * Reports progress stages dynamically.
     */
    fun compress(
        inputFile: File,
        outputFile: File,
        password: String?,
        config: CompressionConfig,
        onProgress: (CompressionProgress) -> Unit
    ): Result<Unit> {
        var document: PDDocument? = null
        return try {
            onProgress(CompressionProgress.Analyzing(0.2f))

            document = if (!password.isNullOrEmpty()) {
                PDDocument.load(inputFile, password)
            } else {
                PDDocument.load(inputFile)
            }

            if (document.isEncrypted) {
                // If loaded successfully, decrypt it so the output is decrypted
                document.setAllSecurityToBeRemoved(true)
            }

            onProgress(CompressionProgress.Analyzing(0.6f))

            val originalSize = inputFile.length()
            
            // Heuristic to decide JPEG quality and scaling factor
            val (jpegQuality, scaleFactor) = when (config) {
                is CompressionConfig.Quality -> {
                    Pair(config.qualityPercentage.coerceIn(1, 100), 1.0f)
                }
                is CompressionConfig.TargetSize -> {
                    val ratio = config.targetSizeBytes.toFloat() / originalSize.toFloat()
                    if (ratio >= 0.9f) {
                        Pair(85, 1.0f)
                    } else {
                        // Linearly scale quality between 15% and 80%
                        val q = (ratio * 100).toInt().coerceIn(15, 80)
                        val s = if (ratio < 0.5f) {
                            // Downscale width and height if we need a major size reduction
                            Math.max(0.5f, Math.sqrt(ratio.toDouble()).toFloat())
                        } else {
                            1.0f
                        }
                        Pair(q, s)
                    }
                }
            }

            onProgress(CompressionProgress.CompressingImages(0.0f))

            val totalPages = document.numberOfPages
            // Map to keep track of processed images (old COSStream hash/ID to new compressed PDImageXObject)
            // This prevents duplicating the same image multiple times if it's reused across pages.
            val imageCache = mutableMapOf<String, PDImageXObject>()

            for (pageIndex in 0 until totalPages) {
                val page = document.getPage(pageIndex)
                val resources = page.resources ?: continue
                val xObjectNames = resources.xObjectNames ?: continue

                for (name in xObjectNames) {
                    val xobject = resources.getXObject(name)
                    if (xobject is PDImageXObject) {
                        val cosStream = xobject.cosObject as? com.tom_roush.pdfbox.cos.COSStream
                        val cacheKey = cosStream?.hashCode()?.toString() ?: name.name

                        val cachedImage = imageCache[cacheKey]
                        if (cachedImage != null) {
                            resources.put(name, cachedImage)
                            continue
                        }

                        try {
                            val originalBitmap = xobject.image
                            if (originalBitmap != null) {
                                // 1. Handle scale factor if we need to downsample
                                val scaledBitmap = if (scaleFactor < 1.0f) {
                                    val w = (originalBitmap.width * scaleFactor).toInt().coerceAtLeast(1)
                                    val h = (originalBitmap.height * scaleFactor).toInt().coerceAtLeast(1)
                                    Bitmap.createScaledBitmap(originalBitmap, w, h, true)
                                } else {
                                    originalBitmap
                                }

                                // 2. Handle transparency (alpha channel). JPEG doesn't support transparency,
                                // so we flatten it on a white background first to avoid black boxes.
                                val flatBitmap = if (scaledBitmap.hasAlpha()) {
                                    val dest = Bitmap.createBitmap(
                                        scaledBitmap.width,
                                        scaledBitmap.height,
                                        Bitmap.Config.ARGB_8888
                                    )
                                    val canvas = Canvas(dest)
                                    canvas.drawColor(Color.WHITE)
                                    canvas.drawBitmap(scaledBitmap, 0f, 0f, null)
                                    if (scaledBitmap != originalBitmap) {
                                        scaledBitmap.recycle()
                                    }
                                    dest
                                } else {
                                    scaledBitmap
                                }

                                // 3. Re-encode the image to compressed JPEG
                                val outStream = ByteArrayOutputStream()
                                flatBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, outStream)
                                
                                // Free memory
                                flatBitmap.recycle()
                                if (originalBitmap != flatBitmap && originalBitmap != scaledBitmap) {
                                    originalBitmap.recycle()
                                }

                                val compressedBytes = outStream.toByteArray()
                                val byteStream = ByteArrayInputStream(compressedBytes)
                                
                                val newImageXObject = JPEGFactory.createFromStream(document, byteStream)
                                
                                // Replace in resources and cache
                                resources.put(name, newImageXObject)
                                imageCache[cacheKey] = newImageXObject
                            }
                        } catch (e: Exception) {
                            e.printStackTrace() // Keep original if compression fails
                        }
                    }
                }

                val progress = (pageIndex + 1).toFloat() / totalPages.toFloat()
                onProgress(CompressionProgress.CompressingImages(progress))
            }

            onProgress(CompressionProgress.OptimizingStructure(0.5f))
            
            // Save output
            document.save(outputFile)
            onProgress(CompressionProgress.Finalizing(1.0f))

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                document?.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
