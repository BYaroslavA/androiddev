package com.example.myapplication.data

import com.example.myapplication.data.local.BoardEntity
import com.example.myapplication.data.local.DrawingDao
import com.example.myapplication.data.local.toDomain
import com.example.myapplication.data.local.toEntity
import com.example.myapplication.model.BoardInfo
import com.example.myapplication.model.CanvasShape
import com.example.myapplication.model.DashStyle
import com.example.myapplication.model.FillStyle
import com.example.myapplication.model.Point2D
import com.example.myapplication.model.ShapeType
import com.example.myapplication.model.StrokeSize
import com.example.myapplication.model.TldrawPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class DrawingRepository(
    private val dao: DrawingDao
) {
    fun observeBoards(): Flow<List<BoardInfo>> =
        dao.observeBoards().map { list -> list.map { it.toDomain() } }

    fun observeShapes(boardId: Long): Flow<List<CanvasShape>> =
        dao.observeShapesForBoard(boardId).map { list -> list.map { it.toDomain() } }

    suspend fun getBoard(boardId: Long): BoardInfo? =
        dao.getBoardById(boardId)?.toDomain()

    suspend fun ensureInitialBoard(): Long {
        val existing = dao.getAllBoardsOnce()
        if (existing.isNotEmpty()) {
            return existing.first().id
        }
        val now = System.currentTimeMillis()
        val boardId = dao.insertBoard(
            BoardEntity(
                title = "Моя перша дошка",
                panX = 0f,
                panY = 0f,
                zoom = 1f,
                showGrid = true,
                isDarkCanvas = false,
                createdAt = now,
                updatedAt = now
            )
        )
        val welcomeShapes = createWelcomeShapes(boardId, now)
        dao.upsertShapes(welcomeShapes.map { it.toEntity() })
        return boardId
    }

    suspend fun createBoard(title: String): Long {
        val now = System.currentTimeMillis()
        return dao.insertBoard(
            BoardEntity(
                title = title.ifBlank { "Нова дошка" },
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun duplicateBoard(sourceBoardId: Long, newTitle: String): Long? =
        dao.duplicateBoard(sourceBoardId, newTitle)

    suspend fun renameBoard(boardId: Long, newTitle: String) {
        if (newTitle.isNotBlank()) {
            dao.renameBoard(boardId, newTitle.trim())
        }
    }

    suspend fun deleteBoard(boardId: Long): Long? {
        dao.deleteBoardById(boardId)
        val remaining = dao.getAllBoardsOnce()
        return if (remaining.isEmpty()) {
            createBoard("Нова дошка")
        } else {
            remaining.first().id
        }
    }

    suspend fun updateViewport(boardId: Long, panX: Float, panY: Float, zoom: Float) {
        dao.updateViewport(boardId, panX, panY, zoom)
    }

    suspend fun updateBoardAppearance(boardId: Long, showGrid: Boolean, isDarkCanvas: Boolean) {
        dao.updateBoardAppearance(boardId, showGrid, isDarkCanvas)
    }

    suspend fun upsertShape(shape: CanvasShape) {
        dao.upsertShape(shape.toEntity())
        dao.touchBoard(shape.boardId)
    }

    suspend fun upsertShapes(shapes: List<CanvasShape>) {
        if (shapes.isEmpty()) return
        dao.upsertShapes(shapes.map { it.toEntity() })
        dao.touchBoard(shapes.first().boardId)
    }

    suspend fun deleteShapes(boardId: Long, shapeIds: List<String>) {
        if (shapeIds.isEmpty()) return
        dao.deleteShapesByIds(shapeIds)
        dao.touchBoard(boardId)
    }

    suspend fun clearBoard(boardId: Long) {
        dao.clearBoardShapes(boardId)
        dao.touchBoard(boardId)
    }

    suspend fun replaceBoardShapes(boardId: Long, shapes: List<CanvasShape>) {
        dao.replaceBoardShapes(boardId, shapes.map { it.toEntity() })
    }

    private fun createWelcomeShapes(boardId: Long, now: Long): List<CanvasShape> {
        return listOf(
            CanvasShape(
                id = UUID.randomUUID().toString(),
                boardId = boardId,
                type = ShapeType.TEXT,
                x = -260f,
                y = -340f,
                width = 520f,
                height = 100f,
                colorArgb = TldrawPalette.Black,
                fillStyle = FillStyle.NONE,
                dashStyle = DashStyle.SOLID,
                strokeSize = StrokeSize.L,
                text = "Малювалка 🎨",
                zIndex = 0,
                updatedAt = now
            ),
            CanvasShape(
                id = UUID.randomUUID().toString(),
                boardId = boardId,
                type = ShapeType.RECTANGLE,
                x = -330f,
                y = -180f,
                width = 270f,
                height = 160f,
                colorArgb = TldrawPalette.Blue,
                fillStyle = FillStyle.SEMI,
                dashStyle = DashStyle.SOLID,
                strokeSize = StrokeSize.M,
                text = "Ідея",
                zIndex = 1,
                updatedAt = now
            ),
            CanvasShape(
                id = UUID.randomUUID().toString(),
                boardId = boardId,
                type = ShapeType.ARROW,
                x = -50f,
                y = -110f,
                width = 115f,
                height = 20f,
                colorArgb = TldrawPalette.Black,
                fillStyle = FillStyle.NONE,
                dashStyle = DashStyle.SOLID,
                strokeSize = StrokeSize.M,
                points = listOf(Point2D(0f, 10f), Point2D(115f, 10f)),
                zIndex = 2,
                updatedAt = now
            ),
            CanvasShape(
                id = UUID.randomUUID().toString(),
                boardId = boardId,
                type = ShapeType.NOTE,
                x = 75f,
                y = -220f,
                width = 260f,
                height = 240f,
                colorArgb = TldrawPalette.Yellow,
                fillStyle = FillStyle.SOLID,
                dashStyle = DashStyle.SOLID,
                strokeSize = StrokeSize.S,
                text = "Стікер!\nНатисни двічі,\nщоб змінити текст",
                zIndex = 3,
                updatedAt = now
            ),
            CanvasShape(
                id = UUID.randomUUID().toString(),
                boardId = boardId,
                type = ShapeType.ELLIPSE,
                x = -270f,
                y = 65f,
                width = 270f,
                height = 155f,
                colorArgb = TldrawPalette.Violet,
                fillStyle = FillStyle.SEMI,
                dashStyle = DashStyle.DASHED,
                strokeSize = StrokeSize.S,
                text = "Room SQLite",
                zIndex = 4,
                updatedAt = now
            ),
            CanvasShape(
                id = UUID.randomUUID().toString(),
                boardId = boardId,
                type = ShapeType.FREEHAND,
                x = 70f,
                y = 100f,
                width = 240f,
                height = 90f,
                colorArgb = TldrawPalette.Orange,
                fillStyle = FillStyle.NONE,
                dashStyle = DashStyle.SOLID,
                strokeSize = StrokeSize.M,
                points = listOf(
                    Point2D(0f, 65f),
                    Point2D(45f, 12f),
                    Point2D(100f, 78f),
                    Point2D(155f, 15f),
                    Point2D(200f, 68f),
                    Point2D(240f, 25f)
                ),
                zIndex = 5,
                updatedAt = now
            )
        )
    }
}
