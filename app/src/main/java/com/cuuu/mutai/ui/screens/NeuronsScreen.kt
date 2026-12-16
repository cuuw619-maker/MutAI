package com.cuuu.mutai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cuuu.mutai.data.Datasets
import com.cuuu.mutai.neural.NeuralNetwork
import com.cuuu.mutai.ui.components.LabelledSlider
import com.cuuu.mutai.ui.components.LossChart
import com.cuuu.mutai.ui.components.NetworkCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun NeuronsScreen() {
    var network by remember { mutableStateOf(NeuralNetwork.mlp(2, intArrayOf(3), 1, random = Random(7))) }
    var x1 by remember { mutableFloatStateOf(0.4f) }
    var x2 by remember { mutableFloatStateOf(0.8f) }
    var choice by remember { mutableIntStateOf(0) }
    var losses by remember { mutableStateOf<List<Float>>(emptyList()) }
    var status by remember { mutableStateOf("Сеть 2 → 3 → 1 готова к работе") }
    var running by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val choices = listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0)
    val (layerIndex, neuronIndex) = choices[choice]
    val selectedNeuron = network.layers[layerIndex].neurons[neuronIndex]
    val inputs = floatArrayOf(x1, x2)
    val output = network.predict(inputs)[0]
    val accuracy = network.accuracy(Datasets.xor)

    fun changeWeight(index: Int, value: Float) {
        val copy = network.deepCopy()
        copy.layers[layerIndex].neurons[neuronIndex].weights[index] = value
        network = copy
    }

    fun changeBias(value: Float) {
        val copy = network.deepCopy()
        copy.layers[layerIndex].neurons[neuronIndex].bias = value
        network = copy
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Конструктор нейронов", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Меняйте входы и веса — сеть пересчитывается мгновенно",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                NetworkCanvas(
                    network = network,
                    inputs = inputs,
                    selected = layerIndex to neuronIndex,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )
                Text(
                    "Выход сети: ${"%.3f".format(output)}   •   Точность на XOR: ${(accuracy * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Входы", style = MaterialTheme.typography.titleLarge)
                LabelledSlider("Вход x₁", x1, 0f..1f) { x1 = it }
                LabelledSlider("Вход x₂", x2, 0f..1f) { x2 = it }
            }
        }

        Spacer(Modifier.height(12.dp))
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Параметры нейрона", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEachIndexed { index, _ ->
                        FilterChip(
                            selected = choice == index,
                            onClick = { choice = index },
                            label = { Text(if (index < 3) "Скрытый ${index + 1}" else "Выходной") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                selectedNeuron.weights.forEachIndexed { index, weight ->
                    LabelledSlider(
                        "Вес w${index + 1}",
                        weight,
                        -3f..3f
                    ) { changeWeight(index, it) }
                }
                LabelledSlider("Смещение b", selectedNeuron.bias, -3f..3f) { changeBias(it) }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val copy = network.deepCopy()
                    copy.randomize()
                    network = copy
                    status = "Веса случайны — сеть почти наверняка ошибается"
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Casino, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Случайно")
            }
            OutlinedButton(
                onClick = {
                    network = NeuralNetwork.mlp(2, intArrayOf(3), 1, random = Random(7))
                    losses = emptyList()
                    status = "Веса сброшены"
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Сброс")
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                scope.launch {
                    running = true
                    val copy = network.deepCopy()
                    val before = copy.accuracy(Datasets.xor)
                    val report = withContext(Dispatchers.Default) {
                        copy.train(Datasets.xor, epochs = 900, learningRate = 0.5f)
                    }
                    network = copy
                    losses = report.losses
                    status = "Обучение завершено: точность ${(before * 100).toInt()}% → " +
                        "${(report.accuracy * 100).toInt()}%"
                    running = false
                }
            },
            enabled = !running,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (running) "Обучаем сеть…" else "Обучить на XOR")
        }
        if (running) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))

        if (losses.size > 1) {
            Spacer(Modifier.height(12.dp))
            Text("Как падала ошибка", style = MaterialTheme.typography.titleMedium)
            LossChart(losses, Modifier.fillMaxWidth().height(160.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(status, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))
    }
}
