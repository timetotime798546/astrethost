package com.smartshop.stockmanager.license;

import android.content.Context;
import android.os.SystemClock;

import org.json.JSONObject;

import java.util.Locale;

/**
 * Manages the one-time 15-minute free trial and delegates lifetime activation checks to ActivationManager.
 * - Trial state is stored via KeystoreVault (internal filesDir + vault prefs),
 *   isolated from SQLite BackupRestoreManager and app cache directories.
 * - Handles device wall-clock forward/backward shifts safely using monotonic elapsedRealtime floors.
 */
public class TrialActivationManager {

    public static final long TRIAL_DURATION_MS = 15L * 60L * 1000L; // 15 minutes

    private static final String FILE_TRIAL = "trial_state.dat";
    private static final String PREF_TRIAL = "ts_blob_v1";

    private static long lastPersistRealtimeMs = 0L;

    public static final class TrialState {
        public long startWallMs;
        public long expiryWallMs;
        public long lastSeenWallMs;
        public long lastElapsedRealtimeMs;
        public long consumedMs;
        public boolean expired;
        public boolean clockRollbackDetected;
    }

    public static synchronized TrialState ensureTrialInitialized(Context context) {
        TrialState state = loadTrialState(context);
        long nowWall = System.currentTimeMillis();
        long nowRt = SystemClock.elapsedRealtime();

        if (state == null) {
            state = new TrialState();
            state.startWallMs = nowWall;
            state.expiryWallMs = nowWall + TRIAL_DURATION_MS;
            state.lastSeenWallMs = nowWall;
            state.lastElapsedRealtimeMs = nowRt;
            state.consumedMs = 0L;
            state.expired = false;
            state.clockRollbackDetected = false;
            saveTrialState(context, state);
            lastPersistRealtimeMs = nowRt;
            return state;
        }

        return updateTrialProgress(context, state, nowWall, nowRt, false);
    }

    public static synchronized TrialState refreshAndGetTrialState(Context context) {
        TrialState state = loadTrialState(context);
        if (state == null) {
            return ensureTrialInitialized(context);
        }
        return updateTrialProgress(
                context, state, System.currentTimeMillis(), SystemClock.elapsedRealtime(), false);
    }

    public static synchronized void persistTrialSnapshot(Context context) {
        if (isLifetimeActivated(context)) return;
        TrialState state = loadTrialState(context);
        if (state != null) {
            updateTrialProgress(
                    context, state, System.currentTimeMillis(), SystemClock.elapsedRealtime(), true);
        }
    }

    private static TrialState updateTrialProgress(
            Context context, TrialState state, long nowWall, long nowRt, boolean forceSave) {
        if (state.expired) {
            return state;
        }

        long deltaWall = nowWall - state.lastSeenWallMs;
        long deltaRt = (nowRt >= state.lastElapsedRealtimeMs)
                ? (nowRt - state.lastElapsedRealtimeMs)
                : 0L;

        // Detect backward wall-clock tampering (> 10 seconds backwards)
        if (deltaWall < -10000L) {
            state.clockRollbackDetected = true;
            state.consumedMs += Math.max(0L, deltaRt);
            long remainingFromConsumed = Math.max(0L, TRIAL_DURATION_MS - state.consumedMs);
            state.expiryWallMs = nowWall + remainingFromConsumed;
            state.lastSeenWallMs = nowWall;
        } else {
            long forwardWall = Math.max(0L, deltaWall);
            long stepMs = Math.max(forwardWall, deltaRt);
            state.consumedMs += stepMs;
            if (nowWall > state.lastSeenWallMs) {
                state.lastSeenWallMs = nowWall;
            }
        }

        state.lastElapsedRealtimeMs = nowRt;

        long remainingByWall = state.expiryWallMs - state.lastSeenWallMs;
        long remainingByConsumed = TRIAL_DURATION_MS - state.consumedMs;
        long effectiveRemaining = Math.min(remainingByWall, remainingByConsumed);

        if (effectiveRemaining <= 0L || state.consumedMs >= TRIAL_DURATION_MS) {
            state.expired = true;
            state.consumedMs = TRIAL_DURATION_MS;
            saveTrialState(context, state);
            lastPersistRealtimeMs = nowRt;
            return state;
        }

        if (forceSave || state.clockRollbackDetected || (nowRt - lastPersistRealtimeMs) >= 10000L) {
            saveTrialState(context, state);
            lastPersistRealtimeMs = nowRt;
        }
        return state;
    }

    public static long getRemainingTrialMs(Context context) {
        TrialState state = refreshAndGetTrialState(context);
        if (state.expired) {
            return 0L;
        }
        long byWall = state.expiryWallMs - state.lastSeenWallMs;
        long byConsumed = TRIAL_DURATION_MS - state.consumedMs;
        long remaining = Math.min(byWall, byConsumed);
        return remaining > 0L ? remaining : 0L;
    }

    public static boolean isTrialExpired(Context context) {
        return getRemainingTrialMs(context) <= 0L;
    }

    public static boolean isLifetimeActivated(Context context) {
        return ActivationManager.isLifetimeActivated(context);
    }

    public static boolean isAccessAllowed(Context context) {
        if (ActivationManager.isLifetimeActivated(context)) {
            return true;
        }
        return !isTrialExpired(context);
    }

    public static boolean activateWithKey(Context context, String rawKey) {
        return ActivationManager.activateWithKey(context, rawKey);
    }

    public static String formatCountdown(long remainingMs) {
        long clamped = Math.max(0L, remainingMs);
        long totalSeconds = (clamped + 999L) / 1000L;
        if (clamped == 0L) totalSeconds = 0L;
        long mins = totalSeconds / 60L;
        long secs = totalSeconds % 60L;
        return String.format(Locale.US, "%02d:%02d", mins, secs);
    }

    private static TrialState loadTrialState(Context context) {
        byte[] raw = KeystoreVault.loadAndDecrypt(context, FILE_TRIAL, PREF_TRIAL);
        if (raw == null || raw.length == 0) {
            return null;
        }
        try {
            JSONObject obj = new JSONObject(new String(raw, "UTF-8"));
            TrialState s = new TrialState();
            s.startWallMs = obj.getLong("start_wall");
            s.expiryWallMs = obj.getLong("expiry_wall");
            s.lastSeenWallMs = obj.getLong("last_seen_wall");
            s.lastElapsedRealtimeMs = obj.optLong("last_rt", SystemClock.elapsedRealtime());
            s.consumedMs = obj.optLong("consumed_ms", 0L);
            s.expired = obj.optBoolean("expired", false);
            s.clockRollbackDetected = obj.optBoolean("rollback", false);
            return s;
        } catch (Exception e) {
            TrialState failed = new TrialState();
            failed.expired = true;
            failed.consumedMs = TRIAL_DURATION_MS;
            return failed;
        }
    }

    private static void saveTrialState(Context context, TrialState s) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("start_wall", s.startWallMs);
            obj.put("expiry_wall", s.expiryWallMs);
            obj.put("last_seen_wall", s.lastSeenWallMs);
            obj.put("last_rt", s.lastElapsedRealtimeMs);
            obj.put("consumed_ms", s.consumedMs);
            obj.put("expired", s.expired);
            obj.put("rollback", s.clockRollbackDetected);
            KeystoreVault.encryptAndStore(
                    context, FILE_TRIAL, PREF_TRIAL, obj.toString().getBytes("UTF-8"));
        } catch (Exception ignored) {
        }
    }
}
