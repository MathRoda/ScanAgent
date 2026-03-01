package dev.mathroda.scanagent.config

import android.util.Size
import dev.mathroda.scanagent.models.BarcodeScanType
import com.google.mlkit.vision.barcode.common.Barcode

internal object ScannerProfileResolver {

    private val linearFormats = intArrayOf(
        Barcode.FORMAT_CODE_128,
        Barcode.FORMAT_CODE_39,
        Barcode.FORMAT_CODE_93,
        Barcode.FORMAT_CODABAR,
        Barcode.FORMAT_EAN_8,
        Barcode.FORMAT_EAN_13,
        Barcode.FORMAT_ITF,
        Barcode.FORMAT_UPC_A,
        Barcode.FORMAT_UPC_E
    )

    private val matrixFormats = intArrayOf(
        Barcode.FORMAT_QR_CODE,
        Barcode.FORMAT_AZTEC,
        Barcode.FORMAT_DATA_MATRIX
    )

    private val lowResolution = Size(960, 540)
    private val highResolution = Size(1280, 720)
    private const val FALLBACK_TIMEOUT = 700L

    fun resolve(scanType: BarcodeScanType): ScannerProfile {
        val formats = when (scanType) {
            BarcodeScanType.BARCODE  -> linearFormats
            BarcodeScanType.QR_CODE -> matrixFormats
            BarcodeScanType.ALL -> matrixFormats + linearFormats
        }

        return ScannerProfile(
            barcodeFormats = formats,
            initialAnalysisResolution = lowResolution,
            fallbackAnalysisResolution = highResolution,
            fallbackTimeoutMs = FALLBACK_TIMEOUT
        )
    }
}
