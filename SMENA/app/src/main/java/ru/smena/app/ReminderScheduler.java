package ru.smena.app;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;

/** Persistent queue. Only the nearest time is registered with AlarmManager. */
final class ReminderScheduler {
    static final String CHANNEL = "shifts";
    static final String FIRE = "ru.smena.app.FIRE";
    private static final String PREFS = "reminders";
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, 0); }

    static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Смены, выплаты и личные напоминания", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Напоминания Сменыча. Звук и вибрация настраиваются в Android.");
            channel.enableVibration(true);
            context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }
    static boolean notificationsAllowed(Context c) {
        NotificationManager manager = (NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (!manager.areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
            if (channel != null && channel.getImportance() == NotificationManager.IMPORTANCE_NONE) return false;
        }
        return true;
    }
    static boolean canBeExact(Context c) {
        return Build.VERSION.SDK_INT < 31 || ((AlarmManager)c.getSystemService(Context.ALARM_SERVICE)).canScheduleExactAlarms();
    }
    static synchronized void saveAndSchedule(Context c, String json) {
        try {
            JSONArray input = new JSONArray(json);
            if (input.length() > 3000 || json.length() > 1500000) return;
            prefs(c).edit().putString("events", input.toString()).apply();
            schedule(c);
        } catch (Exception e) { prefs(c).edit().putString("error", "Не удалось прочитать план уведомлений").apply(); }
    }
    static synchronized void restore(Context c) { schedule(c); }
    static synchronized void snooze(Context c, String text, long delay) {
        try {
            JSONArray items = new JSONArray(prefs(c).getString("extras", "[]"));
            // Keep the queue bounded, preserving at most the latest 100 manual reminders.
            JSONArray keep = new JSONArray();
            for (int i = Math.max(0, items.length()-99); i < items.length(); i++) if (items.getJSONObject(i).optLong("at") > System.currentTimeMillis()) keep.put(items.getJSONObject(i));
            keep.put(new JSONObject().put("at", System.currentTimeMillis()+delay).put("text", text));
            prefs(c).edit().putString("extras", keep.toString()).apply();
            schedule(c);
        } catch (Exception e) { prefs(c).edit().putString("error", "Не удалось отложить напоминание").apply(); }
    }
    static synchronized void consume(Context c, long at) {
        try {
            SharedPreferences.Editor edit = prefs(c).edit();
            for (String name : new String[]{"events", "extras"}) {
                JSONArray old = new JSONArray(prefs(c).getString(name,"[]")), keep = new JSONArray();
                for (int i=0;i<old.length();i++) if (old.getJSONObject(i).optLong("at") > at) keep.put(old.getJSONObject(i));
                edit.putString(name, keep.toString());
            }
            edit.apply();
            schedule(c);
        } catch (Exception e) { prefs(c).edit().putString("error", "Ошибка очереди напоминаний").apply(); }
    }
    static String status(Context c) {
        try { return new JSONObject().put("allowed", notificationsAllowed(c)).put("exact", canBeExact(c)).put("nextAt",prefs(c).getLong("nextAt",0)).put("error",prefs(c).getString("error", "")).toString(); }
        catch (Exception e) { return "{}"; }
    }
    private static void schedule(Context c) {
        AlarmManager alarm = (AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        // Remove alarms installed by 1.x/2.0 (indexed PendingIntents without action).
        int old = prefs(c).getInt("count",0);
        for(int i=0;i<old;i++) {
            PendingIntent legacy = PendingIntent.getBroadcast(c,i,new Intent(c,ReminderReceiver.class),PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
            if (legacy != null) { alarm.cancel(legacy); legacy.cancel(); }
        }
        PendingIntent oldPlan = PendingIntent.getBroadcast(c,0,new Intent(c,ReminderReceiver.class).setAction(FIRE),PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
        if(oldPlan != null) alarm.cancel(oldPlan);
        try {
            long now=System.currentTimeMillis(), next=Long.MAX_VALUE;
            JSONArray all=new JSONArray();
            for(String name:new String[]{"events","extras"}) {
                JSONArray arr=new JSONArray(prefs(c).getString(name,"[]"));
                for(int i=0;i<arr.length();i++) { JSONObject e=arr.getJSONObject(i); long at=e.optLong("at"); if(at>now){all.put(e);if(at<next)next=at;} }
            }
            if(next==Long.MAX_VALUE){prefs(c).edit().putInt("count",0).putLong("nextAt",0).putString("error","").apply();return;}
            StringBuilder message=new StringBuilder();
            for(int i=0;i<all.length();i++)if(all.getJSONObject(i).optLong("at")==next){if(message.length()>0)message.append("\n");message.append(all.getJSONObject(i).optString("text","Скоро смена"));}
            Intent fire=new Intent(c,ReminderReceiver.class).setAction(FIRE).putExtra("at",next).putExtra("text",message.toString());
            PendingIntent pending=PendingIntent.getBroadcast(c,0,fire,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            if(canBeExact(c)) {
                try { alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pending); }
                catch(SecurityException denied) { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pending); }
            } else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pending);
            prefs(c).edit().putInt("count",0).putLong("nextAt",next).putString("error","").apply();
        } catch(Exception e) { prefs(c).edit().putLong("nextAt",0).putString("error","Android не разрешил запланировать сигнал. Проверь разрешения и ограничения батареи.").apply(); }
    }
}
