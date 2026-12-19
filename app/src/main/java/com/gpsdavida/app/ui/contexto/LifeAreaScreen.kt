@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.superplanner.app.ui.contexto

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.superplanner.app.domain.model.Goal
import com.superplanner.app.domain.model.GoalHorizon
import com.superplanner.app.domain.model.LifeArea
import com.superplanner.app.domain.model.LifeAreaIntent
import java.time.format.DateTimeFormatter

@Composable
fun LifeAreaScreen(viewModel: LifeAreaViewModel = hiltViewModel()) {
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val goalsByArea by viewModel.goalsByArea.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<LifeArea?>(null) }
    var goalArea by remember { mutableStateOf<LifeArea?>(null) }
    Scaffold(topBar = { TopAppBar(title = { Text("Áreas da vida") }) }, floatingActionButton = { FloatingActionButton({ add = true }) { Icon(Icons.Filled.Add, "Adicionar área") } }) { padding ->
        LazyColumn(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (areas.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Você ainda não tem áreas. Comece pelas sugeridas e ajuste depois.")
                        Button(viewModel::useSuggestedAreas) { Text("Usar áreas sugeridas") }
                    }
                }
            }
            itemsIndexed(areas, key = { _, area -> area.id }) { index, area ->
                LifeAreaCard(
                    area = area,
                    goals = goalsByArea[area.id].orEmpty(),
                    canMoveUp = index > 0,
                    canMoveDown = index < areas.lastIndex,
                    onIntent = { viewModel.setIntent(area.id, it) },
                    onMove = { viewModel.move(area.id, it) },
                    onRename = { renaming = area },
                    onArchive = { viewModel.archive(area.id) },
                    onAddGoal = { goalArea = area },
                    onProgress = viewModel::setProgress,
                )
            }
        }
    }
    if (add) {
        NameDialog(title = "Nova área", initial = "", onSave = { viewModel.add(it); add = false }, onDismiss = { add = false })
    }
    goalArea?.let { area ->
        GoalDialog(area = area, onSave = { title, horizon -> viewModel.addGoal(area.id, title, horizon); goalArea = null }, onDismiss = { goalArea = null })
    }
    renaming?.let { area ->
        NameDialog(title = "Renomear área", initial = area.name, onSave = { viewModel.rename(area.id, it); renaming = null }, onDismiss = { renaming = null })
    }
}

@Composable
private fun LifeAreaCard(
    area: LifeArea,
    goals: List<Goal>,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onIntent: (LifeAreaIntent) -> Unit,
    onMove: (Int) -> Unit,
    onRename: () -> Unit,
    onArchive: () -> Unit,
    onAddGoal: () -> Unit,
    onProgress: (String, Int) -> Unit,
) {
    val visual = lifeAreaVisual(area.name)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = androidx.compose.ui.res.painterResource(visual.iconRes),
                    contentDescription = area.name,
                    modifier = Modifier.size(36.dp),
                    contentScale = ContentScale.Fit,
                )
                Text(area.name, modifier = Modifier.weight(1f))
                IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) { Icon(Icons.Filled.KeyboardArrowUp, "Subir ${area.name}") }
                IconButton(onClick = { onMove(1) }, enabled = canMoveDown) { Icon(Icons.Filled.KeyboardArrowDown, "Descer ${area.name}") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LifeAreaIntent.entries.forEach { intent ->
                    FilterChip(selected = area.intent == intent, onClick = { onIntent(intent) }, label = { Text(intent.label()) })
                }
            }
            goals.forEach { goal -> GoalRow(goal, onProgress) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onAddGoal) { Text("Novo objetivo") }
                TextButton(onRename) { Text("Renomear") }
                TextButton(onArchive) { Text("Arquivar") }
            }
        }
    }
}

@Composable
private fun GoalRow(goal: Goal, onProgress: (String, Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(goal.title)
                goal.dueDate?.let { Text("Até ${it.format(GOAL_DATE)} · ${goal.progress}%", style = MaterialTheme.typography.bodySmall) }
                    ?: Text("${goal.progress}%", style = MaterialTheme.typography.bodySmall)
            }
            if (!goal.isDone) {
                TextButton({ onProgress(goal.id.value, goal.progress + PROGRESS_STEP) }) { Text("+$PROGRESS_STEP%") }
            }
        }
        LinearProgressIndicator(progress = { goal.progress / Goal.MAX_PROGRESS.toFloat() }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun GoalDialog(area: LifeArea, onSave: (String, GoalHorizon) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var horizon by remember { mutableStateOf(GoalHorizon.QUARTER) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo objetivo em ${area.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Objetivo") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalHorizon.entries.forEach { option ->
                        FilterChip(selected = horizon == option, onClick = { horizon = option }, label = { Text(option.label()) })
                    }
                }
            }
        },
        confirmButton = { Button({ onSave(title, horizon) }) { Text("Salvar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
    )
}

internal fun GoalHorizon.label(): String = when (this) {
    GoalHorizon.QUARTER -> "3 meses"
    GoalHorizon.SEMESTER -> "6 meses"
}

private const val PROGRESS_STEP = 10
private val GOAL_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
private fun NameDialog(title: String, initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(name, { name = it }, label = { Text("Nome") }) },
        confirmButton = { Button({ onSave(name) }) { Text("Salvar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
    )
}

internal fun LifeAreaIntent.label(): String = when (this) {
    LifeAreaIntent.EVOLVE -> "Evoluir"
    LifeAreaIntent.MAINTAIN -> "Manter"
    LifeAreaIntent.RECOVER -> "Recuperar"
}
