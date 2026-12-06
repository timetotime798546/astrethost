package com.krishnaflower.app.ui;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.krishnaflower.app.R;
import com.krishnaflower.app.data.DatabaseHelper;
import com.krishnaflower.app.model.Bill;
import com.krishnaflower.app.model.ShopSettings;
import com.krishnaflower.app.util.BillExportHelper;
import com.krishnaflower.app.util.LanguageManager;
import com.krishnaflower.app.util.ShareHelper;

import java.io.File;
import java.util.Locale;

public class BillPreviewActivity extends BaseActivity {

    public static final String EXTRA_BILL_ID = "extra_bill_id";

    private Bill bill;
    private ShopSettings shop;
    private File pdfFile;
    private File imageFile;
    private Bitmap previewBitmap;

    private ImageView ivBillPreview;
    private TextView tvSavedLocation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bill_preview);

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        long billId = getIntent().getLongExtra(EXTRA_BILL_ID, 0L);
        bill = db.getBillById(billId);
        shop = db.getShopSettings();

        if (bill == null) {
            finish();
            return;
        }

        ivBillPreview = findViewById(R.id.ivBillPreview);
        tvSavedLocation = findViewById(R.id.tvSavedLocation);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        boolean isHindi = LanguageManager.isHindi(this);
        previewBitmap = BillExportHelper.renderBillBitmap(bill, shop, isHindi);
        ivBillPreview.setImageBitmap(previewBitmap);

        BillExportHelper.ExportResult result = BillExportHelper.generateBillFiles(this, bill, shop, isHindi);
        pdfFile = result.pdfFile;
        imageFile = result.imageFile;
        db.updateBillExportPaths(bill.getId(), pdfFile.getAbsolutePath(), imageFile.getAbsolutePath());
        tvSavedLocation.setText(result.publicSavedMessage);

        findViewById(R.id.btnSavePdf).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                regenerateExports(true);
            }
        });

        findViewById(R.id.btnSaveImage).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                regenerateExports(false);
            }
        });

        findViewById(R.id.btnSharePdfWhatsApp).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ShareHelper.shareFileOnWhatsApp(
                        BillPreviewActivity.this,
                        pdfFile,
                        "application/pdf",
                        bill.getCustomerPhone(),
                        buildShareCaption()
                );
            }
        });

        findViewById(R.id.btnShareImageWhatsApp).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ShareHelper.shareFileOnWhatsApp(
                        BillPreviewActivity.this,
                        imageFile,
                        "image/png",
                        bill.getCustomerPhone(),
                        buildShareCaption()
                );
            }
        });

        findViewById(R.id.btnShareGeneral).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ShareHelper.shareGeneral(
                        BillPreviewActivity.this,
                        pdfFile,
                        "application/pdf",
                        buildShareCaption()
                );
            }
        });
    }

    private void regenerateExports(boolean pdfFocus) {
        boolean isHindi = LanguageManager.isHindi(this);
        BillExportHelper.ExportResult res = BillExportHelper.generateBillFiles(this, bill, shop, isHindi);
        pdfFile = res.pdfFile;
        imageFile = res.imageFile;
        tvSavedLocation.setText(res.publicSavedMessage);
        String msg = pdfFocus ? getString(R.string.pdf_saved_toast) : getString(R.string.image_saved_toast);
        Toast.makeText(this, msg + "\n" + res.publicSavedMessage, Toast.LENGTH_LONG).show();
    }

    private String buildShareCaption() {
        String shopName = shop.getShopName().trim().length() > 0 ? shop.getShopName().trim() : "Krishna Flower";
        return shopName + " - Bill " + bill.getBillNumber()
                + " | Total: ₹" + String.format(Locale.US, "%.0f", bill.getGrandTotal())
                + (bill.getBalanceDue() > 0 ? " | Due: ₹" + String.format(Locale.US, "%.0f", bill.getBalanceDue()) : "");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (previewBitmap != null && !previewBitmap.isRecycled()) {
            previewBitmap.recycle();
        }
    }
}
