package dev.mathroda.scanagent.camera

import android.util.Size
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import dev.mathroda.scanagent.analyzer.BarcodeImageAnalyzer
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.common.Barcode
import java.util.concurrent.Executor

internal object CameraSetup {

    fun buildPreviewUseCase(rotation: Int): Preview {
        return Preview.Builder()
            .setTargetRotation(rotation)
            .build()
    }

    fun buildImageAnalysisUseCase(
        analysisExecutor: Executor,
        callbackExecutor: Executor,
        rotation: Int,
        analysisResolution: Size,
        scanner: BarcodeScanner,
        onBarcodeDetected: (barcode: Barcode, detectedTimestampNanos: Long) -> Unit
    ): ImageAnalysis {
        val resolutionSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(
                ResolutionStrategy(
                    analysisResolution,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                )
            )
            .build()

        return ImageAnalysis.Builder()
            .setTargetRotation(rotation)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setImageQueueDepth(1)
            .setResolutionSelector(resolutionSelector)
            .build()
            .also {
                it.setAnalyzer(
                    analysisExecutor,
                    BarcodeImageAnalyzer(
                        scanner = scanner,
                        callbackExecutor = callbackExecutor,
                        onBarcodeDetected = onBarcodeDetected
                    )
                )
            }
    }
}
