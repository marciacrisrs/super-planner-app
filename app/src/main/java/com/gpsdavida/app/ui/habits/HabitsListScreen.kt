package com.superplanner.app.ui.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.superplanner.app.R
import com.superplanner.app.domain.model.Habit
import com.superplanner.app.domain.model.HabitDay
import com.superplanner.app.domain.model.HabitValues
import com.superplanner.app.ui.tasks.labelRes
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsListScreen(
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    viewModel: HabitsListViewModel = hiltViewModel(),
) {
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    var recording by remember { mutableStateOf<Habit?>(null) }
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_habitos)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_habit))
            }
        },
    ) { padding ->
        if (rows.isEmpty()) {
            Text(
                text = stringResource(R.string.habits_empty),
                modifier = Modifier.padding(padding).padding(24.dp),
            )
        } else {
            LazyColumn(modifier = Modifier.padding(padding)) {
                items(rows, key = { it.habit.id.value }) { row ->
                    HabitProgressCard(
                        row = row,
                        onOpen = { onOpen(row.habit.id.value) },
                        onRecord = {
                            if (row.habit.isMeasured()) recording = row.habit else viewModel.record(row.habit.id, "")
                        },
                        onUndo = { viewModel.undo(row.habit.id) },
                    )
                }
            }
        }
    }
    recording?.let { habit ->
        RecordAmountDialog(
            habit = habit,
            onDismiss = { recording = null },
            onConfirm = { amount -> viewModel.record(habit.id, amount).also { ok -> if (ok) recording = null } },
        )
    }
}

private fun Habit.isMeasured(): Boolean = !unit.isNullOrBlank() || dailyTarget != null

@Composable
private fun HabitProgressCard(
    row: HabitProgressRow,
    onOpen: () -> Unit,
    onRecord: () -> Unit,
    onUndo: () -> Unit,
) {
    val habit = row.habit
    val today = HabitValues.format(row.today, habit.unit)
    val todayLine = habit.dailyTarget?.let { target ->
        stringResource(R.string.habit_today_of_target, today, HabitValues.format(target, habit.unit))
    } ?: stringResource(R.string.habit_today_total, today)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (row.doneToday) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f),
                )
                if (!habit.active) {
                    Text(stringResource(R.string.habit_inactive), style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(todayLine)
            Text(
                stringResource(
                    R.string.habit_week_progress,
                    row.week.completedDays,
                    row.week.scheduledDays,
                    row.week.adherencePercent,
                ),
            )
            if (row.streak > 0) {
                Text(stringResource(R.string.habit_streak, row.streak))
            }
            Text(stringResource(R.string.habit_history), style = MaterialTheme.typography.labelMedium)
            WeeksStrip(row.lastWeeks.map { it.adherencePercent })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRecord) {
                    Text(stringResource(if (habit.isMeasured()) R.string.habit_record else R.string.habit_mark_done))
                }
                if (row.today.signum() > 0) {
                    OutlinedButton(onClick = onUndo) { Text(stringResource(R.string.habit_undo)) }
                }
                TextButton(onClick = onOpen) { Text(stringResource(R.string.habit_edit_action)) }
            }
        }
    }
}

/** One small bar per week, oldest on the left; the height follows how many planned days were done. */
@Composable
private fun WeeksStrip(percents: List<Int>) {
    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    Row(
        modifier = Modifier.height(28.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        percents.forEach { percent ->
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .fillMaxHeight()
                    .background(track),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(percent.coerceIn(0, 100) / 100f)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun RecordAmountDialog(habit: Habit, onDismiss: () -> Unit, onConfirm: (String) -> Boolean) {
    var amount by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(habit.title) },
        text = {
            OutlinedTextField(
                value = amount,
                onValueChange = {
                    amount = it
                    invalid = false
                },
                label = { Text(stringResource(R.string.habit_record_amount)) },
                suffix = habit.unit?.takeIf { it.isNotBlank() }?.let { unit -> @Composable { Text(unit) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = invalid,
                supportingText = { if (invalid) Text(stringResource(R.string.habit_amount_invalid)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { invalid = !onConfirm(amount) }) { Text(stringResource(R.string.habit_record)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.habit_cancel)) }
        },
    )
}

@Composable
fun HabitDayRow(
    item: HabitDay,
    onClick: () -> Unit,
    onToggleDone: (Boolean) -> Unit,
) {
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    val window = item.habit.window?.let { "${it.start.format(timeFmt)}–${it.end.format(timeFmt)}" }
    val duration = stringResource(R.string.task_duration_minutes, item.habit.plannedDuration.toMinutes())
    val supporting = listOfNotNull(duration, window, stringResource(item.habit.priority.labelRes()))
        .joinToString(" · ")
    ListItem(
        headlineContent = {
            Text(
                text = item.habit.title,
                textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
            )
        },
        supportingContent = { Text(supporting) },
        leadingContent = {
            Checkbox(checked = item.isDone, onCheckedChange = onToggleDone)
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    )
}
