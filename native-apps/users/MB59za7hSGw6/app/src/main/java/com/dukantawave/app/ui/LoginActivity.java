package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.api.WorkerApiClient;
import com.dukantawave.app.model.AuthSession;
import com.dukantawave.app.util.AuthSessionManager;
import com.dukantawave.app.util.BrandingManager;
import com.dukantawave.app.util.LocaleHelper;

public class LoginActivity extends BaseActivity {

    private EditText etLoginId, etPassword;
    private TextView tvError, tvLangEn, tvLangHi;
    private Button btnLogin;

    @Override
    protected boolean requiresLicenseCheck() {
        return false;
    }

    @Override
    protected boolean requiresAuth() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (AuthSessionManager.isLoggedIn(this)) {
            goToMain();
            return;
        }

        setContentView(R.layout.activity_login);

        ImageView ivLogo = findViewById(R.id.ivLoginLogo);
        Bitmap logo = BrandingManager.loadLogoBitmap(this);
        if (logo != null) {
            ivLogo.setImageBitmap(logo);
        }

        TextView tvAppName = findViewById(R.id.tvLoginAppName);
        tvAppName.setText(BrandingManager.getAppName(this));
        ((TextView) findViewById(R.id.tvLoginAppSubtitle)).setText(
                t("एडमिन और स्टाफ लॉगिन", "Admin & Staff Sign In"));

        tvLangEn = findViewById(R.id.tvLoginLangEn);
        tvLangHi = findViewById(R.id.tvLoginLangHi);
        updateLangPill();

        findViewById(R.id.btnLoginToggleLang).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String nextLang = isHindi ? "en" : "hi";
                LocaleHelper.applyLocale(LoginActivity.this, nextLang);
                repo.setLanguage(nextLang);
                recreate();
            }
        });

        ((TextView) findViewById(R.id.tvLoginWelcomeTitle)).setText(
                t(BrandingManager.getAppName(this) + " में लॉगिन करें", "Sign In to " + BrandingManager.getAppName(this)));
        ((TextView) findViewById(R.id.tvLoginWelcomeDesc)).setText(
                t("एडमिन ID या स्टाफ लॉगिन ID (ईमेल / मोबाइल) और पासवर्ड दर्ज करें।",
                        "Enter your Admin ID or Staff Login ID (Email / Phone) and password."));
        ((TextView) findViewById(R.id.lblLoginId)).setText(
                t("लॉगिन ID (एडमिन / ईमेल / मोबाइल) *", "Login ID (Admin / Email / Phone) *"));
        ((TextView) findViewById(R.id.lblLoginPassword)).setText(
                t("पासवर्ड *", "Password *"));
        ((TextView) findViewById(R.id.tvLoginStaffNotice)).setText(
                t("नया स्टाफ खाता केवल एडमिन द्वारा बनाया जाता है। पासवर्ड सहायता के लिए एडमिन से संपर्क करें।",
                        "Staff accounts are created by Admin only. Contact Admin for your login or password updates."));

        etLoginId = findViewById(R.id.etLoginId);
        etPassword = findViewById(R.id.etLoginPassword);
        tvError = findViewById(R.id.tvLoginError);
        btnLogin = findViewById(R.id.btnLoginSubmit);
        Button btnForgotAdmin = findViewById(R.id.btnForgotAdminPassword);

        etLoginId.setHint(t("admin या ईमेल / मोबाइल", "admin or Email / Phone"));
        etPassword.setHint(t("पासवर्ड लिखें", "Enter password"));
        btnLogin.setText(t("लॉगिन करें", "Sign In"));
        btnForgotAdmin.setText(t("एडमिन पासवर्ड भूल गए? (ईमेल कोड से रीसेट)", "Forgot Admin Password? (Reset via Email)"));

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });

        btnForgotAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAdminResetPasswordDialog(LoginActivity.this, "admin", null);
            }
        });
    }

    private void updateLangPill() {
        if (isHindi) {
            tvLangEn.setBackgroundColor(0x00000000);
            tvLangEn.setTextColor(getResources().getColor(R.color.header_subtitle));
            tvLangHi.setBackgroundResource(R.drawable.bg_logo_frame);
            tvLangHi.setTextColor(getResources().getColor(R.color.primary_teal_dark));
        } else {
            tvLangEn.setBackgroundResource(R.drawable.bg_logo_frame);
            tvLangEn.setTextColor(getResources().getColor(R.color.primary_teal_dark));
            tvLangHi.setBackgroundColor(0x00000000);
            tvLangHi.setTextColor(getResources().getColor(R.color.header_subtitle));
        }
    }

    private void attemptLogin() {
        tvError.setVisibility(View.GONE);
        final String loginId = etLoginId.getText().toString().trim();
        final String password = etPassword.getText().toString();

        if (loginId.length() == 0) {
            etLoginId.setError(t("लॉगिन ID दर्ज करें", "Enter Login ID"));
            etLoginId.requestFocus();
            return;
        }
        if (password.length() == 0) {
            etPassword.setError(t("पासवर्ड दर्ज करें", "Enter password"));
            etPassword.requestFocus();
            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText(t("जांच हो रही है...", "Signing in..."));

        WorkerApiClient.login(loginId, password, new WorkerApiClient.ApiCallback() {
            @Override
            public void onComplete(WorkerApiClient.ApiResult result) {
                btnLogin.setEnabled(true);
                btnLogin.setText(t("लॉगिन करें", "Sign In"));

                if (result.success && result.json != null) {
                    AuthSession session = WorkerApiClient.parseUserFromLogin(result.json);
                    if (session != null && session.getUserId() > 0) {
                        if ("inactive".equalsIgnoreCase(session.getStatus())) {
                            showInlineError(t("आपका खाता निष्क्रिय (Inactive) है। एडमिन से संपर्क करें।",
                                    "Your account is inactive. Please contact Admin."));
                            return;
                        }
                        AuthSessionManager.saveSession(LoginActivity.this, session);
                        AuthSessionManager.cacheOfflineCredentials(LoginActivity.this, session, password);
                        showToast(t("स्वागत है, " + session.getName(), "Welcome, " + session.getName()));
                        goToMain();
                        return;
                    }
                }

                if (result.networkError) {
                    AuthSession offlineSession = AuthSessionManager.tryOfflineLogin(LoginActivity.this, loginId, password);
                    if (offlineSession != null) {
                        AuthSessionManager.saveSession(LoginActivity.this, offlineSession);
                        showToast(t("ऑफ़लाइन लॉगिन सफल: " + offlineSession.getName(),
                                "Offline sign-in successful: " + offlineSession.getName()));
                        goToMain();
                        return;
                    }
                    showInlineError(t("इंटरनेट कनेक्शन नहीं है। पहली बार लॉगिन के लिए इंटरनेट आवश्यक है।",
                            "Network unavailable. Internet connection is required to verify credentials."));
                } else {
                    String err = result.errorMessage.length() > 0
                            ? result.errorMessage
                            : t("गलत लॉगिन ID या पासवर्ड", "Invalid Login ID or password");
                    showInlineError(err);
                }
            }
        });
    }

    private void showInlineError(String msg) {
        tvError.setText(msg);
        tvError.setVisibility(View.VISIBLE);
    }

    private void goToMain() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    public static void showAdminResetPasswordDialog(final BaseActivity activity, String defaultAdminId, final Runnable onSuccess) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_admin_reset_password, null);

        ((TextView) view.findViewById(R.id.tvAdminResetInfo)).setText(activity.t(
                "एडमिन पासवर्ड रीसेट करने के लिए 6-अंकीय कोड केवल एडमिन के मौजूदा सहेजे गए ईमेल पर भेजा जाएगा।",
                "A 6-digit verification code will be sent strictly to the existing saved Admin email."));
        ((TextView) view.findViewById(R.id.lblResetAdminId)).setText(activity.t("एडमिन ID", "Admin ID"));
        ((TextView) view.findViewById(R.id.lblResetCode)).setText(activity.t("6-अंकीय कोड *", "6-Digit Verification Code *"));
        ((TextView) view.findViewById(R.id.lblResetNewPassword)).setText(activity.t("नया एडमिन पासवर्ड *", "New Admin Password *"));

        final EditText etAdminId = view.findViewById(R.id.etResetAdminId);
        final Button btnSendCode = view.findViewById(R.id.btnSendResetCode);
        final TextView tvStatus = view.findViewById(R.id.tvResetCodeStatus);
        final EditText etCode = view.findViewById(R.id.etResetCode);
        final EditText etNewPass = view.findViewById(R.id.etResetNewPassword);

        etAdminId.setText(defaultAdminId != null && defaultAdminId.trim().length() > 0 ? defaultAdminId.trim() : "admin");
        btnSendCode.setText(activity.t("एडमिन ईमेल पर 6-अंकीय कोड भेजें", "Send 6-Digit Code to Admin Email"));
        etCode.setHint("123456");
        etNewPass.setHint(activity.t("नया पासवर्ड लिखें", "Enter new password"));

        btnSendCode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String adminId = etAdminId.getText().toString().trim();
                if (adminId.length() == 0) adminId = "admin";
                btnSendCode.setEnabled(false);
                btnSendCode.setText(activity.t("कोड भेजा जा रहा है...", "Sending code..."));
                WorkerApiClient.sendAdminResetCode(adminId, new WorkerApiClient.ApiCallback() {
                    @Override
                    public void onComplete(WorkerApiClient.ApiResult res) {
                        btnSendCode.setEnabled(true);
                        btnSendCode.setText(activity.t("एडमिन ईमेल पर 6-अंकीय कोड भेजें", "Send 6-Digit Code to Admin Email"));
                        tvStatus.setVisibility(View.VISIBLE);
                        if (res.success) {
                            String msg = res.json != null ? res.json.optString("message", "") : "";
                            tvStatus.setTextColor(activity.getResources().getColor(R.color.jama_green));
                            tvStatus.setText(msg.length() > 0 ? msg : activity.t(
                                    "6-अंकीय कोड एडमिन के मौजूदा ईमेल पर भेजा गया",
                                    "6-digit code sent to existing admin email"));
                        } else {
                            tvStatus.setTextColor(activity.getResources().getColor(R.color.udhar_red));
                            tvStatus.setText(res.errorMessage.length() > 0 ? res.errorMessage : activity.t(
                                    "कोड भेजने में त्रुटि (नेटवर्क जांचें)",
                                    "Failed to send reset code"));
                        }
                    }
                });
            }
        });

        final AlertDialog dlg = new AlertDialog.Builder(activity)
                .setTitle(activity.t("एडमिन पासवर्ड रीसेट", "Reset Admin Password"))
                .setView(view)
                .setPositiveButton(activity.t("पासवर्ड अपडेट करें", "Update Password"), null)
                .setNegativeButton(activity.t("रद्द करें", "Cancel"), null)
                .create();
        dlg.show();

        final Button btnUpdate = dlg.getButton(DialogInterface.BUTTON_POSITIVE);
        btnUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String adminId = etAdminId.getText().toString().trim();
                if (adminId.length() == 0) adminId = "admin";
                String code = etCode.getText().toString().trim();
                String newPass = etNewPass.getText().toString();

                if (code.length() != 6) {
                    etCode.setError(activity.t("6 अंकों का कोड दर्ज करें", "Enter 6-digit code"));
                    etCode.requestFocus();
                    return;
                }
                if (newPass.length() < 4) {
                    etNewPass.setError(activity.t("कम से कम 4 अक्षर का नया पासवर्ड लिखें", "Enter at least 4 characters"));
                    etNewPass.requestFocus();
                    return;
                }

                btnUpdate.setEnabled(false);
                WorkerApiClient.resetAdminPassword(adminId, code, newPass, new WorkerApiClient.ApiCallback() {
                    @Override
                    public void onComplete(WorkerApiClient.ApiResult res) {
                        btnUpdate.setEnabled(true);
                        if (res.success) {
                            dlg.dismiss();
                            activity.showToast(activity.t("एडमिन पासवर्ड सफलतापूर्वक अपडेट हुआ", "Admin password updated"));
                            if (onSuccess != null) onSuccess.run();
                        } else {
                            tvStatus.setVisibility(View.VISIBLE);
                            tvStatus.setTextColor(activity.getResources().getColor(R.color.udhar_red));
                            tvStatus.setText(res.errorMessage.length() > 0 ? res.errorMessage
                                    : activity.t("पासवर्ड रीसेट असफल", "Password reset failed"));
                        }
                    }
                });
            }
        });
    }
}
