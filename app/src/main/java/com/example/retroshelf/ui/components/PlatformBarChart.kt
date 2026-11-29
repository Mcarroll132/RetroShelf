package com.example.retroshelf.ui.components

// Reference: GenAI (Claude, Anthropic) helped write the retro arcade styling in this file. See Entry 2 in the AI log.

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

data class ChartBar(val label: String, val value: Double)

/**
 * Bar chart drawn with the Compose Canvas API. Tapping a bar selects it; the caller
 * shows the selected amount as text, so the value never depends on reading the bars.
 */
@Composable
fun PlatformBarChart(
    bars: List<ChartBar>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier
) {
    if (bars.isEmpty()) return

    // Pink bars; the tapped bar lights up in arcade yellow.
    val barColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    val selectedColor = MaterialTheme.colorScheme.secondary
    val axisColor = MaterialTheme.colorScheme.outlineVariant
    // Keeps the tap handler pointing at the latest callback without restarting gesture detection.
    val currentOnSelect by rememberUpdatedState(onSelect)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .semantics { contentDescription = description }
                .pointerInput(bars.size) {
                    detectTapGestures { tap ->
                        val slotWidth = size.width.toFloat() / bars.size
                        currentOnSelect((tap.x / slotWidth).toInt().coerceIn(0, bars.lastIndex))
                    }
                }
        ) {
            val slotWidth = size.width / bars.size
            val barWidth = slotWidth * 0.62f
            val maxValue = bars.maxOf { it.value }.coerceAtLeast(1.0)
            // Almost square corners for a blocky, pixel look.
            val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            val topGap = 8.dp.toPx()
            val usableHeight = size.height - topGap

            bars.forEachIndexed { index, bar ->
                val barHeight = (bar.value / maxValue).toFloat() * usableHeight
                if (barHeight > 0f) {
                    drawRoundRect(
                        color = if (index == selectedIndex) selectedColor else barColor,
                        topLeft = Offset(
                            x = index * slotWidth + (slotWidth - barWidth) / 2,
                            y = size.height - barHeight
                        ),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner
                    )
                }
            }
            drawLine(
                color = axisColor,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx()
            )
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            bars.forEachIndexed { index, bar ->
                Text(
                    text = bar.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (index == selectedIndex) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
