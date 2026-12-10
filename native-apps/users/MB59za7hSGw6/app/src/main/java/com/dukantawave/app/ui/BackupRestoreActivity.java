package com.dukantawave.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.db.ShopRepository;
import com.dukantawave.app.util.BackupRestoreManager;

import java.io.InputStream;
import java.io.OutputStream;

public class BackupRestoreActivity extends BaseActivity {

    private static final int REQ_CREATE_BACKUP = 1001;
    private static final int REQ_OPEN_BACKUP = 1002;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isStaffSession()) {
            showToast(t("केवल एडमिन अनुमति है", "Admin access only"));
            finish();
            return;
        }
        setContentView(R.layout.activity_backup_restore);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView tvTitle = findViewById(R.id.tvBackupTitle);
        tvTitle.setText(t("बैकअप और रिस्टोर (ZIP)", "Backup & Restore (ZIP)"));

        TextView tvBackupDesc = findViewById(R.id.tvBackupDesc);
        tvBackupDesc.setText(t("ग्राहक, स्टाफ, सामान, लेन-देन, स्टॉक, कस्टम फ़ील्ड और मॉड्यूल सेटिंग्स का पूरा ZIP बैकअप बनाएं।",
                "Create a complete ZIP backup including all customers, staff, products, transactions, stock movements, custom fields, and module configurations."));

        TextView tvRestoreDesc = findViewById(R.id.tvRestoreDesc);
        tvRestoreDesc.setText(t("किसी भी पुराने Smart Shop ZIP बैकअप को चुनें। रिस्टोर करने से पहले बैकअप की जांच की जाएगी।",
                "Select a Smart Shop ZIP backup file. Backup contents will be validated before replacing existing data."));

        Button btnCreate = findViewById(R.id.btnCreateZipBackup);
        btnCreate.setText(t("ZIP बैकअप सहेजें", "Save Complete ZIP Backup"));
        btnCreate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/zip");
                intent.putExtra(Intent.EXTRA_TITLE, "SmartShop_Backup_" + ShopRepository.todayIso() + ".zip");
                startActivityForResult(intent, REQ_CREATE_BACKUP);
            }
        });

        Button btnRestore = findViewById(R.id.btnRestoreZipBackup);
        btnRestore.setText(t("ZIP बैकअप चुनें और रिस्टोर करें", "Select & Restore ZIP Backup"));
        btnRestore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/zip");
                startActivityForResult(intent, REQ_OPEN_BACKUP);
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();

        if (requestCode == REQ_CREATE_BACKUP) {
            try {
                OutputStream os = getContentResolver().openOutputStream(uri);
                if (os != null) {
                    BackupRestoreManager.createZipBackup(this, os);
                    showToast(t("पूरा ZIP बैकअप सहेजा गया!", "Complete ZIP backup saved!"));
                }
            } catch (Exception e) {
                showToast(t("बैकअप में त्रुटि: ", "Backup error: ") + e.getMessage());
            }
        } else if (requestCode == REQ_OPEN_BACKUP) {
            try {
                InputStream is = getContentResolver().openInputStream(uri);
                if (is == null) return;
                final BackupRestoreManager.BackupSummary summary = BackupRestoreManager.validateZipBackup(is);
                if (!summary.valid) {
                    showToast(t("अमान्य बैकअप फ़ाइल: ", "Invalid backup file: ") + summary.errorMessage);
                    return;
                }
                String msg = t("बैकअप मान्य है!\nग्राहक: ", "Backup validated!\nCustomers: ") + summary.customerCount
                        + t("\nस्टाफ: ", "\nStaff: ") + summary.staffCount
                        + t("\nसामान: ", "\nProducts: ") + summary.productCount
                        + t("\nलेन-देन: ", "\nTransactions: ") + summary.transactionCount
                        + t("\nबिल: ", "\nBills: ") + summary.billCount
                        + t("\nसप्लायर: ", "\nSuppliers: ") + summary.supplierCount
                        + t("\nकस्टम फ़ील्ड: ", "\nCustom Fields: ") + summary.customFieldCount
                        + t("\n\nचेतावनी: वर्तमान डेटा बदल दिया जाएगा। क्या आप आगे बढ़ना चाहते हैं?",
                                "\n\nWarning: This will replace all current data. Continue?");
                confirmAction(t("बैकअप रिस्टोर करें?", "Restore Backup?"), msg, new Runnable() {
                    @Override
                    public void run() {
                        try {
                            BackupRestoreManager.restoreFromSummary(BackupRestoreActivity.this, summary);
                            showToast(t("डेटा सफलतापूर्वक रिस्टोर हुआ!", "Data restored successfully!"));
                            finish();
                        } catch (Exception e) {
                            showToast("Restore failed: " + e.getMessage());
                        }
                    }
                });
            } catch (Exception e) {
                showToast(t("फ़ाइल पढ़ने में त्रुटि: ", "Error reading file: ") + e.getMessage());
            }
        }
    }
}
