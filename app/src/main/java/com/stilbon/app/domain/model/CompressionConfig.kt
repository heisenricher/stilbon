package com.stilbon.app.domain.model

sealed class CompressionConfig {
    data class Quality(val qualityPercentage: Int) : CompressionConfig()
    data class TargetSize(val targetSizeBytes: Long) : CompressionConfig()
}
