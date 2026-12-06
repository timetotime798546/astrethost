package com.krishnaflower.app.ui;

import android.Manifest;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.krishnaflower.app.R;
import com.krishnaflower.app.data.DatabaseHelper;
import com.krishnaflower.app.model.ShopSettings;
import com.krishnaflower.app.util.BackupRestoreHelper;
import com.krishnaflower.app.util.ImageStorageHelper;
import com.krishnaflower.app.util.LanguageManager;
import com.krishnaflower.app.util.TrialManager;

import java.io.File;

public class SettingsActivity extends BaseActivity {

    private static final int REQ_PICK_LOGO = 101;
    private static final int REQ_PICK_QR = 102;
    private static final int REQ_CREATE_BACKUP_ZIP = 103;
    private static final int REQ_OPEN_RESTORE_ZIP = 104;
    private static final int REQ_STORAGE_PERM = 201;

    private DatabaseHelper db;
    private ShopSettings currentSettings;
    private int pendingPickTarget = 0;

    private EditText etShopName;
    private EditText etPhone1;
    private EditText etPhone2;
    private EditText etShopEmail;
    private EditText etAddress;
    private EditText etCity;
    private EditText etState;
    private EditText etUpiId;

    private ImageView ivLogoPreview;
    private ImageView ivQrPreview;
    private TextView tvLangStatus;
    private TextView tvLicenseStatus;
    private TextView tvBackupPathStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        db = DatabaseHelper.getInstance(this);
        currentSettings = db.getShopSettings();

        etShopName = findViewById(R.id.etShopName);
        etPhone1 = findViewById(R.id.etShopPhone1);
        etPhone2 = findViewById(R.id.etShopPhone2);
        etShopEmail = findViewById(R.id.etShopEmail);
        etAddress = findViewById(R.id.etShopAddress);
        etCity = findViewById(R.id.etShopCity);
        etState = findViewById(R.id.etShopState);
        etUpiId = findViewById(R.id.etUpiId);
        ivLogoPreview = findViewById(R.id.ivLogoPreview);
        ivQrPreview = findViewById(R.id.ivQrPreview);
        tvLangStatus = findViewById(R.id.tvSettingsLangValue);
        tvLicenseStatus = findViewById(R.id.tvSettingsLicenseStatus);
        tvBackupPathStatus = findViewById(R.id.tvBackupPathStatus);

        populateFields();

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnToggleLanguageSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                LanguageManager.toggleLanguage(SettingsActivity.this);
                recreate();
            }
        });

        findViewById(R.id.btnUploadLogo).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestGalleryPick(REQ_PICK_LOGO);
            }
        });

        findViewById(R.id.btnRemoveLogo).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ImageStorageHelper.deleteFileQuietly(currentSettings.getLogoPath());
                currentSettings.setLogoPath("");
                db.saveShopSettings(currentSettings);
                refreshImagePreviews();
            }
        });

        findViewById(R.id.btnUploadQr).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestGalleryPick(REQ_PICK_QR);
            }
        });

        findViewById(R.id.btnRemoveQr).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ImageStorageHelper.deleteFileQuietly(currentSettings.getQrImagePath());
                currentSettings.setQrImagePath("");
                db.saveShopSettings(currentSettings);
                refreshImagePreviews();
            }
        });

        findViewById(R.id.btnResetDefaults).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmResetDefaults();
            }
        });

        findViewById(R.id.btnSaveSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveSettings();
            }
        });

        findViewById(R.id.btnOpenActivation).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, ActivationActivity.class));
            }
        });

        findViewById(R.id.btnBackupZip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchBackupPicker();
            }
        });

        findViewById(R.id.btnRestoreZip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchRestorePicker();
            }
        });
    }

    private void confirmResetDefaults() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_defaults_title)
                .setMessage(R.string.reset_defaults_message)
                .setPositiveButton(R.string.reset_defaults_btn, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        currentSettings = db.resetShopSettingsToDefaults();
                        populateFields();
                        Toast.makeText(SettingsActivity.this, R.string.reset_defaults_done, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void populateFields() {
        etShopName.setText(currentSettings.getShopName());
        etPhone1.setText(currentSettings.getPhone1());
        etPhone2.setText(currentSettings.getPhone2());
        etShopEmail.setText(currentSettings.getEmail());
        etAddress.setText(currentSettings.getAddress());
        etCity.setText(currentSettings.getCity());
        etState.setText(currentSettings.getState());
        etUpiId.setText(currentSettings.getUpiId());

        tvLangStatus.setText(LanguageManager.isHindi(this) ? "हिन्दी (Hindi)" : "English");
        if (TrialManager.isLifetimeActivated(this)) {
            tvLicenseStatus.setText(R.string.license_lifetime_active);
        } else {
            String rem = TrialManager.formatRemainingTime(TrialManager.getRemainingTrialMs(this));
            tvLicenseStatus.setText(getString(R.string.trial_banner_prefix) + " " + rem);
        }

        refreshImagePreviews();
    }

    private void refreshImagePreviews() {
        Bitmap logo = ImageStorageHelper.loadBitmapSafe(currentSettings.getLogoPath(), 300);
        if (logo != null) {
            ivLogoPreview.setImageBitmap(logo);
        } else {
            ivLogoPreview.setImageResource(R.drawable.ic_shop);
        }

        Bitmap qr = ImageStorageHelper.loadBitmapSafe(currentSettings.getQrImagePath(), 400);
        if (qr != null) {
            ivQrPreview.setImageBitmap(qr);
        } else {
            ivQrPreview.setImageResource(R.drawable.ic_upi_qr);
        }
    }

    private void requestGalleryPick(int reqCode) {
        String perm = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            launchGallery(reqCode);
        } else {
            pendingPickTarget = reqCode;
            ActivityCompat.requestPermissions(this, new String[]{perm}, REQ_STORAGE_PERM);
        }
    }

    private void launchGallery(int reqCode) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, getString(R.string.choose_image)), reqCode);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE_PERM && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (pendingPickTarget != 0) {
                launchGallery(pendingPickTarget);
                pendingPickTarget = 0;
            }
        }
    }

    private void launchBackupPicker() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, BackupRestoreHelper.defaultBackupFileName());
        try {
            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivityForResult(intent, REQ_CREATE_BACKUP_ZIP);
            } else {
                promptFallbackBackupSave();
            }
        } catch (Exception e) {
            promptFallbackBackupSave();
        }
    }

    private void promptFallbackBackupSave() {
        File dir = getExternalFilesDir("Backups");
        if (dir == null) {
            dir = new File(getFilesDir(), "backups");
        }
        final File destFile = new File(dir, BackupRestoreHelper.defaultBackupFileName());
        new AlertDialog.Builder(this)
                .setTitle(R.string.backup_fallback_title)
                .setMessage(getString(R.string.backup_fallback_message, destFile.getAbsolutePath()))
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        BackupRestoreHelper.BackupResult res = BackupRestoreHelper.exportBackupToFile(SettingsActivity.this, destFile);
                        if (res.success) {
                            String msg = getString(R.string.backup_saved_at, res.displayPath);
                            tvBackupPathStatus.setText(msg);
                            Toast.makeText(SettingsActivity.this, msg, Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(SettingsActivity.this,
                                    getString(R.string.backup_failed, res.errorMessage), Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void launchRestorePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/zip",
                "application/x-zip-compressed",
                "application/octet-stream"
        });
        try {
            startActivityForResult(intent, REQ_OPEN_RESTORE_ZIP);
        } catch (Exception e) {
            Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
            fallback.setType("application/zip");
            fallback.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(fallback, getString(R.string.restore_zip_btn)), REQ_OPEN_RESTORE_ZIP);
        }
    }

    private void confirmAndRestoreFromUri(final Uri uri) {
        final String displayPath = BackupRestoreHelper.resolveDisplayPath(this, uri);
        new AlertDialog.Builder(this)
                .setTitle(R.string.restore_confirm_title)
                .setMessage(getString(R.string.restore_confirm_message, displayPath))
                .setPositiveButton(R.string.restore_action, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        BackupRestoreHelper.BackupResult res = BackupRestoreHelper.restoreBackupFromUri(SettingsActivity.this, uri);
                        if (res.success) {
                            String msg = getString(R.string.restore_success, res.displayPath);
                            tvBackupPathStatus.setText(msg);
                            Toast.makeText(SettingsActivity.this, msg, Toast.LENGTH_LONG).show();
                            Class<?> target = (TrialManager.isTrialExpired(SettingsActivity.this)
                                    && !TrialManager.isLifetimeActivated(SettingsActivity.this))
                                    ? ActivationActivity.class
                                    : MainActivity.class;
                            Intent restart = new Intent(SettingsActivity.this, target);
                            restart.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(restart);
                            finish();
                        } else {
                            Toast.makeText(SettingsActivity.this,
                                    getString(R.string.restore_failed, res.errorMessage), Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            if (requestCode == REQ_PICK_LOGO) {
                String saved = ImageStorageHelper.saveGalleryImageToInternal(this, uri, "shop_logo");
                if (saved.length() > 0) {
                    ImageStorageHelper.deleteFileQuietly(currentSettings.getLogoPath());
                    currentSettings.setLogoPath(saved);
                    db.saveShopSettings(currentSettings);
                    refreshImagePreviews();
                }
            } else if (requestCode == REQ_PICK_QR) {
                String saved = ImageStorageHelper.saveGalleryImageToInternal(this, uri, "upi_qr");
                if (saved.length() > 0) {
                    ImageStorageHelper.deleteFileQuietly(currentSettings.getQrImagePath());
                    currentSettings.setQrImagePath(saved);
                    db.saveShopSettings(currentSettings);
                    refreshImagePreviews();
                }
            } else if (requestCode == REQ_CREATE_BACKUP_ZIP) {
                BackupRestoreHelper.BackupResult res = BackupRestoreHelper.exportBackupToUri(this, uri);
                if (res.success) {
                    String msg = getString(R.string.backup_saved_at, res.displayPath);
                    tvBackupPathStatus.setText(msg);
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, getString(R.string.backup_failed, res.errorMessage), Toast.LENGTH_LONG).show();
                }
            } else if (requestCode == REQ_OPEN_RESTORE_ZIP) {
                confirmAndRestoreFromUri(uri);
            }
        }
    }

    private void saveSettings() {
        currentSettings.setShopName(etShopName.getText().toString().trim());
        currentSettings.setPhone1(etPhone1.getText().toString().trim());
        currentSettings.setPhone2(etPhone2.getText().toString().trim());
        currentSettings.setEmail(etShopEmail.getText().toString().trim());
        currentSettings.setAddress(etAddress.getText().toString().trim());
        currentSettings.setCity(etCity.getText().toString().trim());
        currentSettings.setState(etState.getText().toString().trim());
        currentSettings.setUpiId(etUpiId.getText().toString().trim());
        db.saveShopSettings(currentSettings);
        Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show();
        finish();
    }
}
