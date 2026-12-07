package ru.zdorovayaposadka.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ru.zdorovayaposadka.R

private data class WelcomeStep(val title: String, val text: String, val tip: String, val art: Int, val tab: Int)
private val welcomeSteps = listOf(
    WelcomeStep("Привет! Я Алина", "Я — вымышленный взрослый персонаж, твой виртуальный проводник по приложению. Помогу разобраться с перерывами, упражнениями и устройством спины.", "Мне 26 лет. Я не врач и не заменяю персонального инструктора или специалиста ЛФК.", R.drawable.alina_hello, 0),
    WelcomeStep("Главная — твой рабочий ритм", "Перед работой нажми «Я сажусь работать». Начнётся отсчёт до паузы. Когда придёт напоминание, можно начать перерыв или отложить его на 5 минут.", "После перерыва нажми «Я снова работаю». Приложение не определяет сидение автоматически.", R.drawable.alina_seated, 0),
    WelcomeStep("Движение — короткие упражнения", "Выбери область тела, открой упражнение, прочитай шаги и предупреждения. В части упражнений Алина автоматически и плавно повторяет движение по кругу. В программах упражнения и короткие паузы сменяются сами.", "Сначала посмотри движение. Затем начинай тренировку, если она тебе подходит. При боли или головокружении остановись.", R.drawable.alina_neck_tilt, 1),
    WelcomeStep("Атлас — понятно о позвоночнике", "Начни с простых мультяшных схем: отделы, диски, мышцы и частые вопросы о боли. Нажимай на темы и читай пояснения. Внутри есть условная анимация подвижности.", "Это учебные схемы, а не снимки твоего позвоночника. По ним нельзя определить диагноз.", R.drawable.spine_cartoon, 2),
    WelcomeStep("Прогресс — замечай маленькие шаги", "В разделе прогресса видны выполненные упражнения, цели и история. Завершённые программы сохраняются после окончания; просто просмотр анимации не засчитывает тренировку.", "Здесь нет медицинских оценок и обещаний результата. Сравнивай свой ритм, а не боль или диагнозы.", R.drawable.alina_hands, 3),
    WelcomeStep("Виджеты — рядом с тобой", "В профиле открой «Рабочий ритм и виджеты» и добавь часы, напоминание или компактный таймер. Все экземпляры управляют одной сессией.", "Разреши уведомления при первом старте сессии. Android может задерживать их при энергосбережении.", R.drawable.alina_standing, 4),
    WelcomeStep("Начнём с заботы, не с лечения", "Приложение носит информационный и профилактический характер, не является медицинским изделием, не ставит диагнозы и не заменяет консультацию врача. При заболеваниях согласуй упражнения со специалистом.", "Можешь повторить это знакомство в профиле. При тревожных симптомах открой раздел срочной помощи в атласе и не продолжай упражнения.", R.drawable.alina_hello, 4)
)

/** First-run gate appears before the normal graph; completion is persisted in DataStore. */
@Composable fun AlinaOnboardingScreen(onFinish: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val page = welcomeSteps[step]
    var accepted by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(step) { scroll.scrollTo(0) }
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(scroll).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Знакомство с Алиной", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("${step + 1} / ${welcomeSteps.size}", color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(progress = { (step + 1f) / welcomeSteps.size }, modifier = Modifier.fillMaxWidth())
            Image(painterResource(page.art), page.title, Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(24.dp)).background(Color.White), contentScale = ContentScale.Fit)
            Text(page.title, style = MaterialTheme.typography.headlineMedium)
            Text(page.text, style = MaterialTheme.typography.bodyLarge)
            SurfaceCard(Modifier.fillMaxWidth()) { Text(page.tip, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text("Нижнее меню · нажми на название", style = MaterialTheme.typography.labelLarge)
            // The teaching navigation is functional: each destination opens its explanation.
            val tabs = listOf("Главная", "Движение", "Атлас", "Прогресс", "Профиль")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                tabs.forEachIndexed { index, name ->
                    OutlinedButton(onClick = { step = when (index) { 0 -> 1; 1 -> 2; 2 -> 3; 3 -> 4; else -> 5 } }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (page.tab == index) "● $name" else name)
                    }
                }
            }
            if (step == welcomeSteps.lastIndex) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = accepted, onCheckedChange = { accepted = it })
                    Text("Понимаю ограничения и ознакомился с предупреждением", Modifier.weight(1f))
                }
            }
            PrimaryButton(if (step == welcomeSteps.lastIndex) "Открыть приложение" else "Далее", Modifier.fillMaxWidth(), enabled = step < welcomeSteps.lastIndex || accepted) {
                if (step < welcomeSteps.lastIndex) step++ else onFinish()
            }
            if (step > 0) TextButton(onClick = { step-- }) { Text("Назад") }
            if (step in 1 until welcomeSteps.lastIndex) TextButton(onClick = { step = welcomeSteps.lastIndex }) { Text("К предупреждению") }
        }
    }
}
