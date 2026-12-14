package com.example.myapplication.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.model.BoardInfo
import com.example.myapplication.model.CanvasShape
import com.example.myapplication.model.ShapeType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardsBottomSheet(
    visible: Boolean,
    boards: List<BoardInfo>,
    currentBoard: BoardInfo?,
    onDismiss: () -> Unit,
    onSelectBoard: (Long) -> Unit,
    onCreateBoard: (String) -> Unit,
    onRenameBoard: (Long, String) -> Unit,
    onDuplicateBoard: (BoardInfo) -> Unit,
    onDeleteBoard: (Long) -> Unit,
    onToggleGrid: () -> Unit,
    onToggleDarkCanvas: () -> Unit,
    onClearCurrentBoard: () -> Unit
) {
    if (!visible) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newBoardTitle by remember { mutableStateOf("") }
    var renamingBoard by remember { mutableStateOf<BoardInfo?>(null) }
    var renameText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Малювалка",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Дошки зберігаються локально в Room SQLite",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (currentBoard != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = currentBoard.showGrid,
                        onClick = onToggleGrid,
                        label = { Text("Сітка") },
                        leadingIcon = {
                            Icon(Icons.Rounded.GridOn, null, Modifier.size(16.dp))
                        }
                    )
                    FilterChip(
                        selected = currentBoard.isDarkCanvas,
                        onClick = onToggleDarkCanvas,
                        label = { Text("Темне полотно") },
                        leadingIcon = {
                            Icon(Icons.Rounded.DarkMode, null, Modifier.size(16.dp))
                        }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            onClearCurrentBoard()
                            onDismiss()
                        },
                        label = { Text("Очистити") },
                        leadingIcon = {
                            Icon(Icons.Rounded.CleaningServices, null, Modifier.size(16.dp))
                        }
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newBoardTitle,
                    onValueChange = { newBoardTitle = it },
                    placeholder = { Text("Назва нової дошки...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onCreateBoard(newBoardTitle.trim().ifBlank { "Дошка ${boards.size + 1}" })
                        newBoardTitle = ""
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Створити")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(boards, key = { it.id }) { board ->
                    val isSelected = board.id == currentBoard?.id
                    Surface(
                        onClick = { onSelectBoard(board.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            Color(0xFF2563EB).copy(alpha = 0.10f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, Color(0xFF2563EB))
                        } else {
                            null
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = board.title,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${board.shapeCount} елементів",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    renamingBoard = board
                                    renameText = board.title
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DriveFileRenameOutline,
                                    contentDescription = "Перейменувати",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDuplicateBoard(board) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Дублювати",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteBoard(board.id) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Видалити",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val targetRename = renamingBoard
    if (targetRename != null) {
        AlertDialog(
            onDismissRequest = { renamingBoard = null },
            title = { Text("Перейменувати дошку") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameBoard(targetRename.id, renameText)
                        renamingBoard = null
                    }
                ) {
                    Text("Зберегти")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingBoard = null }) {
                    Text("Скасувати")
                }
            }
        )
    }
}

@Composable
fun TextEditorDialog(
    shape: CanvasShape?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (shape == null) return
    var text by remember(shape.id) { mutableStateOf(shape.text) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(shape.id) {
        focusRequester.requestFocus()
    }

    val title = when (shape.type) {
        ShapeType.NOTE -> "Текст стікера"
        ShapeType.TEXT -> "Текст на полотні"
        else -> "Підпис фігури"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Введіть текст...") },
                minLines = 2,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(text) }) {
                Text("Готово")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати")
            }
        }
    )
}
