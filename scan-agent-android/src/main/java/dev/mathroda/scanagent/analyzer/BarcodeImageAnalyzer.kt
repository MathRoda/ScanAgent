@file:kotlin.OptIn(ExperimentalAtomicApi::class)

package dev.mathroda.scanagent.analyzer

import android.graphics.Rect
import android.media.Image
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executor
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi

internal class BarcodeImageAnalyzer(
    private val scanner: BarcodeScanner,
    private val callbackExecutor: Executor,
    private val onBarcodeDetected: (barcode: Barcode, detectedTimestampNanos: Long) -> Unit,
) : ImageAnalysis.Analyzer {

    private val isProcessing = AtomicBoolean(false)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (!isProcessing.compareAndSet(expectedValue = false, newValue = true)) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image ?: run {
            isProcessing.store(false)
            imageProxy.close()
            return
        }


        val frameCapturedNanos = imageProxy.imageInfo.timestamp

        mediaImage.cropRect = Rect(
            (imageProxy.width * ROI_LEFT).toInt(),
            (imageProxy.height * ROI_TOP).toInt(),
            (imageProxy.width * ROI_RIGHT).toInt(),
            (imageProxy.height * ROI_BOTTOM).toInt()
        )

        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

        scanner.process(image)
            .addOnSuccessListener(callbackExecutor) { barcodes ->
                barcodes.firstOrNull()?.let { barcode ->
                    onBarcodeDetected(barcode, frameCapturedNanos)
                }
            }
            .addOnFailureListener(callbackExecutor) { exception ->
                exception.printStackTrace()
            }
            .addOnCompleteListener(callbackExecutor) {
                isProcessing.store(false)
                imageProxy.close() //
            }
    }

    private fun isBarcodeInsideRoi(
        barcode: Barcode,
        roiLeft: Float,
        roiTop: Float,
        roiRight: Float,
        roiBottom: Float,
    ): Boolean {
        val boundingBox = barcode.boundingBox ?: return false
        return boundingBox.left >= roiLeft &&
            boundingBox.top >= roiTop &&
            boundingBox.right <= roiRight &&
            boundingBox.bottom <= roiBottom
    }

    internal fun dispatchDetectedBarcode(
        barcode: Barcode,
        detectedTimestampNanos: Long
    ) {
        onBarcodeDetected(barcode, detectedTimestampNanos)
    }

    internal fun closeFrame(
        imageProxy: ImageProxy,
        mediaImage: Image?
    ) {
        mediaImage?.close()
        imageProxy.close()
    }

    companion object {
        private const val ROI_LEFT = 0.25f
        private const val ROI_TOP = 0.25f
        private const val ROI_RIGHT = 0.75f
        private const val ROI_BOTTOM = 0.75f
    }
}
