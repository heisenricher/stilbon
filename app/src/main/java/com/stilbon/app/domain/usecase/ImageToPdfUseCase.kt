package com.stilbon.app.domain.usecase

import com.stilbon.app.domain.repository.PdfRepository
import javax.inject.Inject

class ImageToPdfUseCase @Inject constructor(
    private val repository: PdfRepository
) {
    suspend operator fun invoke(
        imageUriStrs: List<String>,
        onProgress: (Float) -> Unit
    ): Result<String> {
        return repository.imageToPdf(imageUriStrs, onProgress)
    }
}
