package com.dukantawave.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.engine.DynamicFilterHelper;
import com.dukantawave.app.engine.DynamicListGenerator;
import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.ModuleSetting;
import com.dukantawave.app.model.Product;
import com.dukantawave.app.util.FormatUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProductListActivity extends BaseActivity {

    private ListView listView;
    private TextView tvEmptyState;
    private EditText etSearch;
    private LinearLayout layoutDynamicFilters;
    private boolean lowStockOnly = false;
    private Map<String, String> customFilters = new HashMap<String, String>();
    private List<Product> products = new ArrayList<Product>();
    private List<CustomField> enabledFields = new ArrayList<CustomField>();
    private ProductAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_generic);

        lowStockOnly = getIntent().getBooleanExtra("low_stock_only", false);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        ModuleSetting mod = repo.getModule(ModuleSetting.MOD_PRODUCTS);
        TextView tvTitle = findViewById(R.id.tvScreenTitle);
        tvTitle.setText(mod != null ? mod.getDisplayLabel(isHindi) : t("सामान / स्टॉक", "Products"));

        Button btnAdd = findViewById(R.id.btnAddNew);
        btnAdd.setText(t("+ नया सामान", "+ Add"));
        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(ProductListActivity.this, DynamicRecordFormActivity.class);
                i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, ModuleSetting.MOD_PRODUCTS);
                startActivity(i);
            }
        });

        final Button btnLowStock = findViewById(R.id.btnActionSecondary);
        btnLowStock.setVisibility(View.VISIBLE);
        btnLowStock.setText(lowStockOnly ? t("सभी", "All") : t("कम स्टॉक", "Low Stock"));
        btnLowStock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                lowStockOnly = !lowStockOnly;
                btnLowStock.setText(lowStockOnly ? t("सभी", "All") : t("कम स्टॉक", "Low Stock"));
                loadData();
            }
        });

        etSearch = findViewById(R.id.etSearch);
        etSearch.setHint(t("नाम, कोड, बारकोड, IMEI या कस्टम फ़ील्ड से खोजें...", "Search name, code, barcode, IMEI or custom field..."));
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadData();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        layoutDynamicFilters = findViewById(R.id.layoutDynamicFilters);
        listView = findViewById(R.id.listView);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        adapter = new ProductAdapter();
        listView.setAdapter(adapter);

        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Intent i = new Intent(ProductListActivity.this, ProductDetailActivity.class);
                i.putExtra("product_id", products.get(position).getId());
                startActivity(i);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        enabledFields = repo.getFieldsForModule(ModuleSetting.MOD_PRODUCTS, true);
        DynamicFilterHelper.renderDynamicFilters(this, layoutDynamicFilters, enabledFields, isHindi,
                new DynamicFilterHelper.OnFilterChangedListener() {
                    @Override
                    public void onFiltersChanged(Map<String, String> activeFilters) {
                        customFilters = activeFilters;
                        loadData();
                    }
                });
        loadData();
    }

    private void loadData() {
        products = repo.getAllProducts(etSearch.getText().toString(), lowStockOnly, customFilters);
        adapter.notifyDataSetChanged();
        tvEmptyState.setVisibility(products.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private class ProductAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return products.size();
        }
        @Override
        public Object getItem(int position) {
            return products.get(position);
        }
        @Override
        public long getItemId(int position) {
            return products.get(position).getId();
        }
        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(ProductListActivity.this)
                        .inflate(R.layout.item_product_row, parent, false);
            }
            Product p = products.get(position);
            TextView tvName = convertView.findViewById(R.id.tvProdName);
            TextView tvSub = convertView.findViewById(R.id.tvProdSub);
            TextView tvDyn = convertView.findViewById(R.id.tvProdDynamic);
            TextView tvPrice = convertView.findViewById(R.id.tvProdPrice);
            TextView tvStock = convertView.findViewById(R.id.tvProdStock);

            tvName.setText(p.getName());
            StringBuilder sub = new StringBuilder();
            if (p.getCategory().length() > 0) sub.append(p.getCategory());
            if (p.getCode().length() > 0) {
                if (sub.length() > 0) sub.append(" · ");
                sub.append(p.getCode());
            }
            if (p.getBarcode().length() > 0) {
                if (sub.length() > 0) sub.append(" · ");
                sub.append(p.getBarcode());
            }
            if (p.getImei1().length() > 0) {
                if (sub.length() > 0) sub.append(" · ");
                sub.append("IMEI 1: ").append(p.getImei1());
            }
            if (p.getImei2().length() > 0) {
                if (sub.length() > 0) sub.append(" · ");
                sub.append("IMEI 2: ").append(p.getImei2());
            }
            tvSub.setText(sub.length() > 0 ? sub.toString() : t("सामान", "Item"));

            String dynSummary = DynamicListGenerator.buildCompactSummary(
                    enabledFields, p.getCustomValues(), isHindi, appSettings.currencySymbol, 3);
            if (dynSummary.length() > 0) {
                tvDyn.setText(dynSummary);
                tvDyn.setVisibility(View.VISIBLE);
            } else {
                tvDyn.setVisibility(View.GONE);
            }

            tvPrice.setText(FormatUtils.formatCurrency(appSettings.currencySymbol, p.getSellingPrice()));
            tvStock.setText(t("स्टॉक: ", "Qty: ") + FormatUtils.formatQty(p.getQuantity())
                    + (p.isLowStock() ? " (" + t("कम", "Low") + ")" : ""));
            tvStock.setTextColor(getResources().getColor(
                    p.isLowStock() ? R.color.udhar_red : R.color.text_secondary));
            return convertView;
        }
    }
}
