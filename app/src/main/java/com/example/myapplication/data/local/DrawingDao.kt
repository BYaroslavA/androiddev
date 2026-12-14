package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface DrawingDao {

    @Query(
        """
        SELECT b.*, COUNT(s.id) AS shapeCount
        FROM boards b
        LEFT JOIN shapes s ON b.id = s.boardId
        GROUP BY b.id
        ORDER BY b.updatedAt DESC
        """
    )
    fun observeBoards(): Flow<List<BoardWithCount>>

    @Query("SELECT * FROM boards WHERE id = :boardId")
    fun observeBoard(boardId: Long): Flow<BoardEntity?>

    @Query("SELECT * FROM boards WHERE id = :boardId")
    suspend fun getBoardById(boardId: Long): BoardEntity?

    @Query("SELECT * FROM boards ORDER BY updatedAt DESC")
    suspend fun getAllBoardsOnce(): List<BoardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoard(board: BoardEntity): Long

    @Query(
        """
        UPDATE boards
        SET panX = :panX, panY = :panY, zoom = :zoom, updatedAt = :updatedAt
        WHERE id = :boardId
        """
    )
    suspend fun updateViewport(
        boardId: Long,
        panX: Float,
        panY: Float,
        zoom: Float,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE boards
        SET showGrid = :showGrid, isDarkCanvas = :isDarkCanvas, updatedAt = :updatedAt
        WHERE id = :boardId
        """
    )
    suspend fun updateBoardAppearance(
        boardId: Long,
        showGrid: Boolean,
        isDarkCanvas: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE boards SET title = :title, updatedAt = :updatedAt WHERE id = :boardId")
    suspend fun renameBoard(
        boardId: Long,
        title: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE boards SET updatedAt = :updatedAt WHERE id = :boardId")
    suspend fun touchBoard(boardId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM boards WHERE id = :boardId")
    suspend fun deleteBoardById(boardId: Long)

    @Query("SELECT * FROM shapes WHERE boardId = :boardId ORDER BY zIndex ASC, updatedAt ASC")
    fun observeShapesForBoard(boardId: Long): Flow<List<ShapeEntity>>

    @Query("SELECT * FROM shapes WHERE boardId = :boardId ORDER BY zIndex ASC, updatedAt ASC")
    suspend fun getShapesForBoardOnce(boardId: Long): List<ShapeEntity>

    @Upsert
    suspend fun upsertShape(shape: ShapeEntity)

    @Upsert
    suspend fun upsertShapes(shapes: List<ShapeEntity>)

    @Query("DELETE FROM shapes WHERE id = :shapeId")
    suspend fun deleteShapeById(shapeId: String)

    @Query("DELETE FROM shapes WHERE id IN (:shapeIds)")
    suspend fun deleteShapesByIds(shapeIds: List<String>)

    @Query("DELETE FROM shapes WHERE boardId = :boardId")
    suspend fun clearBoardShapes(boardId: Long)

    @Transaction
    suspend fun replaceBoardShapes(boardId: Long, shapes: List<ShapeEntity>) {
        clearBoardShapes(boardId)
        if (shapes.isNotEmpty()) {
            upsertShapes(shapes)
        }
        touchBoard(boardId)
    }

    @Transaction
    suspend fun duplicateBoard(sourceBoardId: Long, newTitle: String): Long? {
        val source = getBoardById(sourceBoardId) ?: return null
        val now = System.currentTimeMillis()
        val newBoardId = insertBoard(
            source.copy(
                id = 0L,
                title = newTitle,
                createdAt = now,
                updatedAt = now
            )
        )
        val sourceShapes = getShapesForBoardOnce(sourceBoardId)
        if (sourceShapes.isNotEmpty()) {
            val copied = sourceShapes.map { shape ->
                shape.copy(
                    id = UUID.randomUUID().toString(),
                    boardId = newBoardId,
                    updatedAt = now
                )
            }
            upsertShapes(copied)
        }
        return newBoardId
    }
}
