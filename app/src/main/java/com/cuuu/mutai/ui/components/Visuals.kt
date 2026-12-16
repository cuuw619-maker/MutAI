package com.cuuu.mutai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.cuuu.mutai.neural.Activation
import com.cuuu.mutai.neural.NeuralNetwork
import kotlin.math.abs
import kotlin.math.min

/** Один нейрон крупным планом: связи меняют толщину и цвет от веса. */
@Composable
fun NeuronCanvas(
    inputs: FloatArray,
    weights: FloatArray,
    bias: Float,
    activation: Activation,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val container = MaterialTheme.colorScheme.primaryContainer
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    var sum = bias
    for (i in inputs.indices) sum += inputs[i] * weights.getOrElse(i) { 0f }
    val output = activation.f(sum)

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val startX = w * 0.20f
        val endX = w * 0.76f

        drawLine(
            color = container,
            start = Offset(startX, cy),
            end = Offset(endX, cy),
            strokeWidth = 1.dp.toPx(),
            alpha = 0.4f
        )

        for (i in inputs.indices) {
            val y = h * (i + 1f) / (inputs.size + 1f)
            val weight = weights.getOrElse(i) { 0f }
            val magnitude = min(1f, abs(weight) / 2f)
            val strength = inputs[i].coerceIn(0f, 1f)

            drawLine(
                color = if (weight >= 0f) primary else tertiary,
                start = Offset(startX, y),
                end = Offset(endX, cy),
                strokeWidth = (2f + 12f * magnitude) * density,
                alpha = 0.25f + 0.75f * strength,
                cap = StrokeCap.Round
            )
            drawCircle(color = container, radius = 16f * density, center = Offset(startX, y))
            drawCircle(
                color = primary.copy(alpha = 0.35f + 0.65f * strength),
                radius = (7f + 5f * strength) * density,
                center = Offset(startX, y)
            )
        }

        val glow = (22f + abs(output) * 24f) * density
        drawCircle(color = primary.copy(alpha = 0.14f), radius = glow, center = Offset(endX, cy))
        drawCircle(
            color = primary,
            radius = (18f + output.coerceIn(0f, 1f) * 16f) * density,
            center = Offset(endX, cy)
        )
        drawCircle(color = onPrimary, radius = 5f * density, center = Offset(endX, cy))
    }
}

/** Вся сеть: слои, нейроны и связи, окрашенные по весу и активации. */
@Composable
fun NetworkCanvas(
    network: NeuralNetwork,
    inputs: FloatArray,
    modifier: Modifier = Modifier,
    selected: Pair<Int, Int>? = null
) {
    val result = network.forward(inputs)
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.surfaceVariant

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val columns = result.activations.size

        for (l in 0 until columns - 1) {
            val x1 = w * (l + 0.5f) / columns
            val x2 = w * (l + 1.5f) / columns
            val from = result.activations[l]
            val to = result.activations[l + 1]
            for (i in from.indices) {
                for (j in to.indices) {
                    val weight = network.layers[l].neurons[j].weights.getOrElse(i) { 0f }
                    val strength = min(1f, abs(weight) / 2f)
                    drawLine(
                        color = if (weight >= 0f) primary else tertiary,
                        start = Offset(x1, h * (i + 1f) / (from.size + 1f)),
                        end = Offset(x2, h * (j + 1f) / (to.size + 1f)),
                        strokeWidth = (0.8f + 5f * strength) * density,
                        alpha = 0.10f + 0.5f * strength
                    )
                }
            }
        }

        for (l in result.activations.indices) {
            val x = w * (l + 0.5f) / columns
            val values = result.activations[l]
            for (i in values.indices) {
                val y = h * (i + 1f) / (values.size + 1f)
                val value = values[i].coerceIn(0f, 1f)
                val isSelected = selected?.first == l && selected.second == i
                drawCircle(color = outline, radius = 15f * density, center = Offset(x, y))
                drawCircle(
                    color = if (isSelected) tertiary else primary,
                    radius = (7f + 9f * value) * density,
                    center = Offset(x, y),
                    alpha = 0.4f + 0.6f * value
                )
                if (isSelected) {
                    drawCircle(
                        color = tertiary,
                        radius = 20f * density,
                        center = Offset(x, y),
                        style = Stroke(width = 2f * density)
                    )
                }
            }
        }
    }
}

/** График падения ошибки при обучении. */
@Composable
fun LossChart(losses: List<Float>, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        for (i in 0..4) {
            val y = h * i / 4f
            drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 1f * density, alpha = 0.5f)
        }
        if (losses.size < 2) return@Canvas

        val max = losses.maxOrNull() ?: 1f
        val min = losses.minOrNull() ?: 0f
        val range = (max - min).coerceAtLeast(0.0001f)

        val path = Path()
        losses.forEachIndexed { index, value ->
            val x = w * index.toFloat() / (losses.size - 1).toFloat()
            val y = h * 0.9f - ((value - min) / range) * h * 0.8f
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = line,
            style = Stroke(width = 3f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/** График функции активации на отрезке [-4, 4]. */
@Composable
fun ActivationPlot(activation: Activation, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawLine(grid, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 1f * density)
        drawLine(grid, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 1f * density)

        val path = Path()
        var first = true
        var px = 0f
        while (px <= w) {
            val x = (px / w) * 8f - 4f
            val value = activation.f(x).coerceIn(-1.2f, 1.2f)
            val py = h / 2f - (value / 1.2f) * (h / 2f) * 0.9f
            if (first) {
                path.moveTo(px, py)
                first = false
            } else {
                path.lineTo(px, py)
            }
            px += 3f
        }
        drawPath(path, line, style = Stroke(width = 3f * density, cap = StrokeCap.Round))
    }
}

/** Небольшой «нейрон» с ядром — декоративный элемент карточек. */
@Composable
fun NeuronDot(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawCircle(color = color, radius = size.minDimension / 2f)
        drawCircle(color = Color.White, radius = size.minDimension / 6f, center = center)
    }
}
