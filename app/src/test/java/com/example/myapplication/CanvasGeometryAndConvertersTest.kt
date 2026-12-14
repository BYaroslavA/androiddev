package com.example.myapplication

import androidx.compose.ui.geometry.Offset
import com.example.myapplication.canvas.CanvasGeometry
import com.example.myapplication.canvas.HandleType
import com.example.myapplication.data.local.DrawingConverters
import com.example.myapplication.model.CanvasShape
import com.example.myapplication.model.DashStyle
import com.example.myapplication.model.FillStyle
import com.example.myapplication.model.Point2D
import com.example.myapplication.model.ShapeType
import com.example.myapplication.model.StrokeSize
import com.example.myapplication.model.TldrawPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasGeometryAndConvertersTest {

    @Test
    fun `DrawingConverters roundtrips points accurately`() {
        val converters = DrawingConverters()
        val points = listOf(Point2D(12.5f, -4.25f), Point2D(100f, 250.5f), Point2D(0f, 0f))
        val serialized = converters.fromPoints(points)
        val restored = converters.toPoints(serialized)

        assertEquals(points.size, restored.size)
        for (i in points.indices) {
            assertEquals(points[i].x, restored[i].x, 0.001f)
            assertEquals(points[i].y, restored[i].y, 0.001f)
        }
        assertTrue(converters.toPoints("").isEmpty())
    }

    @Test
    fun `screenToWorld and worldToScreen are exact inverses`() {
        val screen = Offset(420f, 780f)
        val world = CanvasGeometry.screenToWorld(
            screen = screen,
            panX = -150f,
            panY = 85f,
            zoom = 1.75f,
            canvasWidth = 1080f,
            canvasHeight = 2200f
        )
        val backToScreen = CanvasGeometry.worldToScreen(
            world = world,
            panX = -150f,
            panY = 85f,
            zoom = 1.75f,
            canvasWidth = 1080f,
            canvasHeight = 2200f
        )

        assertEquals(screen.x, backToScreen.x, 0.01f)
        assertEquals(screen.y, backToScreen.y, 0.01f)
    }

    @Test
    fun `hitTestShapes detects diamond and freehand strokes accurately`() {
        val diamond = CanvasShape(
            id = "d1",
            boardId = 1L,
            type = ShapeType.DIAMOND,
            x = 0f,
            y = 0f,
            width = 100f,
            height = 100f,
            colorArgb = TldrawPalette.Blue,
            fillStyle = FillStyle.NONE,
            dashStyle = DashStyle.SOLID,
            strokeSize = StrokeSize.M
        )
        val freehand = CanvasShape(
            id = "f1",
            boardId = 1L,
            type = ShapeType.FREEHAND,
            x = 200f,
            y = 200f,
            width = 100f,
            height = 20f,
            colorArgb = TldrawPalette.Black,
            fillStyle = FillStyle.NONE,
            dashStyle = DashStyle.SOLID,
            strokeSize = StrokeSize.M,
            points = listOf(Point2D(0f, 10f), Point2D(100f, 10f))
        )

        assertNotNull(CanvasGeometry.hitTestShapes(listOf(diamond, freehand), Offset(50f, 50f), 1f))
        assertNull(CanvasGeometry.hitTestShapes(listOf(diamond), Offset(2f, 2f), 2f))
        assertEquals(
            "f1",
            CanvasGeometry.hitTestShapes(listOf(diamond, freehand), Offset(250f, 212f), 1f)?.id
        )
        assertFalse(CanvasGeometry.isPointHittingShape(freehand, Offset(250f, 260f), 8f))
    }

    @Test
    fun `resizeShape scales freehand points proportionally`() {
        val freehand = CanvasShape(
            id = "f2",
            boardId = 1L,
            type = ShapeType.FREEHAND,
            x = 0f,
            y = 0f,
            width = 100f,
            height = 100f,
            colorArgb = TldrawPalette.Green,
            fillStyle = FillStyle.NONE,
            dashStyle = DashStyle.SOLID,
            strokeSize = StrokeSize.M,
            points = listOf(Point2D(0f, 0f), Point2D(50f, 50f), Point2D(100f, 100f))
        )

        val resized = CanvasGeometry.resizeShape(
            original = freehand,
            handle = HandleType.BOTTOM_RIGHT,
            worldDelta = Offset(100f, 50f)
        )

        assertEquals(200f, resized.width, 0.01f)
        assertEquals(150f, resized.height, 0.01f)
        assertEquals(100f, resized.points[1].x, 0.01f)
        assertEquals(75f, resized.points[1].y, 0.01f)
        assertEquals(200f, resized.points[2].x, 0.01f)
        assertEquals(150f, resized.points[2].y, 0.01f)
    }

    @Test
    fun `buildLineShape preserves direction for reversed arrows`() {
        val base = CanvasShape(
            id = "a1",
            boardId = 1L,
            type = ShapeType.ARROW,
            x = 0f,
            y = 0f,
            width = 10f,
            height = 10f,
            colorArgb = TldrawPalette.Red,
            fillStyle = FillStyle.NONE,
            dashStyle = DashStyle.SOLID,
            strokeSize = StrokeSize.M
        )
        val built = CanvasGeometry.buildLineShape(
            base = base,
            startWorld = Offset(300f, 200f),
            endWorld = Offset(100f, 50f)
        )
        val (start, end) = CanvasGeometry.lineEndpointsWorld(built)

        assertEquals(300f, start.x, 0.01f)
        assertEquals(200f, start.y, 0.01f)
        assertEquals(100f, end.x, 0.01f)
        assertEquals(50f, end.y, 0.01f)
    }
}
