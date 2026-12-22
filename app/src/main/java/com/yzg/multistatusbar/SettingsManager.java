package com.yzg.multistatusbar;

import android.content.Context;
import android.content.SharedPreferences;

public class SettingsManager {

    private static final String PREFS_NAME = "msb_prefs";
    private SharedPreferences prefs;
    private SharedPreferences.Editor editor;

    public SettingsManager(Context context) {
        prefs = context.getSharedPreferences(
                PREFS_NAME, Context.MODE_PRIVATE);
        editor = prefs.edit();
    }

    // ==========================================
    // SERVICIO
    // ==========================================

    public void setServiceActive(boolean active) {
        editor.putBoolean("service_active", active);
        editor.apply();
    }

    public boolean isServiceActive() {
        return prefs.getBoolean("service_active", false);
    }

    // ==========================================
    // APARIENCIA
    // ==========================================

    // Transparencia del fondo (0-255)
    public void setBackgroundAlpha(int alpha) {
        editor.putInt("bg_alpha", alpha);
        editor.apply();
    }

    public int getBackgroundAlpha() {
        return prefs.getInt("bg_alpha", 0); // Default transparente
    }

    // Color de iconos automático según fondo
    public void setAutoIconColor(boolean auto) {
        editor.putBoolean("auto_icon_color", auto);
        editor.apply();
    }

    public boolean isAutoIconColor() {
        return prefs.getBoolean("auto_icon_color", true);
    }

    // Color manual de iconos
    public void setIconColor(int color) {
        editor.putInt("icon_color", color);
        editor.apply();
    }

    public int getIconColor() {
        return prefs.getInt("icon_color", 0xFFFFFFFF); // Default blanco
    }

    // ==========================================
    // VISIBILIDAD
    // ==========================================

    // Ocultar en pantalla completa
    public void setHideFullscreen(boolean hide) {
        editor.putBoolean("hide_fullscreen", hide);
        editor.apply();
    }

    public boolean isHideFullscreen() {
        return prefs.getBoolean("hide_fullscreen", true);
    }

    // Ocultar en juegos
    public void setHideInGames(boolean hide) {
        editor.putBoolean("hide_games", hide);
        editor.apply();
    }

    public boolean isHideInGames() {
        return prefs.getBoolean("hide_games", true);
    }

    // ==========================================
    // ELEMENTOS VISIBLES
    // ==========================================

    public void setShowBattery(boolean show) {
        editor.putBoolean("show_battery", show);
        editor.apply();
    }

    public boolean isShowBattery() {
        return prefs.getBoolean("show_battery", true);
    }

    public void setShowNetwork(boolean show) {
        editor.putBoolean("show_network", show);
        editor.apply();
    }

    public boolean isShowNetwork() {
        return prefs.getBoolean("show_network", true);
    }

    public void setShowClock(boolean show) {
        editor.putBoolean("show_clock", show);
        editor.apply();
    }

    public boolean isShowClock() {
        return prefs.getBoolean("show_clock", true);
    }

    public void setShowNotifications(boolean show) {
        editor.putBoolean("show_notifications", show);
        editor.apply();
    }

    public boolean isShowNotifications() {
        return prefs.getBoolean("show_notifications", true);
    }

    // ==========================================
    // RELOJ
    // ==========================================

    public void setClockFormat24h(boolean is24h) {
        editor.putBoolean("clock_24h", is24h);
        editor.apply();
    }

    public boolean isClockFormat24h() {
        return prefs.getBoolean("clock_24h", true);
    }

    public void setClockPosition(int position) {
        // 0 = izquierda, 1 = centro, 2 = derecha
        editor.putInt("clock_position", position);
        editor.apply();
    }

    public int getClockPosition() {
        return prefs.getInt("clock_position", 0); // Default izquierda
    }

    // ==========================================
    // RESET
    // ==========================================

    public void resetAll() {
        editor.clear();
        editor.apply();
    }
}