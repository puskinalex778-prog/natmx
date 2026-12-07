package ru.zdorovayaposadka.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.zdorovayaposadka.data.*
import java.util.Locale

/** Exercise -> short recovery -> next exercise; only whole-workout controls. */
@Composable fun GuidedProgramScreen(program: Program, exercises: List<Exercise>, links: List<ProgramExercise>, onBack: () -> Unit, onComplete: (Program, Int) -> Unit) {
    val sequence = remember(program.id, exercises, links) { links.filter { it.programId == program.id }.sortedBy { it.position }.mapNotNull { link -> exercises.find { it.id == link.exerciseId } } }
    var started by rememberSaveable(program.id) { mutableStateOf(false) }
    var index by rememberSaveable(program.id) { mutableIntStateOf(0) }
    var resting by rememberSaveable(program.id) { mutableStateOf(false) }
    var remainingMs by rememberSaveable(program.id) { mutableLongStateOf(0L) }
    var running by rememberSaveable(program.id) { mutableStateOf(false) }
    var done by rememberSaveable(program.id) { mutableStateOf(false) }
    var saved by rememberSaveable(program.id) { mutableStateOf(false) }
    var exitConfirm by remember { mutableStateOf(false) }
    val visible = teachingIsVisible()
    val current = sequence.getOrNull(index)
    val next = sequence.getOrNull(index+1)
    val exerciseSeconds = sequence.sumOf { it.duration }
    LaunchedEffect(visible) { if (!visible) running = false }
    LaunchedEffect(running, visible, index, resting) {
        if (!running || !visible || current == null || done) return@LaunchedEffect
        var last = SystemClock.elapsedRealtime()
        while (running && visible && !done) {
            delay(100)
            val now = SystemClock.elapsedRealtime()
            remainingMs = (remainingMs - (now-last)).coerceAtLeast(0L)
            last = now
            if (remainingMs == 0L) {
                when {
                    resting -> { index++; resting = false; remainingMs = sequence[index].duration*1000L }
                    next != null -> { resting = true; remainingMs = 15_000L }
                    else -> { done = true; running = false }
                }
                break
            }
        }
    }
    LaunchedEffect(done) { if (done && !saved) { saved = true; onComplete(program,exerciseSeconds) } }
    if (exitConfirm) AlertDialog(onDismissRequest = { exitConfirm = false }, title = { Text("Завершить тренировку?") }, text = { Text("Незавершённый комплекс не будет отмечен выполненным. При боли или ухудшении самочувствия остановись.") }, confirmButton = { TextButton(onClick = onBack) { Text("Завершить") } }, dismissButton = { TextButton(onClick = { exitConfirm = false }) { Text("Остаться") } })
    androidx.activity.compose.BackHandler(enabled = started && !done) { running = false; exitConfirm = true }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BackHeader(program.title) { if (started && !done) { running = false; exitConfirm = true } else onBack() }
        when {
            done -> {
                Text("Отлично, комплекс завершён", style = MaterialTheme.typography.headlineMedium)
                Text("Алина: спасибо, что нашёл время для движения. Результат сохранён в истории.")
                PrimaryButton("К программам", Modifier.fillMaxWidth(), onClick = onBack)
            }
            !started -> {
                Text("Тренировка с Алиной", style = MaterialTheme.typography.headlineMedium)
                Text(program.description)
                Text("${sequence.size} упражнений · по 15 секунд отдыха между ними. Упражнения сменяются автоматически; общий таймер включает паузы.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                SurfaceCard(Modifier.fillMaxWidth()) { Text(program.advice); Spacer(Modifier.height(8.dp)); Text(program.warnings, color = MaterialTheme.colorScheme.error) }
                sequence.forEachIndexed { n, ex -> Text("${n+1}. ${ex.title} · ${ex.duration} сек${if (ex.id in animatedAlinaExercises) " · анимация" else " · схема"}") }
                SafetyNote()
                PrimaryButton("Начать тренировку", Modifier.fillMaxWidth(), enabled = sequence.isNotEmpty()) { index = 0; resting = false; remainingMs = sequence.first().duration*1000L; started = true; running = true }
            }
            current != null -> {
                Text(if (resting) "Короткая пауза" else "Упражнение ${index+1} из ${sequence.size}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                val completed = sequence.take(index).sumOf { it.duration + 15 } + if (resting) current.duration else 0
                val total = (exerciseSeconds + (sequence.size-1).coerceAtLeast(0)*15).coerceAtLeast(1)
                val phaseLength = if (resting) 15 else current.duration
                val fraction = ((completed + phaseLength - remainingMs/1000f) / total).coerceIn(0f,1f)
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                Text(if (resting) "Отдохни и смени положение" else current.title, style = MaterialTheme.typography.headlineMedium)
                val seconds = (remainingMs+999)/1000
                Text("%02d:%02d".format(Locale.ROOT,seconds/60,seconds%60), style = MaterialTheme.typography.headlineLarge)
                if (!resting) AlinaExerciseDemo(current, active = running && visible)
                else Text("Дыши спокойно. Не нужно торопиться. Следом: ${next?.title.orEmpty()}")
                if (!resting) { Text(current.instructions); Text(current.warnings, color = MaterialTheme.colorScheme.error) }
                if (!running) Text("Тренировка на паузе. После выхода в фон продолжение только вручную.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                PrimaryButton(if (running) "Пауза тренировки" else "Продолжить тренировку", Modifier.fillMaxWidth()) { running = !running }
                OutlinedButton(onClick = { running = false; exitConfirm = true }, modifier = Modifier.fillMaxWidth()) { Text("Остановить тренировку") }
                if (next != null && !resting) Text("Далее: ${next.title}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
