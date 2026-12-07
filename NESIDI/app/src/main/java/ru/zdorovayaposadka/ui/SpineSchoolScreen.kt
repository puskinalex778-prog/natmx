package ru.zdorovayaposadka.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ru.zdorovayaposadka.R
import kotlin.math.sin
import kotlin.math.PI

private data class SpineLesson(val id: String, val title: String, val art: Int, val intro: String, val points: List<String>)
private val spineLessons = listOf(
    SpineLesson("regions", "Позвоночник — подвижная опора", R.drawable.spine_cartoon, "Это не жёсткая палка, а система позвонков, дисков, суставов, связок и мышц.", listOf("Шейный отдел: обычно 7 позвонков; поддерживает голову и участвует в её движении.", "Грудной отдел: 12 позвонков, связанных с рёбрами. Поясничный: обычно 5 позвонков, участвующих в движениях корпуса.", "Ниже находятся крестец и копчик. Естественные изгибы нормальны: не нужно весь день удерживать спину совершенно прямой.", "Цвета условные; не считай позвонки по мультяшной картинке.")),
    SpineLesson("disc", "Диск — не «деталь, которая выскакивает»", R.drawable.spine_disc, "Межпозвонковые диски помогают распределять нагрузку и участвуют в подвижности.", listOf("Снаружи — фиброзное кольцо, внутри — более мягкая центральная часть. Схема сильно упрощена.", "Обычные движения не означают, что диск «стирается». Нагрузку и её переносимость оценивают индивидуально.", "Массаж и упражнения не «вправляют» диск на место. Не пытайся делать это самостоятельно.")),
    SpineLesson("bulge", "Протрузия и грыжа: что важно знать", R.drawable.spine_bulge, "При изменении формы диска часть его ткани может выпячиваться. Но находка на снимке не всегда объясняет боль.", listOf("Некоторые изменения дисков бывают без симптомов. Иногда при раздражении нерва появляются отдающая боль, онемение или слабость.", "По картинке в приложении нельзя понять, есть ли у тебя грыжа и какое лечение нужно. Решение принимают по жалобам и осмотру, иногда с обследованием.", "При новых или усиливающихся симптомах обратись к специалисту. Не выполняй универсальные «комплексы от грыжи» через боль.")),
    SpineLesson("muscles", "Мышцы помогают двигаться", R.drawable.spine_muscles, "Мышцы спины и корпуса работают вместе, поддерживая движения и положение тела.", listOf("Усталость и напряжение не доказывают, что позвоночник повреждён или «сместился».", "Полезно чередовать удобные положения и посильную активность. Не нужно постоянно сильно напрягать живот и сводить лопатки.", "Интенсивность выбирают постепенно; при заболевании или сохраняющихся симптомах — вместе со специалистом.")),
    SpineLesson("pain", "Боль не равна степени повреждения", R.drawable.spine_muscles, "Причин боли в спине много, и нередко одну точную причину выделить невозможно.", listOf("На ощущения могут влиять нагрузка, длительное неподвижное положение, сон и стресс. Это не значит, что боль выдумана.", "Если движение усиливает симптомы, остановись. При сохраняющейся боли, ночных симптомах или ограничении обычных дел обратись к врачу.", "Сильная быстро нарастающая боль, лихорадка или выраженное недомогание требуют срочной оценки.")),
    SpineLesson("bone", "Остеопороз — вопрос прочности костей", R.drawable.spine_bone, "При остеопорозе кости становятся более хрупкими, а риск переломов возрастает.", listOf("Часто явных симптомов нет до перелома. Определить плотность костей по внешности или по этой схеме нельзя.", "Врач оценивает риск и при необходимости назначает обследования. После небольшой травмы новая боль в спине требует внимания.", "При остеопорозе, переломах позвонков или высоком риске перелома не начинай общий комплекс приложения без индивидуального подбора нагрузки.")),
    SpineLesson("posture", "Не одна идеальная поза, а разнообразие", R.drawable.alina_seated, "Комфортная опора и смена положения обычно практичнее постоянного контроля «идеальной осанки».", listOf("Поставь экран так, чтобы не тянуться к нему, а клавиатуру — достаточно близко. Дай стопам устойчивую опору.", "В подходящий момент встань и пройдись. Если встать нельзя, осторожно измени положение рук, ног и корпуса.", "Таймер — подсказка для привычки, а не медицинская норма перерывов для всех.")),
    SpineLesson("help", "Когда нужна срочная помощь", R.drawable.spine_cartoon, "Не продолжай упражнения при тревожных новых симптомах.", listOf("Боль в спине вместе с новым нарушением мочеиспускания или контроля кишечника, онемением промежности либо слабостью/онемением обеих ног требует немедленной медицинской помощи.", "После серьёзной травмы, при боли в груди или сильной боли после падения также нужна неотложная оценка.", "В России для экстренной помощи можно позвонить 112 или 103. В другой стране используй местный номер. Не садись за руль при выраженных симптомах.", "Список не исчерпывающий. Если состояние резко ухудшается, не жди напоминания или окончания тренировки."))
)

@OptIn(ExperimentalLayoutApi::class)
@Composable fun SpineSchoolScreen(onBack: (() -> Unit)? = null, onExercises: () -> Unit, onDetailed: () -> Unit) {
    var chosen by rememberSaveable { mutableStateOf("regions") }
    val lesson = spineLessons.first { it.id == chosen }
    val context = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            if (onBack != null) BackHeader("Позвоночник с Алиной", onBack) else Text("Позвоночник с Алиной", style = MaterialTheme.typography.headlineMedium)
            Text("Простая анатомия и понятные ответы", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            spineLessons.forEach { topic -> FilterChip(selected = chosen == topic.id, onClick = { chosen = topic.id }, label = { Text(when(topic.id) { "regions" -> "Отделы"; "disc" -> "Диски"; "bulge" -> "Грыжа"; "muscles" -> "Мышцы"; "pain" -> "Боль"; "bone" -> "Кости"; "posture" -> "Осанка"; else -> "Срочная помощь" }) }) }
        } }
        item(key = lesson.id) { SurfaceCard(Modifier.fillMaxWidth()) {
            Image(painterResource(lesson.art), "Условная учебная схема: ${lesson.title}", Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(16.dp)).background(Color.White), contentScale = ContentScale.Fit)
            Spacer(Modifier.height(12.dp)); Text(lesson.title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp)); Text(lesson.intro)
            lesson.points.forEach { point -> Spacer(Modifier.height(10.dp)); Text("• $point", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(Modifier.height(12.dp)); Text("Мультяшная ИИ-схема. Не диагностическое изображение; медицинская проверка иллюстраций не проводилась.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } }
        item { SpineMobilityDemo() }
        item { SurfaceCard(Modifier.fillMaxWidth()) {
            Text("Алина напоминает", style = MaterialTheme.typography.titleLarge)
            Text("Не повторяй движение позвоночника как самостоятельное упражнение: анимация ниже — лишь условное объяснение подвижности. Для занятий используй раздел упражнений и рекомендации специалиста.")
            TextButton(onClick = onExercises) { Text("Перейти к упражнениям") }
            TextButton(onClick = onDetailed) { Text("Открыть подробный атлас") }
        } }
        item { SafetyNote() }
        item { SurfaceCard(Modifier.fillMaxWidth()) {
            Text("Почитать первоисточники", style = MaterialTheme.typography.titleLarge)
            listOf("NHS · боль в спине" to "https://www.nhs.uk/conditions/back-pain/", "NHS · грыжа диска" to "https://www.nhs.uk/conditions/slipped-disc/", "NHS · остеопороз" to "https://www.nhs.uk/conditions/osteoporosis/").forEach { (name,url) ->
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }) { Text(name) }
            }
            Text("Адаптированное краткое изложение, не дословный перевод. Проверено по страницам NHS 7 декабря 2026. Ссылки требуют интернета.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } }
    }
}

@Composable private fun SpineMobilityDemo() {
    val phase = loopPhase(true, 9f)
    SurfaceCard(Modifier.fillMaxWidth()) {
        Text("Как складывается подвижность", style = MaterialTheme.typography.titleLarge)
        Text("Небольшие относительные движения многих сегментов. Схема условная, не модель конкретного человека.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)) {
            val unit = size.height / 7f
            val bend = sin(phase*2f*PI.toFloat())
            for (i in 0..4) {
                val y = unit*(i+1)
                val x = size.width/2 + bend*(i-2)*(i-2)*2f
                rotate(bend*(i-2)*2f, Offset(x,y)) {
                    drawRoundRect(Color(0xFFD6EEE7),Offset(x-unit*.8f,y+unit*.28f),Size(unit*1.6f,unit*.18f),CornerRadius(unit*.1f))
                    drawRoundRect(Color(0xFFF5DDB7),Offset(x-unit*.9f,y-unit*.24f),Size(unit*1.8f,unit*.48f),CornerRadius(unit*.12f))
                }
            }
        }
        Text("Автоматическая петля · остановится в фоне и при отключении анимаций", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}
