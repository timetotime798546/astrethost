package com.smartshop.stockmanager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.model.AppSettings;
import com.smartshop.stockmanager.util.LocaleHelper;

public class SettingsActivity extends BaseActivity {

    private EditText etShopName, etShopPhone, etShopAddress, etCurrencySymbol;
    private Spinner spLanguage, spBusinessPreset;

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
        etShopAddress = findViewById(R.id.etShopAddress);
        etCurrencySymbol = findViewById(R.id.etCurrencySymbol);
        spLanguage = findViewById(R.id.spLanguage);
        spBusinessPreset = findViewById(R.id.spBusinessPreset);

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

        bindValues();

        findViewById(R.id.btnSaveShopProfile).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AppSettings s = new AppSettings();
                s.shopName = etShopName.getText().toString().trim();
                if (s.shopName.length() == 0) s.shopName = "मेरा स्मार्ट शॉप";
                s.shopPhone = etShopPhone.getText().toString().trim();
                s.shopAddress = etShopAddress.getText().toString().trim();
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

    private void bindValues() {
        etShopName.setText(appSettings.shopName);
        etShopPhone.setText(appSettings.shopPhone);
        etShopAddress.setText(appSettings.shopAddress);
        etCurrencySymbol.setText(appSettings.currencySymbol);
        spLanguage.setSelection("en".equals(LocaleHelper.getLanguage(this)) ? 1 : 0);
        for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i].equalsIgnoreCase(appSettings.businessType)) {
                spBusinessPreset.setSelection(i);
                break;
            }
        }
    }
}
