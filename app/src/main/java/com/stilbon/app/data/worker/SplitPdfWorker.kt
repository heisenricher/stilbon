package com.stilbon.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.stilbon.app.domain.repository.PdfRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SplitPdfWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: PdfRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val inputUri = inputData.getString(KEY_INPUT_URI)
            ?: return Result.failure(workDataOf(KEY_ERROR to "Input PDF is missing"))
        val password = inputData.getString(KEY_PASSWORD)
        val rangeStr = inputData.getString(KEY_RANGE_STR)
            ?: return Result.failure(workDataOf(KEY_ERROR to "Page range query is missing"))

        setProgress(workDataOf(KEY_PROGRESS to 0.0f))

        val result = repository.splitPdf(inputUri, password, rangeStr) { progress ->
            kotlinx.coroutines.runBlocking {
                setProgress(workDataOf(KEY_PROGRESS to progress))
            }
        }

        return if (result.isSuccess) {
            val outputUris = result.getOrThrow().toTypedArray()
            Result.success(workDataOf(KEY_OUTPUT_URIS to outputUris))
        } else {
            val errorMsg = result.exceptionOrNull()?.message ?: "Failed to split PDF file"
            Result.failure(workDataOf(KEY_ERROR to errorMsg))
        }
    }

    companion object {
        const val KEY_INPUT_URI = "input_uri"
        const val KEY_PASSWORD = "password"
        const val KEY_RANGE_STR = "range_str"
        const val KEY_OUTPUT_URIS = "output_uris"
        const val KEY_ERROR = "error"
        const val KEY_PROGRESS = "progress"
    }
}
