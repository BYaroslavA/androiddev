package com.example.myapplication.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.myapplication.model.BoardInfo

@Entity(tableName = "boards")
data class BoardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val zoom: Float = 1f,
    val showGrid: Boolean = true,
    val isDarkCanvas: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class BoardWithCount(
    @Embedded val board: BoardEntity,
    val shapeCount: Int
)

fun BoardWithCount.toDomain(): BoardInfo = BoardInfo(
    id = board.id,
    title = board.title,
    panX = board.panX,
    panY = board.panY,
    zoom = board.zoom,
    showGrid = board.showGrid,
    isDarkCanvas = board.isDarkCanvas,
    shapeCount = shapeCount,
    createdAt = board.createdAt,
    updatedAt = board.updatedAt
)

fun BoardEntity.toDomain(shapeCount: Int = 0): BoardInfo = BoardInfo(
    id = id,
    title = title,
    panX = panX,
    panY = panY,
    zoom = zoom,
    showGrid = showGrid,
    isDarkCanvas = isDarkCanvas,
    shapeCount = shapeCount,
    createdAt = createdAt,
    updatedAt = updatedAt
)
