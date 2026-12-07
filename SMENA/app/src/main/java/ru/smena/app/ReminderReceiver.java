package ru.smena.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
    private static final String SNOOZE="ru.smena.app.SNOOZE";
    private static final int NOTE=777;
    @Override public void onReceive(Context context, Intent intent) {
        String text=intent.getStringExtra("text");
        if(text==null)text="Проверь свой график в Смене!";
        if(SNOOZE.equals(intent.getAction())){
            ReminderScheduler.snooze(context,text,10*60*1000L);
            ((NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(NOTE);
            return;
        }
        // Always advance the queue, including when notifications are disabled.
        ReminderScheduler.consume(context,intent.getLongExtra("at",System.currentTimeMillis()));
        if(Build.VERSION.SDK_INT>=33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
        ReminderScheduler.createChannel(context);
        if(!ReminderScheduler.notificationsAllowed(context))return;
        Intent open=new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent content=PendingIntent.getActivity(context,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Intent later=new Intent(context,ReminderReceiver.class).setAction(SNOOZE).putExtra("text",text);
        PendingIntent snooze=PendingIntent.getBroadcast(context,777,later,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder=Build.VERSION.SDK_INT>=26?new Notification.Builder(context,ReminderScheduler.CHANNEL):new Notification.Builder(context);
        Notification note=builder.setContentTitle("⚡ Смена! — напоминание")
            .setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
            .setSmallIcon(R.drawable.ic_notification).setContentIntent(content)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true)
            .setDefaults(Notification.DEFAULT_ALL)
            .addAction(new Notification.Action.Builder(R.drawable.ic_notification,"Через 10 минут",snooze).build())
            .build();
        try{((NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE)).notify(NOTE,note);}
        catch(SecurityException ignored){}
    }
}
