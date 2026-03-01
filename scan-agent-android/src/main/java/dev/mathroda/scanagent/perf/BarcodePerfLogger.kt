package dev.mathroda.scanagent.perf

import android.util.Log
import dev.mathroda.scanagent.BuildConfig
import java.util.Locale

internal object BarcodePerfLogger {
    private const val TAG = "BarcodePerf"

    fun logDuration(
        stage: String,
        durationNanos: Long,
        scanner: String,
    ) {
        if (!BuildConfig.DEBUG) {
            return
        }

        val durationMs = durationNanos.toDouble() / 1_000_000.0
        Log.d(TAG, "$scanner $stage: ${"%.3f".format(Locale.US, durationMs)}ms")
    }
}
