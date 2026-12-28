package com.lateinlabs.andora.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.model.SignalSample
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import com.lateinlabs.andora.ui.theme.Nunito

@Composable
fun SignalMeter(
    rssi: Int,
    percentage: Int,
    qualityLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp
) {
    val accent = when {
        percentage >= 75 -> ExpressiveEmerald
        percentage >= 45 -> ExpressiveAmber
        else -> ExpressiveRed
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Box(
        modifier = modifier.size(width = size, height = size * 0.78f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val arcSize = Size(this.size.width - strokeWidth, this.size.width - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            drawArc(
                color = trackColor,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = accent,
                startAngle = 150f,
                sweepAngle = 240f * (percentage.coerceIn(0, 100) / 100f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 18.dp)
        ) {
            Text(
                text = "$rssi dBm",
                fontFamily = Nunito,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = accent
            )
            Text(
                text = "$percentage% · $qualityLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun RssiLineChart(
    samples: List<SignalSample>,
    minDbm: Int = -100,
    maxDbm: Int = -30,
    showYAxisLabels: Boolean = true,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelArgb = labelColor.toArgb()
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f) }
    val paint = remember(labelArgb) {
        android.graphics.Paint().apply {
            color = labelArgb
            isAntiAlias = true
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {
        val leftPad = if (showYAxisLabels) 46.dp.toPx() else 8.dp.toPx()
        val rightPad = 12.dp.toPx()
        val topPad = 12.dp.toPx()
        val bottomPad = 16.dp.toPx()
        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val range = (maxDbm - minDbm).coerceAtLeast(10).toFloat()

        val steps = 4
        paint.textSize = 10.sp.toPx()

        for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val y = topPad + chartH * frac
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )
            if (showYAxisLabels) {
                val dbmVal = (maxDbm - range * frac).toInt()
                drawContext.canvas.nativeCanvas.drawText(
                    "$dbmVal",
                    4.dp.toPx(),
                    y + 4.dp.toPx(),
                    paint
                )
            }
        }

        if (samples.size < 2) return@Canvas

        val linePath = Path()
        val fillPath = Path()

        samples.forEachIndexed { idx, sample ->
            val x = leftPad + chartW * (idx.toFloat() / (samples.size - 1).coerceAtLeast(1))
            val norm = ((sample.rssi - minDbm) / range).coerceIn(0f, 1f)
            val y = topPad + chartH * (1f - norm)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, topPad + chartH)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == samples.lastIndex) {
                fillPath.lineTo(x, topPad + chartH)
                fillPath.close()
                drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = Offset(x, y))
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                startY = topPad,
                endY = topPad + chartH
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun LatencySparkline(
    valuesMs: List<Int>,
    modifier: Modifier = Modifier,
    color: Color = ExpressiveEmerald
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        drawLine(
            color = gridColor,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 1.dp.toPx()
        )
        if (valuesMs.size < 2) return@Canvas
        val maxVal = (valuesMs.maxOrNull() ?: 10).coerceAtLeast(5).toFloat()
        val linePath = Path()
        val fillPath = Path()
        val pad = 6.dp.toPx()
        val chartH = (size.height - pad * 2).coerceAtLeast(1f)
        valuesMs.forEachIndexed { idx, v ->
            val x = size.width * (idx.toFloat() / (valuesMs.size - 1))
            val norm = (v / maxVal).coerceIn(0f, 1f)
            val y = pad + chartH * (1f - norm)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == valuesMs.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
                drawCircle(color = color, radius = 3.5.dp.toPx(), center = Offset(x, y))
            }
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.25f), Color.Transparent),
                startY = 0f,
                endY = size.height
            )
        )
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
