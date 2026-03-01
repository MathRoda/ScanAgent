package dev.mathroda.scanagent.ui

import android.os.SystemClock
import android.util.Log
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import dev.mathroda.scanagent.R
import dev.mathroda.scanagent.camera.CameraSetup
import dev.mathroda.scanagent.config.ScannerProfileResolver
import dev.mathroda.scanagent.models.BarcodeScanType
import dev.mathroda.scanagent.perf.AdaptiveResolutionController
import dev.mathroda.scanagent.perf.BarcodePerfLogger
import dev.mathroda.scanagent.ui.components.CloseButton
import dev.mathroda.scanagent.ui.components.FlashButton
import dev.mathroda.scanagent.ui.components.ScannerOverlay
import dev.mathroda.scanagent.ui.components.ToggleFlashButton
import dev.mathroda.scanagent.ui.components.ToggleLayoutButton
import dev.mathroda.scanagent.ui.components.ZoomControls
import dev.mathroda.scanagent.ui.components.rememberBeepPlayer
import dev.mathroda.scanagent.ui.gestures.tapToFocusGesture
import dev.mathroda.scanagent.ui.gestures.zoomGesture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

@Composable
internal fun BarcodeScannerScreen(
    scanType: BarcodeScanType,
    enableSound: Boolean,
    enableHaptic: Boolean,
    onResult: (rawValue: String, format: Int) -> Unit,
    onCancel: () -> Unit,
    onError: (message: String) -> Unit = {}
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val beepPlayer = rememberBeepPlayer(context)

    val scannerProfile = remember(scanType) {
        ScannerProfileResolver.resolve(scanType)
    }

    val barcodeScanner = remember(scanType) {
        BarcodeScanning.getClient(
            buildScannerOptions(scannerProfile.barcodeFormats)
        )
    }

    var preview by remember { mutableStateOf<Preview?>(null) }
    var imageAnalyzer: ImageAnalysis? by remember { mutableStateOf(null) }
    var camera: Camera? by remember { mutableStateOf(null) }
    var cameraInfo: CameraInfo? by remember { mutableStateOf(null) }
    var cameraControl: CameraControl? by remember { mutableStateOf(null) }
    var previewViewContainer: PreviewView? by remember { mutableStateOf(null) }
    var isCameraBound by remember { mutableStateOf(false) }

    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val cameraProvider = cameraProviderFuture.get()
    val mainExecutor = ContextCompat.getMainExecutor(context)
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    var currentAnalysisResolution by remember(scanType) {
        mutableStateOf(scannerProfile.initialAnalysisResolution)
    }
    val adaptiveResolutionController = remember(scanType) {
        AdaptiveResolutionController(scannerProfile.fallbackTimeoutMs)
    }

    val sessionStartNanos = remember(scanType) { SystemClock.elapsedRealtimeNanos() }

    var flashEnabled by remember { mutableStateOf(false) }
    var isFlashToggled by remember { mutableStateOf(false) }
    var isSquareLayout by remember { mutableStateOf(true) }
    var currentZoomLevel by remember { mutableStateOf(1f) }
    var hasScanned by remember { mutableStateOf(false) }
    var barcodeDisplayText by remember { mutableStateOf("") }
    var isBarcodeError by remember { mutableStateOf(false) }
    var shouldPlaySound by remember { mutableStateOf(false) }
    var shouldPlayHaptic by remember { mutableStateOf(false) }
    val minZoomRatio = cameraInfo?.zoomState?.value?.minZoomRatio ?: 1f
    val maxZoomRatio = cameraInfo?.zoomState?.value?.maxZoomRatio ?: 10f

    // Play sound effect when shouldPlaySound is true
    LaunchedEffect(shouldPlaySound) {
        if (shouldPlaySound && enableSound) {
            beepPlayer.start()
            shouldPlaySound = false
        }
    }

    LaunchedEffect(shouldPlayHaptic) {
        if (shouldPlayHaptic && enableHaptic) {
            hapticFeedback.performHapticFeedback(
                HapticFeedbackType.LongPress
            )
        }

        shouldPlayHaptic = false
    }

    // Manage flash toggle state
    LaunchedEffect(isFlashToggled) {
        cameraControl?.enableTorch(isFlashToggled)
    }

    // Manage zoom level
    LaunchedEffect(currentZoomLevel, minZoomRatio, maxZoomRatio) {
        val clampedZoom = currentZoomLevel.coerceIn(minZoomRatio, maxZoomRatio)
        if (clampedZoom != currentZoomLevel) {
            currentZoomLevel = clampedZoom
        } else {
            cameraControl?.setZoomRatio(clampedZoom)
        }
    }

    LaunchedEffect(scanType, hasScanned) {
        if (hasScanned) {
            return@LaunchedEffect
        }

        delay(scannerProfile.fallbackTimeoutMs)
        val elapsedMs = (SystemClock.elapsedRealtimeNanos() - sessionStartNanos) / 1_000_000L
        if (adaptiveResolutionController.shouldEscalate(elapsedMs, hasScanned)) {
            currentAnalysisResolution = scannerProfile.fallbackAnalysisResolution
        }
    }

    fun startCamera(
        previewView: PreviewView,
        analysisResolution: Size
    ) {
        try {
            val rotation = previewView.display.rotation
            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                .build()

            preview = CameraSetup.buildPreviewUseCase(rotation)
            imageAnalyzer = CameraSetup.buildImageAnalysisUseCase(
                analysisExecutor = analysisExecutor,
                callbackExecutor = mainExecutor,
                rotation = rotation,
                analysisResolution = analysisResolution,
                scanner = barcodeScanner
            ) { barcodeData, detectedTimestampNanos ->
                if (hasScanned) {
                    return@buildImageAnalysisUseCase
                }

                val rawValue = barcodeData.rawValue.orEmpty().trim()
                if (rawValue.isEmpty() || barcodeDisplayText == rawValue) {
                    return@buildImageAnalysisUseCase
                }

                hasScanned = true

                val reportedTimestampNanos = SystemClock.elapsedRealtimeNanos()
                BarcodePerfLogger.logDuration(
                    stage = "detected->reported",
                    durationNanos = reportedTimestampNanos - detectedTimestampNanos,
                    scanner = "Custom"
                )

                scope.launch(Dispatchers.Main.immediate) {
                    onResult(rawValue, barcodeData.format)
                }

                // Non-critical UI updates after reporting callback.
                isBarcodeError = false
                barcodeDisplayText = rawValue
                shouldPlaySound = true
                shouldPlayHaptic = true
            }

            cameraProvider.unbindAll()

            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner, cameraSelector, preview, imageAnalyzer
            )
            preview?.surfaceProvider = previewView.surfaceProvider
            isCameraBound = true

            cameraControl = camera?.cameraControl
            cameraInfo = camera?.cameraInfo
            currentZoomLevel = cameraInfo?.zoomState?.value?.zoomRatio
                ?.coerceIn(minZoomRatio, maxZoomRatio)
                ?: currentZoomLevel
        } catch (e: Exception) {
            Log.e("BarcodeScannerScreen", "Use case binding failed", e)
            onError(e.message ?: "Camera binding failed")
        }
    }

    LaunchedEffect(currentAnalysisResolution, isCameraBound, previewViewContainer) {
        val previewView = previewViewContainer ?: return@LaunchedEffect
        if (!isCameraBound) {
            return@LaunchedEffect
        }

        startCamera(
            previewView = previewView,
            analysisResolution = currentAnalysisResolution
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraProvider.unbindAll()
            barcodeScanner.close()
            analysisExecutor.shutdown()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val layoutDirection = LocalLayoutDirection.current
        val safeDrawingPadding = WindowInsets.systemBars.asPaddingValues()
        val compactWidth = maxWidth < 360.dp
        val compactHeight = maxHeight < 700.dp
        val isLandscape = maxWidth > maxHeight

        val horizontalPadding = when {
            compactWidth -> 12.dp
            maxWidth < 600.dp -> 16.dp
            else -> 24.dp
        }
        val controlsStartPadding =
            safeDrawingPadding.calculateStartPadding(layoutDirection) + horizontalPadding
        val controlsEndPadding =
            safeDrawingPadding.calculateEndPadding(layoutDirection) + horizontalPadding
        val topPadding = safeDrawingPadding.calculateTopPadding() + if (compactHeight) 8.dp else 16.dp
        val bottomPadding =
            safeDrawingPadding.calculateBottomPadding() + if (compactHeight) 12.dp else 20.dp

        val squareViewfinderSize = minOf(
            maxWidth * if (isLandscape) 0.42f else 0.72f,
            maxHeight * if (isLandscape) 0.72f else 0.42f
        ).coerceIn(180.dp, 520.dp)

        val rectangleViewfinderWidth = minOf(
            maxWidth * if (isLandscape) 0.55f else 0.86f,
            maxHeight * if (isLandscape) 0.78f else 0.62f
        ).coerceIn(220.dp, 680.dp)

        val rectangleViewfinderHeight = (rectangleViewfinderWidth * if (isLandscape) 0.36f else 0.45f)
            .coerceIn(120.dp, 220.dp)

        val viewfinderWidth = if (isSquareLayout) squareViewfinderSize else rectangleViewfinderWidth
        val viewfinderHeight = if (isSquareLayout) squareViewfinderSize else rectangleViewfinderHeight

        val topButtonSize = if (compactWidth) 40.dp else 48.dp
        val flashButtonSize = if (compactWidth || compactHeight) 56.dp else 64.dp
        val zoomButtonWidth = if (compactWidth || compactHeight) 48.dp else 56.dp
        val zoomButtonHeight = if (compactWidth || compactHeight) 36.dp else 40.dp
        val zoomSpacing = if (compactWidth) 8.dp else 12.dp
        val controlsVerticalSpacing = if (compactHeight) 8.dp else 12.dp
        val overlayStrokeWidth = if (compactWidth || compactHeight) 3.dp else 4.dp
        val overlayCornerRadius = if (isSquareLayout) {
            (viewfinderWidth * 0.08f).coerceIn(12.dp, 24.dp)
        } else {
            16.dp
        }
        val barcodeTextOffset = (viewfinderHeight / 2f) + if (compactHeight) 12.dp else 20.dp

        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).also {
                        previewViewContainer = it
                    }

                    previewView.scaleType = PreviewView.ScaleType.FILL_CENTER

                    cameraProviderFuture.addListener({
                        try {
                            startCamera(
                                previewView = previewView,
                                analysisResolution = currentAnalysisResolution
                            )
                        } catch (exc: Exception) {
                            Log.e("BarcodeScannerScreen", "Use case binding failed", exc)
                            onError(exc.message ?: "Camera binding failed")
                        }
                    }, mainExecutor)

                    previewView
                }
            )

            ScannerOverlay(
                viewfinderWidth = viewfinderWidth,
                viewfinderHeight = viewfinderHeight,
                strokeWidth = overlayStrokeWidth,
                cornerRadius = overlayCornerRadius,
                strokeColor = Color.White,
                isHighlighted = !isBarcodeError && hasScanned
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zoomGesture(
                        cameraInfo = cameraInfo,
                        cameraControl = cameraControl,
                        onZoomChanged = { zoomRatio ->
                            currentZoomLevel = zoomRatio.coerceIn(minZoomRatio, maxZoomRatio)
                        }
                    )
                    .tapToFocusGesture(
                        cameraControl,
                        previewViewContainer?.width?.toFloat() ?: 0f,
                        previewViewContainer?.height?.toFloat() ?: 0f
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(
                        start = controlsStartPadding,
                        end = controlsEndPadding,
                        top = topPadding
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CloseButton(
                    buttonSize = topButtonSize,
                    onClick = onCancel
                )

                ToggleLayoutButton(
                    buttonSize = topButtonSize,
                    isSquareLayout = isSquareLayout,
                    onClick = {
                        isSquareLayout = !isSquareLayout
                    }
                )

                ToggleFlashButton(
                    buttonSize = topButtonSize,
                    isFlashOn = isFlashToggled,
                    onClick = {
                        isFlashToggled = !isFlashToggled
                    }
                )
            }

            if (barcodeDisplayText.isNotEmpty()) {
                Text(
                    text = barcodeDisplayText,
                    style = if (compactWidth) {
                        MaterialTheme.typography.bodySmall
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = if (isBarcodeError) MaterialTheme.colorScheme.error else Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = -barcodeTextOffset)
                        .padding(horizontal = horizontalPadding * 2)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = controlsStartPadding,
                        end = controlsEndPadding,
                        bottom = bottomPadding
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(controlsVerticalSpacing)
            ) {
                ZoomControls(
                    modifier = Modifier.fillMaxWidth(),
                    currentZoomLevel = currentZoomLevel,
                    minZoomRatio = minZoomRatio,
                    maxZoomRatio = maxZoomRatio,
                    hapticsEnabled = enableHaptic,
                    buttonWidth = zoomButtonWidth,
                    buttonHeight = zoomButtonHeight,
                    itemSpacing = zoomSpacing,
                    onZoomChange = { newZoom ->
                        currentZoomLevel = newZoom
                    }
                )

                FlashButton(
                    buttonSize = flashButtonSize,
                    isFlashOn = flashEnabled || isFlashToggled,
                    onFlashPress = {
                        cameraControl?.enableTorch(true)
                        flashEnabled = true
                    },
                    onFlashRelease = {
                        cameraControl?.enableTorch(isFlashToggled)
                        flashEnabled = false
                    }
                )

                Text(
                    text = stringResource(R.string.scanner_developed_by_am8_team),
                    style = if (compactHeight) {
                        MaterialTheme.typography.labelSmall
                    } else {
                        MaterialTheme.typography.labelMedium
                    },
                    color = Color.White
                )
            }
        }
    }
}

private fun buildScannerOptions(barcodeFormats: IntArray): BarcodeScannerOptions {
    if (barcodeFormats.isEmpty()) {
        return BarcodeScannerOptions.Builder()
            .enableAllPotentialBarcodes()
            .build()
    }

    val firstFormat = barcodeFormats.first()
    val remainingFormats = if (barcodeFormats.size > 1) {
        barcodeFormats.copyOfRange(1, barcodeFormats.size)
    } else {
        intArrayOf()
    }

    return BarcodeScannerOptions.Builder()
        .setBarcodeFormats(firstFormat, *remainingFormats)
        .build()
}
