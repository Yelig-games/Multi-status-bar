package com.yzg.multistatusbar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.TranslateAnimation;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.RelativeLayout;
import androidx.core.app.NotificationCompat;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StatusBarService extends Service {

    private WindowManager windowManager;
    private View statusBarView;
    private BatteryReceiver batteryReceiver;
    private NetworkReceiver networkReceiver;
    private StatusBarViewController statusBarViewController;
    private FullscreenDetector fullscreenDetector;
    private static final String CHANNEL_ID = "MultiStatusBarChannel";

    // ==========================================
    // SERVICIO PRINCIPAL
    // ==========================================

    @Override
    public void onCreate() {
        super.onCreate();

        createNotificationChannel();
        startForeground(1, buildNotification());

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        statusBarView = LayoutInflater.from(this)
                .inflate(R.layout.overlay_statusbar, null);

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

        windowManager.addView(statusBarView, params);

        // Inicializar controlador de la vista
        statusBarViewController = new StatusBarViewController(
                statusBarView, this);

        // Inicializar detector de pantalla completa
        fullscreenDetector = new FullscreenDetector(this,
                new FullscreenDetector.OnFullscreenChangeListener() {
                    @Override
                    public void onFullscreenEnter() {
                        SettingsManager settings =
                                new SettingsManager(StatusBarService.this);
                        if (settings.isHideFullscreen()) {
                            statusBarViewController.hideBarSpring();
                        }
                    }

                    @Override
                    public void onFullscreenExit() {
                        statusBarViewController.showBarSpring();
                    }
                });
        fullscreenDetector.start();

        registerReceivers();

        // Guardar estado activo
        new SettingsManager(this).setServiceActive(true);
    }

    private int getStatusBarHeight() {
        int height = 0;
        int resourceId = getResources().getIdentifier(
                "status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            height = getResources().getDimensionPixelSize(resourceId);
        }
        return height > 0 ? height : 80;
    }

    private void registerReceivers() {
        batteryReceiver = new BatteryReceiver(statusBarView);
        networkReceiver = new NetworkReceiver(statusBarView, this);

        IntentFilter batteryFilter = new IntentFilter(
                Intent.ACTION_BATTERY_CHANGED);
        IntentFilter networkFilter = new IntentFilter();
        networkFilter.addAction(
                "android.net.conn.CONNECTIVITY_CHANGE");
        networkFilter.addAction(
                "android.net.wifi.WIFI_STATE_CHANGED");

        registerReceiver(batteryReceiver, batteryFilter);
        registerReceiver(networkReceiver, networkFilter);
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Multi-Status Bar",
                NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Servicio activo en segundo plano");
        NotificationManager manager =
                getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);
    }

    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Multi-Status Bar")
                .setContentText("Ejecutandose en segundo plano")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (statusBarView != null)
            windowManager.removeView(statusBarView);
        if (batteryReceiver != null)
            unregisterReceiver(batteryReceiver);
        if (networkReceiver != null)
            unregisterReceiver(networkReceiver);
        if (statusBarViewController != null)
            statusBarViewController.destroy();
        if (fullscreenDetector != null)
            fullscreenDetector.stop();
        new SettingsManager(this).setServiceActive(false);
    }

    @Override
    public android.os.IBinder onBind(Intent intent) {
        return null;
    }

    // ==========================================
    // CLASE INTERNA: StatusBarViewController
    // (Antes StatusBarView.java)
    // ==========================================

    public static class StatusBarViewController {

        private View rootView;
        private Context context;
        private SettingsManager settings;
        private Handler clockHandler;
        private Runnable clockRunnable;
        private BroadcastReceiver notificationReceiver;
        private boolean isHidden = false;
        private SpringAnimation springAnimationShow;
        private SpringAnimation springAnimationHide;

        // Vistas
        private TextView tvClock;
        private TextView tvBattery;
        private TextView tvNetwork;
        private TextView tvNotificationDot;
        private ImageView ivBattery;
        private ImageView ivSignal;
        private RelativeLayout statusBarRoot;

        public StatusBarViewController(View rootView,
                Context context) {
            this.rootView = rootView;
            this.context = context;
            this.settings = new SettingsManager(context);

            initViews();
            initSpringAnimations();
            startClock();
            registerNotificationReceiver();
            applySettings();
        }

        // Inicializar vistas
        private void initViews() {
            tvClock = rootView.findViewById(R.id.tvClock);
            tvBattery = rootView.findViewById(R.id.tvBattery);
            tvNetwork = rootView.findViewById(R.id.tvNetwork);
            tvNotificationDot = rootView
                    .findViewById(R.id.tvNotificationDot);
            ivBattery = rootView.findViewById(R.id.ivBattery);
            ivSignal = rootView.findViewById(R.id.ivSignal);
            statusBarRoot = rootView
                    .findViewById(R.id.statusBarRoot);
        }

        // ==========================================
        // ANIMACIONES SPRING ESTILO SAMSUNG ONE UI 9
        // ==========================================

        private void initSpringAnimations() {
            // Spring para mostrar (viene de arriba hacia abajo)
            springAnimationShow = new SpringAnimation(
                    rootView, DynamicAnimation.TRANSLATION_Y, 0f);

            SpringForce springForceShow = new SpringForce(0f);
            // Stiffness de Samsung One UI 9
            springForceShow.setStiffness(SpringForce.STIFFNESS_MEDIUM);
            // Damping ratio suave como Samsung
            springForceShow.setDampingRatio(
                    SpringForce.DAMPING_RATIO_LOW_BOUNCY);
            springAnimationShow.setSpring(springForceShow);

            // Spring para ocultar (sube hacia arriba)
            springAnimationHide = new SpringAnimation(
                    rootView, DynamicAnimation.TRANSLATION_Y,
                    -rootView.getHeight());

            SpringForce springForceHide = new SpringForce(
                    -200f);
            // Mas rigido para ocultar rapido como Samsung
            springForceHide.setStiffness(
                    SpringForce.STIFFNESS_MEDIUM_LOW);
            springForceHide.setDampingRatio(
                    SpringForce.DAMPING_RATIO_NO_BOUNCY);
            springAnimationHide.setSpring(springForceHide);
        }

        // Ocultar con spring estilo Samsung
        public void hideBarSpring() {
            if (isHidden) return;
            isHidden = true;

            springAnimationHide.addEndListener(
                    (animation, canceled, value, velocity) -> {
                if (!canceled) {
                    rootView.setVisibility(View.INVISIBLE);
                }
            });
            springAnimationHide.start();
        }

        // Mostrar con spring estilo Samsung
        public void showBarSpring() {
            if (!isHidden) return;
            isHidden = false;

            rootView.setVisibility(View.VISIBLE);
            // Empezar desde arriba
            rootView.setTranslationY(-rootView.getHeight());
            springAnimationShow.start();
        }

        // ==========================================
        // RELOJ
        // ==========================================

        private void startClock() {
            clockHandler = new Handler(Looper.getMainLooper());
            clockRunnable = new Runnable() {
                @Override
                public void run() {
                    updateClock();
                    clockHandler.postDelayed(this, 30000);
                }
            };
            clockHandler.post(clockRunnable);
        }

        private void updateClock() {
            if (tvClock == null) return;

            String format = settings.isClockFormat24h()
                    ? "HH:mm" : "hh:mm";
            SimpleDateFormat sdf = new SimpleDateFormat(
                    format, Locale.getDefault());
            tvClock.setText(sdf.format(new Date()));
            tvClock.setVisibility(settings.isShowClock()
                    ? View.VISIBLE : View.GONE);
        }

        // ==========================================
        // COLOR AUTOMATICO
        // ==========================================

        public void updateAutoColor(int backgroundColor) {
            if (!settings.isAutoIconColor()) {
                applyColorToAll(settings.getIconColor());
                return;
            }

            double luminance = getLuminance(backgroundColor);

            if (luminance < 0.5) {
                applyColorToAll(Color.WHITE);
            } else {
                applyColorToAll(Color.BLACK);
            }
        }

        private double getLuminance(int color) {
            int r = Color.red(color);
            int g = Color.green(color);
            int b = Color.blue(color);
            return (0.299 * r + 0.587 * g + 0.114 * b) / 255;
        }

        private void applyColorToAll(int color) {
            if (tvClock != null)
                tvClock.setTextColor(color);
            if (tvNetwork != null)
                tvNetwork.setTextColor(color);
            if (tvNotificationDot != null)
                tvNotificationDot.setTextColor(color);
            if (ivBattery != null)
                ivBattery.setColorFilter(color);
            if (ivSignal != null)
                ivSignal.setColorFilter(color);
            if (tvBattery != null)
                tvBattery.setTextColor(color);
        }

        // ==========================================
        // NOTIFICACIONES
        // ==========================================

        private void registerNotificationReceiver() {
            notificationReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context,
                        Intent intent) {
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
                tvNotificationDot.setVisibility(View.VISIBLE);
                tvNotificationDot.setText("·");
            } else {
                tvNotificationDot.setVisibility(View.GONE);
            }
        }

        // ==========================================
        // APLICAR CONFIGURACION
        // ==========================================

        public void applySettings() {
            if (tvBattery != null)
                tvBattery.setVisibility(settings.isShowBattery()
                        ? View.VISIBLE : View.GONE);
            if (ivBattery != null)
                ivBattery.setVisibility(settings.isShowBattery()
                        ? View.VISIBLE : View.GONE);
            if (tvNetwork != null)
                tvNetwork.setVisibility(settings.isShowNetwork()
                        ? View.VISIBLE : View.GONE);
            if (ivSignal != null)
                ivSignal.setVisibility(settings.isShowNetwork()
                        ? View.VISIBLE : View.GONE);

            int alpha = settings.getBackgroundAlpha();
            statusBarRoot.setBackgroundColor(
                    Color.argb(alpha, 0, 0, 0));

            updateClock();
        }

        // ==========================================
        // DESTRUIR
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
            if (springAnimationShow != null)
                springAnimationShow.cancel();
            if (springAnimationHide != null)
                springAnimationHide.cancel();
        }
    }

    // ==========================================
    // CLASE INTERNA: FullscreenDetector
    // ==========================================

    public static class FullscreenDetector {

        private Context context;
        private Handler handler;
        private Runnable runnable;
        private OnFullscreenChangeListener listener;
        private boolean wasFullscreen = false;
        private static final int CHECK_INTERVAL = 500;

        public interface OnFullscreenChangeListener {
            void onFullscreenEnter();
            void onFullscreenExit();
        }

        public FullscreenDetector(Context context,
                OnFullscreenChangeListener listener) {
            this.context = context;
            this.listener = listener;
            this.handler = new Handler(Looper.getMainLooper());
        }

        public void start() {
            runnable = new Runnable() {
                @Override
                public void run() {
                    checkFullscreen();
                    handler.postDelayed(this, CHECK_INTERVAL);
                }
            };
            handler.post(runnable);
        }

        public void stop() {
            if (handler != null && runnable != null) {
                handler.removeCallbacks(runnable);
            }
        }

        private void checkFullscreen() {
            WindowManager wm = (WindowManager)
                    context.getSystemService(
                            Context.WINDOW_SERVICE);

            Display display = wm.getDefaultDisplay();
            Point realSize = new Point();
            Point appSize = new Point();

            display.getRealSize(realSize);
            display.getSize(appSize);

            boolean isFullscreen =
                    realSize.y > appSize.y + getStatusBarHeight();

            if (isFullscreen && !wasFullscreen) {
                wasFullscreen = true;
                if (listener != null)
                    listener.onFullscreenEnter();
            } else if (!isFullscreen && wasFullscreen) {
                wasFullscreen = false;
                if (listener != null)
                    listener.onFullscreenExit();
            }
        }

        private int getStatusBarHeight() {
            int height = 0;
            int resourceId = context.getResources()
                    .getIdentifier("status_bar_height",
                            "dimen", "android");
            if (resourceId > 0) {
                height = context.getResources()
                        .getDimensionPixelSize(resourceId);
            }
            return height;
        }
    }
}