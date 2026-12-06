package com.krishnaflower.app.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.krishnaflower.app.R;
import com.krishnaflower.app.util.LanguageManager;
import com.krishnaflower.app.util.ShareHelper;
import com.krishnaflower.app.util.TrialManager;

public class ActivationActivity extends BaseActivity {

    private EditText etActivationKey;
    private TextView tvLangToggle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_activation);

        etActivationKey = findViewById(R.id.etActivationKey);
        tvLangToggle = findViewById(R.id.tvLangToggle);
        Button btnPaste = findViewById(R.id.btnPasteKey);
        Button btnActivate = findViewById(R.id.btnActivateLifetime);
        Button btnContactWhatsApp = findViewById(R.id.btnContactWhatsApp);
        TextView tvSubtitle = findViewById(R.id.tvTrialStatusSubtitle);

        updateLangLabel();
        if (TrialManager.isLifetimeActivated(this)) {
            goToMain();
            return;
        }

        if (TrialManager.isTrialExpired(this)) {
            tvSubtitle.setText(R.string.trial_expired_desc);
        } else {
            String rem = TrialManager.formatRemainingTime(TrialManager.getRemainingTrialMs(this));
            tvSubtitle.setText(getString(R.string.trial_active_prefix) + " " + rem);
        }

        tvLangToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                LanguageManager.toggleLanguage(ActivationActivity.this);
                recreate();
            }
        });

        btnPaste.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null && cm.hasPrimaryClip()) {
                    ClipData clip = cm.getPrimaryClip();
                    if (clip != null && clip.getItemCount() > 0) {
                        CharSequence text = clip.getItemAt(0).coerceToText(ActivationActivity.this);
                        if (text != null) {
                            etActivationKey.setText(text.toString().trim());
                            etActivationKey.setSelection(etActivationKey.getText().length());
                        }
                    }
                } else {
                    Toast.makeText(ActivationActivity.this, R.string.clipboard_empty, Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnActivate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String entered = etActivationKey.getText().toString();
                if (TrialManager.activateWithKey(ActivationActivity.this, entered)) {
                    Toast.makeText(ActivationActivity.this, R.string.activation_success, Toast.LENGTH_LONG).show();
                    goToMain();
                } else {
                    etActivationKey.setError(getString(R.string.activation_invalid));
                    Toast.makeText(ActivationActivity.this, R.string.activation_invalid, Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnContactWhatsApp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ShareHelper.openWhatsAppSupportChat(
                        ActivationActivity.this,
                        "Hello, I need a Lifetime Activation Key for Krishna Flower Android App."
                );
            }
        });
    }

    private void updateLangLabel() {
        tvLangToggle.setText(LanguageManager.isHindi(this) ? "हिं | EN" : "EN | हिं");
    }

    private void goToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
