package ru.smena.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        ReminderScheduler.createChannel(context);
        ReminderScheduler.restore(context);
        ShiftWidget.updateAll(context);
    }
}
