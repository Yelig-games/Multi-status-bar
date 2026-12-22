package com.yzg.multistatusbar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import androidx.core.app.NotificationCompat;

public class StatusBarService extends Service {

    private WindowManager windowManager;
    private View statusBarView;
    private BatteryReceiver batteryReceiver;
    private NetworkReceiver networkReceiver;

    private static final String CHANNEL_ID = "MultiStatusBarChannel";

    @Override
    public void onCreate() {
        super.onCreate();

        // Iniciar como servicio foreground
        createNotificationChannel();
        startForeground(1, buildNotification());

        // Crear el overlay
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        statusBarView = LayoutInflater.from(this)
                .inflate(R.layout.overlay_statusbar, null);

        // Parámetros del overlay
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                getStatusBarHeight(),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 0;
        params.y = 0;

        // Agregar overlay a la pantalla
        windowManager.addView(statusBarView, params);

        // Registrar receivers
        registerReceivers();
    }

    // Obtener altura real de la status bar
    private int getStatusBarHeight() {
        int height = 0;
        int resourceId = getResources().getIdentifier(
                "status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            height = getResources().getDimensionPixelSize(resourceId);
        }
        return height > 0 ? height : 80;
    }

    // Registrar receivers de batería y red
    private void registerReceivers() {
        batteryReceiver = new BatteryReceiver(statusBarView);
        networkReceiver = new NetworkReceiver(statusBarView, this);

        IntentFilter batteryFilter = new IntentFilter(
                Intent.ACTION_BATTERY_CHANGED);
        IntentFilter networkFilter = new IntentFilter();
        networkFilter.addAction("android.net.conn.CONNECTIVITY_CHANGE");
        networkFilter.addAction("android.net.wifi.WIFI_STATE_CHANGED");

        registerReceiver(batteryReceiver, batteryFilter);
        registerReceiver(networkReceiver, networkFilter);
    }

    // Canal de notificación (requerido Android 8+)
    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Multi-Status Bar",
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription("Servicio activo en segundo plano");
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);
    }

    // Notificación persistente
    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Multi-Status Bar")
                .setContentText("Ejecutándose en segundo plano")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // Limpiar todo al detener
        if (statusBarView != null) windowManager.removeView(statusBarView);
        if (batteryReceiver != null) unregisterReceiver(batteryReceiver);
        if (networkReceiver != null) unregisterReceiver(networkReceiver);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}