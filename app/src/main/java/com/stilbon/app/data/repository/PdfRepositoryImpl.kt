package com.stilbon.app.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.stilbon.app.data.engine.PdfCompressorEngine
import com.stilbon.app.data.storage.StorageManager
import com.stilbon.app.domain.model.CompressionConfig
import com.stilbon.app.domain.model.CompressionProgress
import com.stilbon.app.domain.repository.PdfRepository
import com.stilbon.app.domain.util.PageRangeParser
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PdfRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storageManager: StorageManager,
    private val compressorEngine: PdfCompressorEngine
) : PdfRepository {

    override suspend fun compressPdf(
        inputUriStr: String,
        password: String?,
        config: CompressionConfig,
        onProgress: (CompressionProgress) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val tempInputFile = storageManager.createTempFile("compress_input_", ".pdf")
        val tempOutputFile = storageManager.createTempFile("compress_output_", ".pdf")
        
        try {
            val copied = storageManager.copyUriToTempFile(Uri.parse(inputUriStr), tempInputFile)
            if (!copied) {
                return@withContext Result.failure(Exception("Failed to read input PDF file"))
            }

            val result = compressorEngine.compress(
                inputFile = tempInputFile,
                outputFile = tempOutputFile,
                password = password,
                config = config,
                onProgress = onProgress
            )

            if (result.isSuccess) {
                val displayName = "Compressed_${System.currentTimeMillis()}.pdf"
                val savedResult = storageManager.savePdfToPublic(tempOutputFile, displayName)
                savedResult
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Compression failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempInputFile.delete()
            tempOutputFile.delete()
        }
    }

    override suspend fun imageToPdf(
        imageUriStrs: List<String>,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val tempOutputFile = storageManager.createTempFile("image_to_pdf_", ".pdf")
        val pdfDocument = android.graphics.pdf.PdfDocument()
        
        try {
            val totalImages = imageUriStrs.size
            for (i in 0 until totalImages) {
                val uriStr = imageUriStrs[i]
                val uri = Uri.parse(uriStr)
                
                // Decode bitmap safely
                val inputStream = storageManager.openInputStream(uriStr) 
                    ?: return@withContext Result.failure(Exception("Failed to open image at index ${i + 1}"))
                
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream.close()
                
                if (bitmap == null) {
                    return@withContext Result.failure(Exception("Failed to decode image at index ${i + 1}"))
                }

                // Create PDF Page matching original image size
                val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(
                    bitmap.width,
                    bitmap.height,
                    i + 1
                ).create()
                
                val page = pdfDocument.startPage(pageInfo)
                page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                pdfDocument.finishPage(page)
                
                // Free memory
                bitmap.recycle()
                
                onProgress((i + 1).toFloat() / totalImages.toFloat() * 0.9f)
            }

            tempOutputFile.outputStream().use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()

            onProgress(0.95f)
            val displayName = "ImagesToPdf_${System.currentTimeMillis()}.pdf"
            val savedResult = storageManager.savePdfToPublic(tempOutputFile, displayName)
            onProgress(1.0f)
            savedResult
        } catch (e: Exception) {
            pdfDocument.close()
            Result.failure(e)
        } finally {
            tempOutputFile.delete()
        }
    }

    override suspend fun pdfToImage(
        inputUriStr: String,
        password: String?,
        outputFormat: String,
        onProgress: (Float) -> Unit
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val tempInputFile = storageManager.createTempFile("pdf_to_image_input_", ".pdf")
        try {
            val copied = storageManager.copyUriToTempFile(Uri.parse(inputUriStr), tempInputFile)
            if (!copied) {
                return@withContext Result.failure(Exception("Failed to read input PDF"))
            }

            // We must decrypt the file if it's encrypted because PdfRenderer does not support passwords natively
            var decryptedFile: File? = null
            if (!password.isNullOrEmpty()) {
                val doc = PDDocument.load(tempInputFile, password)
                if (doc.isEncrypted) {
                    doc.setAllSecurityToBeRemoved(true)
                }
                decryptedFile = storageManager.createTempFile("pdf_to_image_decrypted_", ".pdf")
                doc.save(decryptedFile)
                doc.close()
            }

            val targetFile = decryptedFile ?: tempInputFile
            val fileDescriptor = ParcelFileDescriptor.open(targetFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fileDescriptor)
            
            val pageCount = renderer.pageCount
            val bitmaps = mutableListOf<Bitmap>()
            
            for (i in 0 until pageCount) {
                val page = renderer.openPage(i)
                
                // Render at high resolution (use original size or upscale slightly for readability)
                // We will render at original dimensions
                val width = page.width
                val height = page.height
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmaps.add(bitmap)
                page.close()
                
                onProgress((i + 1).toFloat() / pageCount.toFloat() * 0.7f)
            }
            renderer.close()
            fileDescriptor.close()
            decryptedFile?.delete()

            // Save all generated bitmaps
            val baseName = "PDF_Pages"
            val savedResults = storageManager.saveImagesToPublic(bitmaps, baseName, outputFormat)
            
            // Clean up bitmaps from memory
            bitmaps.forEach { it.recycle() }
            
            onProgress(1.0f)
            savedResults
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempInputFile.delete()
        }
    }

    override suspend fun mergePdfs(
        inputUriStrs: List<String>,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val tempFiles = mutableListOf<File>()
        val tempOutputFile = storageManager.createTempFile("merge_output_", ".pdf")
        
        try {
            val totalFiles = inputUriStrs.size
            val merger = PDFMergerUtility()
            merger.destinationFileName = tempOutputFile.absolutePath

            for (i in 0 until totalFiles) {
                val tempFile = storageManager.createTempFile("merge_input_${i}_", ".pdf")
                tempFiles.add(tempFile)
                val copied = storageManager.copyUriToTempFile(Uri.parse(inputUriStrs[i]), tempFile)
                if (!copied) {
                    return@withContext Result.failure(Exception("Failed to read input PDF ${i + 1}"))
                }
                merger.addSource(tempFile)
                onProgress((i + 1).toFloat() / totalFiles.toFloat() * 0.5f)
            }

            // Execute merge
            merger.mergeDocuments(null)
            onProgress(0.8f)

            val displayName = "Merged_${System.currentTimeMillis()}.pdf"
            val savedResult = storageManager.savePdfToPublic(tempOutputFile, displayName)
            onProgress(1.0f)
            savedResult
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempFiles.forEach { it.delete() }
            tempOutputFile.delete()
        }
    }

    override suspend fun splitPdf(
        inputUriStr: String,
        password: String?,
        rangeStr: String,
        onProgress: (Float) -> Unit
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val tempInputFile = storageManager.createTempFile("split_input_", ".pdf")
        var document: PDDocument? = null
        val createdDocuments = mutableListOf<PDDocument>()
        
        try {
            val copied = storageManager.copyUriToTempFile(Uri.parse(inputUriStr), tempInputFile)
            if (!copied) {
                return@withContext Result.failure(Exception("Failed to read input PDF"))
            }

            document = if (!password.isNullOrEmpty()) {
                PDDocument.load(tempInputFile, password)
            } else {
                PDDocument.load(tempInputFile)
            }

            if (document.isEncrypted) {
                document.setAllSecurityToBeRemoved(true)
            }

            val totalPages = document.numberOfPages
            onProgress(0.2f)

            // Split the input range string by commas
            val rangeTokens = rangeStr.split(",")
            val outputUriStrings = mutableListOf<String>()

            rangeTokens.forEachIndexed { index, token ->
                val trimmedToken = token.trim()
                if (trimmedToken.isEmpty()) return@forEachIndexed

                // Parse the pages for this specific token range
                val pageIndices = PageRangeParser.parse(trimmedToken, totalPages)
                
                val splitDoc = PDDocument()
                createdDocuments.add(splitDoc)

                for (pageIndex in pageIndices) {
                    // Page numbers in PDFBox are 0-based for access, PageRangeParser outputs 1-based
                    val page = document.getPage(pageIndex - 1)
                    splitDoc.importPage(page)
                }

                val tempOutputFile = storageManager.createTempFile("split_output_${index}_", ".pdf")
                splitDoc.save(tempOutputFile)
                splitDoc.close()

                val rangeLabel = trimmedToken.replace("-", "_")
                val displayName = "Split_Pages_${rangeLabel}_${System.currentTimeMillis()}.pdf"
                
                val savedResult = storageManager.savePdfToPublic(tempOutputFile, displayName)
                tempOutputFile.delete()

                if (savedResult.isSuccess) {
                    outputUriStrings.add(savedResult.getOrThrow())
                } else {
                    return@withContext Result.failure(
                        savedResult.exceptionOrNull() ?: Exception("Failed to save split range: '$trimmedToken'")
                    )
                }

                val progress = 0.2f + ((index + 1).toFloat() / rangeTokens.size.toFloat() * 0.8f)
                onProgress(progress)
            }

            Result.success(outputUriStrings)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            document?.close()
            createdDocuments.forEach {
                try {
                    it.close()
                } catch (e: Exception) {
                    // ignore
                }
            }
            tempInputFile.delete()
        }
    }
}
