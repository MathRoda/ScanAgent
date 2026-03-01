package dev.mathroda.scanagent.ui.components

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropLandscape
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.mathroda.scanagent.R
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt


/**
 * Flash button with press & hold functionality.
 */
@Composable
internal fun FlashButton(
    modifier: Modifier = Modifier,
    isFlashOn: Boolean,
    buttonSize: Dp = 64.dp,
    onFlashPress: () -> Unit,
    onFlashRelease: () -> Unit
) {
    Surface(
        modifier = modifier
            .size(buttonSize)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onFlashPress()
                        // Wait for release
                        tryAwaitRelease()
                        onFlashRelease()
                    }
                )
            },
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = BorderStroke(2.dp, Color.White),
        contentColor = Color.White
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = if (isFlashOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                contentDescription = "Flash",
                modifier = Modifier.size(buttonSize * 0.5f)
            )
        }
    }
}

@Composable
internal fun CloseButton(
    modifier: Modifier = Modifier,
    buttonSize: Dp = 48.dp,
    onClick: () -> Unit
) {
    IconButton(
        modifier = modifier
            .size(buttonSize),
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = Color.White,
        )
    ) {
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = "Close"
        )
    }
}

/**
 * Toggle flash button at top-right corner.
 */
@Composable
internal fun ToggleFlashButton(
    modifier: Modifier = Modifier,
    buttonSize: Dp = 48.dp,
    isFlashOn: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        modifier = modifier
            .size(buttonSize),
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = Color.White,
        )
    ) {
        Icon(
            imageVector = if (isFlashOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
            contentDescription = "Toggle Flash"
        )
    }
}

/**
 * Toggle layout button to switch between square and rectangle viewfinder.
 */
@Composable
internal fun ToggleLayoutButton(
    modifier: Modifier = Modifier,
    buttonSize: Dp = 48.dp,
    isSquareLayout: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        modifier = modifier
            .size(buttonSize),
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = Color.White,
        )
    ) {
        Icon(
            imageVector = if (isSquareLayout) Icons.Outlined.CropSquare else Icons.Outlined.CropLandscape,
            contentDescription = "Toggle Layout"
        )
    }
}

/**
 * Progressive zoom controls with discrete presets and long-press precision slider.
 */
@Composable
internal fun ZoomControls(
    modifier: Modifier = Modifier,
    currentZoomLevel: Float,
    minZoomRatio: Float,
    maxZoomRatio: Float,
    hapticsEnabled: Boolean = true,
    buttonWidth: Dp = 56.dp,
    buttonHeight: Dp = 40.dp,
    itemSpacing: Dp = 12.dp,
    onZoomChange: (Float) -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val zoomLevels = remember(minZoomRatio, maxZoomRatio) {
        buildZoomPresets(
            minZoomRatio = minZoomRatio,
            maxZoomRatio = maxZoomRatio
        )
    }

    if (zoomLevels.isEmpty()) {
        return
    }

    val windowSize = minOf(ZOOM_PRESET_WINDOW_SIZE, zoomLevels.size)
    val maxWindowStart = (zoomLevels.size - windowSize).coerceAtLeast(0)

    var windowStart by remember(zoomLevels, windowSize) {
        mutableIntStateOf(initialWindowStart(zoomLevels, windowSize))
    }

    LaunchedEffect(maxWindowStart) {
        if (windowStart > maxWindowStart) {
            windowStart = maxWindowStart
        }
    }

    val snappedPresetIndex by remember(currentZoomLevel, zoomLevels) {
        derivedStateOf { findSnappedPresetIndex(currentZoomLevel, zoomLevels) }
    }

    LaunchedEffect(snappedPresetIndex, windowSize, maxWindowStart) {
        val index = snappedPresetIndex ?: return@LaunchedEffect
        if (index < windowStart || index > windowStart + windowSize - 1) {
            windowStart = centerWindowAroundIndex(
                index = index,
                windowSize = windowSize,
                maxWindowStart = maxWindowStart
            )
        }
    }

    var expandedState by remember { mutableStateOf<ExpandedZoomState?>(null) }
    var stripWidthPx by remember { mutableFloatStateOf(1f) }
    var boxLayoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val expansionProgress by animateFloatAsState(
        targetValue = if (expandedState == null) 0f else 1f,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "zoom-controls-expansion"
    )

    val visibleZoomLevels = remember(zoomLevels, windowStart, windowSize) {
        zoomLevels.subList(windowStart, windowStart + windowSize)
    }

    val fallbackStripWidthPx = with(LocalDensity.current) {
        val itemCount = visibleZoomLevels.size
        val totalWidth = (buttonWidth * itemCount) + (itemSpacing * (itemCount - 1).coerceAtLeast(0))
        totalWidth.toPx().coerceAtLeast(1f)
    }
    val dragSpanPx = stripWidthPx.coerceAtLeast(fallbackStripWidthPx)
    val sliderPaddingPx = with(LocalDensity.current) { 8.dp.toPx() }

    Box(
        modifier = modifier
            .height(buttonHeight + 44.dp)
            .onSizeChanged { size ->
                stripWidthPx = size.width.toFloat().coerceAtLeast(1f)
            }
            .onGloballyPositioned { boxLayoutCoordinates = it },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.graphicsLayer {
                alpha = 1f - expansionProgress
                val shrink = 1f - (0.08f * expansionProgress)
                scaleX = shrink
                scaleY = shrink
            },
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.3f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
            val closestVisibleIndex = visibleZoomLevels.indices.minByOrNull { i ->
                abs(visibleZoomLevels[i] - currentZoomLevel)
            } ?: -1

            visibleZoomLevels.forEachIndexed { visibleIndex, presetZoom ->
                val globalIndex = windowStart + visibleIndex
                val isSelected = visibleIndex == closestVisibleIndex
                // Calculate anchor fraction based on where the preset sits in the 1x-5x range
                val fixedRangeStart = 1f.coerceAtLeast(minZoomRatio)
                val fixedRangeEnd = 5f.coerceAtMost(maxZoomRatio)
                val anchorFraction = zoomToFraction(
                    value = presetZoom,
                    rangeStart = fixedRangeStart,
                    anchorZoom = 2f,
                    rangeEnd = fixedRangeEnd
                )

                var buttonLayoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

                Box(
                    modifier = Modifier
                        .size(buttonWidth)
                        .onGloballyPositioned { buttonLayoutCoordinates = it }
                        .pointerInput(zoomLevels, dragSpanPx, hapticsEnabled, windowStart) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val longPress = awaitLongPressOrCancellation(down.id)

                                if (longPress == null) {
                                    onZoomChange(presetZoom)
                                    windowStart = shiftWindowForOuterTap(
                                        currentWindowStart = windowStart,
                                        maxWindowStart = maxWindowStart,
                                        windowSize = windowSize,
                                        tappedVisibleIndex = visibleIndex,
                                        visibleCount = visibleZoomLevels.size
                                    )
                                    return@awaitEachGesture
                                }

                                val anchorRange = 1f.coerceAtLeast(minZoomRatio) to 5f.coerceAtMost(maxZoomRatio)
                                val currentFraction = zoomToFraction(
                                    value = currentZoomLevel,
                                    rangeStart = anchorRange.first,
                                    anchorZoom = 2f,
                                    rangeEnd = anchorRange.second
                                )

                                expandedState = ExpandedZoomState(
                                    anchorZoom = 2f,
                                    rangeStart = anchorRange.first,
                                    rangeEnd = anchorRange.second,
                                    anchorFraction = 0.5f
                                )

                                var lastZoom = currentZoomLevel
                                val gestureStartX = longPress.position.x

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break

                                    if (!change.pressed) {
                                        val snappedZoom = snapToPresetIfClose(
                                            value = lastZoom,
                                            zoomLevels = zoomLevels
                                        )
                                        if (snappedZoom != null && abs(snappedZoom - lastZoom) >= 0.001f) {
                                            onZoomChange(snappedZoom)
                                            lastZoom = snappedZoom
                                        }

                                        expandedState = null
                                        val targetIndex = zoomLevels.indexOfFirst {
                                            abs(it - lastZoom) < 0.001f
                                        }
                                        if (targetIndex >= 0) {
                                            windowStart = centerWindowAroundIndex(
                                                index = targetIndex,
                                                windowSize = windowSize,
                                                maxWindowStart = maxWindowStart
                                            )
                                        }

                                        change.consume()
                                        break
                                    }

                                    val boxCoords = boxLayoutCoordinates
                                    val btnCoords = buttonLayoutCoordinates
                                    val fraction = if (boxCoords != null && btnCoords != null) {
                                        val fingerInBox = boxCoords.localPositionOf(btnCoords, change.position)
                                        val boxWidth = boxCoords.size.width.toFloat()
                                        val sliderWidth = boxWidth * 0.75f
                                        val sliderStart = (boxWidth - sliderWidth) / 2f
                                        val canvasStart = sliderStart + sliderPaddingPx
                                        val canvasWidth = (sliderWidth - 2 * sliderPaddingPx).coerceAtLeast(1f)
                                        ((fingerInBox.x - canvasStart) / canvasWidth).coerceIn(0f, 1f)
                                    } else {
                                        (currentFraction + ((change.position.x - gestureStartX) / dragSpanPx)).coerceIn(0f, 1f)
                                    }
                                    val nextZoom = fractionToZoom(
                                        fraction = fraction,
                                        rangeStart = anchorRange.first,
                                        anchorZoom = 2f,
                                        rangeEnd = anchorRange.second
                                    )

                                    if (abs(nextZoom - lastZoom) >= 0.001f) {
                                        onZoomChange(nextZoom)
                                        if (
                                            hapticsEnabled &&
                                            crossesPresetBoundary(lastZoom, nextZoom, zoomLevels)
                                        ) {
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.TextHandleMove
                                            )
                                        }
                                        lastZoom = nextZoom
                                    }

                                    change.consume()
                                }
                            }
                        }
                        .then(
                            if (isSelected) Modifier.border(
                                width = 1.5.dp,
                                color = Color.White.copy(alpha = 0.7f),
                                shape = CircleShape
                            ) else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isSelected) formatZoom(currentZoomLevel) else formatZoom(presetZoom),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = Color.White
                    )
                }
            }
        }
        }

        val expanded = expandedState
        if (expanded != null) {
            ExpandedZoomSlider(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .graphicsLayer {
                        alpha = expansionProgress
                        val safeScale = expansionProgress.coerceIn(0.15f, 1f)
                        scaleX = safeScale
                        scaleY = 0.92f + (0.08f * expansionProgress)
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    },
                currentZoomLevel = currentZoomLevel,
                rangeStart = expanded.rangeStart,
                rangeEnd = expanded.rangeEnd,
                anchorZoom = expanded.anchorZoom,
                allZoomLevels = zoomLevels
            )
        }
    }
}

@Composable
internal fun ExpandedZoomSlider(
    modifier: Modifier,
    currentZoomLevel: Float,
    rangeStart: Float,
    rangeEnd: Float,
    anchorZoom: Float,
    allZoomLevels: List<Float>
) {
    val currentFraction = zoomToFraction(
        value = currentZoomLevel,
        rangeStart = rangeStart,
        anchorZoom = anchorZoom,
        rangeEnd = rangeEnd
    )
    val labelWidth = 62.dp

    BoxWithConstraints(
        modifier = modifier.padding(horizontal = 8.dp)
    ) {
        val labelOffsetX = ((maxWidth * currentFraction) - (labelWidth / 2f))
            .coerceIn(0.dp, (maxWidth - labelWidth).coerceAtLeast(0.dp))

        Text(
            text = formatZoom(currentZoomLevel),
            style = MaterialTheme.typography.labelLarge,
            color = Color.Black,
            modifier = Modifier
                .offset(x = labelOffsetX)
                .background(color = Color.White, shape = RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 34.dp)
                .height(26.dp)
        ) {
            val trackHeight = 8.dp.toPx()
            val trackTop = (size.height - trackHeight) / 2f
            val cornerRadius = trackHeight / 2f
            val trackCenterY = trackTop + (trackHeight / 2f)

            drawRoundRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(cornerRadius, cornerRadius)
            )

            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(cornerRadius, cornerRadius)
            )

            val tickTop = trackTop - 6.dp.toPx()
            val tickBottom = trackTop + trackHeight + 6.dp.toPx()
            val tickStroke = 1.5.dp.toPx()

            allZoomLevels.forEach { preset ->
                if (preset in rangeStart..rangeEnd) {
                    val tickFraction = zoomToFraction(
                        value = preset,
                        rangeStart = rangeStart,
                        anchorZoom = anchorZoom,
                        rangeEnd = rangeEnd
                    )
                    val tickX = size.width * tickFraction
                    drawLine(
                        color = Color.White.copy(alpha = 0.68f),
                        start = Offset(tickX, tickTop),
                        end = Offset(tickX, tickBottom),
                        strokeWidth = tickStroke
                    )
                }
            }

            val knobX = size.width * currentFraction
            drawCircle(
                color = Color.White,
                radius = 9.dp.toPx(),
                center = Offset(knobX, trackCenterY)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.85f),
                radius = 4.dp.toPx(),
                center = Offset(knobX, trackCenterY)
            )
        }
    }
}

private data class ExpandedZoomState(
    val anchorZoom: Float,
    val rangeStart: Float,
    val rangeEnd: Float,
    val anchorFraction: Float
)

private const val ZOOM_PRESET_WINDOW_SIZE = 3

private fun buildZoomPresets(minZoomRatio: Float, maxZoomRatio: Float): List<Float> {
    val lowerBound = minOf(minZoomRatio, maxZoomRatio)
    val upperBound = maxOf(minZoomRatio, maxZoomRatio)
    return listOf(1f, 2f, 5f).filter { it in lowerBound..upperBound }
}

private fun roundZoom(value: Float): Float {
    return (value * 10f).roundToInt() / 10f
}

private fun initialWindowStart(zoomLevels: List<Float>, windowSize: Int): Int {
    val maxWindowStart = (zoomLevels.size - windowSize).coerceAtLeast(0)
    val aroundOneXIndex = zoomLevels.indexOfLast { it <= 1f }.coerceAtLeast(0)
    return centerWindowAroundIndex(
        index = aroundOneXIndex,
        windowSize = windowSize,
        maxWindowStart = maxWindowStart
    )
}

private fun centerWindowAroundIndex(
    index: Int,
    windowSize: Int,
    maxWindowStart: Int
): Int {
    return (index - (windowSize / 2)).coerceIn(0, maxWindowStart)
}

private fun findSnappedPresetIndex(
    currentZoomLevel: Float,
    zoomLevels: List<Float>
): Int? {
    if (zoomLevels.isEmpty()) return null

    val nearestIndex = zoomLevels.indices.minByOrNull { index ->
        abs(zoomLevels[index] - currentZoomLevel)
    } ?: return null

    val nearestValue = zoomLevels[nearestIndex]
    return if (abs(nearestValue - currentZoomLevel) <= snapThreshold(nearestValue)) {
        nearestIndex
    } else {
        null
    }
}

private fun isPresetSelected(
    currentZoomLevel: Float,
    presetZoom: Float
): Boolean {
    val threshold = snapThreshold(presetZoom) * 0.6f
    return abs(currentZoomLevel - presetZoom) <= threshold
}

private fun shiftWindowForOuterTap(
    currentWindowStart: Int,
    maxWindowStart: Int,
    windowSize: Int,
    tappedVisibleIndex: Int,
    visibleCount: Int
): Int {
    val shiftStep = (windowSize - 2).coerceAtLeast(1)
    return when {
        tappedVisibleIndex == visibleCount - 1 && currentWindowStart < maxWindowStart -> {
            (currentWindowStart + shiftStep).coerceAtMost(maxWindowStart)
        }
        tappedVisibleIndex == 0 && currentWindowStart > 0 -> {
            (currentWindowStart - shiftStep).coerceAtLeast(0)
        }
        else -> currentWindowStart
    }
}

private fun fractionToZoom(
    fraction: Float,
    rangeStart: Float,
    anchorZoom: Float,
    rangeEnd: Float
): Float {
    val clampedFraction = fraction.coerceIn(0f, 1f)
    val minRange = minOf(rangeStart, rangeEnd)
    val maxRange = maxOf(rangeStart, rangeEnd)

    val value = when {
        abs(maxRange - minRange) < 0.001f -> minRange
        abs(anchorZoom - minRange) < 0.001f -> lerp(minRange, maxRange, clampedFraction)
        abs(maxRange - anchorZoom) < 0.001f -> lerp(minRange, maxRange, clampedFraction)
        clampedFraction <= 0.5f -> {
            lerp(minRange, anchorZoom, clampedFraction / 0.5f)
        }
        else -> {
            lerp(anchorZoom, maxRange, (clampedFraction - 0.5f) / 0.5f)
        }
    }

    return value.coerceIn(minRange, maxRange)
}

private fun lerp(
    start: Float,
    stop: Float,
    amount: Float
): Float {
    val clampedAmount = amount.coerceIn(0f, 1f)
    return start + ((stop - start) * clampedAmount)
}

private fun zoomToFraction(
    value: Float,
    rangeStart: Float,
    anchorZoom: Float,
    rangeEnd: Float
): Float {
    val minRange = minOf(rangeStart, rangeEnd)
    val maxRange = maxOf(rangeStart, rangeEnd)
    val clampedValue = value.coerceIn(minRange, maxRange)

    return when {
        abs(maxRange - minRange) < 0.001f -> 0.5f
        abs(anchorZoom - minRange) < 0.001f -> {
            ((clampedValue - minRange) / (maxRange - minRange)).coerceIn(0f, 1f)
        }
        abs(maxRange - anchorZoom) < 0.001f -> {
            ((clampedValue - minRange) / (maxRange - minRange)).coerceIn(0f, 1f)
        }
        clampedValue <= anchorZoom -> {
            (0.5f * ((clampedValue - minRange) / (anchorZoom - minRange))).coerceIn(0f, 0.5f)
        }
        else -> {
            (0.5f + (0.5f * ((clampedValue - anchorZoom) / (maxRange - anchorZoom)))).coerceIn(0.5f, 1f)
        }
    }
}

private fun snapToPresetIfClose(
    value: Float,
    zoomLevels: List<Float>
): Float? {
    if (zoomLevels.isEmpty()) return null

    val nearestPreset = zoomLevels.minByOrNull { abs(it - value) } ?: return null
    return if (abs(nearestPreset - value) <= snapThreshold(nearestPreset)) {
        nearestPreset
    } else {
        null
    }
}

private fun crossesPresetBoundary(
    previousZoom: Float,
    currentZoom: Float,
    zoomLevels: List<Float>
): Boolean {
    if (abs(previousZoom - currentZoom) < 0.001f) return false

    val low = minOf(previousZoom, currentZoom)
    val high = maxOf(previousZoom, currentZoom)

    return zoomLevels.any { preset ->
        preset > low && preset <= high
    }
}

private fun snapThreshold(zoom: Float): Float {
    return (zoom * 0.04f).coerceIn(0.05f, 0.9f)
}

private fun formatZoom(zoom: Float): String {
    val roundedZoom = if (zoom >= 10f) {
        zoom.roundToInt().toFloat()
    } else {
        roundZoom(zoom)
    }
    val isWholeNumber = abs(roundedZoom - roundedZoom.roundToInt()) < 0.05f
    return if (isWholeNumber) {
        "${roundedZoom.roundToInt()}x"
    } else {
        String.format(Locale.CANADA, "%.1fx", roundedZoom)
    }
}

/**
 * Scanner overlay with semi-transparent background and clear center cutout.
 *
 * Features:
 * - Semi-transparent black background (50% opacity)
 * - Rounded rectangle frame with stroke around the scanning area
 * - Clear center for viewfinder
 * - Highlighted state for visual feedback
 * - Supports both square (QR code) and rectangle (Code 128) layouts
 *
 * @param viewfinderWidth Width of the clear scanning area
 * @param viewfinderHeight Height of the clear scanning area
 * @param strokeWidth Width of the frame stroke around the viewfinder
 * @param cornerRadius Corner radius for rounded frame
 * @param strokeColor Color of the frame stroke
 * @param isHighlighted Whether to show highlighted state (e.g., on successful scan)
 */
@Composable
internal fun ScannerOverlay(
    modifier: Modifier = Modifier,
    viewfinderWidth: Dp = 256.dp,
    viewfinderHeight: Dp = 256.dp,
    strokeWidth: Dp = 4.dp,
    cornerRadius: Dp = 16.dp,
    strokeColor: Color = Color.Gray,
    isHighlighted: Boolean = false
) {
    val viewfinderWidthPx = with(LocalDensity.current) { viewfinderWidth.toPx() }
    val viewfinderHeightPx = with(LocalDensity.current) { viewfinderHeight.toPx() }
    val strokeWidthPx = with(LocalDensity.current) { strokeWidth.toPx() }
    val cornerRadiusPx = with(LocalDensity.current) { cornerRadius.toPx() }
    val innerCornerRadiusPx = with(LocalDensity.current) { (cornerRadius - strokeWidth).toPx() }

    val backgroundColor = Color.Black.copy(alpha = 0.5f)
    val frameColor = if (isHighlighted) Color.Green else strokeColor

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height

        // Calculate center position for the frame
        val centerX = canvasWidth / 2f
        val centerY = canvasHeight / 2f

        // Outer frame (with stroke)
        val outerLeft = centerX - viewfinderWidthPx / 2f
        val outerTop = centerY - viewfinderHeightPx / 2f
        val outerRight = centerX + viewfinderWidthPx / 2f
        val outerBottom = centerY + viewfinderHeightPx / 2f

        // Inner frame (clear area)
        val innerLeft = outerLeft + strokeWidthPx
        val innerTop = outerTop + strokeWidthPx
        val innerRight = outerRight - strokeWidthPx
        val innerBottom = outerBottom - strokeWidthPx

        // Step 1: Draw semi-transparent background
        drawRect(
            color = backgroundColor,
            size = size
        )

        // Step 2: Draw outer frame with stroke color
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(outerLeft, outerTop),
            size = Size(viewfinderWidthPx, viewfinderHeightPx),
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
        )

        // Step 3: Cut out the inner area (clear for scanning)
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(innerLeft, innerTop),
            size = Size(innerRight - innerLeft, innerBottom - innerTop),
            cornerRadius = CornerRadius(innerCornerRadiusPx, innerCornerRadiusPx),
            blendMode = BlendMode.Clear
        )
    }
}

@Composable
internal fun rememberBeepPlayer(context: Context): MediaPlayer {
    val player = remember {
        MediaPlayer.create(context, R.raw.beep_sound)
    }

    DisposableEffect(Unit) {
        onDispose { player.release() }
    }
    return player
}
