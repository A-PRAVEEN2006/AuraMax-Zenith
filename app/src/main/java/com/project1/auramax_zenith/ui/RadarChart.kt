package com.project1.auramax_zenith.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RadarChart(
    scores: List<Float>,  // [Eyes, Jawline, Cheekbones, Masculinity, Skin]
    labels: List<String>,
    color: Color,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val numSides = scores.size
    
    Canvas(modifier = modifier.fillMaxWidth().aspectRatio(1f)) {
        val radius = size.minDimension / 2.5f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Draw background web
        for (i in 1..4) {
            val stepRadius = radius * (i / 4f)
            drawWebPolygon(center, stepRadius, numSides, Color.Gray.copy(alpha = 0.3f))
        }

        // Draw axes & labels
        for (i in 0 until numSides) {
            val angle = (2 * Math.PI / numSides) * i - (Math.PI / 2) // start top
            val startX = center.x + cos(angle).toFloat() * radius
            val startY = center.y + sin(angle).toFloat() * radius
            
            drawLine(
                color = Color.Gray.copy(alpha = 0.5f),
                start = center,
                end = Offset(startX, startY),
                strokeWidth = 1.dp.toPx()
            )

            // Draw label
            val labelRadius = radius * 1.25f
            val labelX = center.x + cos(angle).toFloat() * labelRadius
            val labelY = center.y + sin(angle).toFloat() * labelRadius

            val textLayoutResult = textMeasurer.measure(
                text = labels[i],
                style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            )

            drawText(
                textMeasurer = textMeasurer,
                text = labels[i],
                topLeft = Offset(labelX - (textLayoutResult.size.width / 2), labelY - (textLayoutResult.size.height / 2)),
                style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            )
            
            // Draw numeric value below label
            val scoreText = String.format("%.1f", scores[i])
            val scoreLayoutResult = textMeasurer.measure(
                text = scoreText,
                style = TextStyle(color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            )
            
            drawText(
                textMeasurer = textMeasurer,
                text = scoreText,
                topLeft = Offset(labelX - (scoreLayoutResult.size.width / 2), labelY + (textLayoutResult.size.height / 2)),
                style = TextStyle(color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            )
        }

        // Draw Data Polygon
        val dataPath = Path()
        for (i in 0 until numSides) {
            // scores are out of 10
            val normalizedRatio = (scores[i] / 10f).coerceIn(0f, 1f)
            val dataRadius = radius * normalizedRatio
            val angle = (2 * Math.PI / numSides) * i - (Math.PI / 2)
            val x = center.x + cos(angle).toFloat() * dataRadius
            val y = center.y + sin(angle).toFloat() * dataRadius

            if (i == 0) dataPath.moveTo(x, y) else dataPath.lineTo(x, y)
        }
        dataPath.close()

        drawPath(
            path = dataPath,
            color = color.copy(alpha = 0.4f)
        )
        drawPath(
            path = dataPath,
            color = color,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawWebPolygon(center: Offset, radius: Float, sides: Int, color: Color) {
    val path = Path()
    for (i in 0 until sides) {
        val angle = (2 * Math.PI / sides) * i - (Math.PI / 2)
        val x = center.x + cos(angle).toFloat() * radius
        val y = center.y + sin(angle).toFloat() * radius
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color, style = Stroke(width = 1.dp.toPx()))
}
