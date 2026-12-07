package ru.zdorovayaposadka.session

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ru.zdorovayaposadka.MainActivity
import ru.zdorovayaposadka.R
import ru.zdorovayaposadka.widget.SessionWidgetRenderer

/** One shared, durable session for all widgets and the in-app panel. No background polling. */
object SessionController {
    private const val PREFS = "work_session_v1"
    private const val CHANNEL = "work_session"
    private const val NOTIFICATION = 9201
    const val ALARM = "ru.zdorovayaposadka.SESSION_ALARM"
    fun boot(context: Context): Int = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    fun read(context: Context): SessionState {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return SessionState(p.getString("phase", SessionState.IDLE) ?: SessionState.IDLE,
            p.getLong("deadline", 0), p.getLong("elapsed", 0), p.getInt("boot", -1),
            p.getInt("work", 45).coerceIn(15, 90), p.getInt("rest", 3).coerceIn(1, 10), p.getLong("version", 0))
    }
    private fun save(context: Context, state: SessionState) {
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("phase", state.phase).putLong("deadline", state.deadline)
            .putLong("elapsed", state.elapsedDeadline).putInt("boot", state.boot)
            .putInt("work", state.workMinutes).putInt("rest", state.breakMinutes)
            .putLong("version", state.version).commit())
    }
    @Synchronized fun configure(context: Context, work: Int, rest: Int) {
        save(context, read(context).copy(workMinutes = work.coerceIn(15, 90), breakMinutes = rest.coerceIn(1, 10)))
        SessionWidgetRenderer.updateAll(context)
    }
    @Synchronized fun act(context: Context, action: String) {
        val old = read(context)
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val currentBoot = boot(context)
        val normalized = old.apply(SessionState.EXPIRE, now, elapsed, currentBoot)
        val next = normalized.apply(action, now, elapsed, currentBoot)
        if (next != old) {
            save(context, next)
            NotificationManagerCompat.from(context).cancel(NOTIFICATION)
            schedule(context, next)
        }
        SessionWidgetRenderer.updateAll(context)
    }
    fun remaining(context: Context, state: SessionState = read(context)): Long =
        state.remaining(System.currentTimeMillis(), SystemClock.elapsedRealtime(), boot(context))
    @Synchronized fun reconcile(context: Context, notify: Boolean = true) {
        val old = read(context)
        val next = old.apply(SessionState.EXPIRE, System.currentTimeMillis(), SystemClock.elapsedRealtime(), boot(context))
        if (next != old) {
            save(context, next)
            if (notify) post(context, next)
        }
        schedule(context, next)
        SessionWidgetRenderer.updateAll(context)
    }
    private fun alarmIntent(context: Context, version: Long = 0): PendingIntent = PendingIntent.getBroadcast(
        context, 9200, Intent(context, SessionReceiver::class.java).setAction(ALARM).putExtra("version", version),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun schedule(context: Context, state: SessionState) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = alarmIntent(context, state.version)
        alarms.cancel(pending)
        if (state.timed) {
            // Inexact on purpose: no intrusive exact-alarm permission or foreground service.
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + remaining(context, state).coerceAtLeast(1000L), pending)
        }
    }
    fun actionIntent(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context, action.hashCode(), Intent(context, SessionReceiver::class.java).setAction("ru.zdorovayaposadka.SESSION_ACTION").putExtra("command", action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun openIntent(context: Context, route: String = "session"): PendingIntent = PendingIntent.getActivity(
        context, route.hashCode(), Intent(context, MainActivity::class.java).putExtra("route", route)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun post(context: Context, state: SessionState) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        if (context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("muted", false)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Перерывы во время работы", NotificationManager.IMPORTANCE_DEFAULT))
        val due = state.phase == SessionState.DUE
        val message = if (due) "Встаньте и немного пройдитесь. Если самочувствие позволяет, сделайте согласованную с врачом разминку." else "Пауза закончилась. Вернитесь к работе, когда будете готовы."
        val builder = NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (due) "Пора подвигаться" else "Как прошёл перерыв?")
            .setContentText(message).setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openIntent(context)).setAutoCancel(true)
        if (due) builder.addAction(0, "Начать перерыв", actionIntent(context, SessionState.TAKE_BREAK))
            .addAction(0, "+5 минут", actionIntent(context, SessionState.SNOOZE))
        else builder.addAction(0, "Я снова работаю", actionIntent(context, SessionState.RESUME))
        manager.notify(NOTIFICATION, builder.build())
    }
    fun setMuted(context: Context, muted: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("muted", muted).apply()
        if (muted) NotificationManagerCompat.from(context).cancel(NOTIFICATION)
    }
}

class SessionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            SessionController.ALARM -> {
                if (intent.getLongExtra("version", -1) == SessionController.read(context).version) SessionController.reconcile(context)
            }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED -> SessionController.reconcile(context)
            else -> intent.getStringExtra("command")?.let { SessionController.act(context, it) }
        }
    }
}
