package com.example.myapplication.canvas

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.myapplication.model.CanvasShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

object BoardExporter {

    suspend fun saveBoardToGallery(
        context: Context,
        boardTitle: String,
        shapes: List<CanvasShape>,
        isDarkCanvas: Boolean
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderBoardBitmap(shapes, isDarkCanvas)
            val safeName = boardTitle
                .replace(Regex("[^a-zA-Z0-9а-яА-ЯіІїЇєЄґҐ_-]"), "_")
                .ifBlank { "maliuvalka" }
            val filename = "${safeName}_${System.currentTimeMillis()}.png"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/Maliuvalka"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Не вдалося створити файл зображення")

            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    error("Не вдалося зберегти PNG")
                }
            } ?: error("Не вдалося відкрити потік запису")

            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            bitmap.recycle()
            uri
        }
    }

    private fun renderBoardBitmap(
        shapes: List<CanvasShape>,
        isDarkCanvas: Boolean
    ): Bitmap {
        val padding = 80f
        val bounds = CanvasGeometry.combinedBounds(shapes)
        val contentW = if (bounds != null) max(320f, bounds.width + padding * 2f) else 1080f
        val contentH = if (bounds != null) max(320f, bounds.height + padding * 2f) else 1080f

        val maxDim = 2800f
        val scale = min(2f, min(maxDim / contentW, maxDim / contentH)).coerceAtLeast(0.5f)
        val bmpW = ceil(contentW * scale).toInt().coerceAtLeast(320)
        val bmpH = ceil(contentH * scale).toInt().coerceAtLeast(320)

        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val composeCanvas = Canvas(bitmap.asImageBitmap())
        val drawScope = CanvasDrawScope()

        drawScope.draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = composeCanvas,
            size = Size(bmpW.toFloat(), bmpH.toFloat())
        ) {
            drawRect(
                color = if (isDarkCanvas) Color(0xFF0F172A) else Color(0xFFF9FAFB)
            )
            if (bounds != null) {
                composeCanvas.save()
                composeCanvas.scale(scale, scale)
                translate(left = -bounds.left + padding, top = -bounds.top + padding) {
                    for (shape in shapes) {
                        ShapeRenderer.drawShape(
                            scope = this,
                            shape = shape,
                            isDarkCanvas = isDarkCanvas
                        )
                    }
                }
                composeCanvas.restore()
            }
        }
        return bitmap
    }
}
