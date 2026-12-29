package org.openmusic.resonance.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import org.openmusic.resonance.data.model.VisualizerStyle
import org.openmusic.resonance.playback.VisualizerFrame
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun AudioVisualizer(
    frame: VisualizerFrame,
    style: VisualizerStyle,
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        when (style) {
            VisualizerStyle.BARS -> drawSpectrumBars(frame.spectrum, accentColor, secondaryColor)
            VisualizerStyle.WAVE -> drawWaveform(frame.waveform, accentColor, secondaryColor)
            VisualizerStyle.RADIAL -> drawRadialPulse(frame.spectrum, accentColor, secondaryColor)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpectrumBars(
    spectrum: List<Float>,
    accent: Color,
    secondary: Color
) {
    if (spectrum.isEmpty()) return
    val count = spectrum.size
    val gap = size.width * 0.014f
    val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
    val midY = size.height * 0.88f
    val maxBarHeight = size.height * 0.78f

    val brush = Brush.verticalGradient(
        colors = listOf(accent, secondary.copy(alpha = 0.65f)),
        startY = midY - maxBarHeight,
        endY = midY
    )

    for (i in 0 until count) {
        val level = spectrum[i].coerceIn(0.04f, 1f)
        val h = (level * maxBarHeight).coerceAtLeast(barWidth)
        val x = i * (barWidth + gap)
        val y = midY - h
        drawRoundRect(
            brush = brush,
            topLeft = Offset(x, y),
            size = Size(barWidth, h),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )
        // Subtle mirror reflection below baseline
        drawRoundRect(
            color = accent.copy(alpha = 0.16f),
            topLeft = Offset(x, midY + 4f),
            size = Size(barWidth, (h * 0.22f).coerceAtMost(size.height - midY - 4f).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWaveform(
    waveform: List<Float>,
    accent: Color,
    secondary: Color
) {
    if (waveform.size < 2) return
    val midY = size.height / 2f
    val amp = size.height * 0.38f
    val stepX = size.width / (waveform.size - 1)

    val mainPath = Path()
    val echoPath = Path()

    waveform.forEachIndexed { idx, value ->
        val x = idx * stepX
        val y = midY + value.coerceIn(-1f, 1f) * amp
        val echoY = midY - value.coerceIn(-1f, 1f) * amp * 0.55f
        if (idx == 0) {
            mainPath.moveTo(x, y)
            echoPath.moveTo(x, echoY)
        } else {
            val prevX = (idx - 1) * stepX
            val cx = (prevX + x) / 2f
            val prevY = midY + waveform[idx - 1].coerceIn(-1f, 1f) * amp
            val prevEchoY = midY - waveform[idx - 1].coerceIn(-1f, 1f) * amp * 0.55f
            mainPath.quadraticTo(prevX, prevY, cx, (prevY + y) / 2f)
            echoPath.quadraticTo(prevX, prevEchoY, cx, (prevEchoY + echoY) / 2f)
        }
    }

    drawLine(
        color = secondary.copy(alpha = 0.22f),
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 2f
    )
    drawPath(
        path = echoPath,
        color = secondary.copy(alpha = 0.42f),
        style = Stroke(width = 4f, cap = StrokeCap.Round)
    )
    drawPath(
        path = mainPath,
        brush = Brush.horizontalGradient(listOf(secondary, accent, secondary)),
        style = Stroke(width = 6f, cap = StrokeCap.Round)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRadialPulse(
    spectrum: List<Float>,
    accent: Color,
    secondary: Color
) {
    if (spectrum.isEmpty()) return
    val center = Offset(size.width / 2f, size.height / 2f)
    val baseRadius = min(size.width, size.height) * 0.25f
    val maxReach = min(size.width, size.height) * 0.21f
    val avg = spectrum.average().toFloat()

    // Inner vinyl ring
    drawCircle(
        color = accent.copy(alpha = 0.14f + avg * 0.18f),
        radius = baseRadius * (0.94f + avg * 0.12f),
        center = center
    )
    drawCircle(
        color = accent.copy(alpha = 0.5f),
        radius = baseRadius,
        center = center,
        style = Stroke(width = 3f)
    )

    val count = spectrum.size
    val angleStep = (2.0 * PI) / count
    for (i in 0 until count) {
        val level = spectrum[i].coerceIn(0.05f, 1f)
        val angle = i * angleStep - PI / 2.0
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()
        val start = Offset(center.x + cosA * (baseRadius + 6f), center.y + sinA * (baseRadius + 6f))
        val end = Offset(
            center.x + cosA * (baseRadius + 10f + level * maxReach),
            center.y + sinA * (baseRadius + 10f + level * maxReach)
        )
        drawLine(
            color = if (i % 2 == 0) accent else secondary.copy(alpha = 0.85f),
            start = start,
            end = end,
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
    }
}
