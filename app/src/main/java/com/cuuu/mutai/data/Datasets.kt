package com.cuuu.mutai.data

import com.cuuu.mutai.neural.Sample

object Datasets {

    const val XOR_URL =
        "https://raw.githubusercontent.com/cuuw619-maker/MutAI/main/datasets/xor.csv"
    const val AND_URL =
        "https://raw.githubusercontent.com/cuuw619-maker/MutAI/main/datasets/and.csv"

    val xor = listOf(
        Sample(floatArrayOf(0f, 0f), floatArrayOf(0f)),
        Sample(floatArrayOf(0f, 1f), floatArrayOf(1f)),
        Sample(floatArrayOf(1f, 0f), floatArrayOf(1f)),
        Sample(floatArrayOf(1f, 1f), floatArrayOf(0f))
    )

    val and = listOf(
        Sample(floatArrayOf(0f, 0f), floatArrayOf(0f)),
        Sample(floatArrayOf(0f, 1f), floatArrayOf(0f)),
        Sample(floatArrayOf(1f, 0f), floatArrayOf(0f)),
        Sample(floatArrayOf(1f, 1f), floatArrayOf(1f))
    )

    /**
     * CSV: через запятую или точку с запятой; комментарии начинаются с #;
     * последняя колонка — ответ, остальные — входы. Заголовок пропускается.
     */
    fun parseCsv(text: String): List<Sample> {
        val samples = mutableListOf<Sample>()
        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split(';', ',').map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size < 2) continue
            val numbers = parts.mapNotNull { it.toFloatOrNull() }
            if (numbers.size != parts.size) continue
            val inputs = FloatArray(numbers.size - 1) { numbers[it] }
            val target = floatArrayOf(numbers.last())
            samples.add(Sample(inputs, target))
        }
        return samples
    }

    fun toCsv(samples: List<Sample>): String = buildString {
        samples.forEach { sample ->
            val values = sample.inputs + sample.target
            append(values.joinToString(","))
            append('\n')
        }
    }
}
