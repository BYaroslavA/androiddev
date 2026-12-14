package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.model.ShapeType
import com.example.myapplication.ui.components.BoardsBottomSheet
import com.example.myapplication.ui.components.BottomToolDock
import com.example.myapplication.ui.components.GeoShapePickerPopover
import com.example.myapplication.ui.components.SelectionActionsBar
import com.example.myapplication.ui.components.StylePanelPopover
import com.example.myapplication.ui.components.TextEditorDialog
import com.example.myapplication.ui.components.TldrawCanvas
import com.example.myapplication.ui.components.TopBarOverlay
import com.example.myapplication.ui.components.ZoomPill

@Composable
fun EditorScreen(
    viewModel: EditorViewModel = viewModel()
) {
    val boards by viewModel.boards.collectAsStateWithLifecycle()
    val currentBoard by viewModel.currentBoard.collectAsStateWithLifecycle()
    val shapes by viewModel.shapes.collectAsStateWithLifecycle()
    val draftShape by viewModel.draftShape.collectAsStateWithLifecycle()
    val camera by viewModel.camera.collectAsStateWithLifecycle()
    val activeTool by viewModel.activeTool.collectAsStateWithLifecycle()
    val lastGeoTool by viewModel.lastGeoTool.collectAsStateWithLifecycle()
    val isToolLocked by viewModel.isToolLocked.collectAsStateWithLifecycle()
    val currentStyle by viewModel.currentStyle.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val marqueeRect by viewModel.marqueeRect.collectAsStateWithLifecycle()
    val eraserTrail by viewModel.eraserTrail.collectAsStateWithLifecycle()
    val markedForEraseIds by viewModel.markedForEraseIds.collectAsStateWithLifecycle()
    val editingTextShape by viewModel.editingTextShape.collectAsStateWithLifecycle()
    val showStylePanel by viewModel.showStylePanel.collectAsStateWithLifecycle()
    val showGeoPicker by viewModel.showGeoPicker.collectAsStateWithLifecycle()
    val showBoardsSheet by viewModel.showBoardsSheet.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isDarkCanvas = currentBoard?.isDarkCanvas ?: false
    val showGrid = currentBoard?.showGrid ?: true
    val selectedSingleShape = if (selectedIds.size == 1) {
        shapes.firstOrNull { it.id == selectedIds.first() }
    } else {
        null
    }
    val canEditText = selectedSingleShape != null && (
        selectedSingleShape.type == ShapeType.TEXT ||
            selectedSingleShape.type == ShapeType.NOTE ||
            selectedSingleShape.type == ShapeType.RECTANGLE ||
            selectedSingleShape.type == ShapeType.ELLIPSE ||
            selectedSingleShape.type == ShapeType.DIAMOND ||
            selectedSingleShape.type == ShapeType.TRIANGLE
        )

    Box(modifier = Modifier.fillMaxSize()) {
            TldrawCanvas(
                shapes = shapes,
                draftShape = draftShape,
                selectedIds = selectedIds,
                marqueeRect = marqueeRect,
                eraserTrail = eraserTrail,
                markedForEraseIds = markedForEraseIds,
                camera = camera,
                showGrid = showGrid,
                isDarkCanvas = isDarkCanvas,
                onCanvasSizeChanged = { canvasSize = it },
                onPointerDown = viewModel::onPointerDown,
                onPointerMove = viewModel::onPointerMove,
                onPointerUp = viewModel::onPointerUp,
                onCancelSingleTouch = viewModel::cancelActiveSingleTouchGesture,
                onTransformCamera = viewModel::transformCamera,
                onDoubleTap = viewModel::onDoubleTap
            )

            // Top Floating Islands
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TopBarOverlay(
                    boardTitle = currentBoard?.title ?: "Малювалка",
                    canUndo = canUndo,
                    canRedo = canRedo,
                    currentStyle = currentStyle,
                    isDarkCanvas = isDarkCanvas,
                    onOpenBoards = { viewModel.setShowBoardsSheet(true) },
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onToggleStylePanel = viewModel::toggleStylePanel,
                    onExportPng = viewModel::exportBoardToGallery
                )

                StylePanelPopover(
                    visible = showStylePanel,
                    style = currentStyle,
                    isDarkCanvas = isDarkCanvas,
                    onColorSelected = viewModel::updateColor,
                    onFillSelected = viewModel::updateFillStyle,
                    onDashSelected = viewModel::updateDashStyle,
                    onSizeSelected = viewModel::updateStrokeSize,
                    modifier = Modifier.align(Alignment.End)
                )
            }

            // Bottom Floating Area
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectionActionsBar(
                    visible = selectedIds.isNotEmpty() && !showGeoPicker,
                    canEditText = canEditText,
                    isDarkCanvas = isDarkCanvas,
                    onEditText = viewModel::openTextEditorForSelected,
                    onDuplicate = viewModel::duplicateSelected,
                    onBringToFront = viewModel::bringSelectedToFront,
                    onSendToBack = viewModel::sendSelectedToBack,
                    onDelete = viewModel::deleteSelected
                )

                GeoShapePickerPopover(
                    visible = showGeoPicker,
                    activeTool = activeTool,
                    isDarkCanvas = isDarkCanvas,
                    onSelectGeo = viewModel::setTool
                )

                BottomToolDock(
                    activeTool = activeTool,
                    lastGeoTool = lastGeoTool,
                    isToolLocked = isToolLocked,
                    isDarkCanvas = isDarkCanvas,
                    onSelectTool = viewModel::setTool,
                    onToggleGeoPicker = viewModel::toggleGeoPicker,
                    onToggleToolLock = viewModel::toggleToolLock
                )

                ZoomPill(
                    zoom = camera.zoom,
                    isDarkCanvas = isDarkCanvas,
                    onResetZoom = viewModel::resetZoom,
                    onFitToContent = {
                        viewModel.fitToContent(
                            canvasSize.width.toFloat().coerceAtLeast(1f),
                            canvasSize.height.toFloat().coerceAtLeast(1f)
                        )
                    },
                    modifier = Modifier.align(Alignment.Start)
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 112.dp)
            )
        }

    BoardsBottomSheet(
        visible = showBoardsSheet,
        boards = boards,
        currentBoard = currentBoard,
        onDismiss = { viewModel.setShowBoardsSheet(false) },
        onSelectBoard = viewModel::selectBoard,
        onCreateBoard = viewModel::createBoard,
        onRenameBoard = viewModel::renameBoard,
        onDuplicateBoard = viewModel::duplicateBoard,
        onDeleteBoard = viewModel::deleteBoard,
        onToggleGrid = viewModel::toggleGrid,
        onToggleDarkCanvas = viewModel::toggleDarkCanvas,
        onClearCurrentBoard = viewModel::clearCurrentBoard
    )

    TextEditorDialog(
        shape = editingTextShape,
        onConfirm = viewModel::commitTextEdit,
        onDismiss = viewModel::dismissTextEdit
    )
}
