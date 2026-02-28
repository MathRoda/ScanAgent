package dev.mathroda.scanagent.validation

import dev.mathroda.scanagent.models.BarcodeScanType
import com.google.mlkit.vision.barcode.common.Barcode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeValidatorTest {

    @Test
    fun `barcode accepts digits with linear format`() {
        val result = BarcodeValidator.validate(
            rawValue = "12345678",
            barcodeFormat = Barcode.FORMAT_CODE_128,
            scanType = BarcodeScanType.BARCODE
        )

        assertTrue(result is ValidationResult.Valid)
        assertEquals(
            Barcode.FORMAT_CODE_128,
            (result as ValidationResult.Valid).format
        )
    }

    @Test
    fun `barcode rejects matrix format even if digits`() {
        val result = BarcodeValidator.validate(
            rawValue = "12345678",
            barcodeFormat = Barcode.FORMAT_QR_CODE,
            scanType = BarcodeScanType.BARCODE
        )

        assertTrue(result is ValidationResult.Invalid)
        assertEquals(
            "The barcode reading is not a valid device number. Please make sure you are scanning a device barcode.",
            (result as ValidationResult.Invalid).errorMessage
        )
    }

    @Test
    fun `barcode rejects non-digit payload`() {
        val result = BarcodeValidator.validate(
            rawValue = "ABC12345",
            barcodeFormat = Barcode.FORMAT_CODE_128,
            scanType = BarcodeScanType.BARCODE
        )

        assertTrue(result is ValidationResult.Invalid)
        assertEquals(
            "The barcode reading is not a valid device number. Please make sure you are scanning a device barcode.",
            (result as ValidationResult.Invalid).errorMessage
        )
    }

    @Test
    fun `swo accepts A plus seven digits`() {
        val result = BarcodeValidator.validate(
            rawValue = "A1234567",
            barcodeFormat = Barcode.FORMAT_CODE_128,
            scanType = BarcodeScanType.SWO
        )

        assertTrue(result is ValidationResult.Valid)
        assertEquals(
            Barcode.FORMAT_CODE_128,
            (result as ValidationResult.Valid).format
        )
    }

    @Test
    fun `swo accepts 96 prefix with digits`() {
        val result = BarcodeValidator.validate(
            rawValue = "96123456",
            barcodeFormat = Barcode.FORMAT_CODE_128,
            scanType = BarcodeScanType.SWO
        )

        assertTrue(result is ValidationResult.Valid)
        assertEquals(
            Barcode.FORMAT_CODE_128,
            (result as ValidationResult.Valid).format
        )
    }

    @Test
    fun `swo rejects invalid payload`() {
        val result = BarcodeValidator.validate(
            rawValue = "95123456",
            barcodeFormat = Barcode.FORMAT_CODE_128,
            scanType = BarcodeScanType.SWO
        )

        assertTrue(result is ValidationResult.Invalid)
        assertEquals(
            "The barcode reading is not a valid ticket number. Please make sure you are scanning a ticket barcode.",
            (result as ValidationResult.Invalid).errorMessage
        )
    }

    @Test
    fun `qr accepts supported matrix format`() {
        val result = BarcodeValidator.validate(
            rawValue = "HELLO",
            barcodeFormat = Barcode.FORMAT_DATA_MATRIX,
            scanType = BarcodeScanType.QR_CODE
        )

        assertTrue(result is ValidationResult.Valid)
        assertEquals(
            Barcode.FORMAT_DATA_MATRIX,
            (result as ValidationResult.Valid).format
        )
    }

    @Test
    fun `qr rejects blank payload`() {
        val result = BarcodeValidator.validate(
            rawValue = "  ",
            barcodeFormat = Barcode.FORMAT_QR_CODE,
            scanType = BarcodeScanType.QR_CODE
        )

        assertTrue(result is ValidationResult.Invalid)
        assertEquals(
            "QR code is empty. Please scan again.",
            (result as ValidationResult.Invalid).errorMessage
        )
    }

    @Test
    fun `qr rejects unsupported format`() {
        val result = BarcodeValidator.validate(
            rawValue = "HELLO",
            barcodeFormat = Barcode.FORMAT_CODE_128,
            scanType = BarcodeScanType.QR_CODE
        )

        assertTrue(result is ValidationResult.Invalid)
        assertEquals(
            "The barcode reading was invalid. Please scan again.",
            (result as ValidationResult.Invalid).errorMessage
        )
    }
}
