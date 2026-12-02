package com.smartshop.stockmanager.license;

import android.content.Context;

import org.json.JSONObject;

import java.util.Locale;

/**
 * Offline Lifetime Activation Manager.
 * Uses one universal offline activation key for all customers.
 */
public class ActivationManager {

    public static final String UNIVERSAL_ACTIVATION_KEY = "AV15LF-LIFE-2026-1500";

    private static final String FILE_LICENSE = "license_token.dat";
    private static final String PREF_LICENSE = "lic_blob_v1";

    public static String normalizeKey(String rawKey) {
        if (rawKey == null) {
            return "";
        }
        return rawKey.trim().toUpperCase(Locale.US);
    }

    public static boolean validateKey(String rawKey) {
        String normalized = normalizeKey(rawKey);
        if (normalized.length() != UNIVERSAL_ACTIVATION_KEY.length()) {
            return false;
        }
        return constantTimeEquals(normalized, UNIVERSAL_ACTIVATION_KEY);
    }

    public static synchronized boolean activateWithKey(Context context, String rawKey) {
        if (context == null || !validateKey(rawKey)) {
            return false;
        }
        try {
            JSONObject obj = new JSONObject();
            obj.put("license_key", UNIVERSAL_ACTIVATION_KEY);
            obj.put("activated_at", System.currentTimeMillis());
            return KeystoreVault.encryptAndStore(
                    context, FILE_LICENSE, PREF_LICENSE, obj.toString().getBytes("UTF-8"));
        } catch (Exception e) {
            return false;
        }
    }

    public static synchronized boolean isLifetimeActivated(Context context) {
        if (context == null) {
            return false;
        }
        byte[] raw = KeystoreVault.loadAndDecrypt(context, FILE_LICENSE, PREF_LICENSE);
        if (raw == null || raw.length == 0) {
            return false;
        }
        try {
            JSONObject obj = new JSONObject(new String(raw, "UTF-8"));
            String storedKey = obj.optString("license_key", "");
            return validateKey(storedKey);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            diff |= (a.charAt(i) ^ b.charAt(i));
        }
        return diff == 0;
    }
}
