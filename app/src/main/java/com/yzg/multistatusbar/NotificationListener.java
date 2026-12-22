package com.yzg.multistatusbar;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

public class NotificationListener extends NotificationListenerService {

    // Intent para comunicarse con el overlay
    public static final String ACTION_NOTIFICATION_UPDATE =
            "com.yzg.multistatusbar.NOTIFICATION_UPDATE";
    public static final String EXTRA_COUNT =
            "notification_count";

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        // Ignorar notificaciones de nuestra propia app
        if (sbn.getPackageName().equals(getPackageName())) return;

        // Contar notificaciones activas
        int count = getActiveNotifications().length;
        sendNotificationUpdate(count);
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        // Recalcular al remover
        int count = 0;
        try {
            StatusBarNotification[] active = getActiveNotifications();
            for (StatusBarNotification n : active) {
                if (!n.getPackageName().equals(getPackageName())) {
                    count++;
                }
            }
        } catch (Exception e) {
            count = 0;
        }
        sendNotificationUpdate(count);
    }

    // Enviar actualización al overlay via broadcast
    private void sendNotificationUpdate(int count) {
        Intent intent = new Intent(ACTION_NOTIFICATION_UPDATE);
        intent.putExtra(EXTRA_COUNT, count);
        sendBroadcast(intent);
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        // Al conectar, actualizar contador inicial
        int count = 0;
        for (StatusBarNotification sbn : getActiveNotifications()) {
            if (!sbn.getPackageName().equals(getPackageName())) {
                count++;
            }
        }
        sendNotificationUpdate(count);
    }
}