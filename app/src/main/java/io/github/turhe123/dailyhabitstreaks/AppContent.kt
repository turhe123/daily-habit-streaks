package io.github.turhe123.dailyhabitstreaks

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import java.time.LocalDate

private const val LIST = 0
private const val ADD = 1
private const val DETAIL = 2

@Composable
fun AppContent(modifier: Modifier = Modifier) {
    val vm: HabitViewModel = viewModel()
    var screen by rememberSaveable { mutableStateOf(LIST) }
    var selected by rememberSaveable { mutableStateOf(0L) }
    var today by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            today = LocalDate.now().toEpochDay()
            delay(15_000)
        }
    }
    val habit = vm.habits.firstOrNull { it.id == selected }
    if (screen == DETAIL && habit == null) screen = LIST
    if (screen != LIST) BackHandler { screen = LIST }

    when {
        screen == ADD -> AddScreen(modifier, vm::add) { screen = LIST }
        screen == DETAIL && habit != null -> DetailScreen(modifier, habit, vm, today) { screen = LIST }
        else -> TodayScreen(
            modifier, vm.habits, today,
            onAdd = { screen = ADD },
            onOpen = { selected = it; screen = DETAIL },
            onToggle = { id, day -> vm.toggle(id, day, today) },
        )
    }
}

@Composable
private fun TodayScreen(
    modifier: Modifier,
    habits: List<Habit>,
    today: Long,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onToggle: (Long, Long) -> Unit,
) {
    Column(modifier.padding(horizontal = 16.dp)) {
        Text("Today", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(vertical = 8.dp))
        if (habits.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "No habits yet. Tap Add Habit to start.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(habits, key = { it.id }) { h ->
                    HabitRow(h, today, onOpen, onToggle)
                    HorizontalDivider()
                }
            }
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 4.dp)) {
            Text("Add Habit")
        }
    }
}

@Composable
private fun HabitRow(h: Habit, today: Long, onOpen: (Long) -> Unit, onToggle: (Long, Long) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.weight(1f).heightIn(min = 48.dp).clickable { onOpen(h.id) },
                verticalArrangement = Arrangement.Center,
            ) {
                Text(h.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    HabitLogic.streakLabel(HabitLogic.currentStreak(h.dates, today)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Checkbox(
                checked = today in h.dates,
                onCheckedChange = { onToggle(h.id, today) },
                modifier = Modifier.semantics { contentDescription = "Done today: ${h.name}" },
            )
        }
        Row(Modifier.fillMaxWidth()) {
            HabitLogic.lastSevenDays(today).forEach { day ->
                val done = day in h.dates
                val label = when (today - day) {
                    0L -> "today"
                    1L -> "yesterday"
                    else -> "${today - day} days ago"
                }
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp)
                        .clickable { onToggle(h.id, day) }
                        .semantics { contentDescription = "${h.name}, $label, ${if (done) "done" else "not done"}" },
                    contentAlignment = Alignment.Center,
                ) {
                    val ring = MaterialTheme.colorScheme.primary
                    Box(
                        Modifier.size(16.dp)
                            .border(2.dp, ring, CircleShape)
                            .background(if (done) ring else MaterialTheme.colorScheme.surface, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun NameField(value: String, error: String?, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(HabitLogic.MAX_NAME + 10)) },
        label = { Text("Habit name") },
        singleLine = true,
        isError = error != null,
        supportingText = { Text(error ?: "1 to 40 characters, for example Read") },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AddScreen(modifier: Modifier, onSave: (String) -> String?, onDone: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Column(modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("New habit", style = MaterialTheme.typography.headlineMedium)
        NameField(name, error) { name = it; error = null }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { error = onSave(name); if (error == null) onDone() },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Save") }
            OutlinedButton(onClick = onDone, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    }
}

@Composable
private fun DetailScreen(modifier: Modifier, habit: Habit, vm: HabitViewModel, today: Long, onBack: () -> Unit) {
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    Column(modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(habit.name, style = MaterialTheme.typography.headlineMedium)
        Stat("Current streak", HabitLogic.currentStreak(habit.dates, today))
        Stat("Best streak", HabitLogic.bestStreak(habit.dates))
        Stat("Total days done", habit.dates.size)
        OutlinedButton(onClick = { renaming = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Rename") }
        Button(onClick = { deleting = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete Habit") }
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back to Today") }
    }
    if (renaming) {
        var name by rememberSaveable { mutableStateOf(habit.name) }
        var error by rememberSaveable { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Rename habit") },
            text = { NameField(name, error) { name = it; error = null } },
            confirmButton = {
                TextButton(onClick = { error = vm.rename(habit.id, name); if (error == null) renaming = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Cancel") } },
        )
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete this habit?") },
            text = { Text("All its saved days are removed.") },
            confirmButton = {
                TextButton(onClick = { deleting = false; vm.delete(habit.id); onBack() }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Keep") } },
        )
    }
}

@Composable
private fun Stat(label: String, value: Int) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(value.toString(), style = MaterialTheme.typography.titleLarge)
    }
}
