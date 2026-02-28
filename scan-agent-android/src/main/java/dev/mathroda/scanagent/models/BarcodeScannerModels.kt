package dev.mathroda.scanagent.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class BarcodeScannerInput(
    val scanType: BarcodeScanType = BarcodeScanType.ALL,
    val enableSound: Boolean = true,
    val enableHaptic: Boolean = true
) : Parcelable

enum class BarcodeScanType {
    BARCODE,
    QR_CODE,
    ALL
}

@Parcelize
sealed class BarcodeScannerResult : Parcelable {
    @Parcelize
    data class Success(
        val rawValue: String,
        val format: Int,
        val scanType: BarcodeScanType
    ) : BarcodeScannerResult()

    @Parcelize
    object Cancelled : BarcodeScannerResult()

    @Parcelize
    data class Error(
        val message: String,
        val errorType: ErrorType
    ) : BarcodeScannerResult() {
        enum class ErrorType {
            VALIDATION_FAILED,
            CAMERA_ERROR,
            PERMISSION_DENIED,
            UNKNOWN
        }
    }
}
