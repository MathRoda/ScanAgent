package dev.mathroda.scanagent.config

import dev.mathroda.scanagent.models.BarcodeScanType
import com.google.mlkit.vision.barcode.common.Barcode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class ScannerProfileResolverTest {

    @Test
    fun `barcode profile should include expected linear formats`() {
        val profile = ScannerProfileResolver.resolve(BarcodeScanType.BARCODE)

        assertArrayEquals(
            intArrayOf(
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_CODABAR,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E
            ),
            profile.barcodeFormats
        )
        assertEquals(700L, profile.fallbackTimeoutMs)
    }

    @Test
    fun `swo profile should reuse linear formats`() {
        val profile = ScannerProfileResolver.resolve(BarcodeScanType.SWO)

        assertArrayEquals(
            ScannerProfileResolver.resolve(BarcodeScanType.BARCODE).barcodeFormats,
            profile.barcodeFormats
        )
    }

    @Test
    fun `qr profile should include expected matrix formats`() {
        val profile = ScannerProfileResolver.resolve(BarcodeScanType.QR_CODE)

        assertArrayEquals(
            intArrayOf(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_AZTEC,
                Barcode.FORMAT_DATA_MATRIX
            ),
            profile.barcodeFormats
        )
    }
}
