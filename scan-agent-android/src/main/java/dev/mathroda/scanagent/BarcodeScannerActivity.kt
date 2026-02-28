package dev.mathroda.scanagent

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

        setContent {
            BarcodeScannerTheme {
                BarcodeScannerScreen(
                    scanType = scanType,
                    enableSound = enableSound,
                    enableHaptic = enableHaptic,
                    onResult = ::handleScanResult,
                    onCancel = ::handleCancel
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
}
