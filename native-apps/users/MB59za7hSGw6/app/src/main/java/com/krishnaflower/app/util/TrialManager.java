package com.krishnaflower.app.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import com.krishnaflower.app.config.AppDefaults;

import java.util.Locale;

public final class TrialManager {

    private static final String PREFS_NAME = "krishna_flower_license_prefs";
    private static final String KEY_LIFETIME_ACTIVATED = "is_lifetime_activated";
    private static final String KEY_TRIAL_INITIALIZED = "trial_initialized";
    private static final String KEY_TRIAL_START_WALL = "trial_start_wall_ms";
    private static final String KEY_LAST_SEEN_WALL = "last_seen_wall_ms";
    private static final String KEY_LAST_ELAPSED_REALTIME = "last_elapsed_realtime_ms";
    private static final String KEY_ACCUMULATED_MS = "accumulated_elapsed_ms";
    private static final String KEY_TRIAL_EXPIRED_LOCK = "is_trial_expired_permanently";

    public static final long TRIAL_DURATION_MS = 15L * 60L * 1000L; // 15 minutes = 900,000 ms
    public static final String LIFETIME_ACTIVATION_KEY = AppDefaults.LIFETIME_ACTIVATION_KEY;

    private TrialManager() {
    }

    public static synchronized void initTrialIfNeeded(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_TRIAL_INITIALIZED, false)) {
            long wallNow = System.currentTimeMillis();
            long uptimeNow = SystemClock.elapsedRealtime();
            prefs.edit()
                    .putBoolean(KEY_TRIAL_INITIALIZED, true)
                    .putLong(KEY_TRIAL_START_WALL, wallNow)
                    .putLong(KEY_LAST_SEEN_WALL, wallNow)
                    .putLong(KEY_LAST_ELAPSED_REALTIME, uptimeNow)
                    .putLong(KEY_ACCUMULATED_MS, 0L)
                    .putBoolean(KEY_TRIAL_EXPIRED_LOCK, false)
                    .apply();
        }
    }

    public static boolean isLifetimeActivated(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_LIFETIME_ACTIVATED, false);
    }

    public static synchronized long getRemainingTrialMs(Context context) {
        initTrialIfNeeded(context);
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        if (prefs.getBoolean(KEY_LIFETIME_ACTIVATED, false)) {
            return TRIAL_DURATION_MS;
        }
        if (prefs.getBoolean(KEY_TRIAL_EXPIRED_LOCK, false)) {
            return 0L;
        }

        long wallNow = System.currentTimeMillis();
        long uptimeNow = SystemClock.elapsedRealtime();

        long lastSeenWall = prefs.getLong(KEY_LAST_SEEN_WALL, wallNow);
        long lastElapsed = prefs.getLong(KEY_LAST_ELAPSED_REALTIME, uptimeNow);
        long accumulated = prefs.getLong(KEY_ACCUMULATED_MS, 0L);

        long deltaMs = 0L;
        if (uptimeNow >= lastElapsed) {
            // Same boot session: monotonic clock cannot be rolled back by user
            long monotonicDelta = uptimeNow - lastElapsed;
            long wallDelta = wallNow >= lastSeenWall ? (wallNow - lastSeenWall) : 0L;
            deltaMs = Math.max(monotonicDelta, wallDelta);
        } else {
            // Device rebooted since last check
            if (wallNow >= lastSeenWall) {
                deltaMs = wallNow - lastSeenWall;
            } else {
                // System clock was rolled back across reboot; do not refund time and add current uptime
                deltaMs = Math.max(0L, uptimeNow);
            }
        }

        accumulated += Math.max(0L, deltaMs);

        boolean expired = accumulated >= TRIAL_DURATION_MS;
        long nextLastWall = wallNow >= lastSeenWall ? wallNow : lastSeenWall;

        prefs.edit()
                .putLong(KEY_ACCUMULATED_MS, Math.min(accumulated, TRIAL_DURATION_MS))
                .putLong(KEY_LAST_SEEN_WALL, nextLastWall)
                .putLong(KEY_LAST_ELAPSED_REALTIME, uptimeNow)
                .putBoolean(KEY_TRIAL_EXPIRED_LOCK, expired)
                .apply();

        long remaining = TRIAL_DURATION_MS - accumulated;
        return remaining > 0L ? remaining : 0L;
    }

    public static boolean isTrialExpired(Context context) {
        if (isLifetimeActivated(context)) {
            return false;
        }
        return getRemainingTrialMs(context) <= 0L;
    }

    public static boolean activateWithKey(Context context, String rawInput) {
        if (rawInput == null) {
            return false;
        }
        String trimmed = rawInput.trim();
        if (LIFETIME_ACTIVATION_KEY.equals(trimmed)) {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit()
                    .putBoolean(KEY_LIFETIME_ACTIVATED, true)
                    .putBoolean(KEY_TRIAL_EXPIRED_LOCK, false)
                    .apply();
            return true;
        }
        return false;
    }

    public static String formatRemainingTime(long remainingMs) {
        if (remainingMs <= 0L) {
            return "00:00";
        }
        long totalSeconds = (remainingMs + 999L) / 1000L;
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(Locale.US, "%02d:%02d", minutes, seconds);
    }
}
