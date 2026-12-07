package ru.zdorovayaposadka.ui

import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ru.zdorovayaposadka.data.Preferences
import ru.zdorovayaposadka.data.Reminder

@Composable fun ProfileScreen(prefs: Preferences, onNavigate: (String) -> Unit, setName: (String) -> Unit, setTheme: (String) -> Unit, setReduceMotion: (Boolean) -> Unit) {
    var name by remember(prefs.name) { mutableStateOf(prefs.name) }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { Text("Твоё пространство", color = Emerald, style = MaterialTheme.typography.labelLarge); Text("Профиль", style = MaterialTheme.typography.headlineLarge); Text("Настройки для твоего ритма", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { SurfaceCard(Modifier.fillMaxWidth()) { Text("Как к тебе обращаться?", style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(8.dp)); OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Имя") }, singleLine = true, modifier = Modifier.fillMaxWidth()); Spacer(Modifier.height(8.dp)); TextButton(onClick = { setName(name) }, enabled = name != prefs.name) { Text("Сохранить имя") } } }
        item { ProfileRow("Знакомство с Алиной и обучение", Icons.Outlined.School) { onNavigate("onboarding") } }
        item { ProfileRow("Позвоночник простыми словами", Icons.Outlined.MenuBook) { onNavigate("spine-school") } }
        item { SectionHeading("Мои настройки") }
        item { ProfileRow("Мои цели", Icons.Outlined.Flag) { onNavigate("goals") } }
        item { ProfileRow("Рабочий ритм и виджеты", Icons.Outlined.Schedule) { onNavigate("session") } }
        item { ProfileRow("Напоминания", Icons.Outlined.Notifications) { onNavigate("reminders") } }
        item { SurfaceCard(Modifier.fillMaxWidth()) { Text("Тема оформления", style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(12.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Tag("Система", prefs.theme == "system") { setTheme("system") }; Tag("Светлая", prefs.theme == "light") { setTheme("light") }; Tag("Тёмная", prefs.theme == "dark") { setTheme("dark") } } } }
        item { SurfaceCard(Modifier.fillMaxWidth()) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Меньше анимаций", style = MaterialTheme.typography.titleMedium); Text("Для более спокойного интерфейса", color = MaterialTheme.colorScheme.onSurfaceVariant) }; Switch(checked = prefs.reduceMotion, onCheckedChange = setReduceMotion) } } }
        item { SectionHeading("Ещё больше движения") }
        item { ProfileRow("Наглядный гид", Icons.Outlined.MenuBook) { onNavigate("guide") } }
        item { ProfileRow("Программы", Icons.Outlined.AutoAwesomeMotion) { onNavigate("programs") } }
        item { ProfileRow("Самомассаж", Icons.Outlined.Spa) { onNavigate("massage") } }
        item { ProfileRow("Видеотека", Icons.Outlined.SmartDisplay) { onNavigate("videos") } }
        item { ProfileRow("О приложении и приватность", Icons.Outlined.Info) { onNavigate("privacy") } }
    }
}

@Composable private fun ProfileRow(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) { SurfaceCard(Modifier.fillMaxWidth(), onClick) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Emerald); Spacer(Modifier.width(14.dp)); Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium); Text("›", color = Emerald, style = MaterialTheme.typography.titleLarge) } } }

private data class Massage(val part: String, val title: String, val time: String, val steps: String, val safety: String)
private val massages = listOf(
    Massage("Шея", "Лёгкое поглаживание боковой поверхности", "2 минуты", "Сядьте удобно. Подушечками пальцев мягко поглаживайте мышцы сбоку шеи сверху вниз. Не давите на переднюю поверхность шеи и позвоночник. Повторите с другой стороны.", "Не выполняйте при травме, воспалении, необычной боли или головокружении."),
    Massage("Плечи", "Мягкое разминание надплечий", "2–3 минуты", "Ладонью мягко погладьте область между шеей и плечом. Можно сделать несколько лёгких круговых движений без сильного давления.", "Избегайте области повреждений кожи и болезненных участков."),
    Massage("Спина", "Поглаживание верхней части спины", "2 минуты", "Положите ладонь на доступную часть верхней спины и мягко проведите по мышцам. Не нажимайте на позвонки.", "При выраженной боли или онемении обратитесь к врачу."),
    Massage("Поясница", "Тёплые ладони на пояснице", "1–2 минуты", "Положите ладони по бокам от позвоночника на поясницу. Мягко поглаживайте область без интенсивного давления.", "Не используйте при острой боли, травме, воспалении или высокой температуре."),
    Massage("Кисти", "Мягкое поглаживание ладоней", "2 минуты", "Погладьте одну ладонь большим пальцем другой руки, затем мягко разотрите пальцы от основания к кончикам. Повторите с другой рукой.", "Не выполняйте при свежей травме, отёке или воспалении.")
)

@Composable fun MassageScreen(onBack: () -> Unit) {
    var chosen by remember { mutableStateOf<Massage?>(null) }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { BackHeader("Самомассаж", onBack); Text("Нежные приёмы для короткой паузы", color = MaterialTheme.colorScheme.onSurfaceVariant); SurfaceCard(Modifier.fillMaxWidth()) { Text("Без сильного давления", style = MaterialTheme.typography.titleMedium, color = Emerald); Text("Прекратите при боли или дискомфорте. Избегайте давления на позвоночник и переднюю поверхность шеи.", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        items(massages) { item -> SurfaceCard(Modifier.fillMaxWidth(), onClick = { chosen = if (chosen == item) null else item }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(50.dp).background(Mint, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Spa, null, tint = Emerald) }; Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(item.part, color = Emerald, style = MaterialTheme.typography.labelLarge); Text(item.title, style = MaterialTheme.typography.titleMedium); Text(item.time, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Icon(if (chosen == item) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null) }; if (chosen == item) { Spacer(Modifier.height(12.dp)); HorizontalDivider(); Spacer(Modifier.height(12.dp)); Text("Как выполнять", style = MaterialTheme.typography.titleMedium); Text(item.steps); Spacer(Modifier.height(8.dp)); Text("Когда не делать", style = MaterialTheme.typography.titleMedium, color = Coral); Text(item.safety, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
    }
}

private data class Video(val title: String, val category: String, val description: String, val id: String, val art: androidx.compose.ui.graphics.vector.ImageVector)
private val videos = listOf(
    Video("Плавный поворот головы", "Шея", "NHS inform · демонстрация мягкого движения", "eme0i13WgTk", Icons.Outlined.Face),
    Video("Наклон головы вперёд", "Шея", "NHS inform · краткая демонстрация", "U8MQ_NHhd38", Icons.Outlined.SelfImprovement),
    Video("Движение плеча", "Плечи", "NHS inform · демонстрация движения", "MtBLFOQnazg", Icons.Outlined.AccessibilityNew)
)

@Composable fun VideosScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { BackHeader("Видеотека", onBack); Text("Проверенные ролики NHS inform открываются в YouTube или браузере. Для просмотра нужен интернет.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(videos) { video -> SurfaceCard(Modifier.fillMaxWidth(), onClick = { val uri = Uri.parse("https://www.youtube.com/watch?v=${video.id}"); try { context.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.youtube")) } catch (_: ActivityNotFoundException) { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) } }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(84.dp).clip(RoundedCornerShape(16.dp))) { Image(painterResource(exerciseArtwork(if (video.category == "Плечи") "shoulder_roll" else "neck_turn")), "Иллюстрация раздела: ${video.category}; не кадр из видео", Modifier.fillMaxSize(), contentScale = ContentScale.Fit); Icon(Icons.Outlined.PlayCircle, null, tint = Pine, modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp)) }; Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(video.category, color = Emerald, style = MaterialTheme.typography.labelLarge); Text(video.title, style = MaterialTheme.typography.titleMedium); Text(video.description, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Icon(Icons.Outlined.OpenInNew, null, tint = Emerald) } } }
    }
}

@Composable fun RemindersScreen(reminders: List<Reminder>, quietMode: Boolean, onBack: () -> Unit, onSave: (Reminder) -> Unit, onDelete: (Reminder) -> Unit, onQuiet: (Boolean) -> Unit, requestPermission: () -> Unit) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var adding by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { BackHeader("Напоминания", onBack); Text("Настрой удобные часы для перерывов", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { SurfaceCard(Modifier.fillMaxWidth()) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Тихий режим", style = MaterialTheme.typography.titleMedium); Text("Временно отключить все уведомления", color = MaterialTheme.colorScheme.onSurfaceVariant) }; Switch(quietMode, onQuiet) } } }
        items(reminders, key = { it.id }) { item -> SurfaceCard(Modifier.fillMaxWidth()) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Outlined.Alarm, null, tint = Emerald); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f).clickable { editing = item }) { Text(item.title, style = MaterialTheme.typography.titleMedium); Text("%02d:%02d · %s".format(item.hour, item.minute, if (item.repeatDays == "1,2,3,4,5,6,7") "Каждый день" else "Выбранные дни"), color = MaterialTheme.colorScheme.onSurfaceVariant) }; Switch(item.enabled, { enabled -> onSave(item.copy(enabled = enabled)); if (enabled) requestPermission() }) }; Row { TextButton(onClick = { editing = item }) { Text("Изменить") }; TextButton(onClick = { onDelete(item) }) { Text("Удалить", color = Coral) } } } }
        item { PrimaryButton("Добавить напоминание", Modifier.fillMaxWidth()) { adding = true } }
        item { Text("Уведомления WorkManager могут приходить с небольшой задержкой из-за режима энергосбережения Android.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
    }
    if (editing != null || adding) {
        val original = editing ?: Reminder(title = "Пора подвигаться", type = "break", hour = 11, minute = 0, repeatDays = "1,2,3,4,5,6,7", enabled = true)
        var title by remember(original.id, adding) { mutableStateOf(original.title) }
        var hour by remember(original.id, adding) { mutableIntStateOf(original.hour) }
        var minute by remember(original.id, adding) { mutableIntStateOf(original.minute) }
        var days by remember(original.id, adding) { mutableStateOf(original.repeatDays.split(",").mapNotNull { it.toIntOrNull() }.toSet()) }
        AlertDialog(onDismissRequest = { editing = null; adding = false }, title = { Text(if (adding) "Новое напоминание" else "Изменить напоминание") }, text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { OutlinedTextField(title, { title = it }, label = { Text("Название") }, singleLine = true); OutlinedButton(onClick = { TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show() }) { Text("Время  %02d:%02d".format(hour, minute)) }; Text("Повторять по дням", style = MaterialTheme.typography.titleMedium); Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEachIndexed { i, label -> Box(Modifier.size(35.dp).background(if (i + 1 in days) Emerald else Mint, RoundedCornerShape(10.dp)).clickable { days = if (i + 1 in days) days - (i + 1) else days + (i + 1) }, contentAlignment = Alignment.Center) { Text(label, color = if (i + 1 in days) Color.White else Pine, style = MaterialTheme.typography.bodyMedium) } } } } }, confirmButton = { TextButton(onClick = { onSave(original.copy(title = title.trim(), hour = hour, minute = minute, repeatDays = days.sorted().joinToString(","), enabled = true)); requestPermission(); editing = null; adding = false }, enabled = title.isNotBlank() && days.isNotEmpty()) { Text("Сохранить") } }, dismissButton = { TextButton(onClick = { editing = null; adding = false }) { Text("Отмена") } })
    }
}

@Composable fun LegalScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BackHeader("О приложении", onBack)
        SurfaceCard(Modifier.fillMaxWidth()) { Text("Здоровая посадка", style = MaterialTheme.typography.titleLarge); Text("Версия 1.1.0 · личный помощник для перерывов и движения", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        SurfaceCard(Modifier.fillMaxWidth()) { Text("Медицинское предупреждение", style = MaterialTheme.typography.titleMedium, color = Coral); Text("Материалы носят информационный и профилактический характер. Приложение не является медицинским изделием, не ставит диагноз и не заменяет врача. При боли, головокружении или ухудшении состояния прекратите занятие. При заболеваниях, травмах и остеопорозе согласуйте нагрузку со специалистом.") }
        SurfaceCard(Modifier.fillMaxWidth()) { Text("Приватность", style = MaterialTheme.typography.titleMedium); Text("Имя, цели, история активности и настройки хранятся только на устройстве. Регистрация и серверная передача данных отсутствуют. Внешние ссылки на видео, источники и лицензии открываются только после нажатия. К просмотру видео применяется политика YouTube.") }
        SurfaceCard(Modifier.fillMaxWidth()) {
            Text("Изображения и источники", style = MaterialTheme.typography.titleMedium)
            Text("Иллюстрации упражнений, обзор мышц и грудной области созданы с помощью ИИ. Это упрощённые изображения, не медицинский атлас; они могут содержать неточности. Медицинская верификация не проводилась.")
            Spacer(Modifier.height(8.dp))
            Text("Справочные схемы: OpenStax / OpenStax College. Мышцы спереди и сзади — CC BY 4.0; мышцы спины — CC BY 3.0. Исходные схемы доступны в атласе. Полные ссылки и сведения об изменениях — в ATTRIBUTION.md проекта.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://creativecommons.org/licenses/by/4.0/"))) }) { Text("Лицензия CC BY 4.0") }
            TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://creativecommons.org/licenses/by/3.0/"))) }) { Text("Лицензия CC BY 3.0") }
            TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://commons.wikimedia.org/wiki/File:Muscles;_anterior_view;_unlabeled.png"))) }) { Text("OpenStax: мышцы спереди") }
            TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://commons.wikimedia.org/wiki/File:Muscles;_posterior_view;_unlabeled.png"))) }) { Text("OpenStax: мышцы сзади") }
            TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://commons.wikimedia.org/wiki/File:1117_Muscles_of_the_Back.png"))) }) { Text("OpenStax: мышцы спины") }
        }
        SurfaceCard(Modifier.fillMaxWidth()) { Text("Разрешения", style = MaterialTheme.typography.titleMedium); Text("Уведомления используются только для выбранных вами напоминаний. Доступ к интернету для основных функций не нужен.") }
    }
}
