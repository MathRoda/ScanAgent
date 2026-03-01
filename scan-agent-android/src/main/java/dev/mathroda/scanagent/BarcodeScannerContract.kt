package dev.mathroda.scanagent

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build.VERSION.SDK_INT
import android.os.Parcelable
import androidx.activity.result.contract.ActivityResultContract
import dev.mathroda.scanagent.models.BarcodeScannerInput
import dev.mathroda.scanagent.models.BarcodeScannerResult

class BarcodeScannerContract : ActivityResultContract<BarcodeScannerInput, BarcodeScannerResult>() {

    companion object {
        const val EXTRA_SCAN_TYPE = "com.abellgroup.custom_barcode_scanner.SCAN_TYPE"
        const val EXTRA_ENABLE_SOUND = "com.abellgroup.custom_barcode_scanner.ENABLE_SOUND"

        const val EXTRA_ENABLE_HAPTIC = "com.abellgroup.custom_barcode_scanner.ENABLE_HAPTIC"
        const val EXTRA_RESULT = "com.abellgroup.custom_barcode_scanner.RESULT"
        const val RESULT_ERROR = 2
    }

    override fun createIntent(context: Context, input: BarcodeScannerInput): Intent {
        return Intent(context, BarcodeScannerActivity::class.java).apply {
            putExtra(EXTRA_SCAN_TYPE, input.scanType.name)
            putExtra(EXTRA_ENABLE_SOUND, input.enableSound)
            putExtra(EXTRA_ENABLE_HAPTIC, input.enableHaptic)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): BarcodeScannerResult {
        return when (resultCode) {
            Activity.RESULT_OK -> {
                intent?.parcelable<BarcodeScannerResult>(EXTRA_RESULT)
                    ?: BarcodeScannerResult.Error(
                        message = "Failed to retrieve scan result",
                        errorType = BarcodeScannerResult.Error.ErrorType.UNKNOWN
                    )
            }
            Activity.RESULT_CANCELED -> {
                BarcodeScannerResult.Cancelled
            }
            RESULT_ERROR -> {
                intent?.parcelable<BarcodeScannerResult.Error>(EXTRA_RESULT)
                    ?: BarcodeScannerResult.Error(
                        message = "Unknown error",
                        errorType = BarcodeScannerResult.Error.ErrorType.UNKNOWN
                    )
            }
            else -> {
                BarcodeScannerResult.Error(
                    message = "Unknown result code: $resultCode",
                    errorType = BarcodeScannerResult.Error.ErrorType.UNKNOWN
                )
            }
        }
    }

    private inline fun <reified T : Parcelable> Intent.parcelable(key: String): T? = when {
        SDK_INT >= 33 -> getParcelableExtra(key, T::class.java)
        else -> @Suppress("DEPRECATION") getParcelableExtra(key) as? T
    }
}
