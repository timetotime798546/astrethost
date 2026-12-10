package com.dukantawave.app.ui;

import android.content.ActivityNotFoundException;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.license.ActivationManager;
import com.dukantawave.app.license.TrialActivationManager;

public class ActivationActivity extends BaseActivity {

    private static final String WHATSAPP_PURCHASE_URL =
            "https://wa.me/918171768360?text=Hello%2C%20I%20want%20to%20buy%20the%20Rs.1000%20Lifetime%20Activation%20Key.";

    private EditText etActivationKey;
    private TextView tvActivationError;
    private TextView tvActivationBadge;
    private TextView tvActivationTitle;
    private TextView tvActivationSubtitle;
    private Button btnBackToTrial;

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

        // If already validly activated, return straight to dashboard
        if (ActivationManager.isLifetimeActivated(this)) {
            navigateToMain();
            return;
        }

        setContentView(R.layout.activity_activation);

        tvActivationBadge = findViewById(R.id.tvActivationBadge);
        tvActivationTitle = findViewById(R.id.tvActivationTitle);
        tvActivationSubtitle = findViewById(R.id.tvActivationSubtitle);
        etActivationKey = findViewById(R.id.etActivationKey);
        tvActivationError = findViewById(R.id.tvActivationError);
        btnBackToTrial = findViewById(R.id.btnBackToTrial);

        findViewById(R.id.btnBuyWhatsapp).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openWhatsappPurchaseLink();
            }
        });

        findViewById(R.id.btnPasteKey).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pasteFromClipboard();
            }
        });

        findViewById(R.id.btnActivateLifetime).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptActivation();
            }
        });

        btnBackToTrial.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (TrialActivationManager.isAccessAllowed(ActivationActivity.this)) {
                    finish();
                } else {
                    refreshHeaderMode();
                }
            }
        });

        refreshHeaderMode();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ActivationManager.isLifetimeActivated(this)) {
            navigateToMain();
            return;
        }
        refreshHeaderMode();
    }

    private void refreshHeaderMode() {
        boolean expired = TrialActivationManager.isTrialExpired(this);
        if (expired) {
            tvActivationBadge.setText("TRIAL ENDED");
            tvActivationBadge.setBackgroundColor(getResources().getColor(R.color.udhar_red));
            tvActivationTitle.setText("FREE TRIAL EXPIRED");
            tvActivationSubtitle.setText("Activate the application to continue using all features.");
            btnBackToTrial.setVisibility(View.GONE);
        } else {
            long remaining = TrialActivationManager.getRemainingTrialMs(this);
            tvActivationBadge.setText("TRIAL ACTIVE · " + TrialActivationManager.formatCountdown(remaining));
            tvActivationBadge.setBackgroundColor(getResources().getColor(R.color.accent_amber));
            tvActivationTitle.setText("ACTIVATE LIFETIME ACCESS");
            tvActivationSubtitle.setText("Your 15-minute free trial is active. Activate now for unlimited lifetime access.");
            btnBackToTrial.setVisibility(View.VISIBLE);
            btnBackToTrial.setText(t("मुफ़्त ट्रायल जारी रखें", "Continue Free Trial"));
        }
    }

    private void attemptActivation() {
        tvActivationError.setVisibility(View.GONE);
        String entered = etActivationKey.getText().toString();

        if (ActivationManager.activateWithKey(this, entered)) {
            showToast(t("लाइफटाइम एक्टिवेशन सफल! सभी सुविधाएँ अनलॉक हो गईं।",
                    "Lifetime Activation Successful! Full version unlocked permanently."));
            navigateToMain();
        } else {
            tvActivationError.setText("Invalid Activation Key. Please contact us.");
            tvActivationError.setVisibility(View.VISIBLE);
            showToast("Invalid Activation Key. Please contact us.");
        }
    }

    private void openWhatsappPurchaseLink() {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(WHATSAPP_PURCHASE_URL));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            showToast(t("व्हाट्सएप या ब्राउज़र नहीं मिला। कृपया 8171768360 पर संपर्क करें।",
                    "No browser or WhatsApp app found. Please contact 8171768360."));
        }
    }

    private void pasteFromClipboard() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null
                    && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence text = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                if (text != null && text.length() > 0) {
                    etActivationKey.setText(text.toString());
                    etActivationKey.setSelection(etActivationKey.getText().length());
                    tvActivationError.setVisibility(View.GONE);
                    return;
                }
            }
            showToast(t("क्लिपबोर्ड खाली है", "Clipboard is empty"));
        } catch (Exception e) {
            showToast(t("पेस्ट करने में त्रुटि", "Unable to paste from clipboard"));
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onBackPressed() {
        if (TrialActivationManager.isAccessAllowed(this)) {
            super.onBackPressed();
        } else {
            finishAffinity();
        }
    }
}
