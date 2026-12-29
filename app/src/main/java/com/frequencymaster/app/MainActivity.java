package com.frequencymaster.app;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private LinearLayout results;
    private TextView status;
    private BluetoothLeScanner bleScanner;
    private boolean bleRunning = false;
    private final List<String> seenBle = new ArrayList<>();
    private ScanCallback bleCallback;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(15, 13, 28));
        getWindow().setNavigationBarColor(Color.rgb(15, 13, 28));
        buildUi();
        requestNeededPermissions();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22, 28, 22, 24); root.setBackgroundColor(Color.rgb(15, 13, 28));
        TextView title = new TextView(this); title.setText("FREQUENCY MASTER"); title.setTextColor(Color.WHITE); title.setTextSize(24); title.setGravity(Gravity.CENTER); title.setLetterSpacing(.08f);
        TextView sub = new TextView(this); sub.setText("Wireless signal explorer · Phone edition"); sub.setTextColor(Color.rgb(174,165,204)); sub.setTextSize(13); sub.setGravity(Gravity.CENTER);
        status = new TextView(this); status.setText("جاهز للفحص — امنح الأذونات المطلوبة عند الطلب"); status.setTextColor(Color.rgb(80,220,180)); status.setTextSize(14); status.setPadding(0,24,0,16);
        root.addView(title); root.addView(sub); root.addView(status);
        addButton(root, "فحص شبكات Wi-Fi", v -> scanWifi());
        addButton(root, "فتح إعدادات Wi-Fi", v -> startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        addButton(root, "بدء / إيقاف فحص Bluetooth LE", v -> toggleBle());
        addButton(root, "فتح إعدادات Bluetooth", v -> startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        TextView heading = new TextView(this); heading.setText("نتائج الفحص"); heading.setTextColor(Color.WHITE); heading.setTextSize(18); heading.setPadding(0,24,0,10); root.addView(heading);
        results = new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL); root.addView(results);
        TextView note = new TextView(this); note.setText("ملاحظة: الهاتف لا يستقبل كل الترددات الراديوية. هذا الإصدار يفحص Wi-Fi وBluetooth LE عبر واجهات أندرويد الرسمية، ولا يرسل تشويشًا أو يتحكم في أجهزة الآخرين."); note.setTextColor(Color.rgb(160,155,178)); note.setTextSize(12); note.setPadding(0,28,0,8); root.addView(note);
        scroll.addView(root); setContentView(scroll);
    }

    private void addButton(LinearLayout parent, String label, View.OnClickListener click) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(103,70,190)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = 10; parent.addView(b,p); b.setOnClickListener(click);
    }

    private void requestNeededPermissions() {
        ArrayList<String> p = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 31) { p.add(Manifest.permission.BLUETOOTH_SCAN); p.add(Manifest.permission.BLUETOOTH_CONNECT); }
        else { p.add(Manifest.permission.ACCESS_FINE_LOCATION); }
        if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.NEARBY_WIFI_DEVICES);
        else if (Build.VERSION.SDK_INT >= 29) p.add(Manifest.permission.ACCESS_FINE_LOCATION);
        ArrayList<String> missing = new ArrayList<>();
        for (String x : p) if (checkSelfPermission(x) != PackageManager.PERMISSION_GRANTED) missing.add(x);
        if (!missing.isEmpty()) requestPermissions(missing.toArray(new String[0]), 10);
    }

    private void addResult(String text) {
        TextView t = new TextView(this); t.setText(text); t.setTextColor(Color.rgb(232,228,245)); t.setTextSize(13); t.setPadding(12,10,12,10);
        t.setBackgroundColor(Color.rgb(32,28,50)); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.topMargin=6; results.addView(t,lp);
    }

    private void scanWifi() {
        results.removeAllViews();
        try {
            WifiManager wm = (WifiManager)getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm == null || !wm.isWifiEnabled()) { status.setText("فعّل Wi-Fi من إعدادات الهاتف أولاً"); return; }
            boolean started = wm.startScan();
            List<android.net.wifi.ScanResult> list = wm.getScanResults();
            if (list == null || list.isEmpty()) addResult("لا توجد نتائج متاحة الآن. قد يقيّد أندرويد تكرار عمليات الفحص؛ جرّب مرة أخرى بعد قليل.");
            else {
                for (android.net.wifi.ScanResult r : list) {
                    String ssid = (r.SSID == null || r.SSID.isEmpty()) ? "شبكة مخفية" : r.SSID;
                    addResult("Wi-Fi: " + ssid + "\nالقوة: " + r.level + " dBm   القناة: " + r.frequency + " MHz\nالأمان: " + r.capabilities);
                }
            }
            status.setText(started ? "تم طلب فحص Wi-Fi — قد تكون النتائج من آخر فحص مخزّن" : "عرض النتائج المتاحة؛ النظام قيّد طلب فحص جديد");
        } catch (SecurityException e) { status.setText("يلزم منح إذن الموقع/الأجهزة القريبة من إعدادات التطبيق"); }
    }

    private void toggleBle() {
        if (bleRunning) { stopBle(); return; }
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) { requestNeededPermissions(); status.setText("امنح إذن Bluetooth Scan ثم أعد المحاولة"); return; }
        BluetoothManager manager = (BluetoothManager)getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
        if (adapter == null || !adapter.isEnabled()) { status.setText("فعّل Bluetooth من إعدادات الهاتف أولاً"); startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); return; }
        bleScanner = adapter.getBluetoothLeScanner();
        if (bleScanner == null) { status.setText("ماسح Bluetooth LE غير متاح على هذا الجهاز"); return; }
        seenBle.clear(); results.removeAllViews();
        bleCallback = new ScanCallback() {
            @Override public void onScanResult(int callbackType, ScanResult result) {
                String address = result.getDevice().getAddress();
                if (seenBle.contains(address)) return; seenBle.add(address);
                String name = "جهاز غير معلن الاسم";
                try { if (result.getDevice().getName() != null) name = result.getDevice().getName(); } catch (SecurityException ignored) {}
                final String line = "Bluetooth LE: " + name + "\nالمعرّف: " + address + "\nقوة الإشارة: " + result.getRssi() + " dBm";
                runOnUiThread(() -> addResult(line));
            }
            @Override public void onScanFailed(int errorCode) { runOnUiThread(() -> status.setText("تعذّر الفحص، رمز الخطأ: " + errorCode)); }
        };
        try { bleScanner.startScan(bleCallback); bleRunning = true; status.setText("يجري فحص Bluetooth LE… اضغط الزر لإيقافه"); }
        catch (SecurityException e) { status.setText("إذن Bluetooth Scan غير متاح"); }
    }

    private void stopBle() {
        try { if (bleScanner != null && bleCallback != null) bleScanner.stopScan(bleCallback); } catch (SecurityException ignored) {}
        bleRunning = false; status.setText("تم إيقاف فحص Bluetooth LE");
    }
    @Override protected void onDestroy() { stopBle(); super.onDestroy(); }
}
