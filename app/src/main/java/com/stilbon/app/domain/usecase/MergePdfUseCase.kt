package com.stilbon.app.domain.usecase

import com.stilbon.app.domain.repository.PdfRepository
import javax.inject.Inject

class MergePdfUseCase @Inject constructor(
    private val repository: PdfRepository
) {
    suspend operator fun invoke(
        inputUriStrs: List<String>,
        onProgress: (Float) -> Unit
    ): Result<String> {
        return repository.mergePdfs(inputUriStrs, onProgress)
    }
}
