package com.yzg.multistatusbar;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Switch;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    Switch switchStatusBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        switchStatusBar = findViewById(R.id.switchStatusBar);

        // Verificar permisos al abrir
        checkPermissions();

        switchStatusBar.setChecked(isServiceRunning());

        switchStatusBar.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                if (!hasOverlayPermission()) {
                    requestOverlayPermission();
                    switchStatusBar.setChecked(false);
                    return;
                }
                startStatusBarService();
                Toast.makeText(this, "Multi-Status Bar activada ✅", Toast.LENGTH_SHORT).show();
            } else {
                stopStatusBarService();
                Toast.makeText(this, "Multi-Status Bar desactivada ❌", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Verificar si tiene permiso de overlay
    private boolean hasOverlayPermission() {
        return Settings.canDrawOverlays(this);
    }

    // Pedir permiso de overlay
    private void requestOverlayPermission() {
        Intent intent = new Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:" + getPackageName())
        );
        startActivityForResult(intent, 1001);
    }

    // Verificar permisos al inicio
    private void checkPermissions() {
        if (!hasOverlayPermission()) {
            Toast.makeText(this,
                "Necesita permiso de superposición para funcionar",
                Toast.LENGTH_LONG).show();
        }
    }

    // Iniciar servicio
    private void startStatusBarService() {
        Intent intent = new Intent(this, StatusBarService.class);
        startForegroundService(intent);
    }

    // Detener servicio
    private void stopStatusBarService() {
        Intent intent = new Intent(this, StatusBarService.class);
        stopService(intent);
    }

    // Verificar si el servicio está corriendo
    private boolean isServiceRunning() {
        ActivityManager manager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        for (ActivityManager.RunningServiceInfo service :
                manager.getRunningServices(Integer.MAX_VALUE)) {
            if (StatusBarService.class.getName()
                    .equals(service.service.getClassName())) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        switchStatusBar.setChecked(isServiceRunning());
    }
}