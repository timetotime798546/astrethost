package com.smartshop.stockmanager.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.db.ShopRepository;
import com.smartshop.stockmanager.model.Product;
import com.smartshop.stockmanager.model.StockMovement;
import com.smartshop.stockmanager.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class StockManagementActivity extends BaseActivity {

    private Spinner spProduct, spMoveType;
    private EditText etQuantity, etNote;
    private LinearLayout layoutLowStockList, layoutStockMovements;
    private List<Product> products = new ArrayList<Product>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stock_management);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView tvTitle = findViewById(R.id.tvStockTitle);
        tvTitle.setText(t("स्टॉक प्रबंधन", "Stock Management"));

        spProduct = findViewById(R.id.spProduct);
        spMoveType = findViewById(R.id.spMoveType);
        etQuantity = findViewById(R.id.etQuantity);
        etNote = findViewById(R.id.etNote);
        layoutLowStockList = findViewById(R.id.layoutLowStockList);
        layoutStockMovements = findViewById(R.id.layoutStockMovements);

        String[] moveTypes = new String[]{StockMovement.MOVE_IN, StockMovement.MOVE_OUT, StockMovement.MOVE_ADJUST};
        ArrayAdapter<String> moveAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, moveTypes);
        moveAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMoveType.setAdapter(moveAdapter);

        String defMode = getIntent().getStringExtra("default_mode");
        if (StockMovement.MOVE_OUT.equals(defMode)) spMoveType.setSelection(1);

        findViewById(R.id.btnApplyStock).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (products.isEmpty()) {
                    showToast(t("पहले कोई सामान जोड़ें", "Add a product first"));
                    return;
                }
                Product selected = products.get(spProduct.getSelectedItemPosition());
                String moveType = spMoveType.getSelectedItem().toString();
                double qty = FormatUtils.parseDouble(etQuantity.getText().toString(), -1);
                if (qty < 0 || (!StockMovement.MOVE_ADJUST.equals(moveType) && qty == 0)) {
                    etQuantity.setError(t("सही मात्रा लिखें", "Enter valid quantity"));
                    return;
                }
                repo.adjustProductStock(selected.getId(), moveType, qty,
                        etNote.getText().toString().trim(), ShopRepository.todayIso());
                etQuantity.setText("");
                etNote.setText("");
                showToast(t("स्टॉक अपडेट हो गया", "Stock updated"));
                refreshData();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshData();
    }

    private void refreshData() {
        products = repo.getAllProducts("", false, null);
        List<String> names = new ArrayList<String>();
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            names.add(p.getName() + " (" + FormatUtils.formatQty(p.getQuantity()) + ")");
        }
        ArrayAdapter<String> prodAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, names);
        prodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spProduct.setAdapter(prodAdapter);

        // Render Low Stock Alerts
        layoutLowStockList.removeAllViews();
        List<Product> lowList = repo.getAllProducts("", true, null);
        if (lowList.isEmpty()) {
            TextView ok = new TextView(this);
            ok.setText(t("कोई कम स्टॉक आइटम नहीं है", "No low stock items"));
            ok.setTextColor(getResources().getColor(R.color.text_muted));
            layoutLowStockList.addView(ok);
        } else {
            for (int i = 0; i < lowList.size(); i++) {
                Product p = lowList.get(i);
                TextView tv = new TextView(this);
                tv.setBackgroundResource(R.drawable.bg_warning);
                tv.setPadding(24, 18, 24, 18);
                tv.setText(p.getName() + " · " + t("बचा: ", "Left: ") + FormatUtils.formatQty(p.getQuantity())
                        + " (Min: " + FormatUtils.formatQty(p.getLowStockLimit()) + ")");
                tv.setTextColor(getResources().getColor(R.color.warning_text));
                tv.setTypeface(null, Typeface.BOLD);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = 10;
                layoutLowStockList.addView(tv, lp);
            }
        }

        // Render Movements
        layoutStockMovements.removeAllViews();
        List<StockMovement> moves = repo.getStockMovements(0);
        if (moves.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(t("कोई स्टॉक मूवमेंट नहीं", "No stock movements recorded"));
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            layoutStockMovements.addView(empty);
            return;
        }
        for (int i = 0; i < moves.size(); i++) {
            StockMovement sm = moves.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setBackgroundResource(R.drawable.bg_card);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(24, 20, 24, 20);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 12;

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(sm.getProductName() + " · " + sm.getMovementType());
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(getResources().getColor(R.color.text_primary));

            TextView tvSub = new TextView(this);
            tvSub.setText(sm.getMovementDate() + " · " + FormatUtils.formatQty(sm.getPreviousQty())
                    + " → " + FormatUtils.formatQty(sm.getNewQty())
                    + (sm.getNote().length() > 0 ? " · " + sm.getNote() : ""));
            tvSub.setTextSize(11);
            tvSub.setTextColor(getResources().getColor(R.color.text_secondary));

            left.addView(tvTitle);
            left.addView(tvSub);

            TextView tvCh = new TextView(this);
            double ch = sm.getQuantityChange();
            tvCh.setText((ch >= 0 ? "+" : "") + FormatUtils.formatQty(ch));
            tvCh.setTypeface(null, Typeface.BOLD);
            tvCh.setTextColor(getResources().getColor(ch >= 0 ? R.color.jama_green : R.color.udhar_red));

            row.addView(left);
            row.addView(tvCh);
            layoutStockMovements.addView(row, lp);
        }
    }
}
