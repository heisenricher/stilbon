package com.stilbon.app.domain.usecase

import com.stilbon.app.domain.repository.PdfRepository
import javax.inject.Inject

class SplitPdfUseCase @Inject constructor(
    private val repository: PdfRepository
) {
    suspend operator fun invoke(
        inputUriStr: String,
        password: String?,
        rangeStr: String,
        onProgress: (Float) -> Unit
    ): Result<List<String>> {
        return repository.splitPdf(inputUriStr, password, rangeStr, onProgress)
    }
}
