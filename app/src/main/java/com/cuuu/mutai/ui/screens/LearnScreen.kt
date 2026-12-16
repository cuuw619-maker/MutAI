package com.cuuu.mutai.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cuuu.mutai.data.Datasets
import com.cuuu.mutai.neural.Activation
import com.cuuu.mutai.neural.NeuralNetwork
import com.cuuu.mutai.ui.components.ActivationPlot
import com.cuuu.mutai.ui.components.LabelledSlider
import com.cuuu.mutai.ui.components.LossChart
import com.cuuu.mutai.ui.components.NetworkCanvas
import com.cuuu.mutai.ui.components.NeuronCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Demo { NEURON, ACTIVATION, NETWORK, BACKPROP }

private data class Lesson(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val text: List<String>,
    val demo: Demo
)

private val lessons = listOf(
    Lesson(
        "Знакомство с нейроном",
        "Из чего состоит один нейрон",
        "🧠",
        listOf(
            "Нейрон получает входные числа x₁, x₂, … Каждое умножается на свой вес w. веса — это «важность» сигнала.",
            "Все произведения складываются, прибавляется смещение b (bias), и сумма проходит через функцию активации. Результат — выход нейрона.",
            "Потрогайте ползунки: меняйте входы, веса и смещение и смотрите, как меняется свечение нейрона."
        ),
        Demo.NEURON
    ),
    Lesson(
        "Функции активации",
        "Зачем нейрону нелинейность",
        "📈",
        listOf(
            "Активация решает, насколько сильно нейрон «выстрелит». Без нелинейности сеть из многих слоёв превратилась бы в одно линейное преобразование.",
            "Сигмоида сжимает всё в 0..1. ReLU обнуляет отрицательные значения. Leaky ReLU оставляет маленький отрицательный хвост. Tanh работает в -1..1.",
            "Выберите функцию и посмотрите на её график."
        ),
        Demo.ACTIVATION
    ),
    Lesson(
        "Слои и сеть",
        "Как нейроны объединяются",
        "🕸️",
        listOf(
            "Нейроны объединяются в слои: входной слой получает данные, скрытые слои создают сложные признаки, выходной выдаёт ответ.",
            "Каждый нейрон следующего слоя связан со всеми нейронами предыдущего. Толщина связи на схемах MutAI показывает величину веса.",
            "Сеть «2 → 3 → 1» справа уже умеет решать несложные задачи — попробуйте менять входы."
        ),
        Demo.NETWORK
    ),
    Lesson(
        "Обратное распространение",
        "Как сеть учится на ошибках",
        "🔁",
        listOf(
            "Обучение — это подбор весов. Сначала веса случайные, поэтому сеть ошибается.",
            "Мы считаем ошибку, затем пропускаем её назад по связям и узнаём, какой вес и насколько виноват. После этого каждый вес сдвигается в сторону уменьшения ошибки.",
            "Нажмите кнопку: сеть реально обучится на задаче XOR прямо здесь, а график покажет, как ошибка падала."
        ),
        Demo.BACKPROP
    ),
    Lesson(
        "Градиентный спуск",
        "Маленькие шаги к большому результату",
        "⛰️",
        listOf(
            "Представьте холм ошибки. Мы стоим на нём и делаем шаг в самую крутую сторону вниз — так веса приближаются к минимуму.",
            "Размер шага называется скоростью обучения. Слишком большой — перепрыгнем минимум, слишком маленький — идём очень долго.",
            "Тот же эксперимент: нажмите «Запустить обучение» и наблюдайте за кривой ошибки."
        ),
        Demo.BACKPROP
    )
)

@Composable
fun LearnScreen() {
    var openLesson by rememberSaveable { mutableIntStateOf(-1) }
    if (openLesson >= 0) {
        LessonDetail(lesson = lessons[openLesson], onBack = { openLesson = -1 })
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Учимся вместе", style = MaterialTheme.typography.displayMedium)
        Text(
            "Пять шагов от одного нейрона до настоящего обучения",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        lessons.forEachIndexed { index, lesson ->
            ElevatedCard(
                onClick = { openLesson = index },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(52.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lesson.emoji, style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(lesson.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            lesson.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LessonDetail(lesson: Lesson, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
            Text(lesson.title, style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(8.dp))
        lesson.text.forEach { paragraph ->
            Text(
                paragraph,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        when (lesson.demo) {
            Demo.NEURON -> NeuronDemo()
            Demo.ACTIVATION -> ActivationDemo()
            Demo.NETWORK -> NetworkDemo()
            Demo.BACKPROP -> BackpropDemo()
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun NeuronDemo() {
    var x1 by remember { mutableFloatStateOf(0.8f) }
    var x2 by remember { mutableFloatStateOf(0.4f) }
    var w1 by remember { mutableFloatStateOf(1.2f) }
    var w2 by remember { mutableFloatStateOf(-0.7f) }
    var bias by remember { mutableFloatStateOf(0.1f) }
    var activationIndex by remember { mutableIntStateOf(0) }
    val activations = listOf(Activation.SIGMOID, Activation.RELU, Activation.LEAKY_RELU, Activation.TANH)

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Нейрон в действии", style = MaterialTheme.typography.titleLarge)
            Text(
                "Вход → вес → сумма → активация → выход",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            NeuronCanvas(
                inputs = floatArrayOf(x1, x2),
                weights = floatArrayOf(w1, w2),
                bias = bias,
                activation = activations[activationIndex],
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
            LabelledSlider("Вход x₁", x1, 0f..1f) { x1 = it }
            LabelledSlider("Вход x₂", x2, 0f..1f) { x2 = it }
            LabelledSlider("Вес w₁", w1, -2f..2f) { w1 = it }
            LabelledSlider("Вес w₂", w2, -2f..2f) { w2 = it }
            LabelledSlider("Смещение b", bias, -2f..2f) { bias = it }

            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                activations.forEachIndexed { index, activation ->
                    FilterChip(
                        selected = activationIndex == index,
                        onClick = { activationIndex = index },
                        label = { Text(activation.short) }
                    )
                }
            }
            val sum = bias + x1 * w1 + x2 * w2
            val output = activations[activationIndex].f(sum)
            Spacer(Modifier.height(8.dp))
            Text(
                "Сумма z = ${"%.2f".format(sum)}   •   Выход a = ${"%.3f".format(output)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ActivationDemo() {
    var activationIndex by remember { mutableIntStateOf(0) }
    val activations = listOf(Activation.SIGMOID, Activation.RELU, Activation.LEAKY_RELU, Activation.TANH)

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(activations[activationIndex].label, style = MaterialTheme.typography.titleLarge)
            ActivationPlot(
                activation = activations[activationIndex],
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(vertical = 12.dp)
            )
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                activations.forEachIndexed { index, activation ->
                    FilterChip(
                        selected = activationIndex == index,
                        onClick = { activationIndex = index },
                        label = { Text(activation.short) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkDemo() {
    val network = remember { NeuralNetwork.mlp(2, intArrayOf(3), 1) }
    var x1 by remember { mutableFloatStateOf(0.6f) }
    var x2 by remember { mutableFloatStateOf(0.9f) }

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Сеть 2 → 3 → 1", style = MaterialTheme.typography.titleLarge)
            NetworkCanvas(
                network = network,
                inputs = floatArrayOf(x1, x2),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(vertical = 8.dp)
            )
            LabelledSlider("Вход x₁", x1, 0f..1f) { x1 = it }
            LabelledSlider("Вход x₂", x2, 0f..1f) { x2 = it }
            Text(
                "Выход сети: ${"%.3f".format(network.predict(floatArrayOf(x1, x2))[0])}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BackpropDemo() {
    var losses by remember { mutableStateOf<List<Float>>(emptyList()) }
    var status by remember { mutableStateOf("Нажмите, чтобы обучить сеть на XOR") }
    var running by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Button(
                onClick = {
                    scope.launch {
                        running = true
                        val network = NeuralNetwork.mlp(2, intArrayOf(2), 1)
                        val before = network.accuracy(Datasets.xor)
                        val report = withContext(Dispatchers.Default) {
                            network.train(Datasets.xor, epochs = 600, learningRate = 0.5f)
                        }
                        losses = report.losses
                        status = "Точность: ${(before * 100).toInt()}% → " +
                            "${(report.accuracy * 100).toInt()}%  •  " +
                            "ошибка ${"%.4f".format(report.initialLoss)} → ${"%.4f".format(report.finalLoss)}"
                        running = false
                    }
                },
                enabled = !running
            ) {
                Text(if (running) "Обучаем…" else "Запустить обучение")
            }
            if (running) {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
            }
            if (losses.size > 1) {
                LossChart(losses, Modifier.fillMaxWidth().height(180.dp).padding(top = 12.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(status, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
