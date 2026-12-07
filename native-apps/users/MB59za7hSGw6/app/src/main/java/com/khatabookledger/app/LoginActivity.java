package com.khatabookledger.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

public class LoginActivity extends Activity {

    private EditText etEmail, etPassword;
    private Button btnAction;
    private TextView tvToggleMode, tvForgotPassword;
    private BackendApi backendApi;

    private boolean isLoginMode = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        backendApi = new BackendApi(this);

        if (backendApi.isLoggedIn()) {
            openMainActivity();
            return;
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnAction = findViewById(R.id.btnAction);
        tvToggleMode = findViewById(R.id.tvToggleMode);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        btnAction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleAuthAction();
            }
        });

        tvToggleMode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isLoginMode = !isLoginMode;
                updateUiMode();
            }
        });

        tvForgotPassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showForgotPasswordDialog();
            }
        });

        updateUiMode();
    }

    private void updateUiMode() {
        if (isLoginMode) {
            btnAction.setText("LOGIN");
            tvToggleMode.setText("Don't have an account? Register here");
            tvForgotPassword.setVisibility(View.VISIBLE);
        } else {
            btnAction.setText("REGISTER");
            tvToggleMode.setText("Already have an account? Login here");
            tvForgotPassword.setVisibility(View.GONE);
        }
    }

    private void handleAuthAction() {
        final String email = etEmail.getText().toString().trim();
        final String password = etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter both Email and Password", Toast.LENGTH_SHORT).show();
            return;
        }

        btnAction.setEnabled(false);

        if (isLoginMode) {
            backendApi.login(email, password, new BackendApi.ApiCallback() {
                @Override
                public void onSuccess(JSONObject response) {
                    btnAction.setEnabled(true);
                    Toast.makeText(LoginActivity.this, "Login Successful!", Toast.LENGTH_SHORT).show();
                    openMainActivity();
                }

                @Override
                public void onError(String errorMessage) {
                    btnAction.setEnabled(true);
                    Toast.makeText(LoginActivity.this, "Login Failed: " + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            // Register flow -> POST /register -> ON SUCCESS -> Call POST /login to acquire token
            backendApi.register(email, password, new BackendApi.ApiCallback() {
                @Override
                public void onSuccess(JSONObject response) {
                    // Registration succeeded -> Automatically log in to get the authentication token
                    backendApi.login(email, password, new BackendApi.ApiCallback() {
                        @Override
                        public void onSuccess(JSONObject loginResp) {
                            btnAction.setEnabled(true);
                            Toast.makeText(LoginActivity.this, "Account Created Successfully!", Toast.LENGTH_SHORT).show();
                            openMainActivity();
                        }

                        @Override
                        public void onError(String errorMessage) {
                            btnAction.setEnabled(true);
                            Toast.makeText(LoginActivity.this, "Registered, but login failed: " + errorMessage, Toast.LENGTH_LONG).show();
                        }
                    });
                }

                @Override
                public void onError(String errorMessage) {
                    btnAction.setEnabled(true);
                    Toast.makeText(LoginActivity.this, "Registration Failed: " + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private void showForgotPasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Reset Password");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_forgot_password, null);
        final EditText etResetEmail = view.findViewById(R.id.etResetEmail);
        final EditText etOtp = view.findViewById(R.id.etOtp);
        final EditText etNewPassword = view.findViewById(R.id.etNewPassword);
        final Button btnRequestOtp = view.findViewById(R.id.btnRequestOtp);

        builder.setView(view);

        btnRequestOtp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String resetEmail = etResetEmail.getText().toString().trim();
                if (resetEmail.isEmpty()) {
                    Toast.makeText(LoginActivity.this, "Enter email to receive OTP", Toast.LENGTH_SHORT).show();
                    return;
                }
                btnRequestOtp.setEnabled(false);
                backendApi.requestOtp(resetEmail, new BackendApi.ApiCallback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        btnRequestOtp.setEnabled(true);
                        Toast.makeText(LoginActivity.this, "OTP sent to your email!", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String errorMessage) {
                        btnRequestOtp.setEnabled(true);
                        Toast.makeText(LoginActivity.this, "OTP Request Failed: " + errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });

        builder.setPositiveButton("Reset Password", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String resetEmail = etResetEmail.getText().toString().trim();
                String otp = etOtp.getText().toString().trim();
                String newPass = etNewPassword.getText().toString().trim();

                if (resetEmail.isEmpty() || otp.isEmpty() || newPass.isEmpty()) {
                    Toast.makeText(LoginActivity.this, "All fields are required", Toast.LENGTH_SHORT).show();
                    return;
                }

                backendApi.resetPassword(resetEmail, otp, newPass, new BackendApi.ApiCallback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        Toast.makeText(LoginActivity.this, "Password reset successful! Please login.", Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onError(String errorMessage) {
                        Toast.makeText(LoginActivity.this, "Reset Failed: " + errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void openMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}