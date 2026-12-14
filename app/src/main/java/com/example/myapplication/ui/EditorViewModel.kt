package com.example.myapplication.ui

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.canvas.BoardExporter
import com.example.myapplication.canvas.CanvasGeometry
import com.example.myapplication.canvas.HandleType
import com.example.myapplication.data.DrawingRepository
import com.example.myapplication.data.local.MaliuvalkaDatabase
import com.example.myapplication.model.BoardInfo
import com.example.myapplication.model.CanvasShape
import com.example.myapplication.model.DashStyle
import com.example.myapplication.model.DrawingStyle
import com.example.myapplication.model.FillStyle
import com.example.myapplication.model.Point2D
import com.example.myapplication.model.ShapeType
import com.example.myapplication.model.StrokeSize
import com.example.myapplication.model.ToolType
import com.example.myapplication.model.TldrawPalette
import com.example.myapplication.model.toGeoShapeTypeOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class CameraState(
    val panX: Float = 0f,
    val panY: Float = 0f,
    val zoom: Float = 1f
)

sealed interface EditorGestureMode {
    data object Idle : EditorGestureMode
    data object Panning : EditorGestureMode
    data class DrawingFreehand(val shape: CanvasShape, val worldPoints: MutableList<Point2D>) : EditorGestureMode
    data class DrawingGeo(val startWorld: Offset, val draft: CanvasShape) : EditorGestureMode
    data class MovingSelection(
        val initialShapes: Map<String, CanvasShape>,
        val startWorld: Offset
    ) : EditorGestureMode
    data class ResizingShape(
        val initialShape: CanvasShape,
        val handle: HandleType,
        val startWorld: Offset
    ) : EditorGestureMode
    data class MarqueeSelecting(val startWorld: Offset, val currentWorld: Offset) : EditorGestureMode
    data class Erasing(val trail: MutableList<Point2D>, val markedIds: MutableSet<String>) : EditorGestureMode
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DrawingRepository

    init {
        val db = MaliuvalkaDatabase.getInstance(application)
        repository = DrawingRepository(db.drawingDao())
    }

    private val _currentBoardId = MutableStateFlow<Long?>(null)
    val currentBoardId: StateFlow<Long?> = _currentBoardId.asStateFlow()

    val boards: StateFlow<List<BoardInfo>> = repository.observeBoards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentBoard: StateFlow<BoardInfo?> = combine(boards, _currentBoardId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val persistedShapes: StateFlow<List<CanvasShape>> = _currentBoardId
        .filterNotNull()
        .flatMapLatest { boardId -> repository.observeShapes(boardId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _transientOverrides = MutableStateFlow<Map<String, CanvasShape>>(emptyMap())

    val shapes: StateFlow<List<CanvasShape>> = combine(persistedShapes, _transientOverrides) { dbShapes, overrides ->
        if (overrides.isEmpty()) dbShapes
        else dbShapes.map { overrides[it.id] ?: it }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _camera = MutableStateFlow(CameraState())
    val camera: StateFlow<CameraState> = _camera.asStateFlow()

    private val _activeTool = MutableStateFlow(ToolType.DRAW)
    val activeTool: StateFlow<ToolType> = _activeTool.asStateFlow()

    private val _lastGeoTool = MutableStateFlow(ToolType.RECTANGLE)
    val lastGeoTool: StateFlow<ToolType> = _lastGeoTool.asStateFlow()

    private val _isToolLocked = MutableStateFlow(false)
    val isToolLocked: StateFlow<Boolean> = _isToolLocked.asStateFlow()

    private val _currentStyle = MutableStateFlow(DrawingStyle())
    val currentStyle: StateFlow<DrawingStyle> = _currentStyle.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedIds: StateFlow<Set<String>> = _selectedIds.asStateFlow()

    private val _draftShape = MutableStateFlow<CanvasShape?>(null)
    val draftShape: StateFlow<CanvasShape?> = _draftShape.asStateFlow()

    private val _marqueeRect = MutableStateFlow<Rect?>(null)
    val marqueeRect: StateFlow<Rect?> = _marqueeRect.asStateFlow()

    private val _eraserTrail = MutableStateFlow<List<Point2D>>(emptyList())
    val eraserTrail: StateFlow<List<Point2D>> = _eraserTrail.asStateFlow()

    private val _markedForEraseIds = MutableStateFlow<Set<String>>(emptySet())
    val markedForEraseIds: StateFlow<Set<String>> = _markedForEraseIds.asStateFlow()

    private val _editingTextShape = MutableStateFlow<CanvasShape?>(null)
    val editingTextShape: StateFlow<CanvasShape?> = _editingTextShape.asStateFlow()

    private val _showStylePanel = MutableStateFlow(false)
    val showStylePanel: StateFlow<Boolean> = _showStylePanel.asStateFlow()

    private val _showGeoPicker = MutableStateFlow(false)
    val showGeoPicker: StateFlow<Boolean> = _showGeoPicker.asStateFlow()

    private val _showBoardsSheet = MutableStateFlow(false)
    val showBoardsSheet: StateFlow<Boolean> = _showBoardsSheet.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>()
    val toastEvents = _toastEvents.asSharedFlow()

    private val undoStack = ArrayDeque<List<CanvasShape>>()
    private val redoStack = ArrayDeque<List<CanvasShape>>()
    private var viewportSaveJob: Job? = null
    private var gestureMode: EditorGestureMode = EditorGestureMode.Idle

    init {
        viewModelScope.launch {
            val initialId = repository.ensureInitialBoard()
            selectBoardInternal(initialId, resetHistory = true)
        }
    }

    private suspend fun selectBoardInternal(boardId: Long, resetHistory: Boolean) {
        _currentBoardId.value = boardId
        _selectedIds.value = emptySet()
        _transientOverrides.value = emptyMap()
        _draftShape.value = null
        _marqueeRect.value = null
        if (resetHistory) {
            undoStack.clear()
            redoStack.clear()
            syncUndoRedoFlags()
        }
        val board = repository.getBoard(boardId)
        if (board != null) {
            _camera.value = CameraState(board.panX, board.panY, board.zoom)
        } else {
            _camera.value = CameraState()
        }
    }

    fun selectBoard(boardId: Long) {
        if (_currentBoardId.value == boardId) {
            _showBoardsSheet.value = false
            return
        }
        viewModelScope.launch {
            persistCameraNow()
            val target = boards.value.firstOrNull { it.id == boardId }
            selectBoardInternal(boardId, resetHistory = true)
            if (target != null) {
                _camera.value = CameraState(target.panX, target.panY, target.zoom)
            }
            _showBoardsSheet.value = false
        }
    }

    fun createBoard(title: String) {
        viewModelScope.launch {
            persistCameraNow()
            val newId = repository.createBoard(title)
            selectBoardInternal(newId, resetHistory = true)
            _camera.value = CameraState()
            _showBoardsSheet.value = false
        }
    }

    fun duplicateBoard(board: BoardInfo) {
        viewModelScope.launch {
            persistCameraNow()
            val newId = repository.duplicateBoard(board.id, "${board.title} (копія)")
            if (newId != null) {
                selectBoardInternal(newId, resetHistory = true)
                _camera.value = CameraState(board.panX, board.panY, board.zoom)
            }
            _showBoardsSheet.value = false
        }
    }

    fun renameBoard(boardId: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameBoard(boardId, newTitle)
        }
    }

    fun deleteBoard(boardId: Long) {
        viewModelScope.launch {
            val fallbackId = repository.deleteBoard(boardId)
            if (fallbackId != null && _currentBoardId.value == boardId) {
                selectBoardInternal(fallbackId, resetHistory = true)
            }
        }
    }

    fun toggleGrid() {
        val board = currentBoard.value ?: return
        viewModelScope.launch {
            repository.updateBoardAppearance(board.id, !board.showGrid, board.isDarkCanvas)
        }
    }

    fun toggleDarkCanvas() {
        val board = currentBoard.value ?: return
        viewModelScope.launch {
            repository.updateBoardAppearance(board.id, board.showGrid, !board.isDarkCanvas)
        }
    }

    fun setTool(tool: ToolType) {
        _activeTool.value = tool
        if (tool.toGeoShapeTypeOrNull() != null &&
            tool != ToolType.ARROW &&
            tool != ToolType.LINE
        ) {
            _lastGeoTool.value = tool
        }
        if (tool != ToolType.SELECT) {
            _selectedIds.value = emptySet()
        }
        _showGeoPicker.value = false
        _showStylePanel.value = false
    }

    fun toggleToolLock() {
        _isToolLocked.value = !_isToolLocked.value
    }

    fun toggleStylePanel() {
        _showStylePanel.value = !_showStylePanel.value
        _showGeoPicker.value = false
    }

    fun toggleGeoPicker() {
        _showGeoPicker.value = !_showGeoPicker.value
        _showStylePanel.value = false
    }

    fun setShowBoardsSheet(show: Boolean) {
        _showBoardsSheet.value = show
        if (show) {
            _showStylePanel.value = false
            _showGeoPicker.value = false
        }
    }

    fun dismissPopovers() {
        _showStylePanel.value = false
        _showGeoPicker.value = false
    }

    fun updateColor(colorArgb: Long) {
        _currentStyle.value = _currentStyle.value.copy(colorArgb = colorArgb)
        applyStyleToSelection { it.copy(colorArgb = colorArgb) }
    }

    fun updateFillStyle(fillStyle: FillStyle) {
        _currentStyle.value = _currentStyle.value.copy(fillStyle = fillStyle)
        applyStyleToSelection { it.copy(fillStyle = fillStyle) }
    }

    fun updateDashStyle(dashStyle: DashStyle) {
        _currentStyle.value = _currentStyle.value.copy(dashStyle = dashStyle)
        applyStyleToSelection { it.copy(dashStyle = dashStyle) }
    }

    fun updateStrokeSize(strokeSize: StrokeSize) {
        _currentStyle.value = _currentStyle.value.copy(strokeSize = strokeSize)
        applyStyleToSelection { it.copy(strokeSize = strokeSize) }
    }

    private fun applyStyleToSelection(transform: (CanvasShape) -> CanvasShape) {
        val selected = _selectedIds.value
        if (selected.isEmpty()) return
        val boardId = _currentBoardId.value ?: return
        val snapshot = persistedShapes.value
        pushUndoSnapshot(snapshot)
        val updated = snapshot
            .filter { it.id in selected }
            .map { transform(it).copy(updatedAt = System.currentTimeMillis()) }
        viewModelScope.launch {
            repository.upsertShapes(updated)
        }
    }

    fun transformCamera(
        centroidScreen: Offset,
        panDeltaScreen: Offset,
        zoomFactor: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ) {
        val prev = _camera.value
        val newZoom = (prev.zoom * zoomFactor).coerceIn(0.15f, 5.0f)
        val worldAtCentroid = CanvasGeometry.screenToWorld(
            screen = centroidScreen,
            panX = prev.panX,
            panY = prev.panY,
            zoom = prev.zoom,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight
        )
        val targetScreen = centroidScreen + panDeltaScreen
        val newPanX = (targetScreen.x - canvasWidth / 2f) / newZoom - worldAtCentroid.x
        val newPanY = (targetScreen.y - canvasHeight / 2f) / newZoom - worldAtCentroid.y
        _camera.value = CameraState(newPanX, newPanY, newZoom)
        scheduleViewportSave()
    }

    fun resetZoom() {
        _camera.value = _camera.value.copy(zoom = 1f)
        scheduleViewportSave()
    }

    fun fitToContent(canvasWidth: Float, canvasHeight: Float) {
        val all = shapes.value
        if (all.isEmpty()) {
            _camera.value = CameraState(0f, 0f, 1f)
            scheduleViewportSave()
            return
        }
        val bounds = CanvasGeometry.combinedBounds(all) ?: return
        val padding = 140f
        val scaleX = canvasWidth / (bounds.width + padding)
        val scaleY = canvasHeight / (bounds.height + padding)
        val targetZoom = min(scaleX, scaleY).coerceIn(0.25f, 2.0f)
        val panX = -bounds.center.x
        val panY = -bounds.center.y
        _camera.value = CameraState(panX, panY, targetZoom)
        scheduleViewportSave()
    }

    private fun scheduleViewportSave() {
        viewportSaveJob?.cancel()
        viewportSaveJob = viewModelScope.launch {
            delay(400L)
            persistCameraNow()
        }
    }

    private suspend fun persistCameraNow() {
        val boardId = _currentBoardId.value ?: return
        val cam = _camera.value
        repository.updateViewport(boardId, cam.panX, cam.panY, cam.zoom)
    }

    fun cancelActiveSingleTouchGesture() {
        when (gestureMode) {
            is EditorGestureMode.DrawingFreehand,
            is EditorGestureMode.DrawingGeo,
            is EditorGestureMode.MarqueeSelecting,
            is EditorGestureMode.Erasing -> {
                gestureMode = EditorGestureMode.Idle
                _draftShape.value = null
                _marqueeRect.value = null
                _eraserTrail.value = emptyList()
                _markedForEraseIds.value = emptySet()
            }
            is EditorGestureMode.MovingSelection,
            is EditorGestureMode.ResizingShape -> {
                gestureMode = EditorGestureMode.Idle
                _transientOverrides.value = emptyMap()
            }
            else -> {
                gestureMode = EditorGestureMode.Idle
            }
        }
    }

    fun onPointerDown(
        screenPos: Offset,
        canvasWidth: Float,
        canvasHeight: Float
    ) {
        dismissPopovers()
        val boardId = _currentBoardId.value ?: return
        val cam = _camera.value
        val worldPos = CanvasGeometry.screenToWorld(
            screenPos, cam.panX, cam.panY, cam.zoom, canvasWidth, canvasHeight
        )
        val currentShapes = persistedShapes.value
        val maxZ = (currentShapes.maxOfOrNull { it.zIndex } ?: -1) + 1
        val style = _currentStyle.value

        when (val tool = _activeTool.value) {
            ToolType.HAND -> {
                gestureMode = EditorGestureMode.Panning
            }

            ToolType.SELECT -> {
                val currentSelected = _selectedIds.value
                if (currentSelected.size == 1) {
                    val selectedShape = currentShapes.firstOrNull { it.id == currentSelected.first() }
                    if (selectedShape != null) {
                        val handle = CanvasGeometry.hitTestHandle(selectedShape, worldPos, cam.zoom)
                        if (handle != null) {
                            gestureMode = EditorGestureMode.ResizingShape(
                                initialShape = selectedShape,
                                handle = handle,
                                startWorld = worldPos
                            )
                            return
                        }
                    }
                }

                val hit = CanvasGeometry.hitTestShapes(currentShapes, worldPos, cam.zoom)
                if (hit != null) {
                    val newSelection = if (hit.id in currentSelected) {
                        currentSelected
                    } else {
                        setOf(hit.id)
                    }
                    _selectedIds.value = newSelection
                    val movingMap = currentShapes
                        .filter { it.id in newSelection }
                        .associateBy { it.id }
                    gestureMode = EditorGestureMode.MovingSelection(
                        initialShapes = movingMap,
                        startWorld = worldPos
                    )
                } else {
                    _selectedIds.value = emptySet()
                    gestureMode = EditorGestureMode.MarqueeSelecting(
                        startWorld = worldPos,
                        currentWorld = worldPos
                    )
                    _marqueeRect.value = Rect(worldPos, worldPos)
                }
            }

            ToolType.DRAW, ToolType.HIGHLIGHT -> {
                val shapeType = if (tool == ToolType.HIGHLIGHT) {
                    ShapeType.HIGHLIGHT
                } else {
                    ShapeType.FREEHAND
                }
                val startPoints = mutableListOf(Point2D(worldPos.x, worldPos.y))
                val base = CanvasShape(
                    id = UUID.randomUUID().toString(),
                    boardId = boardId,
                    type = shapeType,
                    x = worldPos.x,
                    y = worldPos.y,
                    width = 4f,
                    height = 4f,
                    colorArgb = style.colorArgb,
                    fillStyle = style.fillStyle,
                    dashStyle = style.dashStyle,
                    strokeSize = style.strokeSize,
                    points = listOf(Point2D(0f, 0f)),
                    zIndex = maxZ
                )
                gestureMode = EditorGestureMode.DrawingFreehand(base, startPoints)
                _draftShape.value = base
            }

            ToolType.RECTANGLE, ToolType.ELLIPSE, ToolType.DIAMOND,
            ToolType.TRIANGLE, ToolType.ARROW, ToolType.LINE -> {
                val shapeType = tool.toGeoShapeTypeOrNull() ?: ShapeType.RECTANGLE
                val draft = if (shapeType == ShapeType.ARROW || shapeType == ShapeType.LINE) {
                    CanvasShape(
                        id = UUID.randomUUID().toString(),
                        boardId = boardId,
                        type = shapeType,
                        x = worldPos.x,
                        y = worldPos.y,
                        width = 4f,
                        height = 4f,
                        colorArgb = style.colorArgb,
                        fillStyle = style.fillStyle,
                        dashStyle = style.dashStyle,
                        strokeSize = style.strokeSize,
                        points = listOf(Point2D(0f, 0f), Point2D(4f, 4f)),
                        zIndex = maxZ
                    )
                } else {
                    CanvasShape(
                        id = UUID.randomUUID().toString(),
                        boardId = boardId,
                        type = shapeType,
                        x = worldPos.x,
                        y = worldPos.y,
                        width = 4f,
                        height = 4f,
                        colorArgb = style.colorArgb,
                        fillStyle = style.fillStyle,
                        dashStyle = style.dashStyle,
                        strokeSize = style.strokeSize,
                        zIndex = maxZ
                    )
                }
                gestureMode = EditorGestureMode.DrawingGeo(worldPos, draft)
                _draftShape.value = draft
            }

            ToolType.ERASER -> {
                val trail = mutableListOf(Point2D(worldPos.x, worldPos.y))
                val marked = mutableSetOf<String>()
                val hit = CanvasGeometry.hitTestShapes(currentShapes, worldPos, cam.zoom)
                if (hit != null) marked.add(hit.id)
                gestureMode = EditorGestureMode.Erasing(trail, marked)
                _eraserTrail.value = trail.toList()
                _markedForEraseIds.value = marked.toSet()
            }

            ToolType.TEXT -> {
                val newText = CanvasShape(
                    id = UUID.randomUUID().toString(),
                    boardId = boardId,
                    type = ShapeType.TEXT,
                    x = worldPos.x - 110f,
                    y = worldPos.y - 32f,
                    width = 240f,
                    height = 68f,
                    colorArgb = style.colorArgb,
                    fillStyle = FillStyle.NONE,
                    dashStyle = DashStyle.SOLID,
                    strokeSize = style.strokeSize,
                    text = "",
                    zIndex = maxZ
                )
                _editingTextShape.value = newText
                gestureMode = EditorGestureMode.Idle
            }

            ToolType.NOTE -> {
                val noteColor = if (style.colorArgb == TldrawPalette.Black) {
                    TldrawPalette.Yellow
                } else {
                    style.colorArgb
                }
                val newNote = CanvasShape(
                    id = UUID.randomUUID().toString(),
                    boardId = boardId,
                    type = ShapeType.NOTE,
                    x = worldPos.x - 130f,
                    y = worldPos.y - 120f,
                    width = 260f,
                    height = 240f,
                    colorArgb = noteColor,
                    fillStyle = FillStyle.SOLID,
                    dashStyle = DashStyle.SOLID,
                    strokeSize = StrokeSize.S,
                    text = "",
                    zIndex = maxZ
                )
                _editingTextShape.value = newNote
                gestureMode = EditorGestureMode.Idle
            }
        }
    }

    fun onPointerMove(
        screenPos: Offset,
        screenDelta: Offset,
        canvasWidth: Float,
        canvasHeight: Float
    ) {
        val cam = _camera.value
        val worldPos = CanvasGeometry.screenToWorld(
            screenPos, cam.panX, cam.panY, cam.zoom, canvasWidth, canvasHeight
        )
        when (val mode = gestureMode) {
            EditorGestureMode.Idle -> Unit

            EditorGestureMode.Panning -> {
                transformCamera(
                    centroidScreen = screenPos,
                    panDeltaScreen = screenDelta,
                    zoomFactor = 1f,
                    canvasWidth = canvasWidth,
                    canvasHeight = canvasHeight
                )
            }

            is EditorGestureMode.DrawingFreehand -> {
                val last = mode.worldPoints.lastOrNull()
                if (last == null ||
                    abs(worldPos.x - last.x) + abs(worldPos.y - last.y) >= 2.0f / cam.zoom
                ) {
                    mode.worldPoints.add(Point2D(worldPos.x, worldPos.y))
                    _draftShape.value = CanvasGeometry.normalizeFreehand(mode.shape, mode.worldPoints)
                }
            }

            is EditorGestureMode.DrawingGeo -> {
                val updated = if (
                    mode.draft.type == ShapeType.ARROW || mode.draft.type == ShapeType.LINE
                ) {
                    CanvasGeometry.buildLineShape(mode.draft, mode.startWorld, worldPos)
                } else {
                    val left = min(mode.startWorld.x, worldPos.x)
                    val top = min(mode.startWorld.y, worldPos.y)
                    val w = max(12f, abs(worldPos.x - mode.startWorld.x))
                    val h = max(12f, abs(worldPos.y - mode.startWorld.y))
                    mode.draft.copy(x = left, y = top, width = w, height = h)
                }
                gestureMode = mode.copy(draft = updated)
                _draftShape.value = updated
            }

            is EditorGestureMode.MovingSelection -> {
                val delta = worldPos - mode.startWorld
                val moved = mode.initialShapes.mapValues { (_, orig) ->
                    orig.copy(
                        x = orig.x + delta.x,
                        y = orig.y + delta.y,
                        updatedAt = System.currentTimeMillis()
                    )
                }
                _transientOverrides.value = moved
            }

            is EditorGestureMode.ResizingShape -> {
                val delta = worldPos - mode.startWorld
                val resized = CanvasGeometry.resizeShape(mode.initialShape, mode.handle, delta)
                _transientOverrides.value = mapOf(resized.id to resized)
            }

            is EditorGestureMode.MarqueeSelecting -> {
                val rect = Rect(mode.startWorld, worldPos)
                gestureMode = mode.copy(currentWorld = worldPos)
                _marqueeRect.value = rect
                val hits = CanvasGeometry.shapesIntersectingRect(persistedShapes.value, rect)
                _selectedIds.value = hits.map { it.id }.toSet()
            }

            is EditorGestureMode.Erasing -> {
                mode.trail.add(Point2D(worldPos.x, worldPos.y))
                if (mode.trail.size > 24) {
                    mode.trail.removeAt(0)
                }
                val hit = CanvasGeometry.hitTestShapes(persistedShapes.value, worldPos, cam.zoom)
                if (hit != null) {
                    mode.markedIds.add(hit.id)
                }
                _eraserTrail.value = mode.trail.toList()
                _markedForEraseIds.value = mode.markedIds.toSet()
            }
        }
    }

    fun onPointerUp() {
        val boardId = _currentBoardId.value
        val snapshot = persistedShapes.value

        when (val mode = gestureMode) {
            EditorGestureMode.Idle, EditorGestureMode.Panning -> Unit

            is EditorGestureMode.DrawingFreehand -> {
                val finalized = CanvasGeometry.normalizeFreehand(mode.shape, mode.worldPoints)
                _draftShape.value = null
                if (boardId != null) {
                    pushUndoSnapshot(snapshot)
                    viewModelScope.launch {
                        repository.upsertShape(finalized)
                    }
                }
            }

            is EditorGestureMode.DrawingGeo -> {
                val draft = mode.draft
                _draftShape.value = null
                val isValidSize = if (draft.type == ShapeType.ARROW || draft.type == ShapeType.LINE) {
                    val (s, e) = CanvasGeometry.lineEndpointsWorld(draft)
                    abs(e.x - s.x) > 10f || abs(e.y - s.y) > 10f
                } else {
                    draft.width > 14f || draft.height > 14f
                }
                val finalShape = if (isValidSize) {
                    draft
                } else {
                    if (draft.type == ShapeType.ARROW || draft.type == ShapeType.LINE) {
                        CanvasGeometry.buildLineShape(
                            draft,
                            Offset(draft.x, draft.y),
                            Offset(draft.x + 140f, draft.y)
                        )
                    } else {
                        draft.copy(width = 140f, height = 100f)
                    }
                }
                if (boardId != null) {
                    pushUndoSnapshot(snapshot)
                    viewModelScope.launch {
                        repository.upsertShape(finalShape)
                    }
                    if (!_isToolLocked.value) {
                        _activeTool.value = ToolType.SELECT
                        _selectedIds.value = setOf(finalShape.id)
                    }
                }
            }

            is EditorGestureMode.MovingSelection -> {
                val overrides = _transientOverrides.value
                _transientOverrides.value = emptyMap()
                if (overrides.isNotEmpty()) {
                    val changed = overrides.values.any { moved ->
                        val orig = mode.initialShapes[moved.id]
                        orig != null && (abs(moved.x - orig.x) > 0.5f || abs(moved.y - orig.y) > 0.5f)
                    }
                    if (changed) {
                        pushUndoSnapshot(snapshot)
                        viewModelScope.launch {
                            repository.upsertShapes(overrides.values.toList())
                        }
                    }
                }
            }

            is EditorGestureMode.ResizingShape -> {
                val overrides = _transientOverrides.value
                _transientOverrides.value = emptyMap()
                if (overrides.isNotEmpty()) {
                    pushUndoSnapshot(snapshot)
                    viewModelScope.launch {
                        repository.upsertShapes(overrides.values.toList())
                    }
                }
            }

            is EditorGestureMode.MarqueeSelecting -> {
                _marqueeRect.value = null
            }

            is EditorGestureMode.Erasing -> {
                val toDelete = mode.markedIds.toList()
                _eraserTrail.value = emptyList()
                _markedForEraseIds.value = emptySet()
                if (boardId != null && toDelete.isNotEmpty()) {
                    pushUndoSnapshot(snapshot)
                    viewModelScope.launch {
                        repository.deleteShapes(boardId, toDelete)
                    }
                }
            }
        }
        gestureMode = EditorGestureMode.Idle
    }

    fun onDoubleTap(screenPos: Offset, canvasWidth: Float, canvasHeight: Float) {
        val cam = _camera.value
        val worldPos = CanvasGeometry.screenToWorld(
            screenPos, cam.panX, cam.panY, cam.zoom, canvasWidth, canvasHeight
        )
        val hit = CanvasGeometry.hitTestShapes(persistedShapes.value, worldPos, cam.zoom) ?: return
        if (hit.type == ShapeType.TEXT ||
            hit.type == ShapeType.NOTE ||
            hit.type == ShapeType.RECTANGLE ||
            hit.type == ShapeType.ELLIPSE ||
            hit.type == ShapeType.DIAMOND ||
            hit.type == ShapeType.TRIANGLE
        ) {
            _selectedIds.value = setOf(hit.id)
            _editingTextShape.value = hit
        }
    }

    fun openTextEditorForSelected() {
        val id = _selectedIds.value.firstOrNull() ?: return
        val shape = persistedShapes.value.firstOrNull { it.id == id } ?: return
        _editingTextShape.value = shape
    }

    fun commitTextEdit(newText: String) {
        val target = _editingTextShape.value ?: return
        _editingTextShape.value = null
        val trimmed = newText.trimEnd()
        val existsInDb = persistedShapes.value.any { it.id == target.id }

        if (!existsInDb && trimmed.isBlank()) {
            return
        }

        val snapshot = persistedShapes.value
        pushUndoSnapshot(snapshot)

        val updated = if (target.type == ShapeType.TEXT) {
            val lines = trimmed.lines().ifEmpty { listOf("") }
            val maxLineChars = lines.maxOf { it.length }.coerceAtLeast(4)
            val charW = target.strokeSize.fontSizeSp * 0.68f
            val lineH = target.strokeSize.fontSizeSp * 1.45f
            val calcW = max(120f, min(520f, maxLineChars * charW + 32f))
            val calcH = max(56f, lines.size * lineH + 24f)
            target.copy(
                text = trimmed,
                width = max(target.width, calcW),
                height = max(target.height, calcH),
                updatedAt = System.currentTimeMillis()
            )
        } else {
            target.copy(
                text = trimmed,
                updatedAt = System.currentTimeMillis()
            )
        }

        viewModelScope.launch {
            repository.upsertShape(updated)
        }
        if (!_isToolLocked.value && !existsInDb) {
            _activeTool.value = ToolType.SELECT
            _selectedIds.value = setOf(updated.id)
        }
    }

    fun dismissTextEdit() {
        _editingTextShape.value = null
    }

    fun deleteSelected() {
        val selected = _selectedIds.value.toList()
        val boardId = _currentBoardId.value ?: return
        if (selected.isEmpty()) return
        pushUndoSnapshot(persistedShapes.value)
        _selectedIds.value = emptySet()
        viewModelScope.launch {
            repository.deleteShapes(boardId, selected)
        }
    }

    fun duplicateSelected() {
        val selected = _selectedIds.value
        val current = persistedShapes.value
        if (selected.isEmpty()) return
        pushUndoSnapshot(current)
        var maxZ = (current.maxOfOrNull { it.zIndex } ?: 0)
        val now = System.currentTimeMillis()
        val clones = current.filter { it.id in selected }.map { shape ->
            maxZ += 1
            shape.copy(
                id = UUID.randomUUID().toString(),
                x = shape.x + 28f,
                y = shape.y + 28f,
                zIndex = maxZ,
                updatedAt = now
            )
        }
        _selectedIds.value = clones.map { it.id }.toSet()
        viewModelScope.launch {
            repository.upsertShapes(clones)
        }
    }

    fun bringSelectedToFront() {
        val selected = _selectedIds.value
        val current = persistedShapes.value
        if (selected.isEmpty()) return
        pushUndoSnapshot(current)
        var maxZ = current.maxOfOrNull { it.zIndex } ?: 0
        val updated = current.filter { it.id in selected }.map {
            maxZ += 1
            it.copy(zIndex = maxZ, updatedAt = System.currentTimeMillis())
        }
        viewModelScope.launch {
            repository.upsertShapes(updated)
        }
    }

    fun sendSelectedToBack() {
        val selected = _selectedIds.value
        val current = persistedShapes.value
        if (selected.isEmpty()) return
        pushUndoSnapshot(current)
        var minZ = (current.minOfOrNull { it.zIndex } ?: 0) - selected.size
        val updated = current.filter { it.id in selected }.map {
            minZ += 1
            it.copy(zIndex = minZ, updatedAt = System.currentTimeMillis())
        }
        viewModelScope.launch {
            repository.upsertShapes(updated)
        }
    }

    fun clearCurrentBoard() {
        val boardId = _currentBoardId.value ?: return
        val current = persistedShapes.value
        if (current.isEmpty()) return
        pushUndoSnapshot(current)
        _selectedIds.value = emptySet()
        viewModelScope.launch {
            repository.clearBoard(boardId)
        }
    }

    fun undo() {
        val boardId = _currentBoardId.value ?: return
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeLast()
        redoStack.addLast(persistedShapes.value)
        _selectedIds.value = emptySet()
        syncUndoRedoFlags()
        viewModelScope.launch {
            repository.replaceBoardShapes(boardId, previous)
        }
    }

    fun redo() {
        val boardId = _currentBoardId.value ?: return
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(persistedShapes.value)
        _selectedIds.value = emptySet()
        syncUndoRedoFlags()
        viewModelScope.launch {
            repository.replaceBoardShapes(boardId, next)
        }
    }

    fun exportBoardToGallery() {
        val board = currentBoard.value ?: return
        val currentShapes = shapes.value
        viewModelScope.launch {
            val result = BoardExporter.saveBoardToGallery(
                context = getApplication(),
                boardTitle = board.title,
                shapes = currentShapes,
                isDarkCanvas = board.isDarkCanvas
            )
            result.onSuccess {
                _toastEvents.emit("Збережено в Галерею (Pictures/Maliuvalka)")
            }.onFailure { err ->
                _toastEvents.emit("Помилка експорту: ${err.localizedMessage ?: "невідома"}")
            }
        }
    }

    private fun pushUndoSnapshot(snapshot: List<CanvasShape>) {
        undoStack.addLast(snapshot)
        if (undoStack.size > 50) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        syncUndoRedoFlags()
    }

    private fun syncUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }
}
