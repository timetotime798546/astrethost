package com.dukantawave.app.ui;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.util.BrandingManager;
import com.dukantawave.app.util.LauncherAliasHelper;

import java.io.IOException;
import java.util.List;

public class ShopBrandingActivity extends BaseActivity {

    private static final int REQ_PICK_LOGO = 3011;

    private ScrollView scrollBranding;
    private EditText etCustomAppName;
    private ImageView ivLogoPreview;
    private LinearLayout layoutCropPanel;
    private SquareCropView cropView;
    private SeekBar seekZoom;
    private LinearLayout layoutAliasOptions;
    private LinearLayout cardBrandingPreview;

    private ImageView ivPreviewDashLogo;
    private TextView tvPreviewAppName;
    private TextView tvPreviewDashSub;
    private ImageView ivPreviewLauncherIcon;
    private TextView tvPreviewLauncherLabel;
    private TextView tvPreviewLauncherNote;

    private Bitmap pendingCroppedLogo;
    private boolean logoRemoved = false;
    private String selectedAliasSuffix;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isStaffSession()) {
            showToast(t("केवल एडमिन अनुमति है", "Admin access only"));
            finish();
            return;
        }
        setContentView(R.layout.activity_shop_branding);

        scrollBranding = findViewById(R.id.scrollBranding);
        etCustomAppName = findViewById(R.id.etCustomAppName);
        ivLogoPreview = findViewById(R.id.ivLogoPreview);
        layoutCropPanel = findViewById(R.id.layoutCropPanel);
        cropView = findViewById(R.id.cropView);
        seekZoom = findViewById(R.id.seekZoom);
        layoutAliasOptions = findViewById(R.id.layoutAliasOptions);
        cardBrandingPreview = findViewById(R.id.cardBrandingPreview);

        ivPreviewDashLogo = findViewById(R.id.ivPreviewDashLogo);
        tvPreviewAppName = findViewById(R.id.tvPreviewAppName);
        tvPreviewDashSub = findViewById(R.id.tvPreviewDashSub);
        ivPreviewLauncherIcon = findViewById(R.id.ivPreviewLauncherIcon);
        tvPreviewLauncherLabel = findViewById(R.id.tvPreviewLauncherLabel);
        tvPreviewLauncherNote = findViewById(R.id.tvPreviewLauncherNote);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        applyLocalizedLabels();
        loadSavedBranding();
        setupListeners();

        boolean openPicker = getIntent().getBooleanExtra("open_picker", false);
        boolean scrollPreview = getIntent().getBooleanExtra("scroll_preview", false);
        String draftName = getIntent().getStringExtra("draft_app_name");
        if (draftName != null && draftName.trim().length() > 0) {
            etCustomAppName.setText(draftName.trim());
        }

        updateLivePreview();

        if (openPicker) {
            launchGalleryPicker();
        } else if (scrollPreview) {
            scrollBranding.post(new Runnable() {
                @Override
                public void run() {
                    scrollBranding.smoothScrollTo(0, cardBrandingPreview.getTop());
                }
            });
        }
    }

    private void applyLocalizedLabels() {
        TextView tvTitle = findViewById(R.id.tvBrandingScreenTitle);
        tvTitle.setText(t("दुकान ऐप ब्रांडिंग (Customization)", "Shop App Customization"));

        ((TextView) findViewById(R.id.lblEditAppName)).setText(
                t("ऐप का नाम बदलें (Edit App Name)", "Edit App Name"));
        etCustomAppName.setHint(
                t("अपनी दुकान / ऐप का नाम लिखें", "Enter Custom Shop / App Name"));
        ((TextView) findViewById(R.id.tvAppNameHint)).setText(
                t("यह नाम डैशबोर्ड, टूलबार और ऐप के अंदर सभी प्रमुख जगहों पर दिखाई देगा।",
                        "This custom name is shown across the dashboard, toolbars, and in-app branding."));

        ((TextView) findViewById(R.id.lblChangeLogo)).setText(
                t("ऐप लोगो बदलें (Change App Logo)", "Change App Logo"));
        ((Button) findViewById(R.id.btnPickLogo)).setText(
                t("गैलरी से चुनें (Gallery)", "Select from Gallery"));
        ((Button) findViewById(R.id.btnClearLogo)).setText(
                t("डिफ़ॉल्ट लोगो रखें", "Reset to Default Logo"));

        ((TextView) findViewById(R.id.lblCropInstructions)).setText(
                t("चौकोर क्रॉप के लिए फ़ोटो को उंगली से खिसकाएं और ज़ूम सेट करें:",
                        "Drag to position inside the square frame and adjust zoom:"));
        ((TextView) findViewById(R.id.lblZoomSlider)).setText(
                t("ज़ूम (Zoom)", "Zoom"));
        ((Button) findViewById(R.id.btnApplyCrop)).setText(
                t("चौकोर क्रॉप लागू करें (Apply Crop)", "Apply Square Crop"));

        ((TextView) findViewById(R.id.lblLauncherSection)).setText(
                t("होम-स्क्रीन लॉन्चर आइकन और नाम", "Android Launcher Icon & Installed Name"));
        ((TextView) findViewById(R.id.tvLauncherExplanation)).setText(
                t("महत्वपूर्ण तकनीकी जानकारी: Android सिस्टम सुरक्षा के कारण, ऐप चलते समय गैलरी की किसी भी अनलिमिटेड फ़ोटो या टेक्स्ट से APK के अंदर का होम-स्क्रीन आइकन/नाम नहीं बदला जा सकता (इसके लिए नया APK बिल्ड चाहिए)। इसलिए नीचे दिए गए पहले से तैयार लॉन्चर स्टाइल चुनें (Android 8+ Adaptive और Android 5–7 Legacy दोनों समर्थित हैं)। आपका कस्टम नाम व क्रॉप लोगो ऐप के अंदर तुरंत लागू होता है।",
                        "Android Platform Note: Compiled APK launcher resources cannot be rewritten at runtime for arbitrary unlimited icons/labels without building a separate APK. Choose a predefined launcher style below (supports Android 8+ Adaptive & Android 5–7 Legacy icons). Your custom app name and cropped logo update everywhere inside the app."));

        ((TextView) findViewById(R.id.lblBrandingPreview)).setText(
                t("ब्रांडिंग प्रीव्यू (Preview App Branding)", "Preview App Branding"));
        ((TextView) findViewById(R.id.lblDashPreviewCaption)).setText(
                t("डैशबोर्ड हेडर प्रीव्यू", "Dashboard Header Preview"));
        ((TextView) findViewById(R.id.lblLauncherPreviewCaption)).setText(
                t("फ़ोन होम-स्क्रीन लॉन्चर प्रीव्यू", "Home Screen Launcher Preview"));

        ((Button) findViewById(R.id.btnSaveBranding)).setText(
                t("ब्रांडिंग सहेजें (Save Branding)", "Save Branding"));
        ((Button) findViewById(R.id.btnResetBranding)).setText(
                t("डिफ़ॉल्ट पर रीसेट करें", "Reset to Default"));
    }

    private void loadSavedBranding() {
        etCustomAppName.setText(BrandingManager.getAppName(this));
        Bitmap savedLogo = BrandingManager.loadLogoBitmap(this);
        if (savedLogo != null) {
            pendingCroppedLogo = savedLogo;
            ivLogoPreview.setImageBitmap(savedLogo);
        } else {
            pendingCroppedLogo = null;
            ivLogoPreview.setImageResource(R.drawable.ic_launcher_vector);
        }
        logoRemoved = false;
        selectedAliasSuffix = BrandingManager.getSavedAlias(this);
        renderAliasOptions();
    }

    private void setupListeners() {
        etCustomAppName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateLivePreview();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        findViewById(R.id.btnPickLogo).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchGalleryPicker();
            }
        });

        findViewById(R.id.btnClearLogo).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pendingCroppedLogo = null;
                logoRemoved = true;
                layoutCropPanel.setVisibility(View.GONE);
                ivLogoPreview.setImageResource(R.drawable.ic_launcher_vector);
                updateLivePreview();
                showToast(t("डिफ़ॉल्ट लोगो चुना गया (सहेजने के लिए Save दबाएं)",
                        "Default logo selected (tap Save Branding to apply)"));
            }
        });

        seekZoom.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float zoom = 1.0f + (progress / 100.0f);
                cropView.setZoomFactor(zoom);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        findViewById(R.id.btnApplyCrop).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyPendingCrop(true);
            }
        });

        findViewById(R.id.btnSaveBranding).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveBranding();
            }
        });

        findViewById(R.id.btnResetBranding).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmAction(
                        t("ब्रांडिंग रीसेट करें", "Reset Branding"),
                        t("क्या आप कस्टम नाम, लोगो और लॉन्चर आइकन को डिफ़ॉल्ट पर वापस लाना चाहते हैं?",
                                "Restore default app name, logo, and launcher icon?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                BrandingManager.resetBranding(ShopBrandingActivity.this);
                                layoutCropPanel.setVisibility(View.GONE);
                                loadSavedBranding();
                                updateLivePreview();
                                showToast(t("ब्रांडिंग डिफ़ॉल्ट पर रीसेट हो गई", "Branding reset to default"));
                            }
                        });
            }
        });
    }

    private void launchGalleryPicker() {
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
                    Intent.createChooser(pickIntent, t("लोगो छवि चुनें", "Select Logo Image")),
                    REQ_PICK_LOGO);
        } catch (ActivityNotFoundException e) {
            Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
            fallback.setType("image/*");
            try {
                startActivityForResult(fallback, REQ_PICK_LOGO);
            } catch (Exception ex) {
                showToast(t("फ़ोन में कोई गैलरी या फ़ाइल ऐप नहीं मिला",
                        "No gallery or image picker app available"));
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_LOGO || resultCode != Activity.RESULT_OK) {
            return;
        }
        if (data == null || data.getData() == null) {
            showToast(t("कोई छवि नहीं चुनी गई", "No image was selected"));
            return;
        }
        Uri imageUri = data.getData();
        try {
            Bitmap decoded = BrandingManager.decodeSampledBitmapFromUri(this, imageUri, 1024);
            cropView.setImageBitmap(decoded);
            seekZoom.setProgress(0);
            layoutCropPanel.setVisibility(View.VISIBLE);
            showToast(t("छवि लोड हो गई — चौकोर क्रॉप सेट करें",
                    "Image loaded — adjust square crop below"));
        } catch (SecurityException se) {
            showToast(t("छवि पढ़ने की अनुमति नहीं मिली", "Permission denied reading selected image"));
        } catch (OutOfMemoryError oom) {
            showToast(t("छवि बहुत बड़ी है, कृपया छोटी छवि चुनें",
                    "Image is too large to process, please pick a smaller image"));
        } catch (IOException ioe) {
            showToast(t("अमान्य या क्षतिग्रस्त छवि फ़ाइल",
                    "Invalid or unreadable image file: " + ioe.getMessage()));
        } catch (Exception ex) {
            showToast(t("छवि लोड करने में त्रुटि", "Unable to load selected image"));
        }
    }

    private void applyPendingCrop(boolean showFeedback) {
        if (!cropView.hasBitmap()) {
            return;
        }
        try {
            Bitmap cropped = cropView.cropToSquareBitmap(512);
            if (cropped != null) {
                pendingCroppedLogo = cropped;
                logoRemoved = false;
                ivLogoPreview.setImageBitmap(cropped);
                layoutCropPanel.setVisibility(View.GONE);
                updateLivePreview();
                if (showFeedback) {
                    showToast(t("चौकोर लोगो क्रॉप तैयार है", "Square logo cropped and ready"));
                }
            }
        } catch (OutOfMemoryError oom) {
            showToast(t("क्रॉप करने में मेमोरी त्रुटि", "Out of memory while cropping image"));
        }
    }

    private void renderAliasOptions() {
        layoutAliasOptions.removeAllViews();
        List<LauncherAliasHelper.AliasOption> options = LauncherAliasHelper.getAvailableAliases();
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(10 * density);
        int gap = Math.round(8 * density);
        int iconSize = Math.round(40 * density);

        for (int i = 0; i < options.size(); i++) {
            final LauncherAliasHelper.AliasOption opt = options.get(i);
            final boolean isSelected = opt.aliasSuffix.equals(selectedAliasSuffix);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(pad, pad, pad, pad);
            row.setBackgroundResource(isSelected ? R.drawable.bg_teal_soft : R.drawable.bg_input);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            row.setLayoutParams(lp);

            RadioButton radio = new RadioButton(this);
            radio.setChecked(isSelected);
            radio.setClickable(false);
            radio.setFocusable(false);

            ImageView ivIcon = new ImageView(this);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconSize, iconSize);
            iconLp.leftMargin = Math.round(4 * density);
            iconLp.rightMargin = Math.round(10 * density);
            ivIcon.setLayoutParams(iconLp);
            ivIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            ivIcon.setImageResource(opt.iconResId);

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvName = new TextView(this);
            tvName.setText(getString(opt.labelResId));
            tvName.setTextSize(14);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setTextColor(getResources().getColor(R.color.text_primary));

            TextView tvDesc = new TextView(this);
            tvDesc.setText(isHindi ? opt.descHi : opt.descEn);
            tvDesc.setTextSize(11);
            tvDesc.setTextColor(getResources().getColor(R.color.text_secondary));

            textCol.addView(tvName);
            textCol.addView(tvDesc);

            row.addView(radio);
            row.addView(ivIcon);
            row.addView(textCol);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedAliasSuffix = opt.aliasSuffix;
                    renderAliasOptions();
                    updateLivePreview();
                }
            });

            layoutAliasOptions.addView(row);
        }
    }

    private void updateLivePreview() {
        String enteredName = etCustomAppName.getText().toString().trim();
        if (enteredName.length() == 0) {
            enteredName = getString(R.string.app_name);
        }
        tvPreviewAppName.setText(enteredName);
        tvPreviewDashSub.setText(appSettings.shopName + " · " + appSettings.businessType);

        if (pendingCroppedLogo != null && !logoRemoved) {
            ivPreviewDashLogo.setImageBitmap(pendingCroppedLogo);
        } else {
            ivPreviewDashLogo.setImageResource(R.drawable.ic_launcher_vector);
        }

        LauncherAliasHelper.AliasOption opt = LauncherAliasHelper.findAlias(selectedAliasSuffix);
        ivPreviewLauncherIcon.setImageResource(opt.iconResId);
        tvPreviewLauncherLabel.setText(getString(opt.labelResId));
        tvPreviewLauncherNote.setText(t(
                "होम स्क्रीन पर चयनित प्रीसेट आइकन (" + getString(opt.labelResId) + ") और ऐप के अंदर कस्टम नाम '" + enteredName + "' दिखेगा",
                "Home screen uses preset '" + getString(opt.labelResId) + "'; in-app uses '" + enteredName + "' & cropped logo"));
    }

    private void saveBranding() {
        String customName = etCustomAppName.getText().toString().trim();
        if (customName.length() == 0) {
            etCustomAppName.setError(t("ऐप का नाम खाली नहीं हो सकता", "App name cannot be empty"));
            etCustomAppName.requestFocus();
            showToast(t("कृपया वैध ऐप नाम दर्ज करें", "Please enter a valid app name"));
            return;
        }

        // If user positioned a crop without tapping Apply Crop first, capture it automatically
        if (layoutCropPanel.getVisibility() == View.VISIBLE && cropView.hasBitmap()) {
            applyPendingCrop(false);
        }

        try {
            BrandingManager.saveAppName(this, customName);

            if (pendingCroppedLogo != null && !logoRemoved) {
                BrandingManager.saveLogoBitmap(this, pendingCroppedLogo);
            } else if (logoRemoved) {
                BrandingManager.clearLogo(this);
            }

            String prevAlias = BrandingManager.getSavedAlias(this);
            boolean aliasChanged = !selectedAliasSuffix.equals(prevAlias);
            if (aliasChanged) {
                LauncherAliasHelper.applyLauncherAlias(this, selectedAliasSuffix);
            } else {
                LauncherAliasHelper.ensureSingleAliasActive(this);
            }

            if (aliasChanged) {
                showToast(t("ब्रांडिंग सहेजी गई! होम-स्क्रीन आइकन कुछ सेकंड में अपडेट होगा।",
                        "Branding saved! Home-screen launcher icon will refresh in a few seconds."));
            } else {
                showToast(t("दुकान ब्रांडिंग सफलतापूर्वक सहेजी गई",
                        "Shop app branding saved successfully"));
            }
            finish();
        } catch (IOException ioe) {
            showToast(t("लोगो सहेजने में त्रुटि: " + ioe.getMessage(),
                    "Failed to save logo: " + ioe.getMessage()));
        } catch (Exception e) {
            showToast(t("ब्रांडिंग सहेजने में त्रुटि: " + e.getMessage(),
                    "Failed to save branding: " + e.getMessage()));
        }
    }
}
