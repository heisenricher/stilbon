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
class MergePdfWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: PdfRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val inputUris = inputData.getStringArray(KEY_INPUT_URIS)
            ?: return Result.failure(workDataOf(KEY_ERROR to "No PDFs provided to merge"))

        if (inputUris.isEmpty()) {
            return Result.failure(workDataOf(KEY_ERROR to "PDF merge list is empty"))
        }

        setProgress(workDataOf(KEY_PROGRESS to 0.0f))

        val result = repository.mergePdfs(inputUris.toList()) { progress ->
            kotlinx.coroutines.runBlocking {
                setProgress(workDataOf(KEY_PROGRESS to progress))
            }
        }

        return if (result.isSuccess) {
            Result.success(workDataOf(KEY_OUTPUT_URI to result.getOrThrow()))
        } else {
            val errorMsg = result.exceptionOrNull()?.message ?: "Failed to merge PDF files"
            Result.failure(workDataOf(KEY_ERROR to errorMsg))
        }
    }

    companion object {
        const val KEY_INPUT_URIS = "input_uris"
        const val KEY_OUTPUT_URI = "output_uri"
        const val KEY_ERROR = "error"
        const val KEY_PROGRESS = "progress"
    }
}
