package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalStudioExtraColors
import kotlin.math.sin

@Composable
fun AudioWaveform(
    levels: List<Float>,
    isActive: Boolean,
    isProcessing: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val processingColor = LocalStudioExtraColors.current.caution
    val idleColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val contentDesc = stringResource(R.string.cd_mic_visualizer)

    val infiniteTransition = rememberInfiniteTransition(label = "wave_shimmer")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .semantics { contentDescription = contentDesc },
    ) {
        val count = levels.size.coerceAtLeast(1)
        val totalWidth = size.width
        val totalHeight = size.height
        val slotWidth = totalWidth / count
        val barWidth = (slotWidth * 0.48f).coerceAtLeast(3.dp.toPx())
        val minBarHeight = 5.dp.toPx()
        val maxBarHeight = (totalHeight * 0.88f).coerceAtLeast(minBarHeight)
        val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val centerY = totalHeight / 2f

        for (i in 0 until count) {
            val fraction = when {
                isProcessing -> {
                    val wave = (sin(phase + i * 0.45f) + 1f) * 0.5f
                    0.12f + wave * 0.34f
                }
                isActive -> {
                    levels[i].coerceIn(0.06f, 1f)
                }
                else -> {
                    // Subtle resting studio contour
                    val centerDist = 1f - kotlin.math.abs((i - (count - 1) / 2f) / (count / 2f))
                    0.06f + centerDist * 0.08f
                }
            }

            val barHeight = minBarHeight + (maxBarHeight - minBarHeight) * fraction
            val left = i * slotWidth + (slotWidth - barWidth) / 2f
            val top = centerY - barHeight / 2f

            val color = when {
                isProcessing -> processingColor.copy(alpha = 0.55f + fraction * 0.4f)
                isActive -> activeColor.copy(alpha = 0.45f + fraction * 0.55f)
                else -> idleColor
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = cornerRadius,
            )
        }
    }
}
