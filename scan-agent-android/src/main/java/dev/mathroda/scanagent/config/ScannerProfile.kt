package dev.mathroda.scanagent.config

import android.util.Size

internal data class ScannerProfile(
    val barcodeFormats: IntArray,
    val initialAnalysisResolution: Size,
    val fallbackAnalysisResolution: Size,
    val fallbackTimeoutMs: Long,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ScannerProfile

        if (fallbackTimeoutMs != other.fallbackTimeoutMs) return false
        if (!barcodeFormats.contentEquals(other.barcodeFormats)) return false
        if (initialAnalysisResolution != other.initialAnalysisResolution) return false
        if (fallbackAnalysisResolution != other.fallbackAnalysisResolution) return false

        return true
    }

    override fun hashCode(): Int {
        var result = fallbackTimeoutMs.hashCode()
        result = 31 * result + barcodeFormats.contentHashCode()
        result = 31 * result + initialAnalysisResolution.hashCode()
        result = 31 * result + fallbackAnalysisResolution.hashCode()
        return result
    }
}
