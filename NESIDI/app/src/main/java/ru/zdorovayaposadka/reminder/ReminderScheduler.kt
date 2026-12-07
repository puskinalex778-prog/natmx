package ru.zdorovayaposadka.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import kotlinx.coroutines.flow.first
import ru.zdorovayaposadka.MainActivity
import ru.zdorovayaposadka.R
import ru.zdorovayaposadka.data.HealthyDatabase
import ru.zdorovayaposadka.data.Reminder
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private fun name(id: Long) = "reminder_$id"
    fun cancel(context: Context, id: Long) = WorkManager.getInstance(context).cancelUniqueWork(name(id))
    fun sync(context: Context, reminders: List<Reminder>, quiet: Boolean) {
        reminders.forEach { item -> if (!item.enabled || quiet || item.id == 0L) cancel(context, item.id) else schedule(context, item) }
    }
    fun schedule(context: Context, item: Reminder) {
        if (!item.enabled || item.id == 0L) return
        val days = item.repeatDays.split(",").mapNotNull { it.toIntOrNull() }.toSet()
        if (days.isEmpty()) return
        val now = ZonedDateTime.now()
        val next = (0..7).asSequence().map { now.plusDays(it.toLong()).withHour(item.hour).withMinute(item.minute).withSecond(0).withNano(0) }.first { it.isAfter(now) && it.dayOfWeek.value in days }
        val delay = java.time.Duration.between(now, next).toMillis().coerceAtLeast(1000)
        val work = OneTimeWorkRequestBuilder<ReminderWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS).setInputData(workDataOf("reminderId" to item.id)).build()
        WorkManager.getInstance(context).enqueueUniqueWork(name(item.id), ExistingWorkPolicy.REPLACE, work)
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getLong("reminderId", 0)
        val reminder = HealthyDatabase.get(applicationContext).dao().reminders().first().find { it.id == id } ?: return Result.success()
        val prefs = (applicationContext as ru.zdorovayaposadka.HealthyApp).repository.preferences.first()
        if (reminder.enabled && !prefs.quietMode) {
            if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) notify(reminder)
            ReminderScheduler.schedule(applicationContext, reminder)
        }
        return Result.success()
    }
    private fun notify(reminder: Reminder) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel("movement", "Напоминания о движении", NotificationManager.IMPORTANCE_DEFAULT))
        val intent = PendingIntent.getActivity(applicationContext, reminder.id.toInt(), Intent(applicationContext, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val message = when (reminder.type) { "walk" -> "Встаньте и пройдитесь в удобном темпе"; "exercise" -> "Пора сделать короткую разминку"; else -> "Встаньте, подвигайтесь или сделайте короткую разминку" }
        manager.notify(reminder.id.toInt(), NotificationCompat.Builder(applicationContext, "movement").setSmallIcon(R.drawable.ic_launcher).setContentTitle(reminder.title).setContentText(message).setContentIntent(intent).setAutoCancel(true).build())
    }
}
