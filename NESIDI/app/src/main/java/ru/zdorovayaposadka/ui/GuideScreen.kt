package ru.zdorovayaposadka.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ru.zdorovayaposadka.R

private data class GuideTopic(val id: String, val art: Int, val title: String, val intro: String, val points: List<String>)
private val guideTopics = listOf(
    GuideTopic("desk", R.drawable.guide_desk, "Рабочее место без лишнего напряжения", "Настройте стол под себя, а не старайтесь весь день удерживать одну «идеальную» позу.", listOf("Поставьте экран перед собой; верхняя часть экрана обычно находится примерно на уровне глаз. Подберите расстояние так, чтобы не тянуться к тексту.", "Расположите клавиатуру и мышь достаточно близко, чтобы плечи оставались расслабленными.", "Используйте опору спинки и меняйте положение в течение дня. Комфорт важнее строгого угла в суставах.")),
    GuideTopic("break", R.drawable.guide_break, "Меняйте положение в течение дня", "Даже удобное положение полезно время от времени менять.", listOf("В подходящий момент встаньте, пройдитесь или ненадолго переключитесь на другую задачу.", "Если встать нельзя, мягко пошевелите стопами, расслабьте кисти и измените опору корпуса.", "Выберите удобные напоминания. Перерыв не должен превращаться в интенсивную тренировку.")),
    GuideTopic("neck", R.drawable.guide_neck, "Шея: движение без усилия", "Шея поддерживает голову и позволяет поворачивать и наклонять её.", listOf("Смотрите на экран без необходимости постоянно задирать или опускать голову.", "Поворачивайте голову плавно и только в комфортной амплитуде; не тяните её руками.", "При боли, головокружении, онемении или ухудшении самочувствия прекратите упражнение.")),
    GuideTopic("spine", R.drawable.spine_cartoon, "Отделы позвоночника", "Позвоночник — подвижная опора, состоящая из нескольких отделов.", listOf("Шейный отдел: обычно 7 позвонков, поддержка и движения головы.", "Грудной отдел: 12 позвонков (T1–T12), связанных с рёбрами.", "Поясничный отдел: обычно 5 позвонков; ниже расположены крестец и копчик.", "Цвета на иллюстрации условные. Не определяйте число и форму позвонков по сгенерированной картинке.")),
    GuideTopic("disc", R.drawable.spine_disc, "Что находится между позвонками", "Межпозвонковые диски помогают распределять нагрузку и участвуют в подвижности позвоночника.", listOf("Диск включает наружное фиброзное кольцо и более мягкую центральную часть.", "Здесь показан упрощённый фрагмент: два позвонка и один диск, не снимок и не диагностическая модель.", "По боли или такой картинке нельзя определить состояние диска. При сохраняющихся симптомах нужна консультация специалиста.")),
    GuideTopic("breathing", R.drawable.guide_breathing, "Спокойное дыхание во время паузы", "Несколько спокойных дыхательных циклов могут помочь переключить внимание на ощущения.", listOf("Сядьте удобно и расслабьте плечи. Можно легко положить ладони на боковые поверхности нижних рёбер.", "Дышите в привычном ритме, без форсированных глубоких вдохов и без задержек дыхания.", "Если появляется головокружение или дискомфорт, прекратите практику. При выраженной одышке нужна медицинская помощь.")),
    GuideTopic("wrists", R.drawable.guide_wrists, "Кисти и клавиатура", "Подберите положение рук, при котором не нужно постоянно перегибать запястья или тянуться к мыши.", listOf("Держите клавиатуру рядом, расслабьте плечи и избегайте сильного давления краем стола на запястья.", "Во время короткой паузы уберите руки с клавиатуры, расслабьте пальцы и плавно раскройте ладони.", "Не выполняйте круги и растяжки через боль. При стойком онемении или слабости обратитесь к врачу.")),
    GuideTopic("feet", R.drawable.guide_feet, "Опора для стоп", "Устойчивая опора помогает подобрать комфортное положение сидя.", listOf("Поставьте стопы на пол. Если высота стула не позволяет, можно использовать устойчивую подставку.", "Не прижимайте край сиденья к подколенной области; подберите глубину посадки по ощущениям.", "Время от времени меняйте положение ног. Если это удобно и безопасно, ненадолго встаньте и пройдитесь."))
)

@Composable fun GuideScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            BackHeader("Наглядный гид", onBack)
            Text("Понятно о движении и комфорте", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text("Восемь коротких тем с иллюстрациями и практическими подсказками. Это общая информация, а не индивидуальное назначение.", color = secondary)
        }
        item {
            SurfaceCard(Modifier.fillMaxWidth()) {
                Text("Как пользоваться", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("Подбирайте удобные варианты под себя. Иллюстрации созданы с помощью ИИ и упрощены; медицинская верификация изображений не проводилась. Текст важнее деталей на картинке.", color = secondary)
            }
        }
        items(guideTopics, key = { it.id }) { topic ->
            SurfaceCard(Modifier.fillMaxWidth()) {
                Image(painterResource(topic.art), "Иллюстрация: ${topic.title}", Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFF4EFE5)), contentScale = ContentScale.Fit)
                Spacer(Modifier.height(16.dp))
                Text(topic.title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(topic.intro)
                topic.points.forEachIndexed { index, point ->
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${index + 1}.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                        Text(point, modifier = Modifier.weight(1f), color = secondary)
                    }
                }
            }
        }
        item {
            SurfaceCard(Modifier.fillMaxWidth()) {
                Text("Когда остановиться", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                Text("Прекратите занятие при боли, головокружении, онемении или заметном ухудшении самочувствия. При травмах, заболеваниях позвоночника или остеопорозе согласуйте нагрузку с врачом.")
                Spacer(Modifier.height(8.dp))
                Text("Внезапная слабость, нарушение контроля мочеиспускания или дефекации, онемение в промежности, боль в груди или выраженная одышка требуют срочной медицинской оценки.", color = secondary)
            }
        }
        item {
            SurfaceCard(Modifier.fillMaxWidth()) {
                Text("Источники и дальнейшее чтение", style = MaterialTheme.typography.titleMedium)
                Text("Практические ориентиры рабочего места: WorkSafe New Zealand и HSE Ireland. Справочная анатомия: OpenStax. Это ссылки на материалы, а не подтверждение проверки ими нашего приложения.", color = secondary)
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.worksafe.govt.nz/topic-and-industry/working-from-home/setting-up-a-healthy-workstation-when-working-from-home"))) }) { Text("WorkSafe: рабочее место") }
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://healthservice.hse.ie/staff/procedures-guidelines/working-from-home/setting-up-your-workspace"))) }) { Text("HSE: настройка рабочего места") }
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://openstax.org/books/anatomy-and-physiology/pages/7-4-the-thoracic-cage"))) }) { Text("OpenStax: грудная клетка") }
            }
        }
    }
}
