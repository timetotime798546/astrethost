package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.db.ShopRepository;
import com.dukantawave.app.engine.DynamicListGenerator;
import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.ModuleSetting;
import com.dukantawave.app.model.Product;
import com.dukantawave.app.model.StockMovement;
import com.dukantawave.app.util.BarcodeHelper;
import com.dukantawave.app.util.FormatUtils;
import com.dukantawave.app.util.WhatsAppHelper;

import java.util.List;

public class ProductDetailActivity extends BaseActivity {

    private long productId;
    private Product product;
    private List<CustomField> enabledFields;

    private TextView tvProductName, tvProductMeta, tvPurchasePrice, tvSellingPrice, tvStockQty, tvBarcodeText;
    private LinearLayout cardBarcode, layoutDynamicDetails, layoutStockHistory;
    private ImageView ivBarcode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        productId = getIntent().getLongExtra("product_id", 0);
        if (productId <= 0) {
            finish();
            return;
        }

        tvProductName = findViewById(R.id.tvProductName);
        tvProductMeta = findViewById(R.id.tvProductMeta);
        tvPurchasePrice = findViewById(R.id.tvPurchasePrice);
        tvSellingPrice = findViewById(R.id.tvSellingPrice);
        tvStockQty = findViewById(R.id.tvStockQty);
        cardBarcode = findViewById(R.id.cardBarcode);
        ivBarcode = findViewById(R.id.ivBarcode);
        tvBarcodeText = findViewById(R.id.tvBarcodeText);
        layoutDynamicDetails = findViewById(R.id.layoutDynamicDetails);
        layoutStockHistory = findViewById(R.id.layoutStockHistory);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnEditProduct).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(ProductDetailActivity.this, DynamicRecordFormActivity.class);
                i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, ModuleSetting.MOD_PRODUCTS);
                i.putExtra(DynamicRecordFormActivity.EXTRA_RECORD_ID, productId);
                startActivity(i);
            }
        });

        findViewById(R.id.btnStockIn).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showQuickStockDialog(StockMovement.MOVE_IN);
            }
        });

        findViewById(R.id.btnStockOut).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showQuickStockDialog(StockMovement.MOVE_OUT);
            }
        });

        findViewById(R.id.btnShareProduct).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (product == null) return;
                String msg = WhatsAppHelper.buildProductDetailsMessage(appSettings, product, enabledFields, isHindi);
                WhatsAppHelper.shareToWhatsApp(ProductDetailActivity.this, "", msg);
            }
        });

        findViewById(R.id.btnDeleteProduct).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmAction(t("सामान हटाएं", "Delete Product"),
                        t("क्या आप यह सामान और इसका स्टॉक इतिहास हटाना चाहते हैं?",
                                "Delete this product and its stock history?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                repo.deleteProduct(productId);
                                showToast(t("सामान हटाया गया", "Product deleted"));
                                finish();
                            }
                        });
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProduct();
    }

    private void loadProduct() {
        product = repo.getProductById(productId);
        if (product == null) {
            finish();
            return;
        }
        String sym = appSettings.currencySymbol;
        tvProductName.setText(product.getName());

        StringBuilder meta = new StringBuilder();
        if (product.getCategory().length() > 0) meta.append(product.getCategory());
        if (product.getCode().length() > 0) meta.append(" · Code: ").append(product.getCode());
        if (product.getImei1().length() > 0) {
            if (meta.length() > 0) meta.append("\n");
            meta.append("IMEI 1: ").append(product.getImei1());
        }
        if (product.getImei2().length() > 0) {
            if (meta.length() > 0) meta.append("\n");
            meta.append("IMEI 2: ").append(product.getImei2());
        }
        if (product.getDescription().length() > 0) meta.append("\n").append(product.getDescription());
        tvProductMeta.setText(meta.length() > 0 ? meta.toString() : t("सामान विवरण", "Product Profile"));

        tvPurchasePrice.setText(FormatUtils.formatCurrency(sym, product.getPurchasePrice()));
        tvSellingPrice.setText(FormatUtils.formatCurrency(sym, product.getSellingPrice()));
        tvStockQty.setText(FormatUtils.formatQty(product.getQuantity()));
        tvStockQty.setTextColor(getResources().getColor(
                product.isLowStock() ? R.color.udhar_red : R.color.primary_teal));

        String barcodeVal = product.getBarcode().length() > 0 ? product.getBarcode() : product.getCode();
        if (barcodeVal.length() > 0) {
            Bitmap bmp = BarcodeHelper.generateBarcodeBitmap(barcodeVal, 640, 140);
            if (bmp != null) {
                ivBarcode.setImageBitmap(bmp);
                tvBarcodeText.setText(barcodeVal);
                cardBarcode.setVisibility(View.VISIBLE);
            } else {
                cardBarcode.setVisibility(View.GONE);
            }
        } else {
            cardBarcode.setVisibility(View.GONE);
        }

        enabledFields = repo.getFieldsForModule(ModuleSetting.MOD_PRODUCTS, true);
        DynamicListGenerator.renderDetailRows(this, layoutDynamicDetails, enabledFields,
                product.getCustomValues(), isHindi, sym);

        renderStockHistory();
    }

    private void showQuickStockDialog(final String moveType) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 20, 36, 10);

        final EditText etQty = new EditText(this);
        etQty.setHint(t("मात्रा (Quantity)", "Quantity"));
        etQty.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(etQty);

        final EditText etNote = new EditText(this);
        etNote.setHint(t("नोट (वैकल्पिक)", "Note (Optional)"));
        box.addView(etNote);

        String title = StockMovement.MOVE_IN.equals(moveType)
                ? t("स्टॉक जोड़ें (Stock In)", "Add Stock (Stock In)")
                : t("स्टॉक घटाएं (Stock Out)", "Remove Stock (Stock Out)");

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(box)
                .setPositiveButton(t("सहेजें", "Save"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        double qty = FormatUtils.parseDouble(etQty.getText().toString(), 0);
                        if (qty <= 0) {
                            showToast(t("सही मात्रा दर्ज करें", "Enter valid quantity"));
                            return;
                        }
                        repo.adjustProductStock(productId, moveType, qty, etNote.getText().toString(), ShopRepository.todayIso());
                        loadProduct();
                    }
                })
                .setNegativeButton(t("रद्द करें", "Cancel"), null)
                .show();
    }

    private void renderStockHistory() {
        layoutStockHistory.removeAllViews();
        List<StockMovement> moves = repo.getStockMovements(productId);
        if (moves.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(t("कोई स्टॉक मूवमेंट नहीं", "No stock movements yet"));
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            layoutStockHistory.addView(empty);
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(10 * density);
        int gap = Math.round(6 * density);

        for (int i = 0; i < moves.size(); i++) {
            StockMovement sm = moves.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setBackgroundResource(R.drawable.bg_card);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            row.setLayoutParams(lp);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(sm.getMovementType() + " · " + sm.getMovementDate());
            tvTitle.setTextSize(13);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(getResources().getColor(R.color.text_primary));

            TextView tvSub = new TextView(this);
            tvSub.setText(sm.getNote() + " (" + FormatUtils.formatQty(sm.getPreviousQty())
                    + " → " + FormatUtils.formatQty(sm.getNewQty()) + ")");
            tvSub.setTextSize(11);
            tvSub.setTextColor(getResources().getColor(R.color.text_secondary));

            left.addView(tvTitle);
            left.addView(tvSub);

            TextView tvDelta = new TextView(this);
            double ch = sm.getQuantityChange();
            tvDelta.setText((ch >= 0 ? "+" : "") + FormatUtils.formatQty(ch));
            tvDelta.setTextSize(14);
            tvDelta.setTypeface(null, Typeface.BOLD);
            tvDelta.setTextColor(getResources().getColor(ch >= 0 ? R.color.jama_green : R.color.udhar_red));

            row.addView(left);
            row.addView(tvDelta);
            layoutStockHistory.addView(row);
        }
    }
}
