package com.smartshop.stockmanager.ui;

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

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.engine.DynamicFilterHelper;
import com.smartshop.stockmanager.engine.DynamicListGenerator;
import com.smartshop.stockmanager.model.CustomField;
import com.smartshop.stockmanager.model.Customer;
import com.smartshop.stockmanager.model.ModuleSetting;
import com.smartshop.stockmanager.util.FormatUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CustomerListActivity extends BaseActivity {

    private ListView listView;
    private TextView tvEmptyState;
    private EditText etSearch;
    private LinearLayout layoutDynamicFilters;
    private String balanceFilter = "ALL";
    private Map<String, String> customFilters = new HashMap<String, String>();
    private List<Customer> customers = new ArrayList<Customer>();
    private List<CustomField> enabledFields = new ArrayList<CustomField>();
    private CustomerAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_generic);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        ModuleSetting mod = repo.getModule(ModuleSetting.MOD_CUSTOMERS);
        TextView tvTitle = findViewById(R.id.tvScreenTitle);
        tvTitle.setText(mod != null ? mod.getDisplayLabel(isHindi) : t("ग्राहक", "Customers"));

        Button btnAdd = findViewById(R.id.btnAddNew);
        btnAdd.setText(t("+ नया ग्राहक", "+ Add"));
        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(CustomerListActivity.this, DynamicRecordFormActivity.class);
                i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, ModuleSetting.MOD_CUSTOMERS);
                startActivity(i);
            }
        });

        Button btnFilterPending = findViewById(R.id.btnActionSecondary);
        btnFilterPending.setVisibility(View.VISIBLE);
        btnFilterPending.setText(t("बाकी वाले", "Pending"));
        btnFilterPending.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                balanceFilter = "ALL".equals(balanceFilter) ? "PENDING" : "ALL";
                ((Button) v).setText("PENDING".equals(balanceFilter) ? t("सभी", "All") : t("बाकी वाले", "Pending"));
                loadData();
            }
        });

        etSearch = findViewById(R.id.etSearch);
        etSearch.setHint(t("नाम, मोबाइल या कस्टम फ़ील्ड से खोजें...", "Search name, mobile or custom field..."));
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
        adapter = new CustomerAdapter();
        listView.setAdapter(adapter);

        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Intent i = new Intent(CustomerListActivity.this, CustomerDetailActivity.class);
                i.putExtra("customer_id", customers.get(position).getId());
                startActivity(i);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        enabledFields = repo.getFieldsForModule(ModuleSetting.MOD_CUSTOMERS, true);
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
        String q = etSearch.getText().toString();
        customers = repo.getAllCustomers(q, balanceFilter, customFilters);
        adapter.notifyDataSetChanged();
        tvEmptyState.setVisibility(customers.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private class CustomerAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return customers.size();
        }
        @Override
        public Object getItem(int position) {
            return customers.get(position);
        }
        @Override
        public long getItemId(int position) {
            return customers.get(position).getId();
        }
        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(CustomerListActivity.this)
                        .inflate(R.layout.item_customer_row, parent, false);
            }
            Customer c = customers.get(position);
            TextView tvName = convertView.findViewById(R.id.tvCustName);
            TextView tvSub = convertView.findViewById(R.id.tvCustSub);
            TextView tvDyn = convertView.findViewById(R.id.tvCustDynamic);
            TextView tvPending = convertView.findViewById(R.id.tvCustPending);
            TextView tvLabel = convertView.findViewById(R.id.tvCustBalanceLabel);

            tvName.setText(c.getName());
            String sub = c.getMobile();
            if (c.getAddress().length() > 0) {
                sub = (sub.length() > 0 ? sub + " · " : "") + c.getAddress();
            }
            tvSub.setText(sub.length() > 0 ? sub : t("कोई संपर्क नहीं", "No contact info"));

            String dynSummary = DynamicListGenerator.buildCompactSummary(
                    enabledFields, c.getCustomValues(), isHindi, appSettings.currencySymbol, 3);
            if (dynSummary.length() > 0) {
                tvDyn.setText(dynSummary);
                tvDyn.setVisibility(View.VISIBLE);
            } else {
                tvDyn.setVisibility(View.GONE);
            }

            double pending = c.getPendingBalance();
            tvPending.setText(FormatUtils.formatCurrency(appSettings.currencySymbol, pending));
            tvPending.setTextColor(getResources().getColor(pending > 0 ? R.color.udhar_red : R.color.jama_green));
            tvLabel.setText(pending > 0 ? t("बाकी (उधार)", "Pending") : t("क्लियर", "Settled"));
            return convertView;
        }
    }
}
