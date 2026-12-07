package ru.zdorovayaposadka.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import ru.zdorovayaposadka.R
import ru.zdorovayaposadka.session.SessionController
import ru.zdorovayaposadka.session.SessionState

/** TextClock/Chronometer tick in the launcher, without minute-by-minute app wakeups. */
object SessionWidgetRenderer {
    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        listOf(WorkClockWidget::class.java, WorkReminderWidget::class.java, WorkCompactWidget::class.java).forEach { type ->
            val ids = manager.getAppWidgetIds(ComponentName(context, type))
            ids.forEach { id -> render(context, manager, id, type == WorkClockWidget::class.java, type == WorkCompactWidget::class.java) }
        }
    }
    private fun render(context: Context, manager: AppWidgetManager, id: Int, clock: Boolean, compact: Boolean) {
        val s = SessionController.read(context)
        val timed = s.timed && SessionController.remaining(context, s) > 0
        // At each refresh normalize overdue presentation; alarm delivery can be delayed by Android.
        val phase = if (s.timed && !timed) { if (s.phase == SessionState.WORK) SessionState.DUE else SessionState.READY } else s.phase
        val v = RemoteViews(context.packageName, if (compact) R.layout.widget_work_compact else R.layout.widget_work)
        if (!compact) v.setViewVisibility(R.id.widget_clock, if (clock) View.VISIBLE else View.GONE)
        v.setTextViewText(R.id.widget_title, when (phase) {
            SessionState.WORK -> "До перерыва"; SessionState.DUE -> "Пора подвигаться"
            SessionState.REST -> "Время для себя"; SessionState.READY -> "Продолжим работу?"; else -> "Здоровая посадка"
        })
        v.setViewVisibility(R.id.widget_countdown, if (timed) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.widget_hint, if (timed && compact) View.GONE else View.VISIBLE)
        if (timed) {
            v.setChronometer(R.id.widget_countdown, SystemClock.elapsedRealtime() + SessionController.remaining(context, s), null, true)
            v.setChronometerCountDown(R.id.widget_countdown, true)
        } else v.setChronometer(R.id.widget_countdown, SystemClock.elapsedRealtime(), null, false)
        v.setTextViewText(R.id.widget_hint, if (!androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) "Разрешите уведомления в приложении" else when (phase) {
            SessionState.WORK -> "Затем — ${s.breakMinutes} мин движения"; SessionState.DUE -> "Встаньте, пройдитесь и разомнитесь"
            SessionState.REST -> "Двигайтесь в комфортном темпе"; SessionState.READY -> "Новый отсчёт — по нажатию"
            else -> "Перерыв через ${s.workMinutes} мин после старта"
        })
        val action = when (phase) {
            SessionState.WORK, SessionState.DUE -> SessionState.TAKE_BREAK
            SessionState.REST, SessionState.READY -> SessionState.RESUME
            else -> SessionState.START
        }
        v.setTextViewText(R.id.widget_primary, when (phase) {
            SessionState.WORK, SessionState.DUE -> "Начать перерыв"
            SessionState.REST, SessionState.READY -> "Я снова работаю"; else -> "Я сажусь работать"
        })
        v.setOnClickPendingIntent(R.id.widget_primary, SessionController.actionIntent(context, action))
        v.setOnClickPendingIntent(R.id.widget_title, SessionController.openIntent(context))
        if (!compact) {
            v.setViewVisibility(R.id.widget_secondary, if (phase == SessionState.IDLE) View.GONE else View.VISIBLE)
            v.setTextViewText(R.id.widget_secondary, if (phase == SessionState.DUE) "+5 минут" else "Завершить")
            v.setOnClickPendingIntent(R.id.widget_secondary, SessionController.actionIntent(context, if (phase == SessionState.DUE) SessionState.SNOOZE else SessionState.STOP))
            v.setOnClickPendingIntent(R.id.widget_exercises, SessionController.openIntent(context, "exercises"))
        }
        manager.updateAppWidget(id, v)
    }
}
open class SessionWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) { SessionController.reconcile(context) }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: android.os.Bundle) { SessionWidgetRenderer.updateAll(context) }
}
class WorkClockWidget : SessionWidgetProvider()
class WorkReminderWidget : SessionWidgetProvider()
class WorkCompactWidget : SessionWidgetProvider()
