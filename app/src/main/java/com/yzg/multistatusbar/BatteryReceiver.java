package com.yzg.multistatusbar;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.BatteryManager;
import android.view.View;
import android.widget.TextView;

public class BatteryReceiver extends BroadcastReceiver {

    private View statusBarView;

    public BatteryReceiver(View statusBarView) {
        this.statusBarView = statusBarView;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        // Obtener nivel de batería
        int level = intent.getIntExtra(
                BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(
                BatteryManager.EXTRA_SCALE, -1);
        int status = intent.getIntExtra(
                BatteryManager.EXTRA_STATUS, -1);

        // Calcular porcentaje real
        int battery = (int) ((level / (float) scale) * 100);

        // Verificar si está cargando
        boolean isCharging = status ==
                BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL;

        // Actualizar UI
        updateBatteryUI(battery, isCharging);
    }

    private void updateBatteryUI(int battery, boolean isCharging) {
        if (statusBarView == null) return;

        TextView batteryText = statusBarView
                .findViewById(R.id.tvBattery);

        if (batteryText == null) return;

        // Mostrar porcentaje + icono de carga si aplica
        if (isCharging) {
            batteryText.setText("⚡" + battery + "%");
        } else {
            batteryText.setText(battery + "%");
        }

        // Cambiar color según nivel
        if (battery <= 15) {
            batteryText.setTextColor(0xFFFF4444); // Rojo
        } else if (battery <= 30) {
            batteryText.setTextColor(0xFFFFAA00); // Naranja
        } else {
            batteryText.setTextColor(0xFFFFFFFF); // Blanco
        }
    }
}