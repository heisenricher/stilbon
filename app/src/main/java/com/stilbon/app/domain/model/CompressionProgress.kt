package com.stilbon.app.domain.model

sealed class CompressionProgress {
    object Idle : CompressionProgress()
    data class Analyzing(val progress: Float) : CompressionProgress()
    data class CompressingImages(val progress: Float) : CompressionProgress()
    data class OptimizingStructure(val progress: Float) : CompressionProgress()
    data class Finalizing(val progress: Float) : CompressionProgress()
    data class Success(
        val outputPath: String, 
        val originalSize: Long, 
        val compressedSize: Long
    ) : CompressionProgress()
    data class Error(val message: String) : CompressionProgress()
}
