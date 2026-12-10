package com.taskpulse.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

public class LoginActivity extends Activity {

    private EditText etEmail, etPassword;
    private Button btnLogin, btnGoRegister;
    private TextView tvForgotPassword;
    private ProgressBar progressBar;
    private BackendApi api;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        api = new BackendApi(this);

        if (api.isLoggedIn()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        btnGoRegister = findViewById(R.id.btn_go_register);
        tvForgotPassword = findViewById(R.id.tv_forgot_password);
        progressBar = findViewById(R.id.progress_bar);

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performLogin();
            }
        });

        btnGoRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            }
        });

        tvForgotPassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showForgotPasswordDialog();
            }
        });
    }

    private void performLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        api.login(email, password, new BackendApi.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                setLoading(false);
                Toast.makeText(LoginActivity.this, "Welcome back to TaskPulse!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
            }

            @Override
            public void onError(String errorMessage) {
                setLoading(false);
                Toast.makeText(LoginActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showForgotPasswordDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_forgot_password);
        dialog.setCancelable(true);

        final EditText etResetEmail = dialog.findViewById(R.id.et_reset_email);
        final EditText etResetOtp = dialog.findViewById(R.id.et_reset_otp);
        final EditText etNewPassword = dialog.findViewById(R.id.et_new_password);
        final Button btnRequestOtp = dialog.findViewById(R.id.btn_request_otp);
        final Button btnConfirmReset = dialog.findViewById(R.id.btn_confirm_reset);
        final ProgressBar dialogProgress = dialog.findViewById(R.id.dialog_progress);

        btnRequestOtp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = etResetEmail.getText().toString().trim();
                if (email.isEmpty()) {
                    Toast.makeText(LoginActivity.this, "Enter registered email", Toast.LENGTH_SHORT).show();
                    return;
                }
                dialogProgress.setVisibility(View.VISIBLE);
                btnRequestOtp.setEnabled(false);

                api.requestOtp(email, new BackendApi.ApiCallback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        dialogProgress.setVisibility(View.GONE);
                        btnRequestOtp.setEnabled(true);
                        Toast.makeText(LoginActivity.this, "OTP sent to your email!", Toast.LENGTH_LONG).show();
                        etResetOtp.setVisibility(View.VISIBLE);
                        etNewPassword.setVisibility(View.VISIBLE);
                        btnConfirmReset.setVisibility(View.VISIBLE);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        dialogProgress.setVisibility(View.GONE);
                        btnRequestOtp.setEnabled(true);
                        Toast.makeText(LoginActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });

        btnConfirmReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = etResetEmail.getText().toString().trim();
                String otp = etResetOtp.getText().toString().trim();
                String newPass = etNewPassword.getText().toString().trim();

                if (email.isEmpty() || otp.isEmpty() || newPass.isEmpty()) {
                    Toast.makeText(LoginActivity.this, "Fill in all fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                dialogProgress.setVisibility(View.VISIBLE);
                btnConfirmReset.setEnabled(false);

                api.resetPassword(email, otp, newPass, new BackendApi.ApiCallback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        dialogProgress.setVisibility(View.GONE);
                        Toast.makeText(LoginActivity.this, "Password reset successful! Please log in.", Toast.LENGTH_LONG).show();
                        dialog.dismiss();
                    }

                    @Override
                    public void onError(String errorMessage) {
                        dialogProgress.setVisibility(View.GONE);
                        btnConfirmReset.setEnabled(true);
                        Toast.makeText(LoginActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });

        dialog.show();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        btnGoRegister.setEnabled(!loading);
    }
}