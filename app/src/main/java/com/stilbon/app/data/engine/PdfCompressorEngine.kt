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
        return try {
            onProgress(CompressionProgress.Analyzing(0.2f))
            val originalSize = inputFile.length()

            when (config) {
                is CompressionConfig.Quality -> {
                    onProgress(CompressionProgress.CompressingImages(0.0f))
                    val quality = config.qualityPercentage.coerceIn(1, 100)
                    runCompressionPass(
                        inputFile = inputFile,
                        password = password,
                        scaleFactor = 1.0f,
                        jpegQuality = quality,
                        tempOutFile = outputFile,
                        passProgressMultiplier = 0.7f,
                        passProgressOffset = 0.2f,
                        onProgress = onProgress
                    )
                    onProgress(CompressionProgress.OptimizingStructure(0.9f))
                    onProgress(CompressionProgress.Finalizing(1.0f))
                    Result.success(Unit)
                }
                is CompressionConfig.TargetSize -> {
                    val targetSizeBytes = config.targetSizeBytes
                    if (targetSizeBytes >= originalSize) {
                        onProgress(CompressionProgress.CompressingImages(0.0f))
                        runCompressionPass(
                            inputFile = inputFile,
                            password = password,
                            scaleFactor = 1.0f,
                            jpegQuality = 90,
                            tempOutFile = outputFile,
                            passProgressMultiplier = 0.7f,
                            passProgressOffset = 0.2f,
                            onProgress = onProgress
                        )
                        onProgress(CompressionProgress.OptimizingStructure(0.9f))
                        onProgress(CompressionProgress.Finalizing(1.0f))
                        Result.success(Unit)
                    } else {
                        val pass1File = File(context.cacheDir, "compress_pass1_${System.currentTimeMillis()}.pdf")
                        val pass2File = File(context.cacheDir, "compress_pass2_${System.currentTimeMillis()}.pdf")
                        val pass3File = File(context.cacheDir, "compress_pass3_${System.currentTimeMillis()}.pdf")

                        try {
                            val ratio = targetSizeBytes.toFloat() / originalSize.toFloat()
                            val x1 = ratio.coerceIn(0.1f, 0.9f)

                            onProgress(CompressionProgress.Analyzing(0.3f))
                            val size1 = runCompressionPass(
                                inputFile = inputFile,
                                password = password,
                                scaleFactor = 0.2f + 0.8f * x1,
                                jpegQuality = (10 + 80 * x1).toInt().coerceIn(10, 90),
                                tempOutFile = pass1File,
                                passProgressMultiplier = 0.25f,
                                passProgressOffset = 0.1f,
                                onProgress = onProgress
                            )

                            if (size1 <= targetSizeBytes && size1 >= targetSizeBytes * 0.95) {
                                pass1File.copyTo(outputFile, overwrite = true)
                                onProgress(CompressionProgress.Finalizing(1.0f))
                                return Result.success(Unit)
                            }

                            val x2 = if (size1 > targetSizeBytes) {
                                val shrinkFactor = targetSizeBytes.toFloat() / size1.toFloat()
                                (x1 * shrinkFactor).coerceIn(0.0f, x1 - 0.05f)
                            } else {
                                (x1 + (1.0f - x1) * 0.5f).coerceIn(x1 + 0.05f, 1.0f)
                            }

                            val size2 = runCompressionPass(
                                inputFile = inputFile,
                                password = password,
                                scaleFactor = 0.2f + 0.8f * x2,
                                jpegQuality = (10 + 80 * x2).toInt().coerceIn(10, 90),
                                tempOutFile = pass2File,
                                passProgressMultiplier = 0.25f,
                                passProgressOffset = 0.4f,
                                onProgress = onProgress
                            )

                            if (size2 <= targetSizeBytes && size2 >= targetSizeBytes * 0.95) {
                                pass2File.copyTo(outputFile, overwrite = true)
                                onProgress(CompressionProgress.Finalizing(1.0f))
                                return Result.success(Unit)
                            }

                            val denom = size2 - size1
                            val x3 = if (denom != 0L) {
                                val slope = (size2 - size1).toFloat() / (x2 - x1)
                                if (slope != 0f) {
                                    (x1 + (targetSizeBytes - size1).toFloat() / slope).coerceIn(0.0f, 1.0f)
                                } else {
                                    x2
                                }
                            } else {
                                x2
                            }

                            val size3 = runCompressionPass(
                                inputFile = inputFile,
                                password = password,
                                scaleFactor = 0.2f + 0.8f * x3,
                                jpegQuality = (10 + 80 * x3).toInt().coerceIn(10, 90),
                                tempOutFile = pass3File,
                                passProgressMultiplier = 0.25f,
                                passProgressOffset = 0.7f,
                                onProgress = onProgress
                            )

                            val candidates = mutableListOf<Pair<Long, File>>()
                            if (pass1File.exists()) candidates.add(Pair(size1, pass1File))
                            if (pass2File.exists()) candidates.add(Pair(size2, pass2File))
                            if (pass3File.exists()) candidates.add(Pair(size3, pass3File))

                            val underTarget = candidates.filter { it.first <= targetSizeBytes }
                            val bestFile = if (underTarget.isNotEmpty()) {
                                underTarget.maxByOrNull { it.first }?.second
                            } else {
                                candidates.minByOrNull { it.first }?.second
                            }

                            if (bestFile != null && bestFile.exists()) {
                                bestFile.copyTo(outputFile, overwrite = true)
                            } else {
                                return Result.failure(Exception("Failed to generate any valid compression candidate"))
                            }

                            onProgress(CompressionProgress.Finalizing(1.0f))
                            Result.success(Unit)
                        } finally {
                            if (pass1File.exists()) pass1File.delete()
                            if (pass2File.exists()) pass2File.delete()
                            if (pass3File.exists()) pass3File.delete()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun runCompressionPass(
        inputFile: File,
        password: String?,
        scaleFactor: Float,
        jpegQuality: Int,
        tempOutFile: File,
        passProgressMultiplier: Float,
        passProgressOffset: Float,
        onProgress: (CompressionProgress) -> Unit
    ): Long {
        var document: PDDocument? = null
        try {
            document = if (!password.isNullOrEmpty()) {
                PDDocument.load(inputFile, password)
            } else {
                PDDocument.load(inputFile)
            }

            if (document.isEncrypted) {
                document.setAllSecurityToBeRemoved(true)
            }

            val totalPages = document.numberOfPages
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
                                val scaledBitmap = if (scaleFactor < 1.0f) {
                                    val w = (originalBitmap.width * scaleFactor).toInt().coerceAtLeast(1)
                                    val h = (originalBitmap.height * scaleFactor).toInt().coerceAtLeast(1)
                                    Bitmap.createScaledBitmap(originalBitmap, w, h, true)
                                } else {
                                    originalBitmap
                                }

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

                                val outStream = ByteArrayOutputStream()
                                flatBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, outStream)

                                flatBitmap.recycle()
                                if (originalBitmap != flatBitmap && originalBitmap != scaledBitmap) {
                                    originalBitmap.recycle()
                                }

                                val compressedBytes = outStream.toByteArray()
                                val byteStream = ByteArrayInputStream(compressedBytes)
                                val newImageXObject = JPEGFactory.createFromStream(document, byteStream)

                                resources.put(name, newImageXObject)
                                imageCache[cacheKey] = newImageXObject
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }

                val pageProgress = (pageIndex + 1).toFloat() / totalPages.toFloat()
                val totalProgress = passProgressOffset + (pageProgress * passProgressMultiplier)
                onProgress(CompressionProgress.CompressingImages(totalProgress))
            }

            document.save(tempOutFile)
            return tempOutFile.length()
        } finally {
            try {
                document?.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
