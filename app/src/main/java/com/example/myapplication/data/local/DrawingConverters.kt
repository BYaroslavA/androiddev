package com.example.myapplication.data.local

import androidx.room.TypeConverter
import com.example.myapplication.model.DashStyle
import com.example.myapplication.model.FillStyle
import com.example.myapplication.model.Point2D
import com.example.myapplication.model.ShapeType
import com.example.myapplication.model.StrokeSize

class DrawingConverters {

    @TypeConverter
    fun fromShapeType(value: ShapeType): String = value.name

    @TypeConverter
    fun toShapeType(value: String): ShapeType =
        runCatching { ShapeType.valueOf(value) }.getOrDefault(ShapeType.FREEHAND)

    @TypeConverter
    fun fromFillStyle(value: FillStyle): String = value.name

    @TypeConverter
    fun toFillStyle(value: String): FillStyle =
        runCatching { FillStyle.valueOf(value) }.getOrDefault(FillStyle.NONE)

    @TypeConverter
    fun fromDashStyle(value: DashStyle): String = value.name

    @TypeConverter
    fun toDashStyle(value: String): DashStyle =
        runCatching { DashStyle.valueOf(value) }.getOrDefault(DashStyle.SOLID)

    @TypeConverter
    fun fromStrokeSize(value: StrokeSize): String = value.name

    @TypeConverter
    fun toStrokeSize(value: String): StrokeSize =
        runCatching { StrokeSize.valueOf(value) }.getOrDefault(StrokeSize.M)

    @TypeConverter
    fun fromPoints(points: List<Point2D>): String {
        if (points.isEmpty()) return ""
        val sb = StringBuilder(points.size * 14)
        for (i in points.indices) {
            if (i > 0) sb.append(';')
            val p = points[i]
            sb.append(p.x).append(',').append(p.y)
        }
        return sb.toString()
    }

    @TypeConverter
    fun toPoints(raw: String): List<Point2D> {
        if (raw.isBlank()) return emptyList()
        val parts = raw.split(';')
        val result = ArrayList<Point2D>(parts.size)
        for (part in parts) {
            val comma = part.indexOf(',')
            if (comma <= 0) continue
            val x = part.substring(0, comma).toFloatOrNull() ?: continue
            val y = part.substring(comma + 1).toFloatOrNull() ?: continue
            result.add(Point2D(x, y))
        }
        return result
    }
}
