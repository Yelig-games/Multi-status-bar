package com.yzg.multistatusbar;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.TranslateAnimation;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.RelativeLayout;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StatusBarView {

    private View rootView;
    private Context context;
    private SettingsManager settings;
    private Handler clockHandler;
    private Runnable clockRunnable;
    private BroadcastReceiver notificationReceiver;
    private boolean isHidden = false;

    // Referencias a vistas
    private TextView tvClock;
    private TextView tvBattery;
    private TextView tvNetwork;
    private TextView tvNotificationDot;
    private ImageView ivBattery;
    private ImageView ivSignal;
    private RelativeLayout statusBarRoot;

    public StatusBarView(View rootView, Context context) {
        this.rootView = rootView;
        this.context = context;
        this.settings = new SettingsManager(context);

        // Inicializar vistas
        initViews();

        // Iniciar reloj
        startClock();

        // Escuchar notificaciones
        registerNotificationReceiver();

        // Aplicar configuracion inicial
        applySettings();
    }

    // ==========================================
    // INICIALIZAR VISTAS
    // ==========================================

    private void initViews() {
        tvClock = rootView.findViewById(R.id.tvClock);
        tvBattery = rootView.findViewById(R.id.tvBattery);
        tvNetwork = rootView.findViewById(R.id.tvNetwork);
        tvNotificationDot = rootView.findViewById(R.id.tvNotificationDot);
        ivBattery = rootView.findViewById(R.id.ivBattery);
        ivSignal = rootView.findViewById(R.id.ivSignal);
        statusBarRoot = rootView.findViewById(R.id.statusBarRoot);
    }

    // ==========================================
    // RELOJ EN TIEMPO REAL
    // ==========================================

    private void startClock() {
        clockHandler = new Handler(Looper.getMainLooper());
        clockRunnable = new Runnable() {
            @Override
            public void run() {
                updateClock();
                // Actualizar cada 30 segundos
                clockHandler.postDelayed(this, 30000);
            }
        };
        clockHandler.post(clockRunnable);
    }

    private void updateClock() {
        if (tvClock == null) return;

        // Formato segun configuracion
        String format = settings.isClockFormat24h()
                ? "HH:mm" : "hh:mm";

        SimpleDateFormat sdf = new SimpleDateFormat(
                format, Locale.getDefault());
        String time = sdf.format(new Date());

        tvClock.setText(time);

        // Visibilidad segun ajustes
        tvClock.setVisibility(
                settings.isShowClock() ? View.VISIBLE : View.GONE);
    }

    // ==========================================
    // COLOR AUTOMATICO SEGUN FONDO
    // ==========================================

    public void updateAutoColor(int backgroundColor) {
        if (!settings.isAutoIconColor()) {
            // Color manual del usuario
            int color = settings.getIconColor();
            applyColorToAll(color);
            return;
        }

        // Calcular luminosidad del fondo
        double luminance = getLuminance(backgroundColor);

        if (luminance < 0.5) {
            // Fondo oscuro = iconos BLANCOS
            applyColorToAll(Color.WHITE);
        } else {
            // Fondo claro = iconos NEGROS
            applyColorToAll(Color.BLACK);
        }
    }

    // Calcular luminosidad de un color (0.0 oscuro - 1.0 claro)
    private double getLuminance(int color) {
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        return (0.299 * r + 0.587 * g + 0.114 * b) / 255;
    }

    // Aplicar color a todos los elementos
    private void applyColorToAll(int color) {
        if (tvClock != null) tvClock.setTextColor(color);
        if (tvNetwork != null) tvNetwork.setTextColor(color);
        if (tvNotificationDot != null)
            tvNotificationDot.setTextColor(color);
        if (ivBattery != null) ivBattery.setColorFilter(color);
        if (ivSignal != null) ivSignal.setColorFilter(color);
    }

    // ==========================================
    // NOTIFICACIONES
    // ==========================================

    private void registerNotificationReceiver() {
        notificationReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                int count = intent.getIntExtra(
                        NotificationListener.EXTRA_COUNT, 0);
                updateNotificationDot(count);
            }
        };

        IntentFilter filter = new IntentFilter(
                NotificationListener.ACTION_NOTIFICATION_UPDATE);
        context.registerReceiver(notificationReceiver, filter);
    }

    private void updateNotificationDot(int count) {
        if (tvNotificationDot == null) return;

        if (!settings.isShowNotifications()) {
            tvNotificationDot.setVisibility(View.GONE);
            return;
        }

        if (count > 0) {
            // Mostrar punto estilo One UI 9
            tvNotificationDot.setVisibility(View.VISIBLE);
            tvNotificationDot.setText("·");
        } else {
            tvNotificationDot.setVisibility(View.GONE);
        }
    }

    // ==========================================
    // ANIMACIONES
    // ==========================================

    // Ocultar barra hacia arriba (pantalla completa / juegos)
    public void hideBar() {
        if (isHidden) return;
        isHidden = true;

        TranslateAnimation animation = new TranslateAnimation(
                0, 0, 0, -rootView.getHeight());
        animation.setDuration(250);
        animation.setFillAfter(true);
        rootView.startAnimation(animation);
        rootView.setVisibility(View.INVISIBLE);
    }

    // Mostrar barra desde arriba
    public void showBar() {
        if (!isHidden) return;
        isHidden = false;

        rootView.setVisibility(View.VISIBLE);
        TranslateAnimation animation = new TranslateAnimation(
                0, 0, -rootView.getHeight(), 0);
        animation.setDuration(250);
        animation.setFillAfter(true);
        rootView.startAnimation(animation);
    }

    // ==========================================
    // APLICAR CONFIGURACION
    // ==========================================

    public void applySettings() {
        // Visibilidad de elementos
        if (tvBattery != null)
            tvBattery.setVisibility(
                    settings.isShowBattery()
                    ? View.VISIBLE : View.GONE);

        if (ivBattery != null)
            ivBattery.setVisibility(
                    settings.isShowBattery()
                    ? View.VISIBLE : View.GONE);

        if (tvNetwork != null)
            tvNetwork.setVisibility(
                    settings.isShowNetwork()
                    ? View.VISIBLE : View.GONE);

        if (ivSignal != null)
            ivSignal.setVisibility(
                    settings.isShowNetwork()
                    ? View.VISIBLE : View.GONE);

        // Transparencia del fondo
        int alpha = settings.getBackgroundAlpha();
        statusBarRoot.setBackgroundColor(
                Color.argb(alpha, 0, 0, 0));

        // Actualizar reloj
        updateClock();
    }

    // ==========================================
    // LIMPIAR AL DESTRUIR
    // ==========================================

    public void destroy() {
        if (clockHandler != null && clockRunnable != null) {
            clockHandler.removeCallbacks(clockRunnable);
        }
        try {
            context.unregisterReceiver(notificationReceiver);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}