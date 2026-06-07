package com.stilbon.app.domain.repository

import com.stilbon.app.domain.model.CompressionConfig
import com.stilbon.app.domain.model.CompressionProgress

interface PdfRepository {
    
    suspend fun compressPdf(
        inputUriStr: String,
        password: String?,
        config: CompressionConfig,
        onProgress: (CompressionProgress) -> Unit
    ): Result<String>

    suspend fun imageToPdf(
        imageUriStrs: List<String>,
        onProgress: (Float) -> Unit
    ): Result<String>

    suspend fun pdfToImage(
        inputUriStr: String,
        password: String?,
        outputFormat: String, // "PNG", "JPEG", "WEBP"
        onProgress: (Float) -> Unit
    ): Result<List<String>>

    suspend fun mergePdfs(
        inputUriStrs: List<String>,
        onProgress: (Float) -> Unit
    ): Result<String>

    suspend fun splitPdf(
        inputUriStr: String,
        password: String?,
        rangeStr: String,
        onProgress: (Float) -> Unit
    ): Result<List<String>>
}
