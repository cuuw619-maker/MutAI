package com.cuuu.mutai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cuuu.mutai.data.Tutor
import com.cuuu.mutai.net.Net
import com.cuuu.mutai.storage.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ChatMessage(val text: String, val fromUser: Boolean)

private val greeting = ChatMessage(
    "Привет! Я MutAI. Объясню нейроны, веса, активации и обучение простыми словами. " +
        "Спросите меня о чём угодно из мира нейросетей — работаю даже без интернета.",
    fromUser = false
)

private val suggestions = listOf(
    "Что такое нейрон?",
    "Как работает обратное распространение?",
    "Чем ReLU лучше сигмоиды?",
    "Что такое переобучение?"
)

@Composable
fun ChatScreen() {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var messages by remember { mutableStateOf(listOf(greeting)) }
    var input by remember { mutableStateOf("") }
    var typing by remember { mutableStateOf(false) }
    var online by remember { mutableStateOf(settings.online) }
    var showSettings by remember { mutableStateOf(false) }

    var endpoint by remember { mutableStateOf(settings.endpoint) }
    var apiKey by remember { mutableStateOf(settings.apiKey) }
    var model by remember { mutableStateOf(settings.model) }

    LaunchedEffect(messages.size, typing) {
        val count = listState.layoutInfo.totalItemsCount
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    fun send(raw: String = input.trim()) {
        val question = raw.trim()
        if (question.isEmpty() || typing) return
        messages = messages + ChatMessage(question, true)
        input = ""
        typing = true
        scope.launch {
            val answer = try {
                if (online && settings.apiKey.isNotBlank()) {
                    withContext(Dispatchers.IO) {
                        Net.chatCompletion(settings.endpoint, settings.apiKey, settings.model, question)
                    }
                } else {
                    delay(450)
                    Tutor.answer(question)
                }
            } catch (e: Exception) {
                "Не получилось получить ответ: ${e.message}\n" +
                    "Проверьте настройки онлайн-режима или выключите его — локальный репетитор работает без сети."
            }
            messages = messages + ChatMessage(answer, false)
            typing = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Чат с ИИ", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (online) "Онлайн-модель" else "Локальный репетитор",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilterChip(
                selected = online,
                onClick = {
                    online = !online
                    settings.online = online
                },
                label = { Text(if (online) "Онлайн" else "Офлайн") }
            )
            IconButton(onClick = { showSettings = true }) {
                Icon(Icons.Filled.Settings, contentDescription = "Настройки")
            }
            IconButton(onClick = { messages = listOf(greeting) }) {
                Icon(Icons.Filled.Delete, contentDescription = "Очистить чат")
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
        ) {
            items(messages) { message -> ChatBubble(message) }
            if (typing) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "MutAI думает…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        LazyRow(
            Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(suggestions) { suggestion ->
                AssistChip(
                    onClick = { send(suggestion) },
                    label = { Text(suggestion) }
                )
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Спросите про нейросети…") },
                modifier = Modifier.weight(1f),
                maxLines = 3
            )
            Spacer(Modifier.width(8.dp))
            FloatingActionButton(
                onClick = { send() },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(Icons.Filled.Send, contentDescription = "Отправить")
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Настройки ИИ") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Локальный репетитор отвечает без интернета. Включите онлайн-режим, " +
                            "чтобы использовать OpenAI-совместимый API.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = online, onCheckedChange = { online = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Онлайн-режим")
                    }
                    OutlinedTextField(
                        value = endpoint,
                        onValueChange = { endpoint = it },
                        label = { Text("Endpoint") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API ключ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Модель") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    settings.endpoint = endpoint.trim()
                    settings.apiKey = apiKey.trim()
                    settings.model = model.trim()
                    settings.online = online
                    showSettings = false
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showSettings = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val container = if (message.fromUser) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val content = if (message.fromUser) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = if (message.fromUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(shape = MaterialTheme.shapes.large, color = container, modifier = Modifier.widthIn(max = 290.dp)) {
            Text(
                message.text,
                color = content,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}
