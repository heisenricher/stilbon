package com.stilbon.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.stilbon.app.domain.model.CompressionConfig
import com.stilbon.app.domain.model.CompressionProgress
import com.stilbon.app.domain.repository.PdfRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File

@HiltWorker
class CompressPdfWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: PdfRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val inputUri = inputData.getString(KEY_INPUT_URI)
            ?: return Result.failure(workDataOf(KEY_ERROR to "Input file is missing"))
        val password = inputData.getString(KEY_PASSWORD)
        val configType = inputData.getString(KEY_CONFIG_TYPE) ?: TYPE_QUALITY
        val configValue = inputData.getLong(KEY_CONFIG_VALUE, 70L)

        val config = if (configType == TYPE_TARGET_SIZE) {
            CompressionConfig.TargetSize(configValue)
        } else {
            CompressionConfig.Quality(configValue.toInt())
        }

        setProgress(workDataOf(KEY_STAGE to STAGE_ANALYZING, KEY_PERCENT to 0.0f))

        val result = repository.compressPdf(inputUri, password, config) { progress ->
            val progressData = when (progress) {
                is CompressionProgress.Analyzing -> {
                    workDataOf(KEY_STAGE to STAGE_ANALYZING, KEY_PERCENT to progress.progress)
                }
                is CompressionProgress.CompressingImages -> {
                    workDataOf(KEY_STAGE to STAGE_COMPRESSING, KEY_PERCENT to progress.progress)
                }
                is CompressionProgress.OptimizingStructure -> {
                    workDataOf(KEY_STAGE to STAGE_OPTIMIZING, KEY_PERCENT to progress.progress)
                }
                is CompressionProgress.Finalizing -> {
                    workDataOf(KEY_STAGE to STAGE_FINALIZING, KEY_PERCENT to progress.progress)
                }
                else -> null
            }
            if (progressData != null) {
                // Set progress in the worker
                kotlinx.coroutines.runBlocking {
                    setProgress(progressData)
                }
            }
        }

        return if (result.isSuccess) {
            val outputUri = result.getOrThrow()
            // Retrieve original and compressed file sizes
            var originalSize = 0L
            var compressedSize = 0L
            try {
                // For files, we can extract size if it's a file uri
                // Or we can query the length
                val inputPath = android.net.Uri.parse(inputUri).path
                val outputPath = android.net.Uri.parse(outputUri).path
                if (inputPath != null) originalSize = File(inputPath).length()
                if (outputPath != null) compressedSize = File(outputPath).length()
            } catch (e: Exception) {
                // Fallback
            }

            Result.success(
                workDataOf(
                    KEY_OUTPUT_URI to outputUri,
                    KEY_ORIGINAL_SIZE to originalSize,
                    KEY_COMPRESSED_SIZE to compressedSize
                )
            )
        } else {
            val errorMsg = result.exceptionOrNull()?.message ?: "Compression failed"
            Result.failure(workDataOf(KEY_ERROR to errorMsg))
        }
    }

    companion object {
        const val KEY_INPUT_URI = "input_uri"
        const val KEY_PASSWORD = "password"
        const val KEY_CONFIG_TYPE = "config_type"
        const val KEY_CONFIG_VALUE = "config_value"
        
        const val TYPE_QUALITY = "quality"
        const val TYPE_TARGET_SIZE = "target_size"

        const val KEY_OUTPUT_URI = "output_uri"
        const val KEY_ORIGINAL_SIZE = "original_size"
        const val KEY_COMPRESSED_SIZE = "compressed_size"
        const val KEY_ERROR = "error"

        const val KEY_STAGE = "stage"
        const val KEY_PERCENT = "percent"

        const val STAGE_ANALYZING = "Analyzing PDF"
        const val STAGE_COMPRESSING = "Compressing Images"
        const val STAGE_OPTIMIZING = "Optimizing Structure"
        const val STAGE_FINALIZING = "Finalizing Output"
    }
}
