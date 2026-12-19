package com.denge.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;

public class MainActivity extends Activity {
    private WebView web;
    private String calendarData;
    private static final int SAVE = 101;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ReminderReceiver.createChannel(this);
        web = new WebView(this);
        setContentView(web);
        if (Build.VERSION.SDK_INT >= 30) web.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setAllowFileAccessFromFileURLs(false);
        web.getSettings().setAllowUniversalAccessFromFileURLs(false);
        web.getSettings().setSupportMultipleWindows(false);
        web.addJavascriptInterface(new Bridge(), "DengeAndroid");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("https".equals(uri.getScheme()) && "namazvakitleri.diyanet.gov.tr".equals(uri.getHost())) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception e) { toast("Bağlantı açılamadı."); }
                }
                return true;
            }
        });
        web.loadUrl("file:///android_asset/index.html");
    }
    private void toast(String s) { runOnUiThread(() -> Toast.makeText(this,s,Toast.LENGTH_LONG).show()); }
    public class Bridge {
        @JavascriptInterface public void scheduleReminders(String events) {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
                    toast("Bildirim iznini verdikten sonra yeniden etkinleştir.");
                    return;
                }
                NotificationManager nm = getSystemService(NotificationManager.class);
                if (!nm.areNotificationsEnabled()) {
                    toast("Android ayarlarından Denge bildirimlerini aç."); return;
                }
                try {
                    JSONArray data = new JSONArray(events);
                    if (data.length()>200) throw new IllegalArgumentException();
                    int count = ReminderReceiver.replaceSchedule(MainActivity.this,data);
                    AlarmManager am = getSystemService(AlarmManager.class);
                    toast(count+" hatırlatma planlandı."+(Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms()?" Saatler yaklaşık olabilir.":""));
                } catch (Exception e) { toast("Hatırlatmalar kaydedilemedi."); }
            });
        }
        @JavascriptInterface public void exactAlarmSettings() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 31) {
                    try {startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:"+getPackageName())));}
                    catch(Exception e) {toast("Alarm ayarını cihaz ayarlarından açabilirsin.");}
                } else toast("Bu Android sürümünde ayrıca izin gerekmiyor.");
            });
        }
        @JavascriptInterface public void saveCalendar(String text) {
            runOnUiThread(() -> {
                calendarData=text;
                Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("text/calendar"); i.putExtra(Intent.EXTRA_TITLE,"Denge.ics");
                try {startActivityForResult(i,SAVE);} catch(Exception e) {toast("Takvim dosyası kaydedilemedi.");}
            });
        }
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==SAVE&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null&&calendarData!=null) {
            try(OutputStream out=getContentResolver().openOutputStream(data.getData())) {
                if(out==null)throw new IllegalStateException();
                out.write(calendarData.getBytes(StandardCharsets.UTF_8)); toast("Takvim kaydedildi. Takvim uygulamanda içe aktar.");
            } catch(Exception e) {toast("Dosya kaydedilemedi.");}
        }
    }
}
