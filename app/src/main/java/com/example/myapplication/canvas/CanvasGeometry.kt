package com.example.myapplication.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.myapplication.model.CanvasShape
import com.example.myapplication.model.Point2D
import com.example.myapplication.model.ShapeType
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class HandleType {
    TOP_LEFT,
    TOP,
    TOP_RIGHT,
    RIGHT,
    BOTTOM_RIGHT,
    BOTTOM,
    BOTTOM_LEFT,
    LEFT,
    LINE_START,
    LINE_END
}

object CanvasGeometry {

    fun screenToWorld(
        screen: Offset,
        panX: Float,
        panY: Float,
        zoom: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): Offset {
        val wx = (screen.x - canvasWidth / 2f) / zoom - panX
        val wy = (screen.y - canvasHeight / 2f) / zoom - panY
        return Offset(wx, wy)
    }

    fun worldToScreen(
        world: Offset,
        panX: Float,
        panY: Float,
        zoom: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): Offset {
        val sx = (world.x + panX) * zoom + canvasWidth / 2f
        val sy = (world.y + panY) * zoom + canvasHeight / 2f
        return Offset(sx, sy)
    }

    fun shapeBounds(shape: CanvasShape): Rect {
        return Rect(
            left = shape.x,
            top = shape.y,
            right = shape.x + max(1f, shape.width),
            bottom = shape.y + max(1f, shape.height)
        )
    }

    fun combinedBounds(shapes: List<CanvasShape>): Rect? {
        if (shapes.isEmpty()) return null
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (shape in shapes) {
            val b = shapeBounds(shape)
            minX = min(minX, b.left)
            minY = min(minY, b.top)
            maxX = max(maxX, b.right)
            maxY = max(maxY, b.bottom)
        }
        return Rect(minX, minY, maxX, maxY)
    }

    fun lineEndpointsWorld(shape: CanvasShape): Pair<Offset, Offset> {
        val start = shape.points.firstOrNull()
        val end = shape.points.lastOrNull()
        return if (start != null && end != null && shape.points.size >= 2) {
            Offset(shape.x + start.x, shape.y + start.y) to
                Offset(shape.x + end.x, shape.y + end.y)
        } else {
            Offset(shape.x, shape.y) to Offset(shape.x + shape.width, shape.y + shape.height)
        }
    }

    fun buildLineShape(
        base: CanvasShape,
        startWorld: Offset,
        endWorld: Offset
    ): CanvasShape {
        val minX = min(startWorld.x, endWorld.x)
        val minY = min(startWorld.y, endWorld.y)
        val w = max(1f, abs(endWorld.x - startWorld.x))
        val h = max(1f, abs(endWorld.y - startWorld.y))
        return base.copy(
            x = minX,
            y = minY,
            width = w,
            height = h,
            points = listOf(
                Point2D(startWorld.x - minX, startWorld.y - minY),
                Point2D(endWorld.x - minX, endWorld.y - minY)
            ),
            updatedAt = System.currentTimeMillis()
        )
    }

    fun normalizeFreehand(
        base: CanvasShape,
        worldPoints: List<Point2D>
    ): CanvasShape {
        if (worldPoints.isEmpty()) return base
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (p in worldPoints) {
            minX = min(minX, p.x)
            minY = min(minY, p.y)
            maxX = max(maxX, p.x)
            maxY = max(maxY, p.y)
        }
        val w = max(4f, maxX - minX)
        val h = max(4f, maxY - minY)
        val relative = worldPoints.map { Point2D(it.x - minX, it.y - minY) }
        return base.copy(
            x = minX,
            y = minY,
            width = w,
            height = h,
            points = relative,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun hitTestHandle(
        shape: CanvasShape,
        worldPoint: Offset,
        zoom: Float
    ): HandleType? {
        val tolerance = 24f / zoom
        if (shape.type == ShapeType.ARROW || shape.type == ShapeType.LINE) {
            val (start, end) = lineEndpointsWorld(shape)
            if (hypot(worldPoint.x - start.x, worldPoint.y - start.y) <= tolerance) {
                return HandleType.LINE_START
            }
            if (hypot(worldPoint.x - end.x, worldPoint.y - end.y) <= tolerance) {
                return HandleType.LINE_END
            }
            return null
        }

        val rect = shapeBounds(shape)
        val handles = listOf(
            HandleType.TOP_LEFT to Offset(rect.left, rect.top),
            HandleType.TOP to Offset(rect.center.x, rect.top),
            HandleType.TOP_RIGHT to Offset(rect.right, rect.top),
            HandleType.RIGHT to Offset(rect.right, rect.center.y),
            HandleType.BOTTOM_RIGHT to Offset(rect.right, rect.bottom),
            HandleType.BOTTOM to Offset(rect.center.x, rect.bottom),
            HandleType.BOTTOM_LEFT to Offset(rect.left, rect.bottom),
            HandleType.LEFT to Offset(rect.left, rect.center.y)
        )
        var best: HandleType? = null
        var bestDist = Float.POSITIVE_INFINITY
        for ((type, pos) in handles) {
            val d = hypot(worldPoint.x - pos.x, worldPoint.y - pos.y)
            if (d <= tolerance && d < bestDist) {
                bestDist = d
                best = type
            }
        }
        return best
    }

    fun hitTestShapes(
        shapes: List<CanvasShape>,
        worldPoint: Offset,
        zoom: Float
    ): CanvasShape? {
        val tolerance = max(14f / zoom, 8f)
        for (i in shapes.lastIndex downTo 0) {
            val shape = shapes[i]
            if (isPointHittingShape(shape, worldPoint, tolerance)) {
                return shape
            }
        }
        return null
    }

    fun isPointHittingShape(
        shape: CanvasShape,
        point: Offset,
        tolerance: Float
    ): Boolean {
        return when (shape.type) {
            ShapeType.FREEHAND, ShapeType.HIGHLIGHT -> {
                val strokePad = tolerance + shape.strokeSize.strokeWidth / 2f
                if (shape.points.size == 1) {
                    val p = shape.points[0]
                    hypot(point.x - (shape.x + p.x), point.y - (shape.y + p.y)) <= strokePad
                } else {
                    for (i in 0 until shape.points.size - 1) {
                        val a = Offset(shape.x + shape.points[i].x, shape.y + shape.points[i].y)
                        val b = Offset(shape.x + shape.points[i + 1].x, shape.y + shape.points[i + 1].y)
                        if (distanceToSegment(point, a, b) <= strokePad) return true
                    }
                    false
                }
            }

            ShapeType.ARROW, ShapeType.LINE -> {
                val (a, b) = lineEndpointsWorld(shape)
                val strokePad = tolerance + shape.strokeSize.strokeWidth / 2f
                distanceToSegment(point, a, b) <= strokePad
            }

            ShapeType.ELLIPSE -> {
                val rx = max(1f, shape.width / 2f) + tolerance
                val ry = max(1f, shape.height / 2f) + tolerance
                val dx = point.x - shape.centerX
                val dy = point.y - shape.centerY
                (dx * dx) / (rx * rx) + (dy * dy) / (ry * ry) <= 1f
            }

            ShapeType.DIAMOND -> {
                val rx = max(1f, shape.width / 2f) + tolerance
                val ry = max(1f, shape.height / 2f) + tolerance
                val dx = abs(point.x - shape.centerX)
                val dy = abs(point.y - shape.centerY)
                dx / rx + dy / ry <= 1f
            }

            ShapeType.TRIANGLE -> {
                val rect = shapeBounds(shape).inflate(tolerance)
                val top = Offset(rect.center.x, rect.top)
                val bottomRight = Offset(rect.right, rect.bottom)
                val bottomLeft = Offset(rect.left, rect.bottom)
                pointInTriangle(point, top, bottomRight, bottomLeft)
            }

            ShapeType.RECTANGLE, ShapeType.TEXT, ShapeType.NOTE -> {
                shapeBounds(shape).inflate(tolerance).contains(point)
            }
        }
    }

    fun shapesIntersectingRect(shapes: List<CanvasShape>, rect: Rect): List<CanvasShape> {
        val norm = Rect(
            min(rect.left, rect.right),
            min(rect.top, rect.bottom),
            max(rect.left, rect.right),
            max(rect.top, rect.bottom)
        )
        return shapes.filter { shape ->
            shapeBounds(shape).overlaps(norm)
        }
    }

    fun resizeShape(
        original: CanvasShape,
        handle: HandleType,
        worldDelta: Offset
    ): CanvasShape {
        if (original.type == ShapeType.ARROW || original.type == ShapeType.LINE) {
            val (start, end) = lineEndpointsWorld(original)
            return when (handle) {
                HandleType.LINE_START -> buildLineShape(original, start + worldDelta, end)
                HandleType.LINE_END -> buildLineShape(original, start, end + worldDelta)
                else -> original
            }
        }

        val minSize = 24f
        var left = original.x
        var top = original.y
        var right = original.x + original.width
        var bottom = original.y + original.height

        when (handle) {
            HandleType.TOP_LEFT -> {
                left = min(right - minSize, left + worldDelta.x)
                top = min(bottom - minSize, top + worldDelta.y)
            }
            HandleType.TOP -> {
                top = min(bottom - minSize, top + worldDelta.y)
            }
            HandleType.TOP_RIGHT -> {
                right = max(left + minSize, right + worldDelta.x)
                top = min(bottom - minSize, top + worldDelta.y)
            }
            HandleType.RIGHT -> {
                right = max(left + minSize, right + worldDelta.x)
            }
            HandleType.BOTTOM_RIGHT -> {
                right = max(left + minSize, right + worldDelta.x)
                bottom = max(top + minSize, bottom + worldDelta.y)
            }
            HandleType.BOTTOM -> {
                bottom = max(top + minSize, bottom + worldDelta.y)
            }
            HandleType.BOTTOM_LEFT -> {
                left = min(right - minSize, left + worldDelta.x)
                bottom = max(top + minSize, bottom + worldDelta.y)
            }
            HandleType.LEFT -> {
                left = min(right - minSize, left + worldDelta.x)
            }
            HandleType.LINE_START, HandleType.LINE_END -> Unit
        }

        val newWidth = max(minSize, right - left)
        val newHeight = max(minSize, bottom - top)

        val scaledPoints = if (
            (original.type == ShapeType.FREEHAND || original.type == ShapeType.HIGHLIGHT) &&
            original.points.isNotEmpty()
        ) {
            val sx = if (original.width > 0.5f) newWidth / original.width else 1f
            val sy = if (original.height > 0.5f) newHeight / original.height else 1f
            original.points.map { Point2D(it.x * sx, it.y * sy) }
        } else {
            original.points
        }

        return original.copy(
            x = left,
            y = top,
            width = newWidth,
            height = newHeight,
            points = scaledPoints,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * dx
        val projY = a.y + t * dy
        return hypot(p.x - projX, p.y - projY)
    }

    private fun pointInTriangle(p: Offset, a: Offset, b: Offset, c: Offset): Boolean {
        val d1 = sign(p, a, b)
        val d2 = sign(p, b, c)
        val d3 = sign(p, c, a)
        val hasNeg = (d1 < 0f) || (d2 < 0f) || (d3 < 0f)
        val hasPos = (d1 > 0f) || (d2 > 0f) || (d3 > 0f)
        return !(hasNeg && hasPos)
    }

    private fun sign(p1: Offset, p2: Offset, p3: Offset): Float {
        return (p1.x - p3.x) * (p2.y - p3.y) - (p2.x - p3.x) * (p1.y - p3.y)
    }
}
