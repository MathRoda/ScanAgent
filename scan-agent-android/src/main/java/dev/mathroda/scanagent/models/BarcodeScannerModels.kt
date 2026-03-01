package dev.mathroda.scanagent.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Configuration input for the barcode scanner.
 *
 * @property scanType The type of codes to scan (barcode, QR, or all). Defaults to [BarcodeScanType.ALL].
 * @property enableSound Whether to play a sound on successful scan. Defaults to `true`.
 * @property enableHaptic Whether to trigger haptic feedback on successful scan. Defaults to `true`.
 */
@Parcelize
data class BarcodeScannerInput(
    val scanType: BarcodeScanType = BarcodeScanType.ALL,
    val enableSound: Boolean = true,
    val enableHaptic: Boolean = true
) : Parcelable

/**
 * Defines which category of codes the scanner should recognize.
 */
enum class BarcodeScanType {
    /** Linear barcode formats (Code 128, EAN-13, UPC-A, etc.). */
    BARCODE,
    /** Matrix/2D formats (QR Code, Aztec, Data Matrix). */
    QR_CODE,
    /** All supported barcode and QR formats. */
    ALL
}

/**
 * Sealed result hierarchy returned by [dev.mathroda.scanagent.ScanAgentContract].
 */
@Parcelize
sealed class BarcodeScannerResult : Parcelable {
    /**
     * A barcode was successfully scanned.
     *
     * @property rawValue The decoded string content of the barcode.
     * @property format The ML Kit barcode format constant (e.g., `Barcode.FORMAT_QR_CODE`).
     * @property scanType The [BarcodeScanType] that was active when this code was scanned.
     */
    @Parcelize
    data class Success(
        val rawValue: String,
        val format: Int,
        val scanType: BarcodeScanType
    ) : BarcodeScannerResult()

    /** The user cancelled the scanner without scanning a code. */
    @Parcelize
    object Cancelled : BarcodeScannerResult()

    /**
     * An error occurred during scanning.
     *
     * @property message A human-readable error description.
     * @property errorType The category of error that occurred.
     */
    @Parcelize
    data class Error(
        val message: String,
        val errorType: ErrorType
    ) : BarcodeScannerResult() {
        /** Categories of errors that can occur during scanning. */
        enum class ErrorType {
            /** A camera hardware or initialization error. */
            CAMERA_ERROR,
            /** The user denied the camera permission. */
            PERMISSION_DENIED,
            /** An unexpected error. */
            UNKNOWN
        }
    }
}
