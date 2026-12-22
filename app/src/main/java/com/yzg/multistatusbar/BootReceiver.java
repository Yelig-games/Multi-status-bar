package com.yzg.multistatusbar;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent.getAction() == null) return;

        if (intent.getAction().equals(
                Intent.ACTION_BOOT_COMPLETED)) {

            // Verificar permiso de overlay antes de arrancar
            if (!Settings.canDrawOverlays(context)) return;

            // Verificar si el usuario tenía el servicio activo
            boolean wasActive = context
                    .getSharedPreferences("msb_prefs",
                            Context.MODE_PRIVATE)
                    .getBoolean("service_active", false);

            if (!wasActive) return;

            // Arrancar servicio automáticamente
            Intent serviceIntent = new Intent(context,
                    StatusBarService.class);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent);
            } else {
                context.startService(serviceIntent);
            }
        }
    }
}