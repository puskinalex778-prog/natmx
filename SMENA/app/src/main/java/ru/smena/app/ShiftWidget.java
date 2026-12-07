package ru.smena.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ShiftWidget extends AppWidgetProvider {
    static void save(Context context, String data) {
        context.getSharedPreferences("widget", 0).edit().putString("data", data).apply();
        updateAll(context);
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, ShiftWidget.class));
        for (int id : ids) update(context, manager, id);
    }

    private static void update(Context context, AppWidgetManager manager, int id) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.shift_widget);
        String today = "Открой Смену!", next = "График ждёт тебя";
        try {
            String key = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            JSONArray rows = new JSONArray(context.getSharedPreferences("widget", 0).getString("data", "[]"));
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                if (key.equals(row.optString("date"))) { today = row.optString("today", today); next = row.optString("next", next); break; }
            }
        } catch (Exception ignored) {}
        views.setTextViewText(R.id.widget_today, today);
        views.setTextViewText(R.id.widget_next, next);
        PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, open);
        manager.updateAppWidget(id, views);
    }

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id);
    }
}
