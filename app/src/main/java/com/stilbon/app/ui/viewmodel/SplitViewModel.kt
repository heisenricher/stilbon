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
import com.stilbon.app.data.worker.SplitPdfWorker
import com.stilbon.app.domain.util.PageRangeParser
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class SplitViewModel @Inject constructor(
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

    private val _rangeText = MutableStateFlow("1-2")
    val rangeText: StateFlow<String> = _rangeText.asStateFlow()

    private val _validationError = MutableStateFlow<String?>(null)
    val validationError: StateFlow<String?> = _validationError.asStateFlow()

    private val _currentWorkId = MutableStateFlow<UUID?>(null)
    val currentWorkId: StateFlow<UUID?> = _currentWorkId.asStateFlow()

    private val _workInfo = MutableStateFlow<WorkInfo?>(null)
    val workInfo: StateFlow<WorkInfo?> = _workInfo.asStateFlow()

    private var totalPagesCount = 0

    fun setInputUri(uri: Uri?) {
        _inputUri.value = uri
        if (uri != null) {
            _fileName.value = queryFileName(uri)
            checkIfPasswordRequiredAndGetPageCount(uri)
        } else {
            _fileName.value = null
            _isPasswordRequired.value = false
            _password.value = ""
            totalPagesCount = 0
            _validationError.value = null
        }
    }

    fun setRangeText(text: String) {
        _rangeText.value = text
        validateRange(text)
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

    private fun checkIfPasswordRequiredAndGetPageCount(uri: Uri) {
        viewModelScope.launch {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val doc = com.tom_roush.pdfbox.pdmodel.PDDocument.load(stream)
                    _isPasswordRequired.value = doc.isEncrypted
                    totalPagesCount = doc.numberOfPages
                    doc.close()
                }
                // Once we have pages count, validate range
                validateRange(_rangeText.value)
            } catch (e: Exception) {
                // If it fails (usually encrypted), password is required
                _isPasswordRequired.value = true
                _validationError.value = "Password required to determine page range limits"
            }
        }
    }

    private fun validateRange(text: String) {
        if (_isPasswordRequired.value && _password.value.isEmpty()) {
            _validationError.value = "Please enter PDF password first"
            return
        }
        
        if (totalPagesCount == 0) {
            // Need page count first
            return
        }

        try {
            PageRangeParser.parse(text, totalPagesCount)
            _validationError.value = null
        } catch (e: IllegalArgumentException) {
            _validationError.value = e.message
        } catch (e: Exception) {
            _validationError.value = "Invalid page range format"
        }
    }

    fun onPasswordEntered() {
        val uri = _inputUri.value ?: return
        viewModelScope.launch {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val doc = com.tom_roush.pdfbox.pdmodel.PDDocument.load(stream, _password.value)
                    totalPagesCount = doc.numberOfPages
                    doc.close()
                    _validationError.value = null
                    validateRange(_rangeText.value)
                }
            } catch (e: Exception) {
                _validationError.value = "Invalid password"
            }
        }
    }

    fun splitPdf() {
        val uri = _inputUri.value ?: return
        
        // Re-validate just in case
        validateRange(_rangeText.value)
        if (_validationError.value != null) return

        val inputData = workDataOf(
            SplitPdfWorker.KEY_INPUT_URI to uri.toString(),
            SplitPdfWorker.KEY_PASSWORD to _password.value.takeIf { it.isNotEmpty() },
            SplitPdfWorker.KEY_RANGE_STR to _rangeText.value
        )

        val workRequest = OneTimeWorkRequestBuilder<SplitPdfWorker>()
            .setInputData(inputData)
            .addTag("split_pdf_task")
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
        _rangeText.value = "1-2"
        _validationError.value = null
        _currentWorkId.value = null
        _workInfo.value = null
        totalPagesCount = 0
    }
}
