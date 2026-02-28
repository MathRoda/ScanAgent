package dev.mathroda.scanagent.perf

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveResolutionControllerTest {

    @Test
    fun `should not escalate before timeout`() {
        val controller = AdaptiveResolutionController(fallbackTimeoutMs = 700L)

        val shouldEscalate = controller.shouldEscalate(
            elapsedMs = 699L,
            hasValidResult = false
        )

        assertFalse(shouldEscalate)
        assertFalse(controller.hasEscalated())
    }

    @Test
    fun `should escalate once at timeout when there is no valid result`() {
        val controller = AdaptiveResolutionController(fallbackTimeoutMs = 700L)

        val firstAttempt = controller.shouldEscalate(
            elapsedMs = 700L,
            hasValidResult = false
        )
        val secondAttempt = controller.shouldEscalate(
            elapsedMs = 1100L,
            hasValidResult = false
        )

        assertTrue(firstAttempt)
        assertFalse(secondAttempt)
        assertTrue(controller.hasEscalated())
    }

    @Test
    fun `should not escalate after a valid result`() {
        val controller = AdaptiveResolutionController(fallbackTimeoutMs = 700L)

        val shouldEscalate = controller.shouldEscalate(
            elapsedMs = 1000L,
            hasValidResult = true
        )

        assertFalse(shouldEscalate)
        assertFalse(controller.hasEscalated())
    }
}
