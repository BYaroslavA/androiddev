package com.example.myapplication.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.model.DashStyle
import com.example.myapplication.model.DrawingStyle
import com.example.myapplication.model.FillStyle
import com.example.myapplication.model.StrokeSize
import com.example.myapplication.model.TldrawPalette
import com.example.myapplication.model.ToolType
import com.example.myapplication.model.isGeoShapeTool
import kotlin.math.roundToInt

@Composable
private fun pillSurfaceColor(isDarkCanvas: Boolean): Color =
    if (isDarkCanvas) Color(0xFF1E293B).copy(alpha = 0.95f) else Color.White.copy(alpha = 0.96f)

@Composable
private fun pillBorderColor(isDarkCanvas: Boolean): Color =
    if (isDarkCanvas) Color(0xFF334155) else Color(0xFFE2E8F0)

@Composable
private fun pillContentColor(isDarkCanvas: Boolean): Color =
    if (isDarkCanvas) Color(0xFFF1F5F9) else Color(0xFF1E293B)

@Composable
fun TopBarOverlay(
    boardTitle: String,
    canUndo: Boolean,
    canRedo: Boolean,
    currentStyle: DrawingStyle,
    isDarkCanvas: Boolean,
    onOpenBoards: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleStylePanel: () -> Unit,
    onExportPng: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = pillSurfaceColor(isDarkCanvas)
    val border = BorderStroke(1.dp, pillBorderColor(isDarkCanvas))
    val fg = pillContentColor(isDarkCanvas)
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Island: Boards + Undo/Redo
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenBoards,
                shape = shape,
                color = bg,
                border = border,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Дошки",
                        tint = fg,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = boardTitle,
                        color = fg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 120.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = fg.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Surface(
                shape = shape,
                color = bg,
                border = border,
                shadowElevation = 4.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Скасувати",
                            tint = if (canUndo) fg else fg.copy(alpha = 0.28f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Повторити",
                            tint = if (canRedo) fg else fg.copy(alpha = 0.28f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Right Island: Style & Export
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onToggleStylePanel,
                shape = shape,
                color = bg,
                border = border,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(TldrawPalette.displayColor(currentStyle.colorArgb, isDarkCanvas))
                            .border(1.dp, fg.copy(alpha = 0.25f), CircleShape)
                    )
                    Text(
                        text = currentStyle.strokeSize.label,
                        color = fg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                onClick = onExportPng,
                shape = shape,
                color = bg,
                border = border,
                shadowElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Зберегти PNG",
                        tint = fg,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StylePanelPopover(
    visible: Boolean,
    style: DrawingStyle,
    isDarkCanvas: Boolean,
    onColorSelected: (Long) -> Unit,
    onFillSelected: (FillStyle) -> Unit,
    onDashSelected: (DashStyle) -> Unit,
    onSizeSelected: (StrokeSize) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        val bg = pillSurfaceColor(isDarkCanvas)
        val border = BorderStroke(1.dp, pillBorderColor(isDarkCanvas))
        val fg = pillContentColor(isDarkCanvas)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bg,
            border = border,
            shadowElevation = 10.dp,
            modifier = Modifier.width(236.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Колір",
                    color = fg.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TldrawPalette.colors.forEach { argb ->
                        val selected = style.colorArgb == argb
                        val swatchColor = TldrawPalette.displayColor(argb, isDarkCanvas)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color(0xFF2563EB) else fg.copy(alpha = 0.2f),
                                    shape = CircleShape
                                )
                                .clickable { onColorSelected(argb) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                val lum = 0.299f * swatchColor.red + 0.587f * swatchColor.green + 0.114f * swatchColor.blue
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = if (lum > 0.6f) Color.Black else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Заливка",
                    color = fg.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StyleChip(
                        label = "Пусто",
                        selected = style.fillStyle == FillStyle.NONE,
                        isDark = isDarkCanvas,
                        onClick = { onFillSelected(FillStyle.NONE) },
                        modifier = Modifier.weight(1f)
                    )
                    StyleChip(
                        label = "Тінт",
                        selected = style.fillStyle == FillStyle.SEMI,
                        isDark = isDarkCanvas,
                        onClick = { onFillSelected(FillStyle.SEMI) },
                        modifier = Modifier.weight(1f)
                    )
                    StyleChip(
                        label = "Повна",
                        selected = style.fillStyle == FillStyle.SOLID,
                        isDark = isDarkCanvas,
                        onClick = { onFillSelected(FillStyle.SOLID) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Штрих",
                    color = fg.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StyleChip(
                        label = "───",
                        selected = style.dashStyle == DashStyle.SOLID,
                        isDark = isDarkCanvas,
                        onClick = { onDashSelected(DashStyle.SOLID) },
                        modifier = Modifier.weight(1f)
                    )
                    StyleChip(
                        label = "- - -",
                        selected = style.dashStyle == DashStyle.DASHED,
                        isDark = isDarkCanvas,
                        onClick = { onDashSelected(DashStyle.DASHED) },
                        modifier = Modifier.weight(1f)
                    )
                    StyleChip(
                        label = "····",
                        selected = style.dashStyle == DashStyle.DOTTED,
                        isDark = isDarkCanvas,
                        onClick = { onDashSelected(DashStyle.DOTTED) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Розмір",
                    color = fg.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StrokeSize.entries.forEach { size ->
                        StyleChip(
                            label = size.label,
                            selected = style.strokeSize == size,
                            isDark = isDarkCanvas,
                            onClick = { onSizeSelected(size) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleChip(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBg = Color(0xFF2563EB)
    val inactiveBg = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)
    val fg = if (selected) Color.White else pillContentColor(isDark)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) activeBg else inactiveBg,
        modifier = modifier.height(32.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = fg,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SelectionActionsBar(
    visible: Boolean,
    canEditText: Boolean,
    isDarkCanvas: Boolean,
    onEditText: () -> Unit,
    onDuplicate: () -> Unit,
    onBringToFront: () -> Unit,
    onSendToBack: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        val bg = pillSurfaceColor(isDarkCanvas)
        val border = BorderStroke(1.dp, pillBorderColor(isDarkCanvas))
        val fg = pillContentColor(isDarkCanvas)

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = bg,
            border = border,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canEditText) {
                    IconButton(onClick = onEditText, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Title,
                            contentDescription = "Редагувати текст",
                            tint = fg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onDuplicate, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Дублювати",
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onBringToFront, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.FlipToFront,
                        contentDescription = "На передній план",
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onSendToBack, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.FlipToBack,
                        contentDescription = "На задній план",
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Видалити",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GeoShapePickerPopover(
    visible: Boolean,
    activeTool: ToolType,
    isDarkCanvas: Boolean,
    onSelectGeo: (ToolType) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        val bg = pillSurfaceColor(isDarkCanvas)
        val border = BorderStroke(1.dp, pillBorderColor(isDarkCanvas))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = bg,
            border = border,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ToolButton(
                    icon = Icons.Rounded.CropSquare,
                    label = "Прямокутник",
                    selected = activeTool == ToolType.RECTANGLE,
                    isDarkCanvas = isDarkCanvas,
                    onClick = { onSelectGeo(ToolType.RECTANGLE) }
                )
                ToolButton(
                    icon = Icons.Rounded.RadioButtonUnchecked,
                    label = "Еліпс",
                    selected = activeTool == ToolType.ELLIPSE,
                    isDarkCanvas = isDarkCanvas,
                    onClick = { onSelectGeo(ToolType.ELLIPSE) }
                )
                ToolButton(
                    icon = Icons.Rounded.Diamond,
                    label = "Ромб",
                    selected = activeTool == ToolType.DIAMOND,
                    isDarkCanvas = isDarkCanvas,
                    onClick = { onSelectGeo(ToolType.DIAMOND) }
                )
                ToolButton(
                    icon = Icons.Rounded.ChangeHistory,
                    label = "Трикутник",
                    selected = activeTool == ToolType.TRIANGLE,
                    isDarkCanvas = isDarkCanvas,
                    onClick = { onSelectGeo(ToolType.TRIANGLE) }
                )
            }
        }
    }
}

@Composable
fun BottomToolDock(
    activeTool: ToolType,
    lastGeoTool: ToolType,
    isToolLocked: Boolean,
    isDarkCanvas: Boolean,
    onSelectTool: (ToolType) -> Unit,
    onToggleGeoPicker: () -> Unit,
    onToggleToolLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = pillSurfaceColor(isDarkCanvas)
    val border = BorderStroke(1.dp, pillBorderColor(isDarkCanvas))
    val geoIcon = when (lastGeoTool) {
        ToolType.ELLIPSE -> Icons.Rounded.RadioButtonUnchecked
        ToolType.DIAMOND -> Icons.Rounded.Diamond
        ToolType.TRIANGLE -> Icons.Rounded.ChangeHistory
        else -> Icons.Rounded.CropSquare
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = border,
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolButton(
                icon = Icons.Rounded.NearMe,
                label = "Вибір",
                selected = activeTool == ToolType.SELECT,
                isDarkCanvas = isDarkCanvas,
                onClick = { onSelectTool(ToolType.SELECT) }
            )
            ToolButton(
                icon = Icons.Rounded.PanTool,
                label = "Рука",
                selected = activeTool == ToolType.HAND,
                isDarkCanvas = isDarkCanvas,
                onClick = { onSelectTool(ToolType.HAND) }
            )
            ToolButton(
                icon = Icons.Rounded.Edit,
                label = "Олівець",
                selected = activeTool == ToolType.DRAW,
                isDarkCanvas = isDarkCanvas,
                onClick = { onSelectTool(ToolType.DRAW) }
            )
            ToolButton(
                icon = Icons.Rounded.BorderColor,
                label = "Маркер",
                selected = activeTool == ToolType.HIGHLIGHT,
                isDarkCanvas = isDarkCanvas,
                onClick = { onSelectTool(ToolType.HIGHLIGHT) }
            )
            ToolButton(
                icon = Icons.Rounded.AutoFixNormal,
                label = "Гумка",
                selected = activeTool == ToolType.ERASER,
                isDarkCanvas = isDarkCanvas,
                onClick = { onSelectTool(ToolType.ERASER) }
            )
            ToolButton(
                icon = geoIcon,
                label = "Фігура",
                selected = activeTool.isGeoShapeTool(),
                isDarkCanvas = isDarkCanvas,
                onClick = {
                    if (activeTool.isGeoShapeTool()) {
                        onToggleGeoPicker()
                    } else {
                        onSelectTool(lastGeoTool)
                        onToggleGeoPicker()
                    }
                }
            )
            ToolButton(
                icon = Icons.Rounded.NorthEast,
                label = "Стрілка",
                selected = activeTool == ToolType.ARROW,
                isDarkCanvas = isDarkCanvas,
                onClick = { onSelectTool(ToolType.ARROW) }
            )
            ToolButton(
                icon = Icons.Rounded.Remove,
                label = "Лінія",
                selected = activeTool == ToolType.LINE,
                isDarkCanvas = isDarkCanvas,
                onClick = { onSelectTool(ToolType.LINE) }
            )
            ToolButton(
                icon = Icons.Rounded.Title,
                label = "Текст",
                selected = activeTool == ToolType.TEXT,
                isDarkCanvas = isDarkCanvas,
                onClick = { onSelectTool(ToolType.TEXT) }
            )
            ToolButton(
                icon = Icons.AutoMirrored.Rounded.StickyNote2,
                label = "Стікер",
                selected = activeTool == ToolType.NOTE,
                isDarkCanvas = isDarkCanvas,
                onClick = { onSelectTool(ToolType.NOTE) }
            )

            Spacer(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(1.dp)
                    .height(24.dp)
                    .background(pillBorderColor(isDarkCanvas))
            )

            ToolButton(
                icon = if (isToolLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                label = "Фіксувати інструмент",
                selected = isToolLocked,
                isDarkCanvas = isDarkCanvas,
                onClick = onToggleToolLock
            )
        }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    isDarkCanvas: Boolean,
    onClick: () -> Unit
) {
    val fg = pillContentColor(isDarkCanvas)
    val bgColor = if (selected) Color(0xFF2563EB) else Color.Transparent
    val tint = if (selected) Color.White else fg
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun ZoomPill(
    zoom: Float,
    isDarkCanvas: Boolean,
    onResetZoom: () -> Unit,
    onFitToContent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = pillSurfaceColor(isDarkCanvas)
    val border = BorderStroke(1.dp, pillBorderColor(isDarkCanvas))
    val fg = pillContentColor(isDarkCanvas)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = border,
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${(zoom * 100).roundToInt()}%",
                color = fg,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable(onClick = onResetZoom)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(pillBorderColor(isDarkCanvas))
            )
            Box(
                modifier = Modifier
                    .clickable(onClick = onFitToContent)
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitScreen,
                    contentDescription = "Вмістити все",
                    tint = fg.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
