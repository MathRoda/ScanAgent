package dev.mathroda.scanagent.analyzer

import android.media.Image
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

class BarcodeImageAnalyzerTest {

    @Test
    fun `analyze should close frame immediately when already processing`() {
        val scanner = mockk<BarcodeScanner>(relaxed = true)
        val analyzer = createAnalyzer(scanner)
        val imageProxy = mockk<ImageProxy>(relaxed = true)
        every { imageProxy.close() } just runs
        setProcessingState(analyzer, true)

        analyzer.analyze(imageProxy)

        verify(exactly = 1) { imageProxy.close() }
        verify(exactly = 0) { scanner.process(any<InputImage>()) }
    }

    @Test
    fun `analyze should close image proxy when media image is null`() {
        val scanner = mockk<BarcodeScanner>(relaxed = true)
        val analyzer = createAnalyzer(scanner)
        val imageProxy = mockk<ImageProxy>(relaxed = true)
        every { imageProxy.image } returns null
        every { imageProxy.close() } just runs

        analyzer.analyze(imageProxy)

        verify(exactly = 1) { imageProxy.close() }
        verify(exactly = 0) { scanner.process(any<InputImage>()) }
    }

    @Test
    fun `closeFrame should close both media image and image proxy for completion paths`() {
        val analyzer = createAnalyzer(mockk(relaxed = true))
        val imageProxy = mockk<ImageProxy>(relaxed = true)
        val mediaImage = mockk<Image>(relaxed = true)
        every { imageProxy.close() } just runs
        every { mediaImage.close() } just runs

        analyzer.closeFrame(imageProxy, mediaImage)

        verify(exactly = 1) { mediaImage.close() }
        verify(exactly = 1) { imageProxy.close() }
    }

    @Test
    fun `success callback should report barcode with detected timestamp once`() {
        val scanner = mockk<BarcodeScanner>(relaxed = true)
        val barcode = mockk<Barcode>(relaxed = true)
        var detectedBarcode: Barcode? = null
        var detectedTimestampNanos: Long? = null

        val analyzer = BarcodeImageAnalyzer(
            scanner = scanner,
            callbackExecutor = Executor { runnable -> runnable.run() },
        ) { scannedBarcode, detectedAt ->
            detectedBarcode = scannedBarcode
            detectedTimestampNanos = detectedAt
        }

        analyzer.dispatchDetectedBarcode(
            barcode = barcode,
            detectedTimestampNanos = 123L
        )

        assertSame(barcode, detectedBarcode)
        assertNotNull(detectedTimestampNanos)
        assertEquals(123L, detectedTimestampNanos)
    }

    private fun createAnalyzer(scanner: BarcodeScanner): BarcodeImageAnalyzer {
        return BarcodeImageAnalyzer(
            scanner = scanner,
            callbackExecutor = Executor { runnable -> runnable.run() },
            onBarcodeDetected = { _, _ -> }
        )
    }

    private fun setProcessingState(
        analyzer: BarcodeImageAnalyzer,
        value: Boolean
    ) {
        val field = BarcodeImageAnalyzer::class.java.getDeclaredField("isProcessing")
        field.isAccessible = true
        (field.get(analyzer) as AtomicBoolean).set(value)
    }
}
