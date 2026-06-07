package com.stilbon.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.stilbon.app.data.storage.StorageManager
import com.stilbon.app.data.worker.PdfToImageWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class PdfToImageViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workManager: WorkManager,
    private val storageManager: StorageManager
) : ViewModel() {

    private val _inputUri = MutableStateFlow<Uri?>(null)
    val inputUri: StateFlow<Uri?> = _inputUri.asStateFlow()

    private val _fileName = MutableStateFlow<String?>(null)
    val fileName: StateFlow<String?> = _fileName.asStateFlow()

    private val _isPasswordRequired = MutableStateFlow(false)
    val isPasswordRequired: StateFlow<Boolean> = _isPasswordRequired.asStateFlow()

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()

    private val _outputFormat = MutableStateFlow("PNG")
    val outputFormat: StateFlow<String> = _outputFormat.asStateFlow()

    private val _currentWorkId = MutableStateFlow<UUID?>(null)
    val currentWorkId: StateFlow<UUID?> = _currentWorkId.asStateFlow()

    private val _workInfo = MutableStateFlow<WorkInfo?>(null)
    val workInfo: StateFlow<WorkInfo?> = _workInfo.asStateFlow()

    fun setInputUri(uri: Uri?) {
        _inputUri.value = uri
        if (uri != null) {
            _fileName.value = queryFileName(uri)
            checkIfPasswordRequired(uri)
        } else {
            _fileName.value = null
            _isPasswordRequired.value = false
            _password.value = ""
        }
    }

    fun setOutputFormat(format: String) {
        _outputFormat.value = format
    }

    fun setPassword(password: String) {
        _password.value = password
    }

    private fun queryFileName(uri: Uri): String {
        var name = "Selected_PDF.pdf"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) {
                name = cursor.getString(nameIndex)
            }
        }
        return name
    }

    private fun checkIfPasswordRequired(uri: Uri) {
        viewModelScope.launch {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val doc = com.tom_roush.pdfbox.pdmodel.PDDocument.load(stream)
                    _isPasswordRequired.value = doc.isEncrypted
                    doc.close()
                }
            } catch (e: Exception) {
                _isPasswordRequired.value = true
            }
        }
    }

    fun convertToImages() {
        val uri = _inputUri.value ?: return

        val inputData = workDataOf(
            PdfToImageWorker.KEY_INPUT_URI to uri.toString(),
            PdfToImageWorker.KEY_PASSWORD to _password.value.takeIf { it.isNotEmpty() },
            PdfToImageWorker.KEY_OUTPUT_FORMAT to _outputFormat.value
        )

        val workRequest = OneTimeWorkRequestBuilder<PdfToImageWorker>()
            .setInputData(inputData)
            .addTag("pdf_to_image_task")
            .build()

        _currentWorkId.value = workRequest.id

        viewModelScope.launch {
            workManager.getWorkInfoByIdFlow(workRequest.id).collect { info ->
                _workInfo.value = info
            }
        }

        workManager.enqueue(workRequest)
    }

    fun cancelWork() {
        _currentWorkId.value?.let { id ->
            workManager.cancelWorkById(id)
            _currentWorkId.value = null
            _workInfo.value = null
        }
    }

    fun openFile(uriString: String) {
        try {
            val intent = storageManager.getOpenFileIntent(uriString)
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun shareFile(uriString: String) {
        try {
            val intent = storageManager.getShareFileIntent(uriString)
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun openFolder() {
        try {
            val intent = storageManager.getOpenFolderIntent()
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun reset() {
        _inputUri.value = null
        _fileName.value = null
        _isPasswordRequired.value = false
        _password.value = ""
        _currentWorkId.value = null
        _workInfo.value = null
    }
}
