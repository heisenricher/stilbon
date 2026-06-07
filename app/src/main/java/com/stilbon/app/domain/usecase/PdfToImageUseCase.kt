package com.stilbon.app.domain.usecase

import com.stilbon.app.domain.repository.PdfRepository
import javax.inject.Inject

class PdfToImageUseCase @Inject constructor(
    private val repository: PdfRepository
) {
    suspend operator fun invoke(
        inputUriStr: String,
        password: String?,
        outputFormat: String,
        onProgress: (Float) -> Unit
    ): Result<List<String>> {
        return repository.pdfToImage(inputUriStr, password, outputFormat, onProgress)
    }
}
