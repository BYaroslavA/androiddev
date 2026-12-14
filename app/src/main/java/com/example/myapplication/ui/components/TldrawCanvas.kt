package com.example.myapplication.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.example.myapplication.canvas.ShapeRenderer
import com.example.myapplication.model.CanvasShape
import com.example.myapplication.model.Point2D
import com.example.myapplication.ui.CameraState
import kotlin.math.abs

@Composable
fun TldrawCanvas(
    shapes: List<CanvasShape>,
    draftShape: CanvasShape?,
    selectedIds: Set<String>,
    marqueeRect: Rect?,
    eraserTrail: List<Point2D>,
    markedForEraseIds: Set<String>,
    camera: CameraState,
    showGrid: Boolean,
    isDarkCanvas: Boolean,
    onCanvasSizeChanged: (IntSize) -> Unit,
    onPointerDown: (Offset, Float, Float) -> Unit,
    onPointerMove: (Offset, Offset, Float, Float) -> Unit,
    onPointerUp: () -> Unit,
    onCancelSingleTouch: () -> Unit,
    onTransformCamera: (Offset, Offset, Float, Float, Float) -> Unit,
    onDoubleTap: (Offset, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val currentSize by rememberUpdatedState(canvasSize)
    val currentOnPointerDown by rememberUpdatedState(onPointerDown)
    val currentOnPointerMove by rememberUpdatedState(onPointerMove)
    val currentOnPointerUp by rememberUpdatedState(onPointerUp)
    val currentOnCancelSingle by rememberUpdatedState(onCancelSingleTouch)
    val currentOnTransform by rememberUpdatedState(onTransformCamera)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)

    val bgColor = if (isDarkCanvas) Color(0xFF0F172A) else Color(0xFFF9FAFB)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .onSizeChanged { size ->
                canvasSize = size
                onCanvasSizeChanged(size)
            }
            .pointerInput(Unit) {
                var lastTapTime = 0L
                var lastTapPos = Offset.Zero

                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val w = currentSize.width.toFloat().coerceAtLeast(1f)
                    val h = currentSize.height.toFloat().coerceAtLeast(1f)
                    val downTime = System.currentTimeMillis()
                    val downPos = firstDown.position

                    var isMultiTouch = false
                    var movedBeyondTap = false
                    var previousCentroidSize = 0f

                    currentOnPointerDown(downPos, w, h)

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) {
                            break
                        }

                        if (pressed.size >= 2) {
                            if (!isMultiTouch) {
                                isMultiTouch = true
                                movedBeyondTap = true
                                currentOnCancelSingle()
                                previousCentroidSize = event.calculateCentroidSize(useCurrent = false)
                            }
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = false)
                            val centroidSize = event.calculateCentroidSize(useCurrent = false)

                            if (centroid != Offset.Unspecified &&
                                (abs(zoomChange - 1f) > 0.001f ||
                                    panChange != Offset.Zero ||
                                    abs(centroidSize - previousCentroidSize) > 0.5f)
                            ) {
                                currentOnTransform(centroid, panChange, zoomChange, w, h)
                            }
                            previousCentroidSize = centroidSize
                            event.changes.forEach { it.consume() }
                        } else if (!isMultiTouch) {
                            val change = pressed.first()
                            val delta = change.position - change.previousPosition
                            if ((change.position - downPos).getDistance() > 10f) {
                                movedBeyondTap = true
                            }
                            if (change.positionChanged()) {
                                currentOnPointerMove(change.position, delta, w, h)
                                change.consume()
                            }
                        }
                    }

                    if (!isMultiTouch) {
                        val upTime = System.currentTimeMillis()
                        val isQuickTap = !movedBeyondTap && (upTime - downTime) < 260L
                        if (isQuickTap &&
                            (upTime - lastTapTime) < 320L &&
                            (downPos - lastTapPos).getDistance() < 48f
                        ) {
                            currentOnPointerUp()
                            currentOnDoubleTap(downPos, w, h)
                            lastTapTime = 0L
                        } else {
                            currentOnPointerUp()
                            if (isQuickTap) {
                                lastTapTime = upTime
                                lastTapPos = downPos
                            } else {
                                lastTapTime = 0L
                            }
                        }
                    }
                }
            }
    ) {
        if (showGrid) {
            ShapeRenderer.drawDotGrid(
                scope = this,
                panX = camera.panX,
                panY = camera.panY,
                zoom = camera.zoom,
                isDarkCanvas = isDarkCanvas
            )
        }

        withTransform({
            translate(left = size.width / 2f, top = size.height / 2f)
            scale(scaleX = camera.zoom, scaleY = camera.zoom, pivot = Offset.Zero)
            translate(left = camera.panX, top = camera.panY)
        }) {
            for (shape in shapes) {
                val alpha = if (shape.id in markedForEraseIds) 0.22f else 1f
                ShapeRenderer.drawShape(
                    scope = this,
                    shape = shape,
                    isDarkCanvas = isDarkCanvas,
                    alphaMultiplier = alpha
                )
            }

            if (draftShape != null) {
                ShapeRenderer.drawShape(
                    scope = this,
                    shape = draftShape,
                    isDarkCanvas = isDarkCanvas
                )
            }

            if (marqueeRect != null) {
                ShapeRenderer.drawMarqueeRect(this, marqueeRect, camera.zoom)
            }

            if (eraserTrail.isNotEmpty()) {
                ShapeRenderer.drawEraserTrail(this, eraserTrail, camera.zoom)
            }

            if (selectedIds.isNotEmpty()) {
                val selectedShapes = shapes.filter { it.id in selectedIds }
                ShapeRenderer.drawSelectionOverlay(this, selectedShapes, camera.zoom)
            }
        }
    }
}
