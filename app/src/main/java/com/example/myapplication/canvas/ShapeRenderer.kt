package com.example.myapplication.canvas

import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.myapplication.model.CanvasShape
import com.example.myapplication.model.DashStyle
import com.example.myapplication.model.FillStyle
import com.example.myapplication.model.Point2D
import com.example.myapplication.model.ShapeType
import com.example.myapplication.model.TldrawPalette
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object ShapeRenderer {

    fun drawDotGrid(
        scope: DrawScope,
        panX: Float,
        panY: Float,
        zoom: Float,
        isDarkCanvas: Boolean
    ) {
        val w = scope.size.width
        val h = scope.size.height

        var stepWorld = 64f
        while (stepWorld * zoom < 40f) {
            stepWorld *= 2f
        }
        while (stepWorld * zoom > 112f) {
            stepWorld /= 2f
        }

        val topLeftWorld = CanvasGeometry.screenToWorld(Offset.Zero, panX, panY, zoom, w, h)
        val bottomRightWorld = CanvasGeometry.screenToWorld(Offset(w, h), panX, panY, zoom, w, h)

        val startX = floor(topLeftWorld.x / stepWorld) * stepWorld
        val endX = ceil(bottomRightWorld.x / stepWorld) * stepWorld
        val startY = floor(topLeftWorld.y / stepWorld) * stepWorld
        val endY = ceil(bottomRightWorld.y / stepWorld) * stepWorld

        val dotColor = if (isDarkCanvas) {
            Color(0xFF334155)
        } else {
            Color(0xFFCBD5E1)
        }
        val radius = (2.4f * zoom.coerceIn(0.65f, 1.35f)).coerceAtLeast(1.4f)

        var wx = startX
        while (wx <= endX) {
            var wy = startY
            while (wy <= endY) {
                val screenPos = CanvasGeometry.worldToScreen(Offset(wx, wy), panX, panY, zoom, w, h)
                scope.drawCircle(
                    color = dotColor,
                    radius = radius,
                    center = screenPos
                )
                wy += stepWorld
            }
            wx += stepWorld
        }
    }

    fun drawShape(
        scope: DrawScope,
        shape: CanvasShape,
        isDarkCanvas: Boolean,
        alphaMultiplier: Float = 1f
    ) {
        val baseColor = TldrawPalette.displayColor(shape.colorArgb, isDarkCanvas)
        val strokeWidth = shape.strokeSize.strokeWidth
        val pathEffect = createPathEffect(shape.dashStyle, strokeWidth)

        when (shape.type) {
            ShapeType.FREEHAND, ShapeType.HIGHLIGHT -> {
                val isHighlight = shape.type == ShapeType.HIGHLIGHT
                val effectiveAlpha = (if (isHighlight) 0.34f else 1f) * alphaMultiplier
                val effectiveWidth = if (isHighlight) strokeWidth * 3.1f else strokeWidth
                drawSmoothFreehand(
                    scope = scope,
                    origin = Offset(shape.x, shape.y),
                    points = shape.points,
                    color = baseColor.copy(alpha = effectiveAlpha),
                    strokeWidth = effectiveWidth,
                    pathEffect = if (isHighlight) null else pathEffect
                )
            }

            ShapeType.RECTANGLE -> {
                val corner = min(14f, min(shape.width, shape.height) * 0.14f)
                val fillColor = resolveFillColor(baseColor, shape.fillStyle, alphaMultiplier)
                if (fillColor != null) {
                    scope.drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(shape.x, shape.y),
                        size = Size(shape.width, shape.height),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                }
                scope.drawRoundRect(
                    color = baseColor.copy(alpha = alphaMultiplier),
                    topLeft = Offset(shape.x, shape.y),
                    size = Size(shape.width, shape.height),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = pathEffect
                    )
                )
                if (shape.text.isNotBlank()) {
                    drawWrappedText(
                        scope = scope,
                        text = shape.text,
                        bounds = CanvasGeometry.shapeBounds(shape).deflate(12f),
                        fontSize = shape.strokeSize.fontSizeSp,
                        color = resolveLabelColor(baseColor, shape.fillStyle, isDarkCanvas, alphaMultiplier)
                    )
                }
            }

            ShapeType.ELLIPSE -> {
                val fillColor = resolveFillColor(baseColor, shape.fillStyle, alphaMultiplier)
                if (fillColor != null) {
                    scope.drawOval(
                        color = fillColor,
                        topLeft = Offset(shape.x, shape.y),
                        size = Size(shape.width, shape.height)
                    )
                }
                scope.drawOval(
                    color = baseColor.copy(alpha = alphaMultiplier),
                    topLeft = Offset(shape.x, shape.y),
                    size = Size(shape.width, shape.height),
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = pathEffect
                    )
                )
                if (shape.text.isNotBlank()) {
                    drawWrappedText(
                        scope = scope,
                        text = shape.text,
                        bounds = CanvasGeometry.shapeBounds(shape).deflate(shape.width * 0.16f),
                        fontSize = shape.strokeSize.fontSizeSp,
                        color = resolveLabelColor(baseColor, shape.fillStyle, isDarkCanvas, alphaMultiplier)
                    )
                }
            }

            ShapeType.DIAMOND -> {
                val path = Path().apply {
                    moveTo(shape.centerX, shape.y)
                    lineTo(shape.right, shape.centerY)
                    lineTo(shape.centerX, shape.bottom)
                    lineTo(shape.x, shape.centerY)
                    close()
                }
                val fillColor = resolveFillColor(baseColor, shape.fillStyle, alphaMultiplier)
                if (fillColor != null) {
                    scope.drawPath(path = path, color = fillColor)
                }
                scope.drawPath(
                    path = path,
                    color = baseColor.copy(alpha = alphaMultiplier),
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = pathEffect
                    )
                )
                if (shape.text.isNotBlank()) {
                    drawWrappedText(
                        scope = scope,
                        text = shape.text,
                        bounds = CanvasGeometry.shapeBounds(shape).deflate(shape.width * 0.22f),
                        fontSize = shape.strokeSize.fontSizeSp,
                        color = resolveLabelColor(baseColor, shape.fillStyle, isDarkCanvas, alphaMultiplier)
                    )
                }
            }

            ShapeType.TRIANGLE -> {
                val path = Path().apply {
                    moveTo(shape.centerX, shape.y)
                    lineTo(shape.right, shape.bottom)
                    lineTo(shape.x, shape.bottom)
                    close()
                }
                val fillColor = resolveFillColor(baseColor, shape.fillStyle, alphaMultiplier)
                if (fillColor != null) {
                    scope.drawPath(path = path, color = fillColor)
                }
                scope.drawPath(
                    path = path,
                    color = baseColor.copy(alpha = alphaMultiplier),
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = pathEffect
                    )
                )
                if (shape.text.isNotBlank()) {
                    val textRect = Rect(
                        shape.x + shape.width * 0.2f,
                        shape.y + shape.height * 0.35f,
                        shape.right - shape.width * 0.2f,
                        shape.bottom - 10f
                    )
                    drawWrappedText(
                        scope = scope,
                        text = shape.text,
                        bounds = textRect,
                        fontSize = shape.strokeSize.fontSizeSp,
                        color = resolveLabelColor(baseColor, shape.fillStyle, isDarkCanvas, alphaMultiplier)
                    )
                }
            }

            ShapeType.LINE -> {
                val (start, end) = CanvasGeometry.lineEndpointsWorld(shape)
                scope.drawLine(
                    color = baseColor.copy(alpha = alphaMultiplier),
                    start = start,
                    end = end,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                    pathEffect = pathEffect
                )
            }

            ShapeType.ARROW -> {
                val (start, end) = CanvasGeometry.lineEndpointsWorld(shape)
                val color = baseColor.copy(alpha = alphaMultiplier)
                scope.drawLine(
                    color = color,
                    start = start,
                    end = end,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                    pathEffect = pathEffect
                )
                val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                val headLen = max(14f, strokeWidth * 3.1f)
                val headAngle = PI / 6.2
                val wing1 = Offset(
                    (end.x - headLen * cos(angle - headAngle)).toFloat(),
                    (end.y - headLen * sin(angle - headAngle)).toFloat()
                )
                val wing2 = Offset(
                    (end.x - headLen * cos(angle + headAngle)).toFloat(),
                    (end.y - headLen * sin(angle + headAngle)).toFloat()
                )
                val headPath = Path().apply {
                    moveTo(wing1.x, wing1.y)
                    lineTo(end.x, end.y)
                    lineTo(wing2.x, wing2.y)
                }
                scope.drawPath(
                    path = headPath,
                    color = color,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            ShapeType.NOTE -> {
                val noteBg = resolveStickyNoteColor(shape.colorArgb, isDarkCanvas)
                // Soft drop shadow
                scope.drawRoundRect(
                    color = Color.Black.copy(alpha = 0.13f * alphaMultiplier),
                    topLeft = Offset(shape.x + 3f, shape.y + 6f),
                    size = Size(shape.width, shape.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Card body
                scope.drawRoundRect(
                    color = noteBg.copy(alpha = alphaMultiplier),
                    topLeft = Offset(shape.x, shape.y),
                    size = Size(shape.width, shape.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Subtle border
                scope.drawRoundRect(
                    color = Color.Black.copy(alpha = 0.08f * alphaMultiplier),
                    topLeft = Offset(shape.x, shape.y),
                    size = Size(shape.width, shape.height),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 1.5f)
                )
                val noteTextColor = if (isDarkCanvas && shape.colorArgb == TldrawPalette.Black) {
                    Color(0xFFF3F4F6)
                } else {
                    Color(0xFF1E293B)
                }
                if (shape.text.isNotBlank()) {
                    drawWrappedText(
                        scope = scope,
                        text = shape.text,
                        bounds = CanvasGeometry.shapeBounds(shape).deflate(14f),
                        fontSize = shape.strokeSize.fontSizeSp * 0.92f,
                        color = noteTextColor.copy(alpha = alphaMultiplier)
                    )
                }
            }

            ShapeType.TEXT -> {
                if (shape.text.isNotBlank()) {
                    drawWrappedText(
                        scope = scope,
                        text = shape.text,
                        bounds = CanvasGeometry.shapeBounds(shape).deflate(4f),
                        fontSize = shape.strokeSize.fontSizeSp * 1.15f,
                        color = baseColor.copy(alpha = alphaMultiplier),
                        bold = true
                    )
                }
            }
        }
    }

    fun drawSelectionOverlay(
        scope: DrawScope,
        selectedShapes: List<CanvasShape>,
        zoom: Float
    ) {
        if (selectedShapes.isEmpty()) return
        val accent = Color(0xFF2563EB)
        val strokePx = 1.8f / zoom

        if (selectedShapes.size == 1) {
            val shape = selectedShapes.first()
            if (shape.type == ShapeType.ARROW || shape.type == ShapeType.LINE) {
                val (start, end) = CanvasGeometry.lineEndpointsWorld(shape)
                scope.drawLine(
                    color = accent.copy(alpha = 0.55f),
                    start = start,
                    end = end,
                    strokeWidth = strokePx
                )
                drawHandleCircle(scope, start, zoom, accent)
                drawHandleCircle(scope, end, zoom, accent)
                return
            }

            val rect = CanvasGeometry.shapeBounds(shape)
            scope.drawRect(
                color = accent,
                topLeft = rect.topLeft,
                size = rect.size,
                style = Stroke(width = strokePx)
            )
            val handlePoints = listOf(
                Offset(rect.left, rect.top),
                Offset(rect.center.x, rect.top),
                Offset(rect.right, rect.top),
                Offset(rect.right, rect.center.y),
                Offset(rect.right, rect.bottom),
                Offset(rect.center.x, rect.bottom),
                Offset(rect.left, rect.bottom),
                Offset(rect.left, rect.center.y)
            )
            for (pt in handlePoints) {
                drawHandleSquare(scope, pt, zoom, accent)
            }
        } else {
            for (shape in selectedShapes) {
                val r = CanvasGeometry.shapeBounds(shape)
                scope.drawRect(
                    color = accent.copy(alpha = 0.45f),
                    topLeft = r.topLeft,
                    size = r.size,
                    style = Stroke(width = 1.2f / zoom)
                )
            }
            val combined = CanvasGeometry.combinedBounds(selectedShapes) ?: return
            scope.drawRect(
                color = accent,
                topLeft = combined.topLeft,
                size = combined.size,
                style = Stroke(width = strokePx)
            )
        }
    }

    fun drawMarqueeRect(scope: DrawScope, rect: Rect, zoom: Float) {
        val norm = Rect(
            min(rect.left, rect.right),
            min(rect.top, rect.bottom),
            max(rect.left, rect.right),
            max(rect.top, rect.bottom)
        )
        val blue = Color(0xFF2563EB)
        scope.drawRect(
            color = blue.copy(alpha = 0.10f),
            topLeft = norm.topLeft,
            size = norm.size
        )
        scope.drawRect(
            color = blue,
            topLeft = norm.topLeft,
            size = norm.size,
            style = Stroke(width = 1.5f / zoom)
        )
    }

    fun drawEraserTrail(scope: DrawScope, trail: List<Point2D>, zoom: Float) {
        if (trail.size < 2) return
        val path = Path().apply {
            moveTo(trail.first().x, trail.first().y)
            for (i in 1 until trail.size) {
                lineTo(trail[i].x, trail[i].y)
            }
        }
        scope.drawPath(
            path = path,
            color = Color(0xFFEF4444).copy(alpha = 0.35f),
            style = Stroke(
                width = 14f / zoom,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }

    private fun drawHandleSquare(scope: DrawScope, center: Offset, zoom: Float, accent: Color) {
        val half = 5.5f / zoom
        val size = Size(half * 2f, half * 2f)
        val topLeft = Offset(center.x - half, center.y - half)
        scope.drawRoundRect(
            color = Color.White,
            topLeft = topLeft,
            size = size,
            cornerRadius = CornerRadius(2f / zoom, 2f / zoom)
        )
        scope.drawRoundRect(
            color = accent,
            topLeft = topLeft,
            size = size,
            cornerRadius = CornerRadius(2f / zoom, 2f / zoom),
            style = Stroke(width = 1.8f / zoom)
        )
    }

    private fun drawHandleCircle(scope: DrawScope, center: Offset, zoom: Float, accent: Color) {
        val r = 6.5f / zoom
        scope.drawCircle(color = Color.White, radius = r, center = center)
        scope.drawCircle(
            color = accent,
            radius = r,
            center = center,
            style = Stroke(width = 2f / zoom)
        )
    }

    private fun drawSmoothFreehand(
        scope: DrawScope,
        origin: Offset,
        points: List<Point2D>,
        color: Color,
        strokeWidth: Float,
        pathEffect: PathEffect?
    ) {
        if (points.isEmpty()) return
        if (points.size == 1) {
            scope.drawCircle(
                color = color,
                radius = strokeWidth / 2f,
                center = Offset(origin.x + points[0].x, origin.y + points[0].y)
            )
            return
        }
        val path = Path().apply {
            val first = points[0]
            moveTo(origin.x + first.x, origin.y + first.y)
            if (points.size == 2) {
                lineTo(origin.x + points[1].x, origin.y + points[1].y)
            } else {
                for (i in 1 until points.size - 1) {
                    val curr = points[i]
                    val next = points[i + 1]
                    val midX = (curr.x + next.x) / 2f
                    val midY = (curr.y + next.y) / 2f
                    quadraticTo(
                        origin.x + curr.x,
                        origin.y + curr.y,
                        origin.x + midX,
                        origin.y + midY
                    )
                }
                val last = points.last()
                lineTo(origin.x + last.x, origin.y + last.y)
            }
        }
        scope.drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = pathEffect
            )
        )
    }

    private fun createPathEffect(dashStyle: DashStyle, strokeWidth: Float): PathEffect? {
        return when (dashStyle) {
            DashStyle.SOLID -> null
            DashStyle.DASHED -> PathEffect.dashPathEffect(
                floatArrayOf(strokeWidth * 3.2f, strokeWidth * 2.2f),
                0f
            )
            DashStyle.DOTTED -> PathEffect.dashPathEffect(
                floatArrayOf(strokeWidth * 0.4f, strokeWidth * 2.2f),
                0f
            )
        }
    }

    private fun resolveFillColor(
        baseColor: Color,
        fillStyle: FillStyle,
        alphaMultiplier: Float
    ): Color? {
        return when (fillStyle) {
            FillStyle.NONE -> null
            FillStyle.SEMI -> baseColor.copy(alpha = 0.16f * alphaMultiplier)
            FillStyle.SOLID -> baseColor.copy(alpha = 0.92f * alphaMultiplier)
        }
    }

    private fun resolveLabelColor(
        baseColor: Color,
        fillStyle: FillStyle,
        isDarkCanvas: Boolean,
        alphaMultiplier: Float
    ): Color {
        if (fillStyle == FillStyle.SOLID) {
            val luminance = 0.299f * baseColor.red + 0.587f * baseColor.green + 0.114f * baseColor.blue
            return (if (luminance > 0.62f) Color(0xFF111827) else Color.White)
                .copy(alpha = alphaMultiplier)
        }
        return (if (isDarkCanvas) Color(0xFFF3F4F6) else Color(0xFF1E293B))
            .copy(alpha = alphaMultiplier)
    }

    private fun resolveStickyNoteColor(argb: Long, isDarkCanvas: Boolean): Color {
        return when (argb) {
            TldrawPalette.Yellow -> Color(0xFFFEF08A)
            TldrawPalette.Orange -> Color(0xFFFED7AA)
            TldrawPalette.Pink -> Color(0xFFFBCFE8)
            TldrawPalette.Red -> Color(0xFFFECACA)
            TldrawPalette.Blue -> Color(0xFFBFDBFE)
            TldrawPalette.LightBlue -> Color(0xFFBAE6FD)
            TldrawPalette.Green -> Color(0xFFBBF7D0)
            TldrawPalette.LightGreen -> Color(0xFFD9F99D)
            TldrawPalette.Violet -> Color(0xFFDDD6FE)
            TldrawPalette.LightViolet -> Color(0xFFE9D5FF)
            TldrawPalette.Gray -> Color(0xFFE5E7EB)
            TldrawPalette.Black -> if (isDarkCanvas) Color(0xFF334155) else Color(0xFFFEF08A)
            else -> Color(0xFFFEF08A)
        }
    }

    private fun drawWrappedText(
        scope: DrawScope,
        text: String,
        bounds: Rect,
        fontSize: Float,
        color: Color,
        bold: Boolean = false
    ) {
        val availW = bounds.width.toInt().coerceAtLeast(24)
        val availH = bounds.height.toFloat().coerceAtLeast(20f)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            this.textSize = fontSize
            this.typeface = if (bold) {
                Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            } else {
                Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, availW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.15f)
            .setIncludePad(false)
            .build()

        scope.drawIntoCanvas { canvas ->
            val nativeCanvas = canvas.nativeCanvas
            nativeCanvas.save()
            val yOffset = bounds.top + max(0f, (availH - layout.height) / 2f)
            nativeCanvas.translate(bounds.left, yOffset)
            layout.draw(nativeCanvas)
            nativeCanvas.restore()
        }
    }
}
