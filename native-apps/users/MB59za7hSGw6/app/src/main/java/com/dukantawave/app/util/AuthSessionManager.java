package com.dukantawave.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.dukantawave.app.model.AuthSession;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.Charset;
import java.security.MessageDigest;

public class AuthSessionManager {

    private static final String PREF_NAME = "dukantawave_auth_session";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_ROLE = "role";
    private static final String KEY_NAME = "name";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_LOGIN_ID = "login_id";
    private static final String KEY_STATUS = "status";
    private static final String KEY_OFFLINE_USERS_JSON = "offline_users_json";

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static void saveSession(Context context, AuthSession session) {
        if (session == null) return;
        prefs(context).edit()
                .putBoolean(KEY_LOGGED_IN, session.isLoggedIn())
                .putLong(KEY_USER_ID, session.getUserId())
                .putString(KEY_ROLE, session.getRole())
                .putString(KEY_NAME, session.getName())
                .putString(KEY_PHONE, session.getPhone())
                .putString(KEY_EMAIL, session.getEmail())
                .putString(KEY_LOGIN_ID, session.getLoginId())
                .putString(KEY_STATUS, session.getStatus())
                .apply();
    }

    public static AuthSession getSession(Context context) {
        SharedPreferences p = prefs(context);
        AuthSession s = new AuthSession();
        s.setLoggedIn(p.getBoolean(KEY_LOGGED_IN, false));
        s.setUserId(p.getLong(KEY_USER_ID, 0L));
        s.setRole(p.getString(KEY_ROLE, AuthSession.ROLE_ADMIN));
        s.setName(p.getString(KEY_NAME, ""));
        s.setPhone(p.getString(KEY_PHONE, ""));
        s.setEmail(p.getString(KEY_EMAIL, ""));
        s.setLoginId(p.getString(KEY_LOGIN_ID, ""));
        s.setStatus(p.getString(KEY_STATUS, "active"));
        return s;
    }

    public static boolean isLoggedIn(Context context) {
        AuthSession s = getSession(context);
        return s.isLoggedIn() && s.getUserId() > 0;
    }

    public static boolean isAdmin(Context context) {
        AuthSession s = getSession(context);
        return s.isLoggedIn() && s.isAdmin();
    }

    public static boolean isStaff(Context context) {
        AuthSession s = getSession(context);
        return s.isLoggedIn() && s.isStaff();
    }

    public static void updateAdminEmail(Context context, String newEmail) {
        AuthSession s = getSession(context);
        if (!s.isLoggedIn()) return;
        s.setEmail(newEmail != null ? newEmail.trim() : "");
        saveSession(context, s);
    }

    public static void clearSession(Context context) {
        prefs(context).edit()
                .putBoolean(KEY_LOGGED_IN, false)
                .remove(KEY_USER_ID)
                .remove(KEY_ROLE)
                .remove(KEY_NAME)
                .remove(KEY_PHONE)
                .remove(KEY_EMAIL)
                .remove(KEY_LOGIN_ID)
                .remove(KEY_STATUS)
                .apply();
    }

    public static void cacheOfflineCredentials(Context context, AuthSession session, String rawPassword) {
        if (session == null || rawPassword == null || session.getLoginId().length() == 0) return;
        try {
            String hash = sha256(rawPassword);
            JSONArray arr = new JSONArray(prefs(context).getString(KEY_OFFLINE_USERS_JSON, "[]"));
            JSONArray next = new JSONArray();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                if (!session.getLoginId().equalsIgnoreCase(obj.optString("login_id"))) {
                    next.put(obj);
                }
            }
            JSONObject entry = new JSONObject();
            entry.put("id", session.getUserId());
            entry.put("role", session.getRole());
            entry.put("name", session.getName());
            entry.put("phone", session.getPhone());
            entry.put("email", session.getEmail());
            entry.put("login_id", session.getLoginId());
            entry.put("status", session.getStatus());
            entry.put("pw_hash", hash);
            next.put(entry);
            prefs(context).edit().putString(KEY_OFFLINE_USERS_JSON, next.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static AuthSession tryOfflineLogin(Context context, String loginId, String rawPassword) {
        if (loginId == null || rawPassword == null) return null;
        String cleanLogin = loginId.trim();
        if (cleanLogin.length() == 0 || rawPassword.length() == 0) return null;
        try {
            String hash = sha256(rawPassword);
            JSONArray arr = new JSONArray(prefs(context).getString(KEY_OFFLINE_USERS_JSON, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                String storedLogin = obj.optString("login_id");
                String storedEmail = obj.optString("email");
                String storedPhone = obj.optString("phone");
                boolean idMatch = cleanLogin.equalsIgnoreCase(storedLogin)
                        || (storedEmail.length() > 0 && cleanLogin.equalsIgnoreCase(storedEmail))
                        || (storedPhone.length() > 0 && cleanLogin.equals(storedPhone));
                if (idMatch && hash.equals(obj.optString("pw_hash"))) {
                    if ("inactive".equalsIgnoreCase(obj.optString("status"))) {
                        return null;
                    }
                    AuthSession s = new AuthSession();
                    s.setLoggedIn(true);
                    s.setUserId(obj.optLong("id", 0));
                    s.setRole(obj.optString("role", AuthSession.ROLE_STAFF));
                    s.setName(obj.optString("name", ""));
                    s.setPhone(storedPhone);
                    s.setEmail(storedEmail);
                    s.setLoginId(storedLogin);
                    s.setStatus(obj.optString("status", "active"));
                    return s;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String sha256(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(input.getBytes(Charset.forName("UTF-8")));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digest.length; i++) {
            String hex = Integer.toHexString(0xff & digest[i]);
            if (hex.length() == 1) sb.append('0');
            sb.append(hex);
        }
        return sb.toString();
    }
}
