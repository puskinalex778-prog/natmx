package ru.zdorovayaposadka.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.zdorovayaposadka.R
import ru.zdorovayaposadka.data.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val space = 16.dp
private fun count(goal: DailyGoal, completions: List<GoalCompletion>) = completions.count { it.goalId == goal.id }.coerceAtMost(goal.targetValue)
private fun progress(goals: List<DailyGoal>, completions: List<GoalCompletion>): Float {
    val total = goals.sumOf { it.targetValue }
    return if (total == 0) 0f else goals.sumOf { count(it, completions) }.toFloat() / total
}

@Composable fun HomeScreen(prefs: Preferences, goals: List<DailyGoal>, completions: List<GoalCompletion>, reminders: List<Reminder>, onStart: () -> Unit, onNavigate: (String) -> Unit, onGoal: (DailyGoal, Int) -> Unit, onUndoGoal: (DailyGoal) -> Unit, requestNotifications: () -> Unit) {
    val done = goals.sumOf { count(it, completions) }; val total = goals.sumOf { it.targetValue }; val fraction = progress(goals, completions)
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(space)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Pine), contentAlignment = Alignment.Center) { Text("✦", color = Color.White, fontSize = 25.sp) }
                Spacer(Modifier.width(10.dp)); Column { Text("Здоровая посадка", style = MaterialTheme.typography.titleMedium); Text("Твой ритм движения", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
                Spacer(Modifier.weight(1f)); IconButton(onClick = { onNavigate("reminders") }) { Icon(Icons.Outlined.NotificationsNone, "Напоминания") }
            }
        }
        item {
            Text("Хорошего дня${if (prefs.name.isNotBlank()) ", ${prefs.name}" else ""}!", style = MaterialTheme.typography.headlineMedium)
            Text("Маленькие перерывы помогают двигаться чаще.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            SurfaceCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Движение —\nмаленькая забота", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("Отдохни от экрана и мягко разомнись", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Image(painterResource(R.drawable.hero_stretch), "Мягкое потягивание у стула", Modifier.width(112.dp).height(168.dp), contentScale = ContentScale.Fit)
                }
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Начать разминку  ▷", Modifier.fillMaxWidth(), onClick = onStart)
            }
        }
        item { WorkSessionCard(requestNotifications, onSettings = { onNavigate("session") }, onExercises = { onNavigate("exercises") }, compact = true) }
        item { SurfaceCard(Modifier.fillMaxWidth(), onClick = { onNavigate("spine-school") }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painterResource(R.drawable.alina_hello), "Алина — виртуальный проводник", Modifier.width(76.dp).height(110.dp), contentScale = ContentScale.Fit)
                Column(Modifier.weight(1f)) { Text("Разберёмся со спиной?", style = MaterialTheme.typography.titleLarge); Text("Алина объяснит отделы, диски и частые вопросы о боли", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        } }
        item { SectionHeading("Что разомнём?") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyZone("Шея", "neck_tilt", Modifier.weight(1f)) { onNavigate("category/Шея") }
                BodyZone("Плечи", "shoulder_roll", Modifier.weight(1f)) { onNavigate("category/Плечи") }
                BodyZone("Поясница", "pelvis_tilt", Modifier.weight(1f)) { onNavigate("category/Поясница") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyZone("Спина", "back_extend", Modifier.weight(1f)) { onNavigate("category/Спина") }
                BodyZone("Кисти", "wrist_circle", Modifier.weight(1f)) { onNavigate("category/Кисти и руки") }
                BodyZone("Ноги", "ankle_circle", Modifier.weight(1f)) { onNavigate("category/Ноги") }
            }
        }

        item {
            SurfaceCard(Modifier.fillMaxWidth(), onClick = { onNavigate("progress") }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    ProgressRing(fraction, Modifier.size(90.dp)) { Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.titleLarge) }
                    Column { Text("Активность сегодня", style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(5.dp)); Text("$done из $total шагов по плану", color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(7.dp)); Text("Открыть прогресс  ›", color = Emerald, style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
        item { SectionHeading("План на сегодня", "Изменить") { onNavigate("goals") } }
        items(goals, key = { it.id }) { goal ->
            val current = count(goal, completions)
            SurfaceCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Mint), contentAlignment = Alignment.Center) { Icon(if (current >= goal.targetValue) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null, tint = Emerald) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(goal.title, style = MaterialTheme.typography.titleMedium); Text("$current / ${goal.targetValue}", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    if (current > 0) IconButton(onClick = { onUndoGoal(goal) }) { Icon(Icons.Outlined.RemoveCircleOutline, "Сбросить", tint = Muted) }
                    IconButton(onClick = { onGoal(goal, current) }, enabled = current < goal.targetValue) { Icon(Icons.Outlined.AddCircleOutline, "Отметить", tint = Emerald) }
                }
            }
        }
        item {
            val next = reminders.filter { it.enabled }.minByOrNull { it.hour * 60 + it.minute }
            SurfaceCard(Modifier.fillMaxWidth(), onClick = { onNavigate("reminders") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.NotificationsActive, null, tint = Emerald); Spacer(Modifier.width(12.dp))
                    Column { Text(if (next == null) "Настройте напоминания" else "Следующее напоминание", style = MaterialTheme.typography.titleMedium); Text(if (next == null) "Выберите удобное время для пауз" else "${next.title} · %02d:%02d".format(next.hour, next.minute), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        item {
            SurfaceCard(Modifier.fillMaxWidth(), onClick = { onNavigate("guide") }) {
                Image(painterResource(R.drawable.guide_desk), "Настройка комфортного рабочего места", Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Fit)
                Spacer(Modifier.height(12.dp))
                Text("Наглядный гид  ›", style = MaterialTheme.typography.titleLarge)
                Text("8 тем о теле, перерывах и комфорте за столом", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { SafetyNote() }
        item { SectionHeading("Исследуй и пробуй") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAccess("Программы", Icons.Outlined.AutoAwesomeMotion, Modifier.weight(1f)) { onNavigate("programs") }
                QuickAccess("Самомассаж", Icons.Outlined.Spa, Modifier.weight(1f)) { onNavigate("massage") }
                QuickAccess("Видеотека", Icons.Outlined.SmartDisplay, Modifier.weight(1f)) { onNavigate("videos") }
            }
        }
    }
}

@Composable private fun BodyZone(title: String, art: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface).clickable(onClick = onClick).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(exerciseArtwork(art)), title, Modifier.fillMaxWidth().height(66.dp), contentScale = ContentScale.Fit)
        Spacer(Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable private fun QuickAccess(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    SurfaceCard(modifier.height(112.dp), onClick) { Icon(icon, null, tint = Emerald); Spacer(Modifier.height(12.dp)); Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable fun ExercisesScreen(exercises: List<Exercise>, favorites: List<Favorite>, onOpen: (String) -> Unit, onFavorite: (String, String, Boolean) -> Unit, initialFilter: String = "Все") {
    var filter by remember(initialFilter) { mutableStateOf(initialFilter) }
    val filters = listOf("Все", "Короткие", "Для офиса", "Для спины", "Разминка", "Избранное", "Шея", "Плечи", "Спина", "Поясница", "Кисти и руки", "Ноги")
    val shown = exercises.filter { ex -> when (filter) { "Все" -> true; "Короткие" -> ex.duration <= 50; "Для офиса" -> ex.tags.contains("офис"); "Для спины" -> ex.tags.contains("спина"); "Разминка" -> ex.tags.contains("разминка"); "Избранное" -> favorites.any { it.itemId == ex.id && it.itemType == "exercise" }; else -> ex.category == filter } }
    Column {
        Column(Modifier.padding(20.dp)) { Text("Двигайся легко", color = Emerald, style = MaterialTheme.typography.labelLarge); Text("Упражнения", style = MaterialTheme.typography.headlineLarge); Spacer(Modifier.height(6.dp)); Text("Выбери комфортное движение для сегодняшней паузы", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { filters.forEach { Tag(it, filter == it) { filter = it } } }
        Spacer(Modifier.height(14.dp))
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (shown.isEmpty()) item { SurfaceCard(Modifier.fillMaxWidth()) { Text("Здесь пока нет упражнений", style = MaterialTheme.typography.titleMedium); Text("Добавьте упражнение в избранное сердцем на его странице.", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            items(shown, key = { it.id }) { ExerciseListItem(it) { onOpen(it.id) } }
        }
    }
}

@Composable fun ProgressScreen(goals: List<DailyGoal>, completions: List<GoalCompletion>, history: List<ActivityHistory>, onGoals: () -> Unit) {
    val today = LocalDate.now(); val zone = ZoneId.systemDefault(); val fraction = progress(goals, completions)
    val week = (6 downTo 0).map { days -> val day = today.minusDays(days.toLong()); day to history.count { Instant.ofEpochMilli(it.completedAt).atZone(zone).toLocalDate() == day } }
    val month = history.filter { Instant.ofEpochMilli(it.completedAt).atZone(zone).toLocalDate().month == today.month }.size
    val exercises = history.count { it.activityType == "exercise" && Instant.ofEpochMilli(it.completedAt).atZone(zone).toLocalDate() == today }
    val minutes = history.filter { Instant.ofEpochMilli(it.completedAt).atZone(zone).toLocalDate() == today }.sumOf { it.duration } / 60
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("Твои достижения", color = Emerald, style = MaterialTheme.typography.labelLarge); Text("Прогресс", style = MaterialTheme.typography.headlineLarge); Text("Каждое движение имеет значение", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { SurfaceCard(Modifier.fillMaxWidth()) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) { ProgressRing(fraction, Modifier.size(112.dp)) { Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.headlineMedium) }; Column { Text("Сегодняшний план", style = MaterialTheme.typography.titleLarge); Text("${goals.sumOf { count(it, completions) }} из ${goals.sumOf { it.targetValue }} шагов", color = MaterialTheme.colorScheme.onSurfaceVariant); TextButton(onClick = onGoals) { Text("Открыть цели") } } } } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { StatCard("${history.count { it.activityType == "goal" && Instant.ofEpochMilli(it.completedAt).atZone(zone).toLocalDate() == today }}", "перерывов", Modifier.weight(1f)); StatCard("$exercises", "упражнений", Modifier.weight(1f)); StatCard("$minutes", "минут", Modifier.weight(1f)) } }
        item { SectionHeading("Последние 7 дней") }
        item { SurfaceCard(Modifier.fillMaxWidth()) { val max = (week.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1); Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) { week.forEach { (day, value) -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) { Box(Modifier.width(25.dp).height((20 + 82 * value / max).dp).clip(RoundedCornerShape(8.dp)).background(if (value == 0) Mint else Emerald)); Spacer(Modifier.height(6.dp)); Text(day.format(DateTimeFormatter.ofPattern("EE", java.util.Locale("ru"))), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) } } } } }
        item { SurfaceCard(Modifier.fillMaxWidth()) { Text("За текущий месяц", style = MaterialTheme.typography.titleMedium); Text("$month записей активности", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        item { SectionHeading("История") }
        if (history.isEmpty()) item { SurfaceCard(Modifier.fillMaxWidth()) { Text("Начни с первой разминки", style = MaterialTheme.typography.titleMedium); Text("Здесь появятся выполненные упражнения и цели.", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        items(history.take(20), key = { it.id }) { event -> SurfaceCard(Modifier.fillMaxWidth()) { Row { Icon(Icons.Outlined.CheckCircle, null, tint = Emerald); Spacer(Modifier.width(12.dp)); Column { Text(when (event.activityType) { "exercise" -> "Упражнение"; "program" -> "Программа"; else -> "Цель дня" }, style = MaterialTheme.typography.titleMedium); Text("${event.activityId} · ${Instant.ofEpochMilli(event.completedAt).atZone(zone).format(DateTimeFormatter.ofPattern("dd.MM HH:mm"))}", color = MaterialTheme.colorScheme.onSurfaceVariant) } } } }
    }
}

@Composable private fun StatCard(value: String, label: String, modifier: Modifier) { SurfaceCard(modifier) { Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary); Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) } }

@Composable fun GoalsScreen(goals: List<DailyGoal>, completions: List<GoalCompletion>, onBack: () -> Unit, onTarget: (DailyGoal, Int) -> Unit, onComplete: (DailyGoal, Int) -> Unit, onUndo: (DailyGoal) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { BackHeader("Мои цели", onBack); Text("Настрой план под свой день", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(goals, key = { it.id }) { goal -> SurfaceCard(Modifier.fillMaxWidth()) { val current = count(goal, completions); Text(goal.title, style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(10.dp)); LinearProgressIndicator(progress = { current.toFloat() / goal.targetValue }, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)), color = Emerald, trackColor = Mint); Spacer(Modifier.height(8.dp)); Text("$current / ${goal.targetValue}", color = MaterialTheme.colorScheme.onSurfaceVariant); Row(verticalAlignment = Alignment.CenterVertically) { Text("Цель в день", Modifier.weight(1f)); IconButton(onClick = { onTarget(goal, goal.targetValue - 1) }) { Icon(Icons.Outlined.Remove, "Уменьшить") }; Text("${goal.targetValue}"); IconButton(onClick = { onTarget(goal, goal.targetValue + 1) }) { Icon(Icons.Outlined.Add, "Увеличить") } }; Row { OutlinedButton(onClick = { onUndo(goal) }, enabled = current > 0) { Text("Сбросить") }; Spacer(Modifier.width(8.dp)); Button(onClick = { onComplete(goal, current) }, enabled = current < goal.targetValue) { Text("Отметить") } } } }
    }
}

@Composable fun BackHeader(title: String, onBack: () -> Unit) { Row(verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, "Назад") }; Spacer(Modifier.width(4.dp)); Text(title, style = MaterialTheme.typography.headlineMedium) } }
