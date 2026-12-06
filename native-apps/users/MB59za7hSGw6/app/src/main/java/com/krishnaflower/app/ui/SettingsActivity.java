package com.krishnaflower.app.ui;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.krishnaflower.app.R;
import com.krishnaflower.app.data.DatabaseHelper;
import com.krishnaflower.app.model.ShopSettings;
import com.krishnaflower.app.util.BackupRestoreHelper;
import com.krishnaflower.app.util.ImageStorageHelper;
import com.krishnaflower.app.util.LanguageManager;
import com.krishnaflower.app.util.StorageVolumeHelper;
import com.krishnaflower.app.util.TrialManager;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends BaseActivity {

    private static final int REQ_PICK_LOGO = 101;
    private static final int REQ_PICK_QR = 102;
    private static final int REQ_CREATE_BACKUP_ZIP = 103;
    private static final int REQ_OPEN_RESTORE_ZIP = 104;
    private static final int REQ_PICK_BACKUP_TREE = 105;
    private static final int REQ_STORAGE_PERM = 201;
    private static final int REQ_BACKUP_STORAGE_PERM = 202;

    private DatabaseHelper db;
    private ShopSettings currentSettings;
    private int pendingPickTarget = 0;
    private boolean pendingBackupDialogIsExport = false;
    private boolean awaitingBackupPermissionResult = false;
    private String pendingTreeBackupFileName = "";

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
                openBackupOrRestoreStorageFlow(true);
            }
        });

        findViewById(R.id.btnRestoreZip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openBackupOrRestoreStorageFlow(false);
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

    // --- Backup & Restore Storage Picker (Internal Storage + SD Card + SAF) ---

    private void openBackupOrRestoreStorageFlow(boolean isExport) {
        pendingBackupDialogIsExport = isExport;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Build.VERSION.SDK_INT <= 32) {
            List<String> needed = new ArrayList<String>();
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            }
            if (isExport && Build.VERSION.SDK_INT <= 29
                    && ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
            if (!needed.isEmpty()) {
                awaitingBackupPermissionResult = true;
                ActivityCompat.requestPermissions(this, needed.toArray(new String[needed.size()]), REQ_BACKUP_STORAGE_PERM);
                return;
            }
        }
        showStorageBrowserDialog(isExport);
    }

    private void showStorageBrowserDialog(final boolean isExport) {
        final List<StorageVolumeHelper.StorageOption> volumes = StorageVolumeHelper.detectStorageVolumes(this);
        final StorageVolumeHelper.StorageOption internalOpt = volumes.get(0);
        StorageVolumeHelper.StorageOption foundSd = null;
        for (int i = 0; i < volumes.size(); i++) {
            if (volumes.get(i).isSdCard) {
                foundSd = volumes.get(i);
                break;
            }
        }
        final StorageVolumeHelper.StorageOption sdOpt = foundSd;

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_storage_picker, null);
        final MaterialButton btnVolInternal = view.findViewById(R.id.btnVolInternal);
        final MaterialButton btnVolSdCard = view.findViewById(R.id.btnVolSdCard);
        final TextView tvSdStatusHint = view.findViewById(R.id.tvSdStatusHint);
        final MaterialButton btnNavUp = view.findViewById(R.id.btnNavUp);
        final TextView tvCurrentVolumeBadge = view.findViewById(R.id.tvCurrentVolumeBadge);
        final MaterialButton btnNewFolder = view.findViewById(R.id.btnNewFolder);
        final View layoutExportInputs = view.findViewById(R.id.layoutExportInputs);
        final EditText etTargetFolderPath = view.findViewById(R.id.etTargetFolderPath);
        final EditText etBackupFileName = view.findViewById(R.id.etBackupFileName);
        final ListView lvStorageEntries = view.findViewById(R.id.lvStorageEntries);
        final TextView tvEmptyStorageEntries = view.findViewById(R.id.tvEmptyStorageEntries);
        final TextView tvSelectedZipSummary = view.findViewById(R.id.tvSelectedZipSummary);
        final MaterialButton btnDialogSystemPicker = view.findViewById(R.id.btnDialogSystemPicker);
        final MaterialButton btnDialogCancel = view.findViewById(R.id.btnDialogCancel);
        final MaterialButton btnDialogConfirm = view.findViewById(R.id.btnDialogConfirm);

        if (isExport) {
            layoutExportInputs.setVisibility(View.VISIBLE);
            btnNewFolder.setVisibility(View.VISIBLE);
            tvSelectedZipSummary.setVisibility(View.GONE);
            etBackupFileName.setText(BackupRestoreHelper.defaultBackupFileName());
            btnDialogSystemPicker.setText(R.string.system_storage_picker_save);
            btnDialogConfirm.setText(R.string.save_backup_here);
        } else {
            layoutExportInputs.setVisibility(View.GONE);
            btnNewFolder.setVisibility(View.GONE);
            btnDialogSystemPicker.setText(R.string.system_storage_picker_open);
            btnDialogConfirm.setText(R.string.restore_selected_zip);
        }

        if (sdOpt == null) {
            btnVolSdCard.setEnabled(false);
            btnVolSdCard.setAlpha(0.5f);
            tvSdStatusHint.setVisibility(View.VISIBLE);
        } else {
            btnVolSdCard.setEnabled(true);
            btnVolSdCard.setAlpha(1f);
            tvSdStatusHint.setVisibility(View.GONE);
        }

        final StorageVolumeHelper.StorageOption[] activeVolume = new StorageVolumeHelper.StorageOption[]{internalOpt};
        final File[] currentDir = new File[]{pickDefaultStartDir(internalOpt)};
        final File[] selectedRestoreZip = new File[]{null};
        final List<File> currentEntries = new ArrayList<File>();

        final StorageEntryAdapter adapter = new StorageEntryAdapter(this, currentEntries);
        lvStorageEntries.setAdapter(adapter);

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isExport ? R.string.backup_dialog_title : R.string.restore_dialog_title)
                .setView(view)
                .create();

        final Runnable refreshView = new Runnable() {
            @Override
            public void run() {
                boolean isSdActive = activeVolume[0].isSdCard;
                styleVolumeButton(btnVolInternal, !isSdActive);
                if (sdOpt != null) {
                    styleVolumeButton(btnVolSdCard, isSdActive);
                }

                tvCurrentVolumeBadge.setText(activeVolume[0].displayName);
                if (isExport) {
                    etTargetFolderPath.setText(currentDir[0].getAbsolutePath());
                }

                currentEntries.clear();
                List<File> listed = StorageVolumeHelper.listDirectoryEntries(currentDir[0], !isExport);
                currentEntries.addAll(listed);
                adapter.notifyDataSetChanged();

                if (currentEntries.isEmpty()) {
                    tvEmptyStorageEntries.setVisibility(View.VISIBLE);
                    lvStorageEntries.setVisibility(View.GONE);
                } else {
                    tvEmptyStorageEntries.setVisibility(View.GONE);
                    lvStorageEntries.setVisibility(View.VISIBLE);
                }

                boolean canGoUp = !currentDir[0].getAbsolutePath().equals(activeVolume[0].rootDir.getAbsolutePath())
                        && currentDir[0].getParentFile() != null;
                btnNavUp.setEnabled(canGoUp);
                btnNavUp.setAlpha(canGoUp ? 1f : 0.45f);
            }
        };

        btnVolInternal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                activeVolume[0] = internalOpt;
                currentDir[0] = pickDefaultStartDir(internalOpt);
                selectedRestoreZip[0] = null;
                tvSelectedZipSummary.setVisibility(View.GONE);
                refreshView.run();
            }
        });

        btnVolSdCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (sdOpt != null) {
                    activeVolume[0] = sdOpt;
                    currentDir[0] = pickDefaultStartDir(sdOpt);
                    selectedRestoreZip[0] = null;
                    tvSelectedZipSummary.setVisibility(View.GONE);
                    refreshView.run();
                }
            }
        });

        btnNavUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                File parent = currentDir[0].getParentFile();
                if (parent != null && parent.getAbsolutePath().startsWith(activeVolume[0].rootDir.getAbsolutePath())) {
                    currentDir[0] = parent;
                    refreshView.run();
                } else {
                    currentDir[0] = activeVolume[0].rootDir;
                    refreshView.run();
                }
            }
        });

        btnNewFolder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptCreateSubFolder(currentDir[0], new Runnable() {
                    @Override
                    public void run() {
                        refreshView.run();
                    }
                });
            }
        });

        lvStorageEntries.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View itemView, int position, long id) {
                File entry = currentEntries.get(position);
                if (entry.isDirectory()) {
                    currentDir[0] = entry;
                    refreshView.run();
                } else if (!isExport) {
                    selectedRestoreZip[0] = entry;
                    StorageVolumeHelper.ResolvedStoragePath resolved =
                            StorageVolumeHelper.resolveFileDisplay(SettingsActivity.this, entry);
                    tvSelectedZipSummary.setText(getString(
                            R.string.selected_zip_preview,
                            entry.getName(),
                            resolved.storageLabel,
                            resolved.cleanPath
                    ));
                    tvSelectedZipSummary.setVisibility(View.VISIBLE);
                }
            }
        });

        btnDialogSystemPicker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isExport) {
                    String typedName = BackupRestoreHelper.normalizeZipFileName(etBackupFileName.getText().toString());
                    String typedFolder = etTargetFolderPath.getText().toString().trim();
                    File hintDir = typedFolder.length() > 0 ? new File(typedFolder) : currentDir[0];
                    dialog.dismiss();
                    launchSystemTreeOrCreatePicker(typedName, hintDir);
                } else {
                    dialog.dismiss();
                    launchRestoreDocumentPicker();
                }
            }
        });

        btnDialogCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        btnDialogConfirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isExport) {
                    String folderInput = etTargetFolderPath.getText().toString().trim();
                    File targetFolder = folderInput.length() > 0 ? new File(folderInput) : currentDir[0];
                    String fileName = BackupRestoreHelper.normalizeZipFileName(etBackupFileName.getText().toString());
                    dialog.dismiss();
                    executeBackupToSelectedFolder(targetFolder, fileName);
                } else {
                    if (selectedRestoreZip[0] == null || !selectedRestoreZip[0].exists()) {
                        Toast.makeText(SettingsActivity.this, R.string.select_zip_first, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    dialog.dismiss();
                    confirmAndRestoreFromFile(selectedRestoreZip[0]);
                }
            }
        });

        refreshView.run();
        dialog.show();
    }

    private File pickDefaultStartDir(StorageVolumeHelper.StorageOption option) {
        if (!option.isSdCard) {
            File downloads = new File(option.rootDir, "Download");
            if (downloads.exists() && downloads.isDirectory()) {
                return downloads;
            }
        }
        return option.rootDir;
    }

    private void styleVolumeButton(MaterialButton button, boolean selected) {
        int emerald = ContextCompat.getColor(this, R.color.emerald_primary);
        int emeraldLight = ContextCompat.getColor(this, R.color.emerald_light);
        int white = ContextCompat.getColor(this, R.color.white);
        int tintBorder = ContextCompat.getColor(this, R.color.emerald_tint);

        if (selected) {
            button.setBackgroundTintList(ColorStateList.valueOf(emerald));
            button.setTextColor(white);
            button.setIconTint(ColorStateList.valueOf(white));
            button.setStrokeWidth(0);
        } else {
            button.setBackgroundTintList(ColorStateList.valueOf(emeraldLight));
            button.setTextColor(emerald);
            button.setIconTint(ColorStateList.valueOf(emerald));
            button.setStrokeColor(ColorStateList.valueOf(tintBorder));
            button.setStrokeWidth(2);
        }
    }

    private void promptCreateSubFolder(final File parentDir, final Runnable onCreated) {
        final EditText etFolderName = new EditText(this);
        etFolderName.setHint(R.string.enter_folder_name);
        etFolderName.setText("KrishnaFlowerBackups");
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        etFolderName.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(this)
                .setTitle(R.string.new_folder)
                .setView(etFolderName)
                .setPositiveButton(R.string.create, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String raw = etFolderName.getText().toString().trim().replaceAll("[\\\\/:*?\"<>|]", "_");
                        if (raw.length() == 0) return;
                        File newDir = new File(parentDir, raw);
                        if (newDir.exists() || newDir.mkdirs()) {
                            Toast.makeText(SettingsActivity.this, R.string.folder_created, Toast.LENGTH_SHORT).show();
                            onCreated.run();
                        } else {
                            Toast.makeText(SettingsActivity.this, R.string.folder_create_scoped_hint, Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void executeBackupToSelectedFolder(File targetFolder, String fileName) {
        if (StorageVolumeHelper.isDirectoryDirectlyWritable(targetFolder)) {
            File destFile = new File(targetFolder, fileName);
            BackupRestoreHelper.BackupResult res = BackupRestoreHelper.exportBackupToFile(this, destFile);
            handleBackupResultUi(res);
        } else {
            // Scoped Storage (Android 10-14 / SD card root): open system picker directly at chosen storage/folder
            launchCreateDocumentPicker(fileName, targetFolder);
        }
    }

    private void launchSystemTreeOrCreatePicker(String fileName, File initialDir) {
        pendingTreeBackupFileName = fileName;
        Intent treeIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Uri initUri = StorageVolumeHelper.buildInitialDocumentUri(this, initialDir);
            if (initUri != null) {
                treeIntent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, initUri);
            }
        }
        try {
            startActivityForResult(treeIntent, REQ_PICK_BACKUP_TREE);
        } catch (Exception e) {
            launchCreateDocumentPicker(fileName, initialDir);
        }
    }

    private void launchCreateDocumentPicker(String fileName, File initialDir) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, fileName);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Uri initUri = StorageVolumeHelper.buildInitialDocumentUri(this, initialDir);
            if (initUri != null) {
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, initUri);
            }
        }
        try {
            startActivityForResult(intent, REQ_CREATE_BACKUP_ZIP);
        } catch (Exception e) {
            // Clean private app storage fallback (Internal or SD Card) if device lacks DocumentsUI
            File fallbackDir = getExternalFilesDir("Backups");
            if (fallbackDir == null) {
                fallbackDir = new File(getFilesDir(), "backups");
            }
            BackupRestoreHelper.BackupResult res =
                    BackupRestoreHelper.exportBackupToFile(this, new File(fallbackDir, fileName));
            handleBackupResultUi(res);
        }
    }

    private void launchRestoreDocumentPicker() {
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

    private void handleBackupResultUi(BackupRestoreHelper.BackupResult res) {
        if (res.success) {
            String msg = getString(R.string.backup_saved_full, res.storageLabel, res.displayPath);
            tvBackupPathStatus.setText(msg);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, getString(R.string.backup_failed, res.errorMessage), Toast.LENGTH_LONG).show();
        }
    }

    private void confirmAndRestoreFromFile(final File zipFile) {
        StorageVolumeHelper.ResolvedStoragePath resolved = StorageVolumeHelper.resolveFileDisplay(this, zipFile);
        new AlertDialog.Builder(this)
                .setTitle(R.string.restore_confirm_title)
                .setMessage(getString(R.string.restore_confirm_message, resolved.storageLabel, resolved.cleanPath))
                .setPositiveButton(R.string.restore_action, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        BackupRestoreHelper.BackupResult res = BackupRestoreHelper.restoreBackupFromFile(SettingsActivity.this, zipFile);
                        finishRestoreResult(res);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmAndRestoreFromUri(final Uri uri) {
        String name = BackupRestoreHelper.queryDisplayName(this, uri);
        StorageVolumeHelper.ResolvedStoragePath resolved = StorageVolumeHelper.resolveUriDisplay(this, uri, name);
        new AlertDialog.Builder(this)
                .setTitle(R.string.restore_confirm_title)
                .setMessage(getString(R.string.restore_confirm_message, resolved.storageLabel, resolved.cleanPath))
                .setPositiveButton(R.string.restore_action, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        BackupRestoreHelper.BackupResult res = BackupRestoreHelper.restoreBackupFromUri(SettingsActivity.this, uri);
                        finishRestoreResult(res);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void finishRestoreResult(BackupRestoreHelper.BackupResult res) {
        if (res.success) {
            String msg = getString(R.string.restore_success_full, res.storageLabel, res.displayPath);
            tvBackupPathStatus.setText(msg);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            Class<?> target = (TrialManager.isTrialExpired(this)
                    && !TrialManager.isLifetimeActivated(this))
                    ? ActivationActivity.class
                    : MainActivity.class;
            Intent restart = new Intent(this, target);
            restart.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(restart);
            finish();
        } else {
            Toast.makeText(this, getString(R.string.restore_failed, res.errorMessage), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE_PERM && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (pendingPickTarget != 0) {
                launchGallery(pendingPickTarget);
                pendingPickTarget = 0;
            }
        } else if (requestCode == REQ_BACKUP_STORAGE_PERM && awaitingBackupPermissionResult) {
            awaitingBackupPermissionResult = false;
            showStorageBrowserDialog(pendingBackupDialogIsExport);
        }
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
                handleBackupResultUi(res);
            } else if (requestCode == REQ_PICK_BACKUP_TREE) {
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                } catch (Exception ignored) {
                }
                BackupRestoreHelper.BackupResult res =
                        BackupRestoreHelper.exportBackupToTreeUri(this, uri, pendingTreeBackupFileName);
                handleBackupResultUi(res);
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

    private static class StorageEntryAdapter extends ArrayAdapter<File> {
        StorageEntryAdapter(@NonNull Context context, @NonNull List<File> entries) {
            super(context, 0, entries);
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            View v = convertView;
            if (v == null) {
                v = LayoutInflater.from(getContext()).inflate(R.layout.item_storage_entry, parent, false);
            }
            File f = getItem(position);
            ImageView icon = v.findViewById(R.id.ivEntryIcon);
            TextView name = v.findViewById(R.id.tvEntryName);
            TextView meta = v.findViewById(R.id.tvEntryMeta);
            if (f != null) {
                name.setText(f.getName());
                if (f.isDirectory()) {
                    icon.setImageResource(R.drawable.ic_folder);
                    meta.setText(R.string.folder_label);
                } else {
                    icon.setImageResource(R.drawable.ic_zip_file);
                    meta.setText(Formatter.formatShortFileSize(getContext(), f.length()));
                }
            }
            return v;
        }
    }
}
