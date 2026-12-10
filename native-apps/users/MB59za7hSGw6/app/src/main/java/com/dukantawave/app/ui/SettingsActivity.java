package com.dukantawave.app.ui;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.api.WorkerApiClient;
import com.dukantawave.app.license.TrialActivationManager;
import com.dukantawave.app.model.AppSettings;
import com.dukantawave.app.util.AuthSessionManager;
import com.dukantawave.app.util.BrandingManager;
import com.dukantawave.app.util.GstUtils;
import com.dukantawave.app.util.LauncherAliasHelper;
import com.dukantawave.app.util.LocaleHelper;
import com.dukantawave.app.util.PaymentQrManager;

import java.io.IOException;
import java.util.Locale;

public class SettingsActivity extends BaseActivity {

    private static final int REQ_PICK_PAYMENT_QR = 3022;

    private EditText etShopName, etShopPhone, etShopPhone2, etShopAddress, etCurrencySymbol, etSettingsAppName;
    private EditText etShopGstin, etGstRates, etBillPrefix, etGstBillPrefix;
    private EditText etAdminAccountEmail;
    private ImageView ivSettingsBrandLogo, ivPaymentQrPreview;
    private TextView tvSettingsBrandName, tvSettingsLauncherStyle, tvSettingsLicenseStatus, tvAccountUserSummary;
    private TextView tvPaymentQrStatus, tvPaymentQrEmpty;
    private LinearLayout layoutAdminAccountControls, layoutAdminOnlySettings, layoutAdminOnlyGstAndPresets, cardAdminPaymentQr;
    private Button btnOpenActivation, btnUpdateAdminEmail, btnOpenAdminPasswordReset, btnSettingsLogout;
    private Button btnSelectPaymentQr, btnSavePaymentQr, btnRemovePaymentQr;
    private Spinner spLanguage, spBusinessPreset, spShopState, spGstPricingMode;
    private Bitmap pendingQrBitmap;
    private boolean hasUnsavedQrSelection = false;

    private static final String[] PRESETS = new String[]{
            "General", "Kirana Store", "Mobile Shop", "Medical Store",
            "Hardware Shop", "Electronics Shop", "Clothing Store", "Wholesale Business"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        etShopName = findViewById(R.id.etShopName);
        etShopPhone = findViewById(R.id.etShopPhone);
        etShopPhone2 = findViewById(R.id.etShopPhone2);
        etShopAddress = findViewById(R.id.etShopAddress);
        etCurrencySymbol = findViewById(R.id.etCurrencySymbol);
        spLanguage = findViewById(R.id.spLanguage);
        spBusinessPreset = findViewById(R.id.spBusinessPreset);

        etShopGstin = findViewById(R.id.etShopGstin);
        spShopState = findViewById(R.id.spShopState);
        spGstPricingMode = findViewById(R.id.spGstPricingMode);
        etGstRates = findViewById(R.id.etGstRates);
        etBillPrefix = findViewById(R.id.etBillPrefix);
        etGstBillPrefix = findViewById(R.id.etGstBillPrefix);

        ivSettingsBrandLogo = findViewById(R.id.ivSettingsBrandLogo);
        tvSettingsBrandName = findViewById(R.id.tvSettingsBrandName);
        tvSettingsLauncherStyle = findViewById(R.id.tvSettingsLauncherStyle);
        tvSettingsLicenseStatus = findViewById(R.id.tvSettingsLicenseStatus);
        btnOpenActivation = findViewById(R.id.btnOpenActivation);
        etSettingsAppName = findViewById(R.id.etSettingsAppName);

        tvAccountUserSummary = findViewById(R.id.tvAccountUserSummary);
        layoutAdminAccountControls = findViewById(R.id.layoutAdminAccountControls);
        etAdminAccountEmail = findViewById(R.id.etAdminAccountEmail);
        btnUpdateAdminEmail = findViewById(R.id.btnUpdateAdminEmail);
        btnOpenAdminPasswordReset = findViewById(R.id.btnOpenAdminPasswordReset);
        btnSettingsLogout = findViewById(R.id.btnSettingsLogout);
        layoutAdminOnlySettings = findViewById(R.id.layoutAdminOnlySettings);
        layoutAdminOnlyGstAndPresets = findViewById(R.id.layoutAdminOnlyGstAndPresets);
        cardAdminPaymentQr = findViewById(R.id.cardAdminPaymentQr);
        ivPaymentQrPreview = findViewById(R.id.ivPaymentQrPreview);
        tvPaymentQrStatus = findViewById(R.id.tvPaymentQrStatus);
        tvPaymentQrEmpty = findViewById(R.id.tvPaymentQrEmpty);
        btnSelectPaymentQr = findViewById(R.id.btnSelectPaymentQr);
        btnSavePaymentQr = findViewById(R.id.btnSavePaymentQr);
        btnRemovePaymentQr = findViewById(R.id.btnRemovePaymentQr);

        setupAccountSection();
        setupPaymentQrSection();

        TextView lblLicenseTitle = findViewById(R.id.lblLicenseStatusTitle);
        lblLicenseTitle.setText(t("लाइसेंस और एक्टिवेशन (License)", "License & Activation"));
        btnOpenActivation.setText(t("लाइफटाइम एक्टिवेट करें (₹1,000)", "Activate Lifetime License (₹1,000)"));
        btnOpenActivation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, ActivationActivity.class));
            }
        });

        TextView tvSettingsTitle = findViewById(R.id.tvSettingsTitle);
        tvSettingsTitle.setText(BrandingManager.getAppName(this) + " · " + t("सेटिंग्स", "Settings"));

        TextView lblBrandTitle = findViewById(R.id.lblShopAppCustomization);
        lblBrandTitle.setText(t("दुकान ऐप कस्टमाइज़ेशन (Shop App Customization)", "Shop App Customization"));
        etSettingsAppName.setHint(t("ऐप का नाम बदलें (Edit App Name)", "Edit App Name"));

        Button btnChangeLogo = findViewById(R.id.btnChangeAppLogo);
        btnChangeLogo.setText(t("ऐप लोगो बदलें (Change Logo)", "Change App Logo"));
        btnChangeLogo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(SettingsActivity.this, ShopBrandingActivity.class);
                i.putExtra("open_picker", true);
                String draft = etSettingsAppName.getText().toString().trim();
                if (draft.length() > 0) {
                    i.putExtra("draft_app_name", draft);
                }
                startActivity(i);
            }
        });

        Button btnPreviewBranding = findViewById(R.id.btnPreviewBranding);
        btnPreviewBranding.setText(t("ब्रांडिंग प्रीव्यू (Preview)", "Preview App Branding"));
        btnPreviewBranding.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(SettingsActivity.this, ShopBrandingActivity.class);
                i.putExtra("scroll_preview", true);
                String draft = etSettingsAppName.getText().toString().trim();
                if (draft.length() > 0) {
                    i.putExtra("draft_app_name", draft);
                }
                startActivity(i);
            }
        });

        Button btnSaveBrandingQuick = findViewById(R.id.btnSaveBrandingQuick);
        btnSaveBrandingQuick.setText(t("ब्रांडिंग सहेजें (Save Branding)", "Save Branding"));
        btnSaveBrandingQuick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String entered = etSettingsAppName.getText().toString().trim();
                if (entered.length() == 0) {
                    etSettingsAppName.setError(t("ऐप का नाम खाली नहीं हो सकता", "App name cannot be empty"));
                    etSettingsAppName.requestFocus();
                    showToast(t("कृपया ऐप का नाम लिखें", "Please enter an app name"));
                    return;
                }
                BrandingManager.saveAppName(SettingsActivity.this, entered);
                bindBrandingPreview();
                showToast(t("ऐप नाम व ब्रांडिंग सहेजी गई", "App branding saved"));
            }
        });

        Button btnFields = findViewById(R.id.btnManageCustomFields);
        btnFields.setText(t("कस्टम फ़ील्ड प्रबंधित करें (Manage Custom Fields)", "Manage Custom Fields"));
        btnFields.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, ManageCustomFieldsActivity.class));
            }
        });

        Button btnMods = findViewById(R.id.btnManageModules);
        btnMods.setText(t("मॉड्यूल प्रबंधित करें (Manage Modules)", "Manage Modules"));
        btnMods.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, ManageModulesActivity.class));
            }
        });

        Button btnBackup = findViewById(R.id.btnBackupRestore);
        btnBackup.setText(t("बैकअप और रिस्टोर (ZIP Backup)", "Backup & Restore (ZIP)"));
        btnBackup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, BackupRestoreActivity.class));
            }
        });

        String[] langs = new String[]{"हिन्दी (Hindi - Default)", "English"};
        ArrayAdapter<String> langAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, langs);
        langAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spLanguage.setAdapter(langAdapter);

        ArrayAdapter<String> presetAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, PRESETS);
        presetAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spBusinessPreset.setAdapter(presetAdapter);

        TextView tvPresetDesc = findViewById(R.id.tvPresetDesc);
        tvPresetDesc.setText(t("अपने व्यापार के अनुसार तैयार कस्टम फ़ील्ड जोड़ें (मौजूदा डेटा सुरक्षित रहेगा):",
                "Add ready-made custom fields for your business type (keeps existing data safe):"));

        ArrayAdapter<String> stateAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, GstUtils.INDIAN_STATES);
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spShopState.setAdapter(stateAdapter);

        String[] pricingModes = new String[]{
                t("GST अलग से (Exclusive - Recommended)", "GST Exclusive (Rate + Tax)"),
                t("GST शामिल (Inclusive in Rate)", "GST Inclusive (Tax Included)")
        };
        ArrayAdapter<String> modeAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, pricingModes);
        modeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spGstPricingMode.setAdapter(modeAdapter);

        TextView lblShopDetailsTitle = findViewById(R.id.lblShopDetailsTitle);
        lblShopDetailsTitle.setText(t("दुकान का विवरण (Shop Details - बिल पर दिखेगा)", "Shop Details (Shown on Bills)"));
        TextView tvShopDetailsHint = findViewById(R.id.tvShopDetailsHint);
        tvShopDetailsHint.setText(t(
                "स्थायी रूप से सहेजा जाएगा और सभी नए सादा बिल, GST बिल, PDF व प्रिंट पर स्वतः दिखेगा।",
                "Saved permanently & shown automatically on Simple Bills, GST Bills, PDFs and Prints."));
        TextView tvMaxTwoMobilesHint = findViewById(R.id.tvMaxTwoMobilesHint);
        tvMaxTwoMobilesHint.setText(t("अधिकतम 2 मोबाइल नंबर ही दर्ज किए जा सकते हैं।", "Maximum two mobile numbers allowed."));
        etShopName.setHint(t("दुकान का नाम *", "Shop Name *"));
        etShopPhone.setHint(t("मोबाइल नंबर 1", "Mobile Number 1"));
        etShopPhone2.setHint(t("मोबाइल नंबर 2 (वैकल्पिक)", "Mobile Number 2 (Optional)"));
        etShopAddress.setHint(t("दुकान का पता", "Shop Address"));
        etShopGstin.setHint(t("GST नंबर / GSTIN (वैकल्पिक)", "GST Number / GSTIN (Optional)"));
        Button btnSaveShopDetails = findViewById(R.id.btnSaveShopDetails);
        btnSaveShopDetails.setText(t("दुकान विवरण सहेजें (Save Shop Details)", "Save Shop Details"));

        TextView lblShopProfile = findViewById(R.id.lblShopProfile);
        lblShopProfile.setText(isStaffSession()
                ? t("भाषा (Language)", "Language")
                : t("भाषा और मुद्रा (Language & Currency)", "Language & Currency"));
        if (isStaffSession()) {
            etCurrencySymbol.setVisibility(View.GONE);
        }

        TextView lblGstTitle = findViewById(R.id.lblGstSettingsTitle);
        lblGstTitle.setText(t("GST और बिलिंग सेटिंग्स (GST & Billing)", "GST & Billing Settings"));
        TextView lblShopState = findViewById(R.id.lblShopState);
        lblShopState.setText(t("दुकान का राज्य (CGST/SGST बनाम IGST के लिए)", "Shop State (for CGST/SGST vs IGST)"));
        TextView lblPricing = findViewById(R.id.lblGstPricingMode);
        lblPricing.setText(t("डिफ़ॉल्ट GST प्राइसिंग मोड", "Default GST Pricing Mode"));
        Button btnSaveGst = findViewById(R.id.btnSaveGstSettings);
        btnSaveGst.setText(t("GST व बिलिंग सेटिंग्स सहेजें", "Save GST & Billing Settings"));

        bindValues();

        btnSaveShopDetails.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = etShopName.getText().toString().trim();
                String phone1 = etShopPhone.getText().toString().trim();
                String phone2 = etShopPhone2.getText().toString().trim();
                String address = etShopAddress.getText().toString().trim();
                String gstin = etShopGstin.getText().toString().trim().toUpperCase(Locale.US);

                if (name.length() == 0) {
                    etShopName.setError(t("दुकान का नाम आवश्यक है", "Shop Name is required"));
                    etShopName.requestFocus();
                    return;
                }
                if (!isSinglePhoneValid(phone1)) {
                    etShopPhone.setError(t("एक सही मोबाइल नंबर दर्ज करें (अधिकतम 2 नंबर अनुमत)",
                            "Enter one valid mobile number per field (max 2 allowed)"));
                    etShopPhone.requestFocus();
                    return;
                }
                if (!isSinglePhoneValid(phone2)) {
                    etShopPhone2.setError(t("एक सही मोबाइल नंबर दर्ज करें (अधिकतम 2 नंबर अनुमत)",
                            "Enter one valid mobile number per field (max 2 allowed)"));
                    etShopPhone2.requestFocus();
                    return;
                }
                if (gstin.length() > 0 && !gstin.matches("[0-9A-Z]+")) {
                    etShopGstin.setError(t("सही GSTIN दर्ज करें (केवल अक्षर और अंक)",
                            "Enter valid alphanumeric GSTIN"));
                    etShopGstin.requestFocus();
                    return;
                }

                AppSettings s = repo.getAppSettings();
                s.shopName = name;
                s.shopPhone = phone1;
                s.shopPhone2 = phone2;
                s.shopAddress = address;
                s.shopGstin = gstin;
                repo.saveAppSettings(s);
                appSettings = s;
                etShopGstin.setText(gstin);
                showToast(t("दुकान का विवरण स्थायी रूप से सहेजा गया", "Shop Details saved permanently"));
            }
        });

        findViewById(R.id.btnSaveShopProfile).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AppSettings s = repo.getAppSettings();
                s.currencySymbol = etCurrencySymbol.getText().toString().trim();
                if (s.currencySymbol.length() == 0) s.currencySymbol = "₹";
                s.language = spLanguage.getSelectedItemPosition() == 1 ? "en" : "hi";
                s.businessType = spBusinessPreset.getSelectedItem().toString();
                repo.saveAppSettings(s);
                LocaleHelper.applyLocale(SettingsActivity.this, s.language);
                showToast(t("सेटिंग्स सहेजी गईं", "Settings saved"));
                recreate();
            }
        });

        btnSaveGst.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String gstin = etShopGstin.getText().toString().trim().toUpperCase(Locale.US);
                if (gstin.length() > 0 && !gstin.matches("[0-9A-Z]+")) {
                    etShopGstin.setError(t("सही GSTIN दर्ज करें (केवल अक्षर और अंक)",
                            "Enter valid alphanumeric GSTIN"));
                    etShopGstin.requestFocus();
                    return;
                }
                AppSettings s = repo.getAppSettings();
                s.shopGstin = gstin;
                s.shopState = spShopState.getSelectedItem().toString();
                s.gstPricingMode = spGstPricingMode.getSelectedItemPosition() == 1
                        ? GstUtils.PRICING_INCLUSIVE : GstUtils.PRICING_EXCLUSIVE;
                String rates = etGstRates.getText().toString().trim();
                s.gstRates = rates.length() > 0 ? rates : "0,5,12,18,28";
                String p1 = etBillPrefix.getText().toString().trim();
                s.billPrefix = p1.length() > 0 ? p1 : "INV-";
                String p2 = etGstBillPrefix.getText().toString().trim();
                s.gstBillPrefix = p2.length() > 0 ? p2 : "GST-";
                repo.saveAppSettings(s);
                appSettings = s;
                etShopGstin.setText(gstin);
                showToast(t("GST और बिलिंग सेटिंग्स सहेजी गईं", "GST & Billing settings saved"));
            }
        });

        findViewById(R.id.btnApplyPreset).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String chosen = spBusinessPreset.getSelectedItem().toString();
                confirmAction(t("बिजनेस टेम्पलेट जोड़ें", "Apply Business Preset"),
                        t("क्या आप " + chosen + " के कस्टम फ़ील्ड जोड़ना चाहते हैं?",
                                "Add custom fields for " + chosen + "?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                repo.applyBusinessPreset(chosen);
                                showToast(t("कस्टम फ़ील्ड जोड़े गए", "Preset fields added"));
                            }
                        });
            }
        });
    }

    private void setupAccountSection() {
        ((TextView) findViewById(R.id.lblAccountSectionTitle)).setText(
                t("खाता और भूमिका (Account & Access)", "Account & Access"));
        ((TextView) findViewById(R.id.lblAdminEmailSetting)).setText(
                t("एडमिन ईमेल (6-अंकीय पासवर्ड रीसेट कोड के लिए)", "Admin Email (Used for 6-digit Password Reset)"));
        etAdminAccountEmail.setHint(t("एडमिन ईमेल लिखें", "admin@example.com"));
        btnUpdateAdminEmail.setText(t("एडमिन ईमेल अपडेट करें", "Update Admin Email"));
        btnOpenAdminPasswordReset.setText(t("एडमिन पासवर्ड रीसेट करें (ईमेल कोड)", "Reset Admin Password (6-Digit Email Code)"));
        btnSettingsLogout.setText(t("लॉगआउट करें", "Logout"));

        refreshAccountSectionUi();

        btnUpdateAdminEmail.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isAdminSession()) return;
                final String newEmail = etAdminAccountEmail.getText().toString().trim();
                if (newEmail.length() == 0 || !newEmail.contains("@") || !newEmail.contains(".")) {
                    etAdminAccountEmail.setError(t("सही ईमेल पता दर्ज करें", "Enter a valid email address"));
                    etAdminAccountEmail.requestFocus();
                    return;
                }
                final String adminId = (currentSession != null && currentSession.getLoginId().length() > 0)
                        ? currentSession.getLoginId() : "admin";
                btnUpdateAdminEmail.setEnabled(false);
                WorkerApiClient.updateAdminEmail(adminId, newEmail, new WorkerApiClient.ApiCallback() {
                    @Override
                    public void onComplete(WorkerApiClient.ApiResult result) {
                        btnUpdateAdminEmail.setEnabled(true);
                        if (result.success) {
                            AuthSessionManager.updateAdminEmail(SettingsActivity.this, newEmail);
                            currentSession = AuthSessionManager.getSession(SettingsActivity.this);
                            refreshAccountSectionUi();
                            showToast(t("एडमिन ईमेल अपडेट किया गया", "Admin email updated"));
                        } else {
                            showToast(result.errorMessage.length() > 0
                                    ? result.errorMessage
                                    : t("एडमिन ईमेल अपडेट नहीं हो सका", "Failed to update Admin email"));
                        }
                    }
                });
            }
        });

        btnOpenAdminPasswordReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isAdminSession()) return;
                String adminId = (currentSession != null && currentSession.getLoginId().length() > 0)
                        ? currentSession.getLoginId() : "admin";
                LoginActivity.showAdminResetPasswordDialog(SettingsActivity.this, adminId, null);
            }
        });

        btnSettingsLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmAction(
                        t("लॉगआउट करें?", "Logout?"),
                        t("क्या आप अपने खाते से लॉगआउट करना चाहते हैं?", "Are you sure you want to logout?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                WorkerApiClient.logout(null);
                                AuthSessionManager.clearSession(SettingsActivity.this);
                                Intent i = new Intent(SettingsActivity.this, LoginActivity.class);
                                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(i);
                                finish();
                            }
                        });
            }
        });
    }

    private void refreshAccountSectionUi() {
        boolean admin = isAdminSession();
        layoutAdminAccountControls.setVisibility(admin ? View.VISIBLE : View.GONE);
        layoutAdminOnlySettings.setVisibility(admin ? View.VISIBLE : View.GONE);
        layoutAdminOnlyGstAndPresets.setVisibility(admin ? View.VISIBLE : View.GONE);
        if (cardAdminPaymentQr != null) {
            cardAdminPaymentQr.setVisibility(admin ? View.VISIBLE : View.GONE);
        }
        if (btnSelectPaymentQr != null) btnSelectPaymentQr.setEnabled(admin);
        if (btnSavePaymentQr != null) btnSavePaymentQr.setEnabled(admin);
        if (btnRemovePaymentQr != null) btnRemovePaymentQr.setEnabled(admin);

        if (currentSession != null) {
            String roleLbl = admin ? t("एडमिन (Admin)", "Admin") : t("स्टाफ (Staff)", "Staff");
            StringBuilder sb = new StringBuilder();
            sb.append(currentSession.getName()).append(" · ").append(roleLbl);
            if (currentSession.getLoginId().length() > 0) {
                sb.append("\n").append(t("लॉगिन ID: ", "Login ID: ")).append(currentSession.getLoginId());
            }
            if (currentSession.getEmail().length() > 0) {
                sb.append("\n").append(t("ईमेल: ", "Email: ")).append(currentSession.getEmail());
            }
            tvAccountUserSummary.setText(sb.toString());
            if (admin && etAdminAccountEmail != null) {
                etAdminAccountEmail.setText(currentSession.getEmail());
            }
        }
    }

    private void setupPaymentQrSection() {
        ((TextView) findViewById(R.id.lblPaymentQrTitle)).setText(
                t("पेमेंट QR (Payment QR - ऑफ़लाइन)", "Payment QR (Offline)"));
        ((TextView) findViewById(R.id.tvPaymentQrHint)).setText(t(
                "केवल एडमिन: अपना UPI / भुगतान QR फ़ोन में ऑफ़लाइन सहेजें। ग्राहक WhatsApp रिमाइंडर भेजते समय यह स्वतः जुड़ जाएगा।",
                "Admin Only: Save your payment QR offline on this device. It attaches automatically to customer WhatsApp reminders."));
        btnSavePaymentQr.setText(t("QR सहेजें (Save QR)", "Save QR"));
        btnRemovePaymentQr.setText(t("QR हटाएं (Remove QR)", "Remove QR"));

        btnSelectPaymentQr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isAdminSession()) {
                    showToast(t("केवल एडमिन भुगतान QR बदल सकता है", "Only Admin can manage Payment QR"));
                    return;
                }
                launchPaymentQrPicker();
            }
        });

        btnSavePaymentQr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isAdminSession()) {
                    showToast(t("केवल एडमिन भुगतान QR सहेज सकता है", "Only Admin can save Payment QR"));
                    return;
                }
                if (hasUnsavedQrSelection && pendingQrBitmap != null) {
                    try {
                        PaymentQrManager.saveQrBitmapOffline(SettingsActivity.this, pendingQrBitmap);
                        hasUnsavedQrSelection = false;
                        pendingQrBitmap = null;
                        bindPaymentQrSection();
                        showToast(t("पेमेंट QR ऑफ़लाइन सहेजा गया", "Payment QR saved offline"));
                    } catch (SecurityException se) {
                        showToast(t("केवल एडमिन अनुमति है", "Admin access required"));
                    } catch (Exception e) {
                        showToast(t("QR सहेजने में त्रुटि: " + e.getMessage(),
                                "Failed to save Payment QR: " + e.getMessage()));
                    }
                } else if (PaymentQrManager.hasSavedQr(SettingsActivity.this)) {
                    showToast(t("पेमेंट QR पहले से ऑफ़लाइन सहेजा हुआ है", "Payment QR is already saved offline"));
                } else {
                    showToast(t("कृपया पहले 'Select QR Image' से QR छवि चुनें",
                            "Please select a QR image first"));
                }
            }
        });

        btnRemovePaymentQr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isAdminSession()) {
                    showToast(t("केवल एडमिन भुगतान QR हटा सकता है", "Only Admin can remove Payment QR"));
                    return;
                }
                if (hasUnsavedQrSelection && !PaymentQrManager.hasSavedQr(SettingsActivity.this)) {
                    hasUnsavedQrSelection = false;
                    pendingQrBitmap = null;
                    bindPaymentQrSection();
                    return;
                }
                confirmAction(
                        t("पेमेंट QR हटाएं?", "Remove Payment QR?"),
                        t("क्या आप डिवाइस से सहेजा गया पेमेंट QR हटाना चाहते हैं?",
                                "Remove the offline saved Payment QR from this device?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                if (!isAdminSession()) return;
                                PaymentQrManager.removeSavedQr(SettingsActivity.this);
                                hasUnsavedQrSelection = false;
                                pendingQrBitmap = null;
                                bindPaymentQrSection();
                                showToast(t("पेमेंट QR हटाया गया", "Payment QR removed"));
                            }
                        });
            }
        });
    }

    private void launchPaymentQrPicker() {
        Intent pickIntent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            pickIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pickIntent.addCategory(Intent.CATEGORY_OPENABLE);
            pickIntent.setType("image/*");
            pickIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            pickIntent = new Intent(Intent.ACTION_GET_CONTENT);
            pickIntent.setType("image/*");
        }
        try {
            startActivityForResult(
                    Intent.createChooser(pickIntent, t("पेमेंट QR छवि चुनें", "Select Payment QR Image")),
                    REQ_PICK_PAYMENT_QR);
        } catch (ActivityNotFoundException e) {
            Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
            fallback.setType("image/*");
            try {
                startActivityForResult(fallback, REQ_PICK_PAYMENT_QR);
            } catch (Exception ex) {
                showToast(t("फ़ोन में कोई गैलरी या फ़ाइल पिकर ऐप नहीं मिला",
                        "No gallery or file picker app available"));
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_PAYMENT_QR || resultCode != Activity.RESULT_OK) {
            return;
        }
        if (!isAdminSession()) {
            showToast(t("केवल एडमिन भुगतान QR जोड़ सकता है", "Only Admin can add Payment QR"));
            return;
        }
        if (data == null || data.getData() == null) {
            showToast(t("कोई QR छवि नहीं चुनी गई", "No QR image selected"));
            return;
        }
        Uri imageUri = data.getData();
        try {
            Bitmap decoded = PaymentQrManager.decodeSelectedQrFromUri(this, imageUri);
            pendingQrBitmap = decoded;
            hasUnsavedQrSelection = true;
            bindPaymentQrSection();
            showToast(t("QR छवि लोड हो गई — सहेजने के लिए 'Save QR' दबाएं",
                    "QR image selected — tap 'Save QR' to save offline"));
        } catch (SecurityException se) {
            showToast(t("छवि पढ़ने की अनुमति नहीं मिली", "Permission denied reading selected image"));
        } catch (OutOfMemoryError oom) {
            showToast(t("छवि बहुत बड़ी है, कृपया छोटी छवि चुनें",
                    "Image is too large, please pick a smaller image"));
        } catch (IOException ioe) {
            showToast(t("अमान्य या क्षतिग्रस्त छवि फ़ाइल",
                    "Invalid or unreadable image file"));
        } catch (Exception ex) {
            showToast(t("QR छवि लोड करने में त्रुटि", "Failed to load selected QR image"));
        }
    }

    private void bindPaymentQrSection() {
        if (cardAdminPaymentQr == null) return;
        if (!isAdminSession()) {
            cardAdminPaymentQr.setVisibility(View.GONE);
            return;
        }
        cardAdminPaymentQr.setVisibility(View.VISIBLE);

        if (hasUnsavedQrSelection && pendingQrBitmap != null && !pendingQrBitmap.isRecycled()) {
            ivPaymentQrPreview.setImageBitmap(pendingQrBitmap);
            ivPaymentQrPreview.setVisibility(View.VISIBLE);
            tvPaymentQrEmpty.setVisibility(View.GONE);
            tvPaymentQrStatus.setText(t("नई QR छवि चुनी गई — सहेजने के लिए 'Save QR' दबाएं",
                    "Selected (unsaved) — tap 'Save QR' to store offline"));
            tvPaymentQrStatus.setTextColor(getResources().getColor(R.color.warning_text));
            btnSelectPaymentQr.setText(t("QR छवि बदलें", "Select QR Image"));
            btnSavePaymentQr.setEnabled(true);
            btnRemovePaymentQr.setVisibility(View.VISIBLE);
            return;
        }

        Bitmap savedQr = PaymentQrManager.loadSavedQrBitmap(this);
        if (savedQr != null) {
            ivPaymentQrPreview.setImageBitmap(savedQr);
            ivPaymentQrPreview.setVisibility(View.VISIBLE);
            tvPaymentQrEmpty.setVisibility(View.GONE);
            tvPaymentQrStatus.setText(t("ऑफ़लाइन सहेजा गया · WhatsApp रिमाइंडर के लिए तैयार",
                    "Saved offline · Ready for Customer WhatsApp Reminders"));
            tvPaymentQrStatus.setTextColor(getResources().getColor(R.color.jama_green));
            btnSelectPaymentQr.setText(t("QR छवि बदलें", "Replace QR Image"));
            btnSavePaymentQr.setEnabled(true);
            btnRemovePaymentQr.setVisibility(View.VISIBLE);
        } else {
            ivPaymentQrPreview.setImageDrawable(null);
            ivPaymentQrPreview.setVisibility(View.GONE);
            tvPaymentQrEmpty.setVisibility(View.VISIBLE);
            tvPaymentQrEmpty.setText(t("अभी कोई पेमेंट QR सहेजा नहीं गया है",
                    "No Payment QR saved yet"));
            tvPaymentQrStatus.setText(t("ऑफ़लाइन QR सेट नहीं है", "Not configured yet"));
            tvPaymentQrStatus.setTextColor(getResources().getColor(R.color.text_muted));
            btnSelectPaymentQr.setText(t("QR छवि चुनें", "Select QR Image"));
            btnSavePaymentQr.setEnabled(true);
            btnRemovePaymentQr.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAccountSectionUi();
        bindBrandingPreview();
        bindPaymentQrSection();
    }

    @Override
    protected void onTrialStateUpdated(boolean lifetimeActivated, long remainingMs) {
        if (tvSettingsLicenseStatus == null || btnOpenActivation == null) {
            return;
        }
        if (lifetimeActivated) {
            tvSettingsLicenseStatus.setText(t(
                    "लाइफटाइम पूर्ण संस्करण सक्रिय (LIFETIME FULL VERSION ACTIVATED)",
                    "LIFETIME FULL VERSION ACTIVATED"));
            tvSettingsLicenseStatus.setTextColor(getResources().getColor(R.color.jama_green));
            btnOpenActivation.setVisibility(View.GONE);
        } else {
            String formatted = TrialActivationManager.formatCountdown(remainingMs);
            tvSettingsLicenseStatus.setText(t(
                    "15-मिनट मुफ़्त ट्रायल सक्रिय · शेष समय: " + formatted,
                    "15-Minute Free Trial Active · Remaining: " + formatted));
            tvSettingsLicenseStatus.setTextColor(getResources().getColor(R.color.warning_text));
            btnOpenActivation.setVisibility(View.VISIBLE);
        }
    }

    private void bindBrandingPreview() {
        String customAppName = BrandingManager.getAppName(this);
        TextView tvSettingsTitle = findViewById(R.id.tvSettingsTitle);
        tvSettingsTitle.setText(customAppName + " · " + t("सेटिंग्स", "Settings"));

        tvSettingsBrandName.setText(customAppName);
        etSettingsAppName.setText(customAppName);
        etSettingsAppName.setError(null);

        Bitmap logo = BrandingManager.loadLogoBitmap(this);
        if (logo != null) {
            ivSettingsBrandLogo.setImageBitmap(logo);
        } else {
            ivSettingsBrandLogo.setImageResource(R.drawable.ic_launcher_vector);
        }

        LauncherAliasHelper.AliasOption opt = LauncherAliasHelper.findAlias(
                BrandingManager.getSavedAlias(this));
        tvSettingsLauncherStyle.setText(
                t("लॉन्चर स्टाइल: ", "Launcher: ") + getString(opt.labelResId));
    }

    private boolean isSinglePhoneValid(String phone) {
        if (phone == null || phone.trim().length() == 0) {
            return true;
        }
        String p = phone.trim();
        if (p.contains(",") || p.contains(";") || p.contains("/") || p.contains("\n")) {
            return false;
        }
        int digits = 0;
        for (int i = 0; i < p.length(); i++) {
            char ch = p.charAt(i);
            if (Character.isDigit(ch)) {
                digits++;
            } else if (ch != '+' && ch != '-' && ch != ' ') {
                return false;
            }
        }
        return digits >= 6 && digits <= 15;
    }

    private void bindValues() {
        etShopName.setText(appSettings.shopName);
        etShopPhone.setText(appSettings.shopPhone);
        etShopPhone2.setText(appSettings.shopPhone2);
        etShopAddress.setText(appSettings.shopAddress);
        etCurrencySymbol.setText(appSettings.currencySymbol);
        spLanguage.setSelection("en".equals(LocaleHelper.getLanguage(this)) ? 1 : 0);
        for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i].equalsIgnoreCase(appSettings.businessType)) {
                spBusinessPreset.setSelection(i);
                break;
            }
        }

        etShopGstin.setText(appSettings.shopGstin);
        for (int i = 0; i < GstUtils.INDIAN_STATES.length; i++) {
            if (GstUtils.INDIAN_STATES[i].equalsIgnoreCase(appSettings.shopState)) {
                spShopState.setSelection(i);
                break;
            }
        }
        spGstPricingMode.setSelection(GstUtils.PRICING_INCLUSIVE.equalsIgnoreCase(appSettings.gstPricingMode) ? 1 : 0);
        etGstRates.setText(appSettings.gstRates);
        etBillPrefix.setText(appSettings.billPrefix);
        etGstBillPrefix.setText(appSettings.gstBillPrefix);

        bindBrandingPreview();
        bindPaymentQrSection();
    }
}
