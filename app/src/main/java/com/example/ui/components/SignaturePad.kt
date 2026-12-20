package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R

data class StrokeData(val points: List<Offset>)

class SignatureController {
    val strokes = mutableStateListOf<StrokeData>()
    var canvasSize by mutableStateOf(IntSize(640, 260))

    val hasSignature: Boolean
        get() = strokes.any { it.points.size > 1 }

    fun clear() {
        strokes.clear()
    }

    fun exportBitmap(): Bitmap? {
        if (!hasSignature) return null
        val width = canvasSize.width.coerceAtLeast(320)
        val height = canvasSize.height.coerceAtLeast(140)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        canvas.drawColor(AndroidColor.WHITE)
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(11, 78, 216)
            style = AndroidPaint.Style.STROKE
            strokeWidth = 6f
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        strokes.forEach { stroke ->
            if (stroke.points.size >= 2) {
                val path = AndroidPath()
                path.moveTo(stroke.points.first().x, stroke.points.first().y)
                for (i in 1 until stroke.points.size) {
                    path.lineTo(stroke.points[i].x, stroke.points[i].y)
                }
                canvas.drawPath(path, paint)
            }
        }
        return bitmap
    }
}

@Composable
fun SignaturePadField(
    label: String,
    controller: SignatureController,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var activeStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var strokeTick by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(
                onClick = {
                    controller.clear()
                    activeStrokePoints = emptyList()
                },
                modifier = Modifier.testTag("${testTag}_clear")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CleaningServices,
                    contentDescription = stringResource(R.string.cd_clear_signature),
                    modifier = Modifier.padding(end = 4.dp)
                )
                Text("Clear")
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .border(
                    width = 1.5.dp,
                    color = if (controller.hasSignature) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(14.dp)
                )
                .onSizeChanged { controller.canvasSize = it }
                .testTag(testTag)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            activeStrokePoints = listOf(startOffset)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            activeStrokePoints = activeStrokePoints + change.position
                            strokeTick++
                        },
                        onDragEnd = {
                            if (activeStrokePoints.size > 1) {
                                controller.strokes.add(StrokeData(activeStrokePoints))
                            }
                            activeStrokePoints = emptyList()
                        },
                        onDragCancel = {
                            activeStrokePoints = emptyList()
                        }
                    )
                }
        ) {
            if (!controller.hasSignature && activeStrokePoints.isEmpty()) {
                Text(
                    text = "Sign here with your finger",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Reference strokeTick so active drag redraws smoothly
                if (strokeTick >= 0) {
                    val drawStroke: (List<Offset>) -> Unit = { pts ->
                        if (pts.size >= 2) {
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x, pts[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = Color(0xFF0B4ED8),
                                style = Stroke(
                                    width = 5f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                    controller.strokes.forEach { drawStroke(it.points) }
                    drawStroke(activeStrokePoints)
                }
            }
        }
    }
}
