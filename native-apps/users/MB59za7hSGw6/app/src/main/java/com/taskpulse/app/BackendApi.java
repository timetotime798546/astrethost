package com.taskpulse.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class BackendApi {

    private static final String TAG = "BackendApi";
    private static final String BASE_URL = "https://trumpledroid-api.cloudbeta28624.workers.dev";
    private static final String PREFS_NAME = "taskpulse_prefs";
    private static final String KEY_TOKEN = "auth_token";

    private final Context context;
    private final Handler mainHandler;
    private String appId;

    public interface ApiCallback {
        void onSuccess(JSONObject response);
        void onError(String errorMessage);
    }

    public interface ArrayCallback {
        void onSuccess(JSONArray records);
        void onError(String errorMessage);
    }

    public BackendApi(Context context) {
        this.context = context.getApplicationContext();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.appId = readAppIdFromMeta();
    }

    private String readAppIdFromMeta() {
        try {
            InputStream is = context.getAssets().open("app-meta.json");
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            JSONObject json = new JSONObject(sb.toString());
            return json.optString("app_id", "app_6b1a32de2fec9");
        } catch (Exception e) {
            Log.e(TAG, "Error reading app_id from app-meta.json", e);
            return "app_6b1a32de2fec9";
        }
    }

    public String getAppId() {
        return appId;
    }

    public void saveToken(String token) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_TOKEN, token).apply();
    }

    public String getToken() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_TOKEN, null);
    }

    public void clearToken() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove(KEY_TOKEN).apply();
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    public void register(final String email, final String password, final ApiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("app_id", appId);
                    body.put("email", email);
                    body.put("password", password);

                    HttpResponse res = makeHttpRequest(BASE_URL + "/register", "POST", body.toString(), null);
                    if (res.statusCode >= 200 && res.statusCode < 300) {
                        JSONObject jsonRes = new JSONObject(res.body);
                        postSuccess(callback, jsonRes);
                    } else {
                        String errMsg = parseError(res.body, "Registration failed");
                        postError(callback, errMsg);
                    }
                } catch (Exception e) {
                    postError(callback, "Connection error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void login(final String email, final String password, final ApiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("app_id", appId);
                    body.put("email", email);
                    body.put("password", password);

                    HttpResponse res = makeHttpRequest(BASE_URL + "/login", "POST", body.toString(), null);
                    if (res.statusCode >= 200 && res.statusCode < 300) {
                        JSONObject jsonRes = new JSONObject(res.body);
                        String token = jsonRes.optString("token", "");
                        if (!token.isEmpty()) {
                            saveToken(token);
                        }
                        postSuccess(callback, jsonRes);
                    } else {
                        String errMsg = parseError(res.body, "Login failed");
                        postError(callback, errMsg);
                    }
                } catch (Exception e) {
                    postError(callback, "Connection error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void requestOtp(final String email, final ApiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("app_id", appId);
                    body.put("email", email);

                    HttpResponse res = makeHttpRequest(BASE_URL + "/request-otp", "POST", body.toString(), null);
                    if (res.statusCode >= 200 && res.statusCode < 300) {
                        JSONObject jsonRes = new JSONObject(res.body);
                        postSuccess(callback, jsonRes);
                    } else {
                        String errMsg = parseError(res.body, "OTP Request failed");
                        postError(callback, errMsg);
                    }
                } catch (Exception e) {
                    postError(callback, "Connection error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void resetPassword(final String email, final String otp, final String newPassword, final ApiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("app_id", appId);
                    body.put("email", email);
                    body.put("otp", otp);
                    body.put("new_password", newPassword);

                    HttpResponse res = makeHttpRequest(BASE_URL + "/reset-password", "POST", body.toString(), null);
                    if (res.statusCode >= 200 && res.statusCode < 300) {
                        JSONObject jsonRes = new JSONObject(res.body);
                        postSuccess(callback, jsonRes);
                    } else {
                        String errMsg = parseError(res.body, "Password reset failed");
                        postError(callback, errMsg);
                    }
                } catch (Exception e) {
                    postError(callback, "Connection error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void createRecord(final String collection, final JSONObject data, final ApiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("collection", collection);
                    body.put("data", data);

                    HttpResponse res = makeHttpRequest(BASE_URL + "/data", "POST", body.toString(), getToken());
                    if (res.statusCode >= 200 && res.statusCode < 300) {
                        JSONObject jsonRes = new JSONObject(res.body);
                        postSuccess(callback, jsonRes);
                    } else {
                        String errMsg = parseError(res.body, "Failed to create record");
                        postError(callback, errMsg);
                    }
                } catch (Exception e) {
                    postError(callback, "Connection error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void readRecords(final String collection, final ArrayCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String urlStr = BASE_URL + "/data?collection=" + collection;
                    HttpResponse res = makeHttpRequest(urlStr, "GET", null, getToken());
                    if (res.statusCode >= 200 && res.statusCode < 300) {
                        JSONObject jsonRes = new JSONObject(res.body);
                        if (jsonRes.optBoolean("success", false)) {
                            JSONArray records = jsonRes.optJSONArray("records");
                            if (records == null) {
                                records = new JSONArray();
                            }
                            postSuccessArray(callback, records);
                        } else {
                            postErrorArray(callback, jsonRes.optString("error", "Failed to fetch records"));
                        }
                    } else {
                        String errMsg = parseError(res.body, "Failed to fetch records");
                        postErrorArray(callback, errMsg);
                    }
                } catch (Exception e) {
                    postErrorArray(callback, "Connection error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void updateRecord(final String recordId, final JSONObject updatedData, final ApiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("id", recordId);
                    body.put("data", updatedData);

                    HttpResponse res = makeHttpRequest(BASE_URL + "/data", "PUT", body.toString(), getToken());
                    if (res.statusCode >= 200 && res.statusCode < 300) {
                        JSONObject jsonRes = new JSONObject(res.body);
                        postSuccess(callback, jsonRes);
                    } else {
                        String errMsg = parseError(res.body, "Failed to update record");
                        postError(callback, errMsg);
                    }
                } catch (Exception e) {
                    postError(callback, "Connection error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void deleteRecord(final String recordId, final ApiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String urlStr = BASE_URL + "/data?id=" + recordId;
                    HttpResponse res = makeHttpRequest(urlStr, "DELETE", null, getToken());
                    if (res.statusCode >= 200 && res.statusCode < 300) {
                        JSONObject jsonRes = new JSONObject(res.body);
                        postSuccess(callback, jsonRes);
                    } else {
                        String errMsg = parseError(res.body, "Failed to delete record");
                        postError(callback, errMsg);
                    }
                } catch (Exception e) {
                    postError(callback, "Connection error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    public void executeAppAction(final String action, final double amount, final String purpose, final String collectionName, final ApiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("app_id", appId);
                    body.put("action", action);
                    body.put("amount", amount);
                    body.put("purpose", purpose);
                    body.put("collection_name", collectionName);

                    HttpResponse res = makeHttpRequest(BASE_URL + "/app-action", "POST", body.toString(), getToken());
                    if (res.statusCode >= 200 && res.statusCode < 300) {
                        JSONObject jsonRes = new JSONObject(res.body);
                        postSuccess(callback, jsonRes);
                    } else {
                        String errMsg = parseError(res.body, "Action failed");
                        postError(callback, errMsg);
                    }
                } catch (Exception e) {
                    postError(callback, "Connection error: " + e.getLocalizedMessage());
                }
            }
        }).start();
    }

    private static class HttpResponse {
        int statusCode;
        String body;
        HttpResponse(int statusCode, String body) {
            this.statusCode = statusCode;
            this.body = body;
        }
    }

    private HttpResponse makeHttpRequest(String urlStr, String method, String jsonBody, String token) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(12000);
        conn.setRequestProperty("Content-Type", "application/json");

        if (token != null && !token.trim().isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }

        if (jsonBody != null && !jsonBody.isEmpty()) {
            conn.setDoOutput(true);
            OutputStream os = conn.getOutputStream();
            os.write(jsonBody.getBytes("UTF-8"));
            os.flush();
            os.close();
        }

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();

        StringBuilder response = new StringBuilder();
        if (is != null) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();
        }

        return new HttpResponse(code, response.toString());
    }

    private String parseError(String responseBody, String defaultMsg) {
        try {
            if (responseBody != null && !responseBody.isEmpty()) {
                JSONObject json = new JSONObject(responseBody);
                if (json.has("error")) return json.getString("error");
                if (json.has("message")) return json.getString("message");
            }
        } catch (Exception e) {
            // Ignore parse error
        }
        return defaultMsg;
    }

    private void postSuccess(final ApiCallback callback, final JSONObject response) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (callback != null) callback.onSuccess(response);
            }
        });
    }

    private void postError(final ApiCallback callback, final String errorMessage) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (callback != null) callback.onError(errorMessage);
            }
        });
    }

    private void postSuccessArray(final ArrayCallback callback, final JSONArray records) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (callback != null) callback.onSuccess(records);
            }
        });
    }

    private void postErrorArray(final ArrayCallback callback, final String errorMessage) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (callback != null) callback.onError(errorMessage);
            }
        });
    }
}