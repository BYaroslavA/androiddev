package com.example.myapplication.model

import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class ToolType {
    SELECT,
    HAND,
    DRAW,
    HIGHLIGHT,
    ERASER,
    RECTANGLE,
    ELLIPSE,
    DIAMOND,
    TRIANGLE,
    ARROW,
    LINE,
    TEXT,
    NOTE
}

enum class ShapeType {
    FREEHAND,
    HIGHLIGHT,
    RECTANGLE,
    ELLIPSE,
    DIAMOND,
    TRIANGLE,
    ARROW,
    LINE,
    TEXT,
    NOTE
}

enum class FillStyle {
    NONE,
    SEMI,
    SOLID
}

enum class DashStyle {
    SOLID,
    DASHED,
    DOTTED
}

enum class StrokeSize(
    val strokeWidth: Float,
    val fontSizeSp: Float,
    val label: String
) {
    S(5f, 34f, "S"),
    M(9f, 46f, "M"),
    L(16f, 64f, "L"),
    XL(26f, 88f, "XL")
}

data class Point2D(
    val x: Float,
    val y: Float
)

data class DrawingStyle(
    val colorArgb: Long = TldrawPalette.Black,
    val fillStyle: FillStyle = FillStyle.NONE,
    val dashStyle: DashStyle = DashStyle.SOLID,
    val strokeSize: StrokeSize = StrokeSize.M
)

data class CanvasShape(
    val id: String = UUID.randomUUID().toString(),
    val boardId: Long,
    val type: ShapeType,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val colorArgb: Long,
    val fillStyle: FillStyle,
    val dashStyle: DashStyle,
    val strokeSize: StrokeSize,
    val text: String = "",
    val points: List<Point2D> = emptyList(),
    val zIndex: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height
    val centerX: Float get() = x + width / 2f
    val centerY: Float get() = y + height / 2f
}

data class BoardInfo(
    val id: Long,
    val title: String,
    val panX: Float,
    val panY: Float,
    val zoom: Float,
    val showGrid: Boolean,
    val isDarkCanvas: Boolean,
    val shapeCount: Int,
    val createdAt: Long,
    val updatedAt: Long
)

object TldrawPalette {
    const val Black: Long = 0xFF1D1D1D
    const val Gray: Long = 0xFF8C8C8C
    const val LightViolet: Long = 0xFFC084FC
    const val Violet: Long = 0xFF7C3AED
    const val Blue: Long = 0xFF2563EB
    const val LightBlue: Long = 0xFF38BDF8
    const val Yellow: Long = 0xFFFACC15
    const val Orange: Long = 0xFFF97316
    const val Green: Long = 0xFF16A34A
    const val LightGreen: Long = 0xFF84CC16
    const val Red: Long = 0xFFEF4444
    const val Pink: Long = 0xFFEC4899

    val colors: List<Long> = listOf(
        Black,
        Gray,
        LightViolet,
        Violet,
        Blue,
        LightBlue,
        Yellow,
        Orange,
        Green,
        LightGreen,
        Red,
        Pink
    )

    fun displayColor(argb: Long, isDarkCanvas: Boolean): Color {
        return if (isDarkCanvas && argb == Black) {
            Color(0xFFF3F4F6)
        } else {
            Color(argb.toInt())
        }
    }
}

fun ToolType.toGeoShapeTypeOrNull(): ShapeType? = when (this) {
    ToolType.RECTANGLE -> ShapeType.RECTANGLE
    ToolType.ELLIPSE -> ShapeType.ELLIPSE
    ToolType.DIAMOND -> ShapeType.DIAMOND
    ToolType.TRIANGLE -> ShapeType.TRIANGLE
    ToolType.ARROW -> ShapeType.ARROW
    ToolType.LINE -> ShapeType.LINE
    else -> null
}

fun ToolType.isGeoShapeTool(): Boolean =
    this == ToolType.RECTANGLE ||
        this == ToolType.ELLIPSE ||
        this == ToolType.DIAMOND ||
        this == ToolType.TRIANGLE
