package com.luma.agent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.luma.agent.ai.LocalAiRuntime
import com.luma.agent.ai.LocalModelManager
import com.luma.agent.data.LumaDatabase
import com.luma.agent.data.MessageEntity
import com.luma.agent.data.NoteEntity
import com.luma.agent.data.TaskEntity
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = LumaDatabase.getInstance(applicationContext)
        setContent { LumaApp(database) }
    }
}

private val LumaLightColors = lightColorScheme(
    primary = Color(0xFF754078), onPrimary = Color.White,
    primaryContainer = Color(0xFFF2D7F2), onPrimaryContainer = Color(0xFF321238),
    secondary = Color(0xFF985C83), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD8EA), onSecondaryContainer = Color(0xFF351326),
    tertiary = Color(0xFF80618F), background = Color(0xFFFFF7FC),
    surface = Color(0xFFFFF7FC), surfaceVariant = Color(0xFFF2E5F0),
    onSurface = Color(0xFF211A22), onSurfaceVariant = Color(0xFF514650)
)

private val LumaDarkColors = darkColorScheme(
    primary = Color(0xFFE7B8E9), onPrimary = Color(0xFF45204B),
    primaryContainer = Color(0xFF603565), onPrimaryContainer = Color(0xFFFFD7FA),
    secondary = Color(0xFFF0B9D4), onSecondary = Color(0xFF4A2037),
    secondaryContainer = Color(0xFF63364E), onSecondaryContainer = Color(0xFFFFD9EA),
    tertiary = Color(0xFFD8BCE8), background = Color(0xFF17131A),
    surface = Color(0xFF211B24), surfaceVariant = Color(0xFF39313D),
    onSurface = Color(0xFFF2EAF3), onSurfaceVariant = Color(0xFFD0C2D2)
)

private data class TabItem(val label: String, val icon: ImageVector)

@Composable
private fun LumaApp(database: LumaDatabase) {
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    MaterialTheme(colorScheme = if (dark) LumaDarkColors else LumaLightColors) {
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        val tabs = listOf(
            TabItem("Главная", Icons.Rounded.Home),
            TabItem("Чат", Icons.Rounded.ChatBubbleOutline),
            TabItem("Память", Icons.Rounded.NoteAlt),
            TabItem("Настройки", Icons.Rounded.Settings)
        )
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Surface(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                color = MaterialTheme.colorScheme.background
            ) {
                when (selectedTab) {
                    0 -> DashboardScreen(database, onOpenChat = { selectedTab = 1 }, onOpenMemory = { selectedTab = 2 })
                    1 -> ChatScreen(database)
                    2 -> MemoryScreen(database)
                    else -> SettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(database: LumaDatabase, onOpenChat: () -> Unit, onOpenMemory: () -> Unit) {
    val notes by database.lumaDao().observeNotes().collectAsState(initial = emptyList())
    val tasks by database.lumaDao().observeTasks().collectAsState(initial = emptyList())
    val pendingTasks = tasks.count { !it.isDone }
    val now = remember { LocalDateTime.now() }
    val time = now.format(DateTimeFormatter.ofPattern("HH:mm"))
    val date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru")))
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("LUMA", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("Твой персональный помощник", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Text("L", color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(32.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.fillMaxWidth().padding(22.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Привет!", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Рада тебя видеть. Чем займёмся сегодня?", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(date.replaceFirstChar { it.titlecase(Locale("ru")) }, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f))
                    }
                    Text(time, fontSize = 29.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        item { SectionHeading("Твой день", "ПАНЕЛЬ") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                SummaryCard("Заметки", notes.size.toString(), Icons.Rounded.NoteAlt, Modifier.weight(1f), onOpenMemory)
                SummaryCard("Активные задачи", pendingTasks.toString(), Icons.Rounded.TaskAlt, Modifier.weight(1f), onOpenMemory)
            }
        }
        item { SectionHeading("Быстрые действия", "ИНСТРУМЕНТЫ") }
        item {
            Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    QuickAction(Icons.Rounded.ChatBubbleOutline, "Чат", onOpenChat)
                    QuickAction(Icons.Rounded.NoteAlt, "Заметка", onOpenMemory)
                    QuickAction(Icons.Rounded.CheckBox, "Задача", onOpenMemory)
                }
            }
        }
        item {
            SectionHeading("Пространства", "НАВИГАЦИЯ")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                SpaceCard("Личное", "Заметки и планы", Icons.Rounded.Home, Modifier.weight(1f))
                SpaceCard("Работа", "Проекты и задачи", Icons.Rounded.Work, Modifier.weight(1f))
            }
        }
        item {
            Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Локальная память активна", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text("Заметки, задачи и история чата сохраняются на этом устройстве.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, count: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier.height(132.dp), shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Column {
                Text(count, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, eyebrow: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(eyebrow, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        FilledIconButton(onClick = onClick) { Icon(icon, contentDescription = label) }
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SpaceCard(title: String, subtitle: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(modifier = modifier.height(118.dp), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MemoryScreen(database: LumaDatabase) {
    val dao = database.lumaDao()
    val notes by dao.observeNotes().collectAsState(initial = emptyList())
    val tasks by dao.observeTasks().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showNoteDialog by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var taskTitle by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Память LUMA", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Всё хранится локально на твоём телефоне.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledIconButton(onClick = { showNoteDialog = true }) { Icon(Icons.Rounded.Add, contentDescription = "Добавить заметку") }
                TextButton(onClick = { showTaskDialog = true }) { Icon(Icons.Rounded.CheckBox, contentDescription = null); Text(" Новая задача") }
            }
        }
        item { SectionHeading("Заметки", "СОХРАНЕНО: ${notes.size}") }
        if (notes.isEmpty()) {
            item { EmptyCard("Пока нет заметок", "Нажми «+», чтобы сохранить первую идею.") }
        } else {
            items(notes, key = { "note-${it.id}" }) { note ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(note.title, fontWeight = FontWeight.SemiBold)
                            if (note.body.isNotBlank()) Text(note.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { scope.launch { dao.deleteNote(note.id) } }) { Icon(Icons.Rounded.Delete, contentDescription = "Удалить заметку") }
                    }
                }
            }
        }
        item { SectionHeading("Задачи", "АКТИВНЫЕ: ${tasks.count { !it.isDone }}") }
        if (tasks.isEmpty()) {
            item { EmptyCard("Список пуст", "Добавь задачу, чтобы ничего не забыть.") }
        } else {
            items(tasks, key = { "task-${it.id}" }) { task ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = task.isDone, onCheckedChange = { done -> scope.launch { dao.setTaskDone(task.id, done) } })
                        Text(task.title, modifier = Modifier.weight(1f), color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        IconButton(onClick = { scope.launch { dao.deleteTask(task.id) } }) { Icon(Icons.Rounded.Delete, contentDescription = "Удалить задачу") }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Новая заметка") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Заголовок") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                    )
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        label = { Text("Текст заметки") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = noteTitle.isNotBlank(), onClick = {
                    scope.launch { dao.insertNote(NoteEntity(title = noteTitle.trim(), body = noteBody.trim())) }
                    noteTitle = ""; noteBody = ""; showNoteDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text("Отмена") } }
        )
    }

    if (showTaskDialog) {
        AlertDialog(
            onDismissRequest = { showTaskDialog = false },
            title = { Text("Новая задача") },
            text = { OutlinedTextField(
                value = taskTitle,
                onValueChange = { taskTitle = it },
                label = { Text("Что нужно сделать?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
            ) },
            confirmButton = {
                TextButton(enabled = taskTitle.isNotBlank(), onClick = {
                    scope.launch { dao.insertTask(TaskEntity(title = taskTitle.trim())) }
                    taskTitle = ""; showTaskDialog = false
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { showTaskDialog = false }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun EmptyCard(title: String, description: String) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ChatScreen(database: LumaDatabase) {
    val context = LocalContext.current
    val dao = database.lumaDao()
    val messages by dao.observeMessages().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var liveAnswer by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var modelInstalled by remember { mutableStateOf(LocalModelManager.modelFile(context).exists()) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Чат с LUMA", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Локальная нейросеть · без интернета после загрузки модели", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!modelInstalled) {
            Text("Сначала скачай модель в разделе «Настройки».", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages, key = { it.id }) { message ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.isFromUser) Arrangement.End else Arrangement.Start) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (message.isFromUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            message.text,
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            color = if (message.isFromUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            if (isSending) {
                item {
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        if (liveAnswer.isBlank()) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("LUMA готовит ответ…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            Text(liveAnswer, Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                        }
                    }
                }
            }
        }
        if (errorMessage != null) {
            Text(errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it; errorMessage = null },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Напиши сообщение…") },
                maxLines = 4,
                enabled = !isSending,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = MaterialTheme.colorScheme.primary,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
            FilledIconButton(
                onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty() && !isSending) {
                        if (!LocalModelManager.modelFile(context).exists()) {
                            modelInstalled = false
                            errorMessage = "Сначала скачай модель в разделе «Настройки»."
                        } else {
                            val previousMessages = messages.takeLast(8)
                            draft = ""
                            errorMessage = null
                            isSending = true
                            liveAnswer = ""
                            scope.launch {
                                try {
                                    dao.insertMessage(MessageEntity(text = text, isFromUser = true))
                                    val answer = LocalAiRuntime.reply(context, previousMessages, text) { token ->
                                        liveAnswer += token
                                    }
                                    dao.insertMessage(MessageEntity(text = answer, isFromUser = false))
                                } catch (error: Exception) {
                                    errorMessage = error.message ?: "Не удалось запустить локальную модель."
                                } finally {
                                    liveAnswer = ""
                                    isSending = false
                                }
                            }
                        }
                    }
                },
                enabled = draft.isNotBlank() && !isSending
            ) { Icon(Icons.Rounded.Send, contentDescription = "Отправить сообщение") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { scope.launch { dao.clearMessages() }; errorMessage = null }, enabled = !isSending) {
                Text("Очистить историю")
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var modelInstalled by remember { mutableStateOf(LocalModelManager.modelFile(context).exists()) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(-1L) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Настройки", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        InfoCard("Устройство", "Redmi Note 13 4G · 8 ГБ RAM")
        Text("Локальный AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        InfoCard("Модель", LocalModelManager.MODEL_NAME)
        Text(
            "Модель скачивается один раз. После загрузки чат работает без интернета, аккаунтов и API-ключей.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text("Размер загрузки: ${LocalModelManager.MODEL_SIZE_LABEL}. Освободи не менее 1,5 ГБ памяти.")
        if (downloading) {
            androidx.compose.material3.LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            val downloadedMb = downloadedBytes / (1024 * 1024)
            val totalMb = totalBytes / (1024 * 1024)
            Text(if (totalBytes > 0) "Загружено: $downloadedMb / $totalMb МБ" else "Загружено: $downloadedMb МБ")
        }
        if (errorMessage != null) {
            Text(errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.Button(
                onClick = {
                    errorMessage = null
                    downloading = true
                    progress = 0f
                    scope.launch {
                        try {
                            LocalModelManager.download(context) { downloaded, total ->
                                downloadedBytes = downloaded
                                totalBytes = total
                                progress = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else 0f
                            }
                            modelInstalled = true
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "Не удалось скачать модель."
                        } finally {
                            downloading = false
                        }
                    }
                },
                enabled = !downloading && !modelInstalled
            ) { Text(if (downloading) "Загрузка…" else if (modelInstalled) "Модель установлена" else "Скачать модель") }
            if (modelInstalled && !downloading) {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            LocalAiRuntime.unload(context)
                            LocalModelManager.delete(context)
                            modelInstalled = false
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "Не удалось выгрузить модель."
                        }
                    }
                }) { Text("Удалить модель") }
            }
        }
        if (modelInstalled) Text("Модель готова. Открой вкладку «Чат» и общайся офлайн.", color = MaterialTheme.colorScheme.primary)
        InfoCard("Приватность", "Запросы к нейросети обрабатываются на телефоне. Сообщения, заметки и задачи не отправляются AI-провайдеру. Интернет нужен только для первоначальной загрузки модели.")
        InfoCard("Для разных возрастов", "В LUMA предусмотрены базовые инструкции безопасного общения. Ответы нейросети могут ошибаться и не заменяют помощь взрослого или специалиста в важных ситуациях.")
        InfoCard("Лицензия модели", "Qwen2.5 · Apache 2.0. Модель предоставляется отдельно от приложения.")
        InfoCard("Версия", "LUMA Agent 0.5.0 · Local AI")
        InfoCard("Хранение", "Room · локальная база данных на устройстве")
    }
}

@Composable
private fun InfoCard(title: String, description: String) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
