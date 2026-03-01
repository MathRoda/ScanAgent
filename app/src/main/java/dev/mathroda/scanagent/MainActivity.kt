package dev.mathroda.scanagent

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.mathroda.scanagent.models.BarcodeScanType
import dev.mathroda.scanagent.models.BarcodeScannerInput
import dev.mathroda.scanagent.models.BarcodeScannerResult
import dev.mathroda.scanagent.ui.theme.ScanAgentTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScanAgentTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ScannerSampleScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun ScannerSampleScreen(modifier: Modifier = Modifier) {
    var scanResult by remember { mutableStateOf<BarcodeScannerResult?>(null) }
    var pendingScanInput by remember { mutableStateOf<BarcodeScannerInput?>(null) }
    var lastScanInput by remember { mutableStateOf<BarcodeScannerInput?>(null) }

    val scannerLauncher = rememberLauncherForActivityResult(BarcodeScannerContract()) { result ->
        if (result is BarcodeScannerResult.Error &&
            result.errorType == BarcodeScannerResult.Error.ErrorType.PERMISSION_DENIED
        ) {
            pendingScanInput = lastScanInput
        } else {
            scanResult = result
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val input = pendingScanInput
        pendingScanInput = null
        if (granted && input != null) {
            scannerLauncher.launch(input)
        } else if (!granted) {
            scanResult = BarcodeScannerResult.Error(
                message = "Camera permission not granted",
                errorType = BarcodeScannerResult.Error.ErrorType.PERMISSION_DENIED
            )
        }
    }

    LaunchedEffect(pendingScanInput) {
        if (pendingScanInput != null) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Scan Agent Sample",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(onClick = {
                val input = BarcodeScannerInput(scanType = BarcodeScanType.BARCODE)
                lastScanInput = input
                scannerLauncher.launch(input)
            }) {
                Text("Scan Barcode")
            }

            Button(onClick = {
                val input = BarcodeScannerInput(scanType = BarcodeScanType.QR_CODE)
                lastScanInput = input
                scannerLauncher.launch(input)
            }) {
                Text("Scan QR Code")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        scanResult?.let { result ->
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    when (result) {
                        is BarcodeScannerResult.Success -> {
                            Text(
                                text = "Scan Successful",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "Value: ${result.rawValue}")
                            Text(text = "Format: ${result.format}")
                            Text(text = "Type: ${result.scanType}")
                        }
                        is BarcodeScannerResult.Cancelled -> {
                            Text(
                                text = "Scan Cancelled",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        is BarcodeScannerResult.Error -> {
                            Text(
                                text = "Scan Error",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "Error: ${result.message}")
                            Text(text = "Type: ${result.errorType}")
                        }
                    }
                }
            }
        }
    }
}
