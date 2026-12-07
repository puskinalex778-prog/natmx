package ru.smena.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private WebView web;
    private String backupData;
    private boolean exportingDocument = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ReminderScheduler.createChannel(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xfff7f9fd);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "SmenaAndroid");
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout splash = new LinearLayout(this);
        splash.setOrientation(LinearLayout.VERTICAL);
        splash.setGravity(Gravity.CENTER);
        splash.setBackgroundColor(0xfff7f9fd);
        ImageView mascot = new ImageView(this);
        mascot.setImageResource(R.drawable.mascot);
        mascot.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int width = (int)(getResources().getDisplayMetrics().widthPixels * .82);
        splash.addView(mascot, new LinearLayout.LayoutParams(width, width * 2 / 3));
        TextView title = new TextView(this);
        title.setText("Смена!"); title.setTextColor(0xff122350); title.setTextSize(34);
        title.setGravity(Gravity.CENTER); title.setTypeface(null, 1);
        splash.addView(title);
        TextView joke = new TextView(this);
        joke.setText("График под контролем. Кофе — по ситуации.");
        joke.setTextColor(0xff65718a); joke.setTextSize(15); joke.setGravity(Gravity.CENTER);
        splash.addView(joke);
        root.addView(splash, new FrameLayout.LayoutParams(-1, -1));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        setContentView(root);
        web.loadUrl("file:///android_asset/index.html");
        new Handler().postDelayed(() -> splash.setVisibility(View.GONE), 1500);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
    }

    private class Bridge {
        @JavascriptInterface public void schedule(String events) {
            runOnUiThread(() -> ReminderScheduler.saveAndSchedule(MainActivity.this, events));
        }
        @JavascriptInterface public void widget(String data) {
            runOnUiThread(() -> ShiftWidget.save(MainActivity.this, data));
        }
        @JavascriptInterface public void exportBackup(String data) {
            runOnUiThread(() -> {
                backupData = data;
                exportingDocument = false;
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/json");
                intent.putExtra(Intent.EXTRA_TITLE, "smena-backup.json");
                startActivityForResult(intent, 31);
            });
        }
        @JavascriptInterface public void exportDocument(String data, String name, String mime) {
            runOnUiThread(() -> {
                if (data.length() > 1024 * 1024) return;
                backupData = data;
                exportingDocument = true;
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("text/calendar".equals(mime) ? "text/calendar" : "text/csv");
                intent.putExtra(Intent.EXTRA_TITLE, name.replaceAll("[^a-zA-Z0-9._-]", "_"));
                startActivityForResult(intent, 31);
            });
        }
        @JavascriptInterface public void importBackup() {
            runOnUiThread(() -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/json");
                startActivityForResult(intent, 32);
            });
        }
        @JavascriptInterface public void requestExact() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 31 && !ReminderScheduler.canBeExact(MainActivity.this)) {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                }
            });
        }
        @JavascriptInterface public String notificationStatus() { return ReminderScheduler.status(MainActivity.this); }
        @JavascriptInterface public void notificationSettings() {
            runOnUiThread(() -> {
                Intent intent;
                if (Build.VERSION.SDK_INT >= 26) {
                    intent = new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS);
                    intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                    intent.putExtra(Settings.EXTRA_CHANNEL_ID, ReminderScheduler.CHANNEL);
                } else intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:"+getPackageName()));
                startActivity(intent);
            });
        }
        @JavascriptInterface public void requestNotifications() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
                else new Bridge().notificationSettings();
            });
        }
        @JavascriptInterface public void testNotification() {
            runOnUiThread(() -> ReminderScheduler.snooze(MainActivity.this, "Проверка: Сменыч на связи! Так будут приходить напоминания о сменах.", 10000));
        }
        @JavascriptInterface public boolean exactAvailable() { return ReminderScheduler.canBeExact(MainActivity.this); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        try {
            if (request == 31 && backupData != null) {
                try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                    out.write(backupData.getBytes(StandardCharsets.UTF_8));
                }
                backupData = null;
                web.evaluateJavascript(exportingDocument ? "window.documentDone && window.documentDone()" : "window.backupDone && window.backupDone()", null);
            } else if (request == 32) {
                byte[] bytes;
                try (InputStream in = getContentResolver().openInputStream(data.getData())) {
                    bytes = new byte[1024 * 1024 + 1];
                    int total = 0, n;
                    while (total < bytes.length && (n = in.read(bytes, total, bytes.length - total)) > 0) total += n;
                    if (total > 1024 * 1024) throw new Exception("Backup too large");
                    String contents = new String(bytes, 0, total, StandardCharsets.UTF_8);
                    web.evaluateJavascript("window.importBackup && window.importBackup(" + JSONObject.quote(contents) + ")", null);
                }
            }
        } catch (Exception e) {
            web.evaluateJavascript("window.backupError && window.backupError()", null);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null) {
            ReminderScheduler.restore(this);
            web.evaluateJavascript("window.exactStatus && window.exactStatus()", null);
        }
    }

    @Override public void onBackPressed() {
        web.evaluateJavascript("window.smenaBack && window.smenaBack()", null);
    }
}
