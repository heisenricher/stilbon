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
import com.stilbon.app.data.worker.MergePdfWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class MergeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workManager: WorkManager,
    private val storageManager: StorageManager
) : ViewModel() {

    private val _selectedPdfs = MutableStateFlow<List<PdfItem>>(emptyList())
    val selectedPdfs: StateFlow<List<PdfItem>> = _selectedPdfs.asStateFlow()

    private val _currentWorkId = MutableStateFlow<UUID?>(null)
    val currentWorkId: StateFlow<UUID?> = _currentWorkId.asStateFlow()

    private val _workInfo = MutableStateFlow<WorkInfo?>(null)
    val workInfo: StateFlow<WorkInfo?> = _workInfo.asStateFlow()

    fun addPdfs(uris: List<Uri>) {
        val currentList = _selectedPdfs.value.toMutableList()
        uris.forEach { uri ->
            val name = queryFileName(uri)
            currentList.add(PdfItem(uri, name))
        }
        _selectedPdfs.value = currentList
    }

    fun removePdf(item: PdfItem) {
        val currentList = _selectedPdfs.value.toMutableList()
        currentList.remove(item)
        _selectedPdfs.value = currentList
    }

    fun movePdf(fromIndex: Int, toIndex: Int) {
        if (fromIndex in _selectedPdfs.value.indices && toIndex in _selectedPdfs.value.indices) {
            val currentList = _selectedPdfs.value.toMutableList()
            Collections.swap(currentList, fromIndex, toIndex)
            _selectedPdfs.value = currentList
        }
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

    fun mergePdfs() {
        val items = _selectedPdfs.value
        if (items.isEmpty()) return

        val uriStrings = items.map { it.uri.toString() }.toTypedArray()

        val inputData = workDataOf(
            MergePdfWorker.KEY_INPUT_URIS to uriStrings
        )

        val workRequest = OneTimeWorkRequestBuilder<MergePdfWorker>()
            .setInputData(inputData)
            .addTag("merge_pdf_task")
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
        _selectedPdfs.value = emptyList()
        _currentWorkId.value = null
        _workInfo.value = null
    }

    data class PdfItem(val uri: Uri, val name: String)
}
