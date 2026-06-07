package com.stilbon.app.domain.usecase

import com.stilbon.app.domain.model.CompressionConfig
import com.stilbon.app.domain.model.CompressionProgress
import com.stilbon.app.domain.repository.PdfRepository
import javax.inject.Inject

class CompressPdfUseCase @Inject constructor(
    private val repository: PdfRepository
) {
    suspend operator fun invoke(
        inputUriStr: String,
        password: String?,
        config: CompressionConfig,
        onProgress: (CompressionProgress) -> Unit
    ): Result<String> {
        return repository.compressPdf(inputUriStr, password, config, onProgress)
    }
}
