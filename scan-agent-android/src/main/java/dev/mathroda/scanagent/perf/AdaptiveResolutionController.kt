package dev.mathroda.scanagent.perf

internal class AdaptiveResolutionController(
    private val fallbackTimeoutMs: Long,
) {
    private var escalated = false

    fun shouldEscalate(
        elapsedMs: Long,
        hasValidResult: Boolean,
    ): Boolean {
        if (escalated || hasValidResult || elapsedMs < fallbackTimeoutMs) {
            return false
        }

        escalated = true
        return true
    }

    fun hasEscalated(): Boolean = escalated
}
