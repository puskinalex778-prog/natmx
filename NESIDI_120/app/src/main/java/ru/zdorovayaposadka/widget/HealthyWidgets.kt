package ru.zdorovayaposadka.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.flow.first
import ru.zdorovayaposadka.MainActivity
import ru.zdorovayaposadka.data.HealthyDatabase
import java.time.LocalDate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private data class WidgetData(val completed: Int, val total: Int, val tasks: List<Pair<String, Boolean>>) {
    val percent get() = if (total == 0) 0 else completed * 100 / total
}

private suspend fun load(context: Context): WidgetData {
    val dao = HealthyDatabase.get(context).dao()
    val goals = dao.goals(LocalDate.now().toString()).first()
    val completions = dao.completions().first()
    return WidgetData(goals.sumOf { goal -> completions.count { it.goalId == goal.id }.coerceAtMost(goal.targetValue) }, goals.sumOf { it.targetValue }, goals.map { it.title to (completions.count { c -> c.goalId == it.id } >= it.targetValue) })
}

private val white = TextStyle(color = ColorProvider(Color.White))
private val pale = TextStyle(color = ColorProvider(Color(0xFFDDF2E8)))

class ProgressWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val d = load(context)
        provideContent {
            Column(GlanceModifier.fillMaxSize().background(Color(0xFF075B46)).padding(14.dp).clickable(actionStartActivity(Intent(context, MainActivity::class.java))), verticalAlignment = Alignment.CenterVertically) {
                Text("Здоровая посадка", style = pale)
                Spacer(GlanceModifier.height(8.dp))
                Text("${d.percent}%", style = white)
                Text("${d.completed} / ${d.total} шагов", style = pale)
            }
        }
    }
}

class ActivityWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val d = load(context)
        provideContent {
            Column(GlanceModifier.fillMaxSize().background(Color(0xFF075B46)).padding(16.dp).clickable(actionStartActivity(Intent(context, MainActivity::class.java))), verticalAlignment = Alignment.CenterVertically) {
                Text("Активность сегодня", style = pale)
                Spacer(GlanceModifier.height(8.dp))
                Row { Text("${d.percent}%", style = white); Spacer(GlanceModifier.width(16.dp)); Text("${d.completed} из ${d.total} шагов", style = pale) }
            }
        }
    }
}

class PlanWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val d = load(context)
        provideContent {
            Column(GlanceModifier.fillMaxSize().background(Color(0xFF075B46)).padding(16.dp).clickable(actionStartActivity(Intent(context, MainActivity::class.java)))) {
                Text("План на сегодня · ${d.percent}%", style = white)
                Spacer(GlanceModifier.height(12.dp))
                d.tasks.forEach { (title, done) -> Text("${if (done) "✓" else "○"}  $title", style = pale); Spacer(GlanceModifier.height(7.dp)) }
            }
        }
    }
}

class ProgressWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = ProgressWidget() }
class ActivityWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = ActivityWidget() }
class PlanWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = PlanWidget() }

suspend fun refreshWidgets(context: Context) {
    SessionWidgetRenderer.updateAll(context)
    ProgressWidget().updateAll(context)
    ActivityWidget().updateAll(context)
    PlanWidget().updateAll(context)
}
