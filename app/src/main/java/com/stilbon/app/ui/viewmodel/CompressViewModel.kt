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
import com.stilbon.app.data.worker.CompressPdfWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class CompressViewModel @Inject constructor(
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

    private val _mode = MutableStateFlow(CompressMode.QUALITY)
    val mode: StateFlow<CompressMode> = _mode.asStateFlow()

    private val _qualityValue = MutableStateFlow(70f)
    val qualityValue: StateFlow<Float> = _qualityValue.asStateFlow()

    private val _targetSizeText = MutableStateFlow("2.0")
    val targetSizeText: StateFlow<String> = _targetSizeText.asStateFlow()

    private val _targetSizeUnit = MutableStateFlow(SizeUnit.MB)
    val targetSizeUnit: StateFlow<SizeUnit> = _targetSizeUnit.asStateFlow()

    // WorkManager monitoring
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

    fun setMode(mode: CompressMode) {
        _mode.value = mode
    }

    fun setQuality(quality: Float) {
        _qualityValue.value = quality
    }

    fun setTargetSizeText(text: String) {
        _targetSizeText.value = text
    }

    fun setTargetSizeUnit(unit: SizeUnit) {
        _targetSizeUnit.value = unit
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
        // Run a lightweight check to see if the PDF is encrypted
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

    fun startCompression() {
        val uri = _inputUri.value ?: return
        
        val targetBytes = if (_mode.value == CompressMode.TARGET_SIZE) {
            val multiplier = when (_targetSizeUnit.value) {
                SizeUnit.KB -> 1024L
                SizeUnit.MB -> 1024L * 1024L
            }
            val floatVal = _targetSizeText.value.toFloatOrNull() ?: 2.0f
            (floatVal * multiplier).toLong()
        } else {
            0L
        }

        val inputData = workDataOf(
            CompressPdfWorker.KEY_INPUT_URI to uri.toString(),
            CompressPdfWorker.KEY_PASSWORD to _password.value.takeIf { it.isNotEmpty() },
            CompressPdfWorker.KEY_CONFIG_TYPE to if (_mode.value == CompressMode.TARGET_SIZE) {
                CompressPdfWorker.TYPE_TARGET_SIZE
            } else {
                CompressPdfWorker.TYPE_QUALITY
            },
            CompressPdfWorker.KEY_CONFIG_VALUE to if (_mode.value == CompressMode.TARGET_SIZE) {
                targetBytes
            } else {
                _qualityValue.value.toLong()
            }
        )

        val workRequest = OneTimeWorkRequestBuilder<CompressPdfWorker>()
            .setInputData(inputData)
            .addTag("compress_pdf_task")
            .build()

        _currentWorkId.value = workRequest.id
        
        // Observe WorkInfo in viewModel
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

    enum class CompressMode {
        QUALITY, TARGET_SIZE
    }

    enum class SizeUnit {
        KB, MB
    }
}
