package com.dukantawave.app.api;

import android.os.Handler;
import android.os.Looper;

import com.dukantawave.app.model.AuthSession;
import com.dukantawave.app.model.Customer;
import com.dukantawave.app.model.Staff;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WorkerApiClient {

    public static final String BASE_URL = "https://staffmanageapi629902.staffmanager099.workers.dev";
    public static final int MAX_STAFF_MEMBERS = 50;
    public static final String CODE_LIMIT_50_REACHED = "LIMIT_50_REACHED";

    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final Charset UTF8 = Charset.forName("UTF-8");

    public static class ApiResult {
        public boolean success;
        public boolean networkError;
        public int httpCode;
        public String errorMessage = "";
        public String errorCode = "";
        public JSONObject json;
    }

    public static class StaffListResponse {
        public boolean success;
        public boolean networkError;
        public String errorMessage = "";
        public List<Staff> staffList = new ArrayList<Staff>();
        public int totalMembers;
        public int maxMembers = MAX_STAFF_MEMBERS;
    }

    public static class CustomerListResponse {
        public boolean success;
        public boolean networkError;
        public String errorMessage = "";
        public List<Customer> customers = new ArrayList<Customer>();
        public int totalCustomers;
        public int cashCount;
        public int onlineCount;
    }

    public interface ApiCallback {
        void onComplete(ApiResult result);
    }

    public interface StaffListCallback {
        void onComplete(StaffListResponse response);
    }

    public interface CustomerListCallback {
        void onComplete(CustomerListResponse response);
    }

    public static void login(final String loginId, final String password, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("login_id", loginId != null ? loginId.trim() : "");
                    body.put("password", password != null ? password : "");
                    postResult(cb, request("POST", "/auth/login", body));
                } catch (Exception e) {
                    postError(cb, e.getMessage(), true);
                }
            }
        });
    }

    public static void logout(final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                ApiResult r = request("POST", "/auth/logout", new JSONObject());
                postResult(cb, r);
            }
        });
    }

    public static void updateAdminEmail(final String adminId, final String email, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("admin_id", (adminId != null && adminId.trim().length() > 0) ? adminId.trim() : "admin");
                    body.put("email", email != null ? email.trim() : "");
                    postResult(cb, request("PUT", "/auth/admin/email", body));
                } catch (Exception e) {
                    postError(cb, e.getMessage(), true);
                }
            }
        });
    }

    public static void sendAdminResetCode(final String adminId, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("admin_id", (adminId != null && adminId.trim().length() > 0) ? adminId.trim() : "admin");
                    postResult(cb, request("POST", "/auth/admin/send-reset-code", body));
                } catch (Exception e) {
                    postError(cb, e.getMessage(), true);
                }
            }
        });
    }

    public static void resetAdminPassword(final String adminId, final String code, final String newPassword, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("admin_id", (adminId != null && adminId.trim().length() > 0) ? adminId.trim() : "admin");
                    body.put("code", code != null ? code.trim() : "");
                    body.put("new_password", newPassword != null ? newPassword : "");
                    postResult(cb, request("POST", "/auth/admin/reset-password", body));
                } catch (Exception e) {
                    postError(cb, e.getMessage(), true);
                }
            }
        });
    }

    public static void fetchStaff(final StaffListCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                final StaffListResponse out = new StaffListResponse();
                ApiResult res = request("GET", "/staff", null);
                out.networkError = res.networkError;
                out.errorMessage = res.errorMessage;
                if (res.success && res.json != null) {
                    out.success = true;
                    out.totalMembers = res.json.optInt("total_members", 0);
                    out.maxMembers = res.json.optInt("max_members", MAX_STAFF_MEMBERS);
                    JSONArray arr = res.json.optJSONArray("staff");
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.optJSONObject(i);
                            if (o == null) continue;
                            Staff s = new Staff();
                            s.setRemoteId(o.optLong("id", 0));
                            s.setRole(o.optString("role", AuthSession.ROLE_STAFF));
                            s.setName(o.optString("name", ""));
                            s.setMobile(o.optString("phone", ""));
                            s.setEmail(o.isNull("email") ? "" : o.optString("email", ""));
                            s.setLoginId(o.optString("login_id", ""));
                            s.setStatus("inactive".equalsIgnoreCase(o.optString("status", "active"))
                                    ? Staff.STATUS_INACTIVE : Staff.STATUS_ACTIVE);
                            out.staffList.add(s);
                        }
                        if (out.totalMembers == 0) {
                            out.totalMembers = out.staffList.size();
                        }
                    }
                }
                MAIN_HANDLER.post(new Runnable() {
                    @Override
                    public void run() {
                        if (cb != null) cb.onComplete(out);
                    }
                });
            }
        });
    }

    public static void createStaff(final Staff staff, final String password, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("name", staff.getName());
                    body.put("phone", staff.getMobile());
                    body.put("email", staff.getEmail().length() > 0 ? staff.getEmail() : JSONObject.NULL);
                    body.put("login_id", staff.getLoginId().length() > 0 ? staff.getLoginId() : staff.getMobile());
                    body.put("password", password != null ? password : "");
                    body.put("status", staff.isActive() ? "active" : "inactive");
                    postResult(cb, request("POST", "/staff", body));
                } catch (Exception e) {
                    postError(cb, e.getMessage(), true);
                }
            }
        });
    }

    public static void updateStaff(final long remoteId, final Staff staff, final String optionalPassword, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("name", staff.getName());
                    body.put("phone", staff.getMobile());
                    body.put("email", staff.getEmail().length() > 0 ? staff.getEmail() : JSONObject.NULL);
                    body.put("login_id", staff.getLoginId().length() > 0 ? staff.getLoginId() : staff.getMobile());
                    body.put("status", staff.isActive() ? "active" : "inactive");
                    if (optionalPassword != null && optionalPassword.trim().length() > 0) {
                        body.put("password", optionalPassword.trim());
                    }
                    postResult(cb, request("PUT", "/staff/" + remoteId, body));
                } catch (Exception e) {
                    postError(cb, e.getMessage(), true);
                }
            }
        });
    }

    public static void deleteStaff(final long remoteId, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                postResult(cb, request("DELETE", "/staff/" + remoteId, null));
            }
        });
    }

    public static void recordStaffPayment(final long remoteStaffId, final double amount, final String paymentMode,
                                          final String paymentDate, final String note, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("amount", amount);
                    body.put("payment_mode", paymentMode);
                    body.put("payment_date", paymentDate);
                    body.put("note", note != null ? note : "");
                    postResult(cb, request("POST", "/staff/" + remoteStaffId + "/payment", body));
                } catch (Exception e) {
                    postError(cb, e.getMessage(), true);
                }
            }
        });
    }

    public static void fetchCustomers(final AuthSession session, final CustomerListCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                final CustomerListResponse out = new CustomerListResponse();
                String path = "/customers";
                if (session != null && session.isStaff()) {
                    path += "?role=staff&member_id=" + session.getUserId();
                }
                ApiResult res = request("GET", path, null);
                out.networkError = res.networkError;
                out.errorMessage = res.errorMessage;
                if (res.success && res.json != null) {
                    out.success = true;
                    JSONArray arr = res.json.optJSONArray("customers");
                    Map<String, Customer> dedupMap = new LinkedHashMap<String, Customer>();
                    Map<Long, String> byRemoteId = new HashMap<Long, String>();
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.optJSONObject(i);
                            if (o == null) continue;
                            Customer c = new Customer();
                            c.setRemoteId(o.optLong("id", 0));
                            c.setName(o.optString("name", ""));
                            c.setMobile(o.isNull("phone") ? "" : o.optString("phone", ""));
                            c.setEmail(o.isNull("email") ? "" : o.optString("email", ""));
                            c.setPaymentMode(o.optString("payment_mode", Customer.MODE_CASH));
                            c.setAddedByMemberId(o.optLong("added_by_member_id", 0));
                            c.setAddedByName(o.isNull("added_by_name") ? "" : o.optString("added_by_name", ""));
                            c.setSyncKey(Customer.buildSyncKey(c.getName(), c.getMobile()));

                            if (c.getRemoteId() > 0 && byRemoteId.containsKey(c.getRemoteId())) {
                                String k = byRemoteId.get(c.getRemoteId());
                                dedupMap.put(k, mergeCloudDuplicate(dedupMap.get(k), c));
                                continue;
                            }
                            String groupKey = Customer.buildDedupGroupKey(c);
                            Customer existing = dedupMap.get(groupKey);
                            if (existing != null) {
                                Customer merged = mergeCloudDuplicate(existing, c);
                                dedupMap.put(groupKey, merged);
                                if (merged.getRemoteId() > 0) {
                                    byRemoteId.put(merged.getRemoteId(), groupKey);
                                }
                            } else {
                                dedupMap.put(groupKey, c);
                                if (c.getRemoteId() > 0) {
                                    byRemoteId.put(c.getRemoteId(), groupKey);
                                }
                            }
                        }
                    }
                    out.customers.addAll(dedupMap.values());
                    int cash = 0;
                    int online = 0;
                    for (int i = 0; i < out.customers.size(); i++) {
                        if (out.customers.get(i).isOnlineMode()) {
                            online++;
                        } else {
                            cash++;
                        }
                    }
                    out.totalCustomers = out.customers.size();
                    out.cashCount = cash;
                    out.onlineCount = online;
                }
                MAIN_HANDLER.post(new Runnable() {
                    @Override
                    public void run() {
                        if (cb != null) cb.onComplete(out);
                    }
                });
            }
        });
    }

    private static Customer mergeCloudDuplicate(Customer a, Customer b) {
        if (a == null) return b;
        if (b == null) return a;
        Customer winner = b.getRemoteId() >= a.getRemoteId() ? b : a;
        Customer other = winner == b ? a : b;
        if (winner.getEmail().length() == 0 && other.getEmail().length() > 0) {
            winner.setEmail(other.getEmail());
        }
        if (winner.getAddedByMemberId() <= 0 && other.getAddedByMemberId() > 0) {
            winner.setAddedByMemberId(other.getAddedByMemberId());
        }
        if (winner.getAddedByName().length() == 0 && other.getAddedByName().length() > 0) {
            winner.setAddedByName(other.getAddedByName());
        }
        return winner;
    }

    public static void createCustomer(final Customer customer, final AuthSession session, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("name", customer.getName());
                    body.put("phone", customer.getMobile());
                    body.put("email", customer.getEmail().length() > 0 ? customer.getEmail() : JSONObject.NULL);
                    body.put("payment_mode", customer.getPaymentMode());
                    long memberId = customer.getAddedByMemberId() > 0
                            ? customer.getAddedByMemberId()
                            : (session != null ? session.getUserId() : 1L);
                    String memberName = customer.getAddedByName().length() > 0
                            ? customer.getAddedByName()
                            : (session != null ? session.getName() : "Admin");
                    body.put("added_by_member_id", memberId);
                    body.put("added_by_name", memberName);
                    postResult(cb, request("POST", "/customers", body));
                } catch (Exception e) {
                    postError(cb, e.getMessage(), true);
                }
            }
        });
    }

    public static void updateCustomer(final long remoteId, final Customer customer, final AuthSession session, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("name", customer.getName());
                    body.put("phone", customer.getMobile());
                    body.put("email", customer.getEmail().length() > 0 ? customer.getEmail() : JSONObject.NULL);
                    body.put("payment_mode", customer.getPaymentMode());
                    body.put("actor_role", session != null ? session.getRole() : AuthSession.ROLE_ADMIN);
                    body.put("actor_member_id", session != null ? session.getUserId() : 1L);
                    postResult(cb, request("PUT", "/customers/" + remoteId, body));
                } catch (Exception e) {
                    postError(cb, e.getMessage(), true);
                }
            }
        });
    }

    public static void deleteCustomer(final long remoteId, final AuthSession session, final ApiCallback cb) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String role = session != null ? session.getRole() : AuthSession.ROLE_ADMIN;
                    long memberId = session != null ? session.getUserId() : 1L;
                    String path = "/customers/" + remoteId
                            + "?actor_role=" + URLEncoder.encode(role, "UTF-8")
                            + "&actor_member_id=" + memberId;
                    postResult(cb, request("DELETE", path, null));
                } catch (Exception e) {
                    postError(cb, e.getMessage(), true);
                }
            }
        });
    }

    public static AuthSession parseUserFromLogin(JSONObject json) {
        if (json == null) return null;
        JSONObject u = json.optJSONObject("user");
        if (u == null) return null;
        AuthSession s = new AuthSession();
        s.setLoggedIn(true);
        s.setUserId(u.optLong("id", 0));
        s.setRole(u.optString("role", AuthSession.ROLE_STAFF));
        s.setName(u.optString("name", ""));
        s.setPhone(u.isNull("phone") ? "" : u.optString("phone", ""));
        s.setEmail(u.isNull("email") ? "" : u.optString("email", ""));
        s.setLoginId(u.optString("login_id", ""));
        s.setStatus(u.optString("status", "active"));
        return s;
    }

    private static ApiResult request(String method, String path, JSONObject body) {
        ApiResult result = new ApiResult();
        HttpURLConnection conn = null;
        try {
            URL url = new URL(BASE_URL + path);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(12000);
            conn.setRequestProperty("Accept", "application/json");
            if (body != null && ("POST".equals(method) || "PUT".equals(method))) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] bytes = body.toString().getBytes(UTF8);
                OutputStream os = conn.getOutputStream();
                os.write(bytes);
                os.flush();
                os.close();
            }

            int code = conn.getResponseCode();
            result.httpCode = code;
            InputStream stream = code >= 200 && code < 400 ? conn.getInputStream() : conn.getErrorStream();
            String raw = readStream(stream);
            if (raw.length() > 0) {
                try {
                    JSONObject obj = new JSONObject(raw);
                    result.json = obj;
                    result.errorCode = obj.optString("code", "");
                    if (obj.has("error")) {
                        result.errorMessage = obj.optString("error", "");
                    } else if (obj.has("message") && code >= 400) {
                        result.errorMessage = obj.optString("message", "");
                    }
                    result.success = (code >= 200 && code < 300) && obj.optBoolean("success", true);
                } catch (Exception parseEx) {
                    result.success = code >= 200 && code < 300;
                    if (!result.success) {
                        result.errorMessage = raw;
                    }
                }
            } else {
                result.success = code >= 200 && code < 300;
            }
            if (!result.success && result.errorMessage.length() == 0) {
                result.errorMessage = "HTTP " + code;
            }
        } catch (Exception e) {
            result.success = false;
            result.networkError = true;
            result.errorMessage = e.getMessage() != null ? e.getMessage() : "Network error";
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return result;
    }

    private static String readStream(InputStream is) {
        if (is == null) return "";
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(is, UTF8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString().trim();
        } catch (Exception e) {
            return "";
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void postResult(final ApiCallback cb, final ApiResult res) {
        MAIN_HANDLER.post(new Runnable() {
            @Override
            public void run() {
                if (cb != null) cb.onComplete(res);
            }
        });
    }

    private static void postError(final ApiCallback cb, String msg, boolean networkError) {
        ApiResult res = new ApiResult();
        res.success = false;
        res.networkError = networkError;
        res.errorMessage = msg != null ? msg : "Request failed";
        postResult(cb, res);
    }
}
