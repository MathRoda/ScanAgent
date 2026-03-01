package dev.mathroda.scanagent

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import dev.mathroda.scanagent.models.BarcodeScanType
import dev.mathroda.scanagent.models.BarcodeScannerResult
import dev.mathroda.scanagent.ui.BarcodeScannerScreen
import dev.mathroda.scanagent.ui.theme.BarcodeScannerTheme

class BarcodeScannerActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Extract input from Intent
        val scanType = try {
            BarcodeScanType.valueOf(
                intent.getStringExtra(BarcodeScannerContract.EXTRA_SCAN_TYPE)
                    ?: BarcodeScanType.BARCODE.name
            )
        } catch (e: IllegalArgumentException) {
            BarcodeScanType.BARCODE
        }

        val enableSound = intent.getBooleanExtra(
            BarcodeScannerContract.EXTRA_ENABLE_SOUND,
            true
        )

        val enableHaptic = intent.getBooleanExtra(
            BarcodeScannerContract.EXTRA_ENABLE_HAPTIC,
            true
        )

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            handleError(
                message = "Camera permission not granted",
                errorType = BarcodeScannerResult.Error.ErrorType.PERMISSION_DENIED
            )
            return
        }

        setContent {
            BarcodeScannerTheme {
                BarcodeScannerScreen(
                    scanType = scanType,
                    enableSound = enableSound,
                    enableHaptic = enableHaptic,
                    onResult = ::handleScanResult,
                    onCancel = ::handleCancel,
                    onError = { msg ->
                        handleError(msg, BarcodeScannerResult.Error.ErrorType.CAMERA_ERROR)
                    }
                )
            }
        }
    }

    private fun handleScanResult(rawValue: String, format: Int) {
        val scanType = try {
            BarcodeScanType.valueOf(
                intent.getStringExtra(BarcodeScannerContract.EXTRA_SCAN_TYPE)
                    ?: BarcodeScanType.BARCODE.name
            )
        } catch (e: IllegalArgumentException) {
            BarcodeScanType.BARCODE
        }

        val result = BarcodeScannerResult.Success(
            rawValue = rawValue,
            format = format,
            scanType = scanType
        )

        val resultIntent = Intent().apply {
            putExtra(BarcodeScannerContract.EXTRA_RESULT, result)
        }

        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private fun handleCancel() {
        setResult(RESULT_CANCELED)
        finish()
    }

    private fun handleError(message: String, errorType: BarcodeScannerResult.Error.ErrorType) {
        val error = BarcodeScannerResult.Error(
            message = message,
            errorType = errorType
        )
        val resultIntent = Intent().apply {
            putExtra(BarcodeScannerContract.EXTRA_RESULT, error)
        }
        setResult(BarcodeScannerContract.RESULT_ERROR, resultIntent)
        finish()
    }
}
