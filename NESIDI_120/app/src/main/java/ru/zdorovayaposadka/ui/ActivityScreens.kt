package ru.zdorovayaposadka.ui

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.zdorovayaposadka.data.*
import ru.zdorovayaposadka.R

@OptIn(ExperimentalLayoutApi::class)
@Composable fun ExerciseScreen(exercise: Exercise, isFavorite: Boolean, onBack: () -> Unit, onFavorite: (Boolean) -> Unit, onStart: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, "Назад") }; Text(exercise.category, Modifier.weight(1f), color = Emerald, style = MaterialTheme.typography.labelLarge); IconButton(onClick = { onFavorite(isFavorite) }) { Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "Избранное", tint = if (isFavorite) Coral else Emerald) } }
        ExerciseArt(exercise, Modifier.fillMaxWidth().height(280.dp))
        Text("Статичная иллюстрация. Выполняйте движение по инструкции ниже, в комфортной амплитуде.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(exercise.title, style = MaterialTheme.typography.headlineMedium)
        Text(exercise.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Tag("${exercise.duration} сек"); Tag(exercise.repetitions) }
        SurfaceCard(Modifier.fillMaxWidth()) { Text("Как выполнять", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(8.dp)); Text(exercise.instructions) }
        SurfaceCard(Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Info, null, tint = Coral); Spacer(Modifier.height(6.dp)); Text("Важно", style = MaterialTheme.typography.titleMedium); Text(exercise.warnings, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        PrimaryButton("Начать упражнение", Modifier.fillMaxWidth(), onClick = onStart)
        Spacer(Modifier.height(10.dp))
    }
}

@Composable private fun Countdown(duration: Int, onFinished: () -> Unit) {
    var remaining by remember(duration) { mutableIntStateOf(duration) }
    var running by remember(duration) { mutableStateOf(false) }
    var deadline by remember(duration) { mutableLongStateOf(0L) }
    LaunchedEffect(running, deadline) {
        while (running && remaining > 0) {
            remaining = ((deadline - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0)
            if (remaining == 0) { running = false; onFinished(); break }
            delay(200)
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ProgressRing(remaining.toFloat() / duration, Modifier.size(206.dp)) { AnimatedContent(remaining, label = "seconds") { value -> Text("%02d:%02d".format(value / 60, value % 60), style = MaterialTheme.typography.headlineLarge) } }
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (running) OutlinedButton(onClick = { remaining = ((deadline - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0); running = false }) { Text("Пауза") }
            else Button(onClick = { deadline = SystemClock.elapsedRealtime() + remaining * 1000L; running = true }, enabled = remaining > 0) { Text(if (remaining == duration) "Старт" else "Продолжить") }
            OutlinedButton(onClick = { running = false; remaining = duration }) { Text("Сначала") }
        }
    }
}

@Composable fun TimerScreen(exercise: Exercise, onBack: () -> Unit, onComplete: () -> Unit) {
    var finished by remember(exercise.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BackHeader("Таймер", onBack)
        Text(exercise.title, style = MaterialTheme.typography.titleLarge)
        ExerciseArt(exercise, Modifier.fillMaxWidth().height(210.dp))
        Spacer(Modifier.weight(1f))
        Countdown(exercise.duration) { finished = true }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(finished) { PrimaryButton("Отметить выполненным", Modifier.fillMaxWidth(), onClick = onComplete) }
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Отменить") }
    }
}

@Composable fun ProgramsScreen(programs: List<Program>, onBack: () -> Unit, onOpen: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { BackHeader("Программы", onBack); Text("Последовательности для комфортного движения", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(programs, key = { it.id }) { program -> SurfaceCard(Modifier.fillMaxWidth(), onClick = { onOpen(program.id) }) { Row(verticalAlignment = Alignment.CenterVertically) { Image(painterResource(programArtwork(program.id)), "Иллюстрация программы ${program.title}", Modifier.size(76.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Fit); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text(program.title, style = MaterialTheme.typography.titleMedium); Text(program.description, color = MaterialTheme.colorScheme.onSurfaceVariant); Text("${program.duration} мин", color = Emerald) }; Text("›", color = Emerald, style = MaterialTheme.typography.titleLarge) } } }
    }
}

@Composable fun ProgramScreen(program: Program, exercises: List<Exercise>, links: List<ProgramExercise>, onBack: () -> Unit, onExercise: (String) -> Unit, onComplete: (Program, Int) -> Unit) {
    val sequence = links.filter { it.programId == program.id }.sortedBy { it.position }.mapNotNull { link -> exercises.find { it.id == link.exerciseId } }
    var index by remember(program.id) { mutableIntStateOf(-1) }
    var finishedStep by remember(program.id, index) { mutableStateOf(false) }
    var allDone by remember(program.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BackHeader(program.title, onBack)
        if (index < 0) {
            Image(painterResource(programArtwork(program.id)), "Иллюстрация программы ${program.title}", Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFFF4EFE5)), contentScale = ContentScale.Fit)
            Text(program.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SurfaceCard(Modifier.fillMaxWidth()) { Text("Рекомендация", style = MaterialTheme.typography.titleMedium); Text(program.advice); Spacer(Modifier.height(10.dp)); Text(program.warnings, color = Coral) }
            Text("Упражнения · ${sequence.size}", style = MaterialTheme.typography.titleLarge)
            sequence.forEachIndexed { position, ex -> SurfaceCard(Modifier.fillMaxWidth(), onClick = { onExercise(ex.id) }) { Row(verticalAlignment = Alignment.CenterVertically) { Text("${position + 1}.", color = Emerald); Spacer(Modifier.width(12.dp)); Text(ex.title, Modifier.weight(1f)); Text("${ex.duration} сек", color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
            PrimaryButton("Начать программу", Modifier.fillMaxWidth(), enabled = sequence.isNotEmpty()) { index = 0 }
        } else if (!allDone) {
            val ex = sequence.getOrNull(index)
            if (ex != null) {
                Text("Шаг ${index + 1} из ${sequence.size}", color = Emerald, style = MaterialTheme.typography.labelLarge)
                ExerciseArt(ex, Modifier.fillMaxWidth().height(210.dp))
                Text(ex.title, style = MaterialTheme.typography.headlineMedium)
                Text(ex.instructions)
                Text(ex.warnings, color = Coral)
                key(ex.id) { Countdown(ex.duration) { finishedStep = true } }
                AnimatedVisibility(finishedStep) { PrimaryButton(if (index == sequence.lastIndex) "Завершить программу" else "Следующее упражнение", Modifier.fillMaxWidth()) { if (index == sequence.lastIndex) { allDone = true; onComplete(program, sequence.sumOf { it.duration }) } else index++ } }
                TextButton(onClick = { index = -1 }) { Text("Остановить программу") }
            }
        } else {
            SurfaceCard(Modifier.fillMaxWidth()) { Icon(Icons.Outlined.CheckCircle, null, tint = Emerald, modifier = Modifier.size(54.dp)); Spacer(Modifier.height(12.dp)); Text("Программа завершена", style = MaterialTheme.typography.headlineMedium); Text("Результат сохранён в истории активности.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            PrimaryButton("К программам", Modifier.fillMaxWidth(), onClick = onBack)
        }
    }
}

