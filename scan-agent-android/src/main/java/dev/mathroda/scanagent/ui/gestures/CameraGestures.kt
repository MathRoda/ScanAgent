package dev.mathroda.scanagent.ui.gestures

import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import java.util.concurrent.TimeUnit


/**
 * Adds pinch-to-zoom gesture support.
 * @param cameraInfo Camera info for current zoom state
 * @param cameraControl Camera control for setting zoom ratio
 */
internal fun Modifier.zoomGesture(
    cameraInfo: CameraInfo?,
    cameraControl: CameraControl?,
    onZoomChanged: (Float) -> Unit = {}
): Modifier = this.pointerInput(Unit) {
    detectTransformGestures { _, _, zoom, _ ->
        val zoomState = cameraInfo?.zoomState?.value ?: return@detectTransformGestures
        val currentZoomRatio = zoomState.zoomRatio
        val minZoom = zoomState.minZoomRatio
        val maxZoom = zoomState.maxZoomRatio
        val delta = (currentZoomRatio * zoom).coerceIn(minZoom, maxZoom)
        cameraControl?.setZoomRatio(delta)
        onZoomChanged(delta)
    }
}

/**
 * Adds tap-to-focus gesture support.
 * @param cameraControl Camera control for focus metering
 * @param previewWidth Width of preview view
 * @param previewHeight Height of preview view
 */
internal fun Modifier.tapToFocusGesture(
    cameraControl: CameraControl?,
    previewWidth: Float,
    previewHeight: Float
): Modifier = this.pointerInput(Unit) {
    detectTapGestures { event: Offset ->
        val factory = SurfaceOrientedMeteringPointFactory(
            previewWidth,
            previewHeight
        )

        val point = factory.createPoint(event.x, event.y)
        val action = FocusMeteringAction
            .Builder(point)
            .setAutoCancelDuration(5, TimeUnit.SECONDS)
            .build()
        cameraControl?.startFocusAndMetering(action)
    }
}
