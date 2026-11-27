package com.example.hci_ia08

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.hci_ia08.ui.theme.HCI_IA08Theme

class MainActivity : ComponentActivity()
{
    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HCI_IA08Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun MainScreen(modifier: Modifier = Modifier)
{
    val mmnt = remember { Memento() }
    Column(modifier.fillMaxSize())
    {
        Panel(
            color = mmnt.brushColor,
            width = mmnt.brushWidth,
            onColorChange = { mmnt.brushColor = it },
            onWidthChange = { mmnt.brushWidth = it },
            onClear = mmnt::clear,
            canUndo = mmnt.canUndo,
            canRedo = mmnt.canRedo,
            onUndo = mmnt::undo,
            onRedo = mmnt::redo,
        )
        SketchCanvas(
            strokes = mmnt.strokes,
            onStrokeStart = mmnt::addStroke,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
}

class Memento
{
    class Stroke(val color: Color, val width: Float)
    {
        val coords = mutableStateListOf<Offset>()
    }
    // Current brush setting
    var brushColor by mutableStateOf(Color.Black)
    var brushWidth by mutableFloatStateOf(1.0f)

    // Strokes done
    val strokes = mutableStateListOf<Stroke>()

    val redoStack = mutableStateListOf<Stroke>()

    val canUndo: Boolean get() = strokes.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun addStroke(coords: Offset): Stroke
    {
        val strk = Stroke(brushColor, brushWidth)
        strk.coords.add(coords)
        strokes.add(strk)
        redoStack.clear()   // New stroke invalidates the redo history
        return strk
    }

    fun clear()
    {
        strokes.clear()
        redoStack.clear()
    }

    fun undo()
    {
        val strk = strokes.removeLastOrNull() ?: return
        redoStack.add(strk)
    }

    fun redo()
    {
        val strk = redoStack.removeLastOrNull() ?: return
        strokes.add(strk)
    }
}

@Composable
fun SketchCanvas(
    strokes: List<Memento.Stroke>,
    onStrokeStart: (Offset) -> Memento.Stroke,
    modifier: Modifier = Modifier,
)
{
    Canvas(
        modifier = modifier
            .clipToBounds()
            .background(Color.White)
            .pointerInput(Unit)
            {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val strk = onStrokeStart(down.position)
                    drag(down.id)
                    { change ->
                        strk.coords.add(change.position)
                        change.consume()
                    }
                }
            }
    )
    {
        strokes.forEach { drawStroke(it) }
    }
}

fun DrawScope.drawStroke(strk: Memento.Stroke)
{
    val width = strk.width.dp.toPx()
    val crds = strk.coords
    if (crds.size == 1)
    {
        drawCircle(strk.color, radius = width / 2, center = crds[0])
        return
    }
    val path = Path().apply {
        moveTo(crds[0].x, crds[0].y)
        for (i in 1 until crds.size) lineTo(crds[i].x, crds[i].y)
    }
    drawPath(
        path = path,
        color = strk.color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private val palette = listOf(
    Color.Black,
    Color.White,
    Color.DarkGray,
    Color.LightGray,
    Color.Blue,
    Color.Cyan,
    Color.Gray,
    Color.Green,
    Color.Magenta,
    Color.Red,
    Color.Yellow,
)

@Composable
fun Panel(
    color: Color,
    width: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    onColorChange: (Color) -> Unit,
    onWidthChange: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(25.dp))
    {
        Row(verticalAlignment = Alignment.CenterVertically)
        {
            Box(Modifier.size(50.dp), contentAlignment = Alignment.Center)
            {
                Box(Modifier.size(width.dp).clip(CircleShape).background(color))
            }
            Text("${width.toInt()} dp", Modifier.width(48.dp))
            Slider(
                value = width,
                onValueChange = onWidthChange,
                valueRange = 1f..50f,
                modifier = Modifier.weight(1f),
            )
        }
        // Color palette
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp))
        {
            items(palette)
            { c ->
                val selected = c == color
                Box(
                    Modifier
                        .size(25.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(
                            if (selected) 5.dp else 1.dp,
                            if (selected) Color.DarkGray else Color.LightGray,
                            CircleShape,
                        )
                        .clickable { onColorChange(c) }
                )
            }
        }
        // Actions
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp))
        {
            Button(onClick = onClear) { Text("Clear") }
            OutlinedButton(onClick = onRedo, enabled = canRedo) { Text("Redo") }
            OutlinedButton(onClick = onUndo, enabled = canUndo) { Text("Undo") }
        }
    }
}