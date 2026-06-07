package com.stilbon.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.stilbon.app.data.storage.StorageManager
import com.stilbon.app.data.worker.ImageToPdfWorker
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
class ImageToPdfViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workManager: WorkManager,
    private val storageManager: StorageManager
) : ViewModel() {

    private val _selectedImages = MutableStateFlow<List<Uri>>(emptyList())
    val selectedImages: StateFlow<List<Uri>> = _selectedImages.asStateFlow()

    private val _currentWorkId = MutableStateFlow<UUID?>(null)
    val currentWorkId: StateFlow<UUID?> = _currentWorkId.asStateFlow()

    private val _workInfo = MutableStateFlow<WorkInfo?>(null)
    val workInfo: StateFlow<WorkInfo?> = _workInfo.asStateFlow()

    fun addImages(uris: List<Uri>) {
        val currentList = _selectedImages.value.toMutableList()
        currentList.addAll(uris)
        _selectedImages.value = currentList
    }

    fun removeImage(uri: Uri) {
        val currentList = _selectedImages.value.toMutableList()
        currentList.remove(uri)
        _selectedImages.value = currentList
    }

    fun moveImage(fromIndex: Int, toIndex: Int) {
        if (fromIndex in _selectedImages.value.indices && toIndex in _selectedImages.value.indices) {
            val currentList = _selectedImages.value.toMutableList()
            Collections.swap(currentList, fromIndex, toIndex)
            _selectedImages.value = currentList
        }
    }

    fun compileToPdf() {
        val uris = _selectedImages.value
        if (uris.isEmpty()) return

        val uriStrings = uris.map { it.toString() }.toTypedArray()

        val inputData = workDataOf(
            ImageToPdfWorker.KEY_IMAGE_URIS to uriStrings
        )

        val workRequest = OneTimeWorkRequestBuilder<ImageToPdfWorker>()
            .setInputData(inputData)
            .addTag("image_to_pdf_task")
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
        _selectedImages.value = emptyList()
        _currentWorkId.value = null
        _workInfo.value = null
    }
}
