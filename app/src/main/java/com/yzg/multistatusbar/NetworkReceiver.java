package com.yzg.multistatusbar;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiManager;
import android.view.View;
import android.widget.TextView;

public class NetworkReceiver extends BroadcastReceiver {

    private View statusBarView;
    private Context context;

    public NetworkReceiver(View statusBarView, Context context) {
        this.statusBarView = statusBarView;
        this.context = context;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        updateNetworkUI();
    }

    public void updateNetworkUI() {
        if (statusBarView == null) return;

        TextView tvNetwork = statusBarView
                .findViewById(R.id.tvNetwork);

        if (tvNetwork == null) return;

        ConnectivityManager cm = (ConnectivityManager)
                context.getSystemService(
                        Context.CONNECTIVITY_SERVICE);

        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();

        if (activeNetwork == null || !activeNetwork.isConnected()) {
            // Sin conexión
            tvNetwork.setText("✕");
            tvNetwork.setTextColor(0xFFFF4444);
            return;
        }

        if (activeNetwork.getType() ==
                ConnectivityManager.TYPE_WIFI) {
            // Conectado por WiFi
            int wifiLevel = getWifiLevel();
            tvNetwork.setText(getWifiIcon(wifiLevel));
            tvNetwork.setTextColor(0xFFFFFFFF);

        } else if (activeNetwork.getType() ==
                ConnectivityManager.TYPE_MOBILE) {
            // Conectado por datos móviles
            String dataType = getDataType(activeNetwork);
            tvNetwork.setText(dataType);
            tvNetwork.setTextColor(0xFFFFFFFF);
        }
    }

    // Obtener nivel de señal WiFi (0-4)
    private int getWifiLevel() {
        WifiManager wifiManager = (WifiManager)
                context.getApplicationContext()
                .getSystemService(Context.WIFI_SERVICE);
        int rssi = wifiManager.getConnectionInfo().getRssi();
        return WifiManager.calculateSignalLevel(rssi, 5);
    }

    // Icono WiFi según nivel
    private String getWifiIcon(int level) {
        switch (level) {
            case 4: return "▲▲▲";
            case 3: return "▲▲";
            case 2: return "▲";
            case 1: return "△";
            default: return "✕";
        }
    }

    // Tipo de datos móviles
    private String getDataType(NetworkInfo info) {
        switch (info.getSubtype()) {
            case 13: // LTE
                return "4G";
            case 15: // HSPAP
                return "H+";
            case 11: // iDen
            case 14: // eHRPD
                return "3G";
            case 20: // NR
                return "5G";
            default:
                return "2G";
        }
    }
}