package com.khatabookledger.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class BackendApi {

    private static final String BASE_URL = "https://trumpledroid-api.cloudbeta28624.workers.dev";
    private static final String PREF_NAME = "KhataBookPrefs";
    private static final String KEY_TOKEN = "auth_token";

    private Context context;
    private Handler mainHandler;
    private String appId;

    public interface ApiCallback {
        void onSuccess(JSONObject response);
        void onError(String errorMessage);
    }

    public BackendApi(Context context) {
        this.context = context.getApplicationContext();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.appId = loadAppIdFromAssets();
    }

    private String loadAppIdFromAssets() {
        try {
            InputStream is = context.getAssets().open("app-meta.json");
            BufferedReader reader = new BufferedReader(new InputStreamReader(is));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            JSONObject obj = new JSONObject(sb.toString());
            return obj.optString("app_id", "khatabookledger_app_v1");
        } catch (Exception e) {
            return "khatabookledger_app_v1";
        }
    }

    public String getAppId() {
        return appId;
    }

    public String getToken() {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_TOKEN, null);
    }

    public void saveToken(String token) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_TOKEN, token).apply();
    }

    public void clearToken() {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove(KEY_TOKEN).apply();
    }

    public boolean isLoggedIn() {
        return getToken() != null && !getToken().isEmpty();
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

                    makeHttpRequest(BASE_URL + "/register", "POST", body.toString(), false, new ApiCallback() {
                        @Override
                        public void onSuccess(JSONObject response) {
                            postSuccess(callback, response);
                        }

                        @Override
                        public void onError(String errorMessage) {
                            postError(callback, errorMessage);
                        }
                    });
                } catch (Exception e) {
                    postError(callback, "Registration error: " + e.getMessage());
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

                    makeHttpRequest(BASE_URL + "/login", "POST", body.toString(), false, new ApiCallback() {
                        @Override
                        public void onSuccess(JSONObject response) {
                            try {
                                if (response.has("token")) {
                                    saveToken(response.getString("token"));
                                }
                                postSuccess(callback, response);
                            } catch (Exception e) {
                                postError(callback, "Token parsing error");
                            }
                        }

                        @Override
                        public void onError(String errorMessage) {
                            postError(callback, errorMessage);
                        }
                    });
                } catch (Exception e) {
                    postError(callback, "Login error: " + e.getMessage());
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

                    makeHttpRequest(BASE_URL + "/request-otp", "POST", body.toString(), false, callback);
                } catch (Exception e) {
                    postError(callback, "OTP request error: " + e.getMessage());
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

                    makeHttpRequest(BASE_URL + "/reset-password", "POST", body.toString(), false, callback);
                } catch (Exception e) {
                    postError(callback, "Reset password error: " + e.getMessage());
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

                    makeHttpRequest(BASE_URL + "/data", "POST", body.toString(), true, callback);
                } catch (Exception e) {
                    postError(callback, "Create error: " + e.getMessage());
                }
            }
        }).start();
    }

    public void getRecords(final String collection, final ApiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String url = BASE_URL + "/data?collection=" + collection;
                makeHttpRequest(url, "GET", null, true, callback);
            }
        }).start();
    }

    public void deleteRecord(final String recordId, final ApiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String url = BASE_URL + "/data?id=" + recordId;
                makeHttpRequest(url, "DELETE", null, true, callback);
            }
        }).start();
    }

    private void makeHttpRequest(String urlStr, String method, String jsonBody, boolean useAuth, final ApiCallback callback) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);

            if (useAuth) {
                String token = getToken();
                if (token != null) {
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                }
            }

            if (jsonBody != null && !jsonBody.isEmpty() && (method.equals("POST") || method.equals("PUT"))) {
                conn.setDoOutput(true);
                OutputStream os = conn.getOutputStream();
                os.write(jsonBody.getBytes("UTF-8"));
                os.flush();
                os.close();
            }

            int responseCode = conn.getResponseCode();
            InputStream is = (responseCode >= 200 && responseCode < 300) ? conn.getInputStream() : conn.getErrorStream();

            BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder responseBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                responseBuilder.append(line);
            }
            reader.close();

            String responseStr = responseBuilder.toString();
            JSONObject jsonResponse;
            if (responseStr.trim().startsWith("{")) {
                jsonResponse = new JSONObject(responseStr);
            } else {
                jsonResponse = new JSONObject();
                jsonResponse.put("raw_response", responseStr);
            }

            if (responseCode >= 200 && responseCode < 300) {
                postSuccess(callback, jsonResponse);
            } else {
                String errorMsg = jsonResponse.optString("error", jsonResponse.optString("message", "HTTP Error " + responseCode));
                postError(callback, errorMsg);
            }

        } catch (Exception e) {
            postError(callback, "Network error: " + e.getLocalizedMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private void postSuccess(final ApiCallback callback, final JSONObject response) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (callback != null) {
                    callback.onSuccess(response);
                }
            }
        });
    }

    private void postError(final ApiCallback callback, final String message) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (callback != null) {
                    callback.onError(message);
                }
            }
        });
    }
}