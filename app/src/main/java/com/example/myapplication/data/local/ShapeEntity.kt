package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.myapplication.model.CanvasShape
import com.example.myapplication.model.DashStyle
import com.example.myapplication.model.FillStyle
import com.example.myapplication.model.Point2D
import com.example.myapplication.model.ShapeType
import com.example.myapplication.model.StrokeSize

@Entity(
    tableName = "shapes",
    foreignKeys = [
        ForeignKey(
            entity = BoardEntity::class,
            parentColumns = ["id"],
            childColumns = ["boardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["boardId"])]
)
data class ShapeEntity(
    @PrimaryKey
    val id: String,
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
    val text: String,
    val points: List<Point2D>,
    val zIndex: Int,
    val updatedAt: Long
)

fun ShapeEntity.toDomain(): CanvasShape = CanvasShape(
    id = id,
    boardId = boardId,
    type = type,
    x = x,
    y = y,
    width = width,
    height = height,
    colorArgb = colorArgb,
    fillStyle = fillStyle,
    dashStyle = dashStyle,
    strokeSize = strokeSize,
    text = text,
    points = points,
    zIndex = zIndex,
    updatedAt = updatedAt
)

fun CanvasShape.toEntity(): ShapeEntity = ShapeEntity(
    id = id,
    boardId = boardId,
    type = type,
    x = x,
    y = y,
    width = width,
    height = height,
    colorArgb = colorArgb,
    fillStyle = fillStyle,
    dashStyle = dashStyle,
    strokeSize = strokeSize,
    text = text,
    points = points,
    zIndex = zIndex,
    updatedAt = updatedAt
)
