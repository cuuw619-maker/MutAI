package com.cuuu.mutai.ui.screens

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
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cuuu.mutai.data.Datasets
import com.cuuu.mutai.net.Net
import com.cuuu.mutai.neural.NeuralNetwork
import com.cuuu.mutai.ui.components.LossChart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InternetScreen() {
    var url by remember { mutableStateOf(Datasets.XOR_URL) }
    var status by remember { mutableStateOf("Данные пока не загружены") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var losses by remember { mutableStateOf<List<Float>>(emptyList()) }
    var accuracyText by remember { mutableStateOf("") }
    var samplesText by remember { mutableStateOf<List<String>>(emptyList()) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Обучение из интернета", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Скачаем CSV-датасет по ссылке и обучим нейросеть прямо на телефоне",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Ссылка на CSV") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    FilterChip(
                        selected = url == Datasets.XOR_URL,
                        onClick = { url = Datasets.XOR_URL },
                        label = { Text("XOR") }
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = url == Datasets.AND_URL,
                        onClick = { url = Datasets.AND_URL },
                        label = { Text("AND") }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        scope.launch {
                            loading = true
                            error = null
                            losses = emptyList()
                            samplesText = emptyList()
                            status = "Загружаем данные…"
                            try {
                                val csv = withContext(Dispatchers.IO) { Net.get(url.trim()) }
                                val samples = Datasets.parseCsv(csv)
                                if (samples.isEmpty()) {
                                    throw IllegalStateException("В CSV не найдено числовых строк")
                                }
                                status = "Загружено примеров: ${samples.size}. Обучаем сеть…"
                                val inputCount = samples.first().inputs.size
                                val network = NeuralNetwork.mlp(inputCount, intArrayOf(3), 1)
                                val report = withContext(Dispatchers.Default) {
                                    network.train(samples, epochs = 500, learningRate = 0.3f)
                                }
                                losses = report.losses
                                accuracyText = "Точность: ${(report.accuracy * 100).toInt()}%  •  " +
                                    "ошибка ${"%.4f".format(report.initialLoss)} → ${"%.4f".format(report.finalLoss)}"
                                samplesText = samples.take(8).map { sample ->
                                    "${sample.inputs.joinToString(", ")}  →  ${sample.target[0].toInt()}"
                                }
                                status = "Готово! Сеть обучена на ${samples.size} примерах"
                            } catch (e: Exception) {
                                error = "Не удалось загрузить или обучить: ${e.message}"
                                status = "Ошибка — попробуйте другую ссылку"
                            } finally {
                                loading = false
                            }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (loading) "Работаем…" else "Загрузить и обучить")
                }
                if (loading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp))
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(status, style = MaterialTheme.typography.titleMedium)
        error?.let { message ->
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (accuracyText.isNotEmpty()) {
            Text(
                accuracyText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (losses.size > 1) {
            Spacer(Modifier.height(12.dp))
            Text("График ошибки", style = MaterialTheme.typography.titleLarge)
            LossChart(losses, Modifier.fillMaxWidth().height(180.dp))
        }

        if (samplesText.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Примеры из датасета", style = MaterialTheme.typography.titleLarge)
            samplesText.forEach { line ->
                Text(
                    line,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Формат: числа через запятую, последняя колонка — ответ (0 или 1). " +
                "Строки с # игнорируются. Нужен доступ к интернету.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
    }
}
