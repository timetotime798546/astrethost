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
import com.dukantawave.app.api.WorkerApiClient;
import com.dukantawave.app.engine.DynamicFilterHelper;
import com.dukantawave.app.engine.DynamicListGenerator;
import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.Customer;
import com.dukantawave.app.model.ModuleSetting;
import com.dukantawave.app.util.FormatUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CustomerListActivity extends BaseActivity {

    private ListView listView;
    private TextView tvEmptyState, tvCustSummaryTotal, tvCustSummaryCash, tvCustSummaryOnline;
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
        String baseLabel = mod != null ? mod.getDisplayLabel(isHindi) : t("ग्राहक", "Customers");
        tvTitle.setText(isStaffSession() ? t("मेरे ग्राहक", "My Customers") : baseLabel);

        View summaryStrip = findViewById(R.id.layoutCustomerSummaryStrip);
        summaryStrip.setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.lblCustSummaryTotal)).setText(
                isStaffSession() ? t("मेरे ग्राहक", "My Total") : t("कुल ग्राहक", "Total"));
        ((TextView) findViewById(R.id.lblCustSummaryCash)).setText(t("नकद (Cash)", "Cash"));
        ((TextView) findViewById(R.id.lblCustSummaryOnline)).setText(t("ऑनलाइन (Online)", "Online"));
        tvCustSummaryTotal = findViewById(R.id.tvCustSummaryTotal);
        tvCustSummaryCash = findViewById(R.id.tvCustSummaryCash);
        tvCustSummaryOnline = findViewById(R.id.tvCustSummaryOnline);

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
        syncCustomersFromWorker();
    }

    private void syncCustomersFromWorker() {
        if (currentSession == null || !currentSession.isLoggedIn()) return;
        WorkerApiClient.fetchCustomers(currentSession, new WorkerApiClient.CustomerListCallback() {
            @Override
            public void onComplete(WorkerApiClient.CustomerListResponse response) {
                if (isFinishing() || !response.success) return;
                repo.upsertSyncedCustomers(response.customers, currentSession);
                loadData();
            }
        });
    }

    private void loadData() {
        String q = etSearch.getText().toString();
        customers = repo.getCustomersForSession(currentSession, q, balanceFilter, customFilters);
        adapter.notifyDataSetChanged();
        tvEmptyState.setVisibility(customers.isEmpty() ? View.VISIBLE : View.GONE);

        int[] counts = repo.getCustomerCashOnlineCounts(currentSession);
        if (tvCustSummaryTotal != null) {
            tvCustSummaryTotal.setText(String.valueOf(counts[0]));
            tvCustSummaryCash.setText(String.valueOf(counts[1]));
            tvCustSummaryOnline.setText(String.valueOf(counts[2]));
        }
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
            TextView tvAddedBy = convertView.findViewById(R.id.tvCustAddedBy);
            TextView tvPayModeBadge = convertView.findViewById(R.id.tvCustPayModeBadge);
            TextView tvPending = convertView.findViewById(R.id.tvCustPending);
            TextView tvLabel = convertView.findViewById(R.id.tvCustBalanceLabel);

            tvName.setText(c.getName());
            StringBuilder sub = new StringBuilder();
            if (c.getMobile().length() > 0) sub.append(c.getMobile());
            if (c.getEmail().length() > 0) {
                if (sub.length() > 0) sub.append(" · ");
                sub.append(c.getEmail());
            }
            if (c.getAddress().length() > 0) {
                if (sub.length() > 0) sub.append(" · ");
                sub.append(c.getAddress());
            }
            tvSub.setText(sub.length() > 0 ? sub.toString() : t("कोई संपर्क नहीं", "No contact info"));

            String dynSummary = DynamicListGenerator.buildCompactSummary(
                    enabledFields, c.getCustomValues(), isHindi, appSettings.currencySymbol, 3);
            if (dynSummary.length() > 0) {
                tvDyn.setText(dynSummary);
                tvDyn.setVisibility(View.VISIBLE);
            } else {
                tvDyn.setVisibility(View.GONE);
            }

            if (isAdminSession() && c.getAddedByName().length() > 0) {
                tvAddedBy.setText(t("जोड़ा: ", "Added by: ") + c.getAddedByName());
                tvAddedBy.setVisibility(View.VISIBLE);
            } else {
                tvAddedBy.setVisibility(View.GONE);
            }

            boolean isOnline = Customer.MODE_ONLINE.equalsIgnoreCase(c.getPaymentMode());
            tvPayModeBadge.setText(isOnline ? t("ऑनलाइन (Online)", "Online") : t("नकद (Cash)", "Cash"));
            tvPayModeBadge.setBackgroundResource(isOnline ? R.drawable.bg_badge_blue : R.drawable.bg_badge_green);
            tvPayModeBadge.setTextColor(getResources().getColor(isOnline ? R.color.slate_blue : R.color.jama_green));

            double pending = c.getPendingBalance();
            tvPending.setText(FormatUtils.formatCurrency(appSettings.currencySymbol, pending));
            tvPending.setTextColor(getResources().getColor(pending > 0 ? R.color.udhar_red : R.color.jama_green));
            tvLabel.setText(pending > 0 ? t("बाकी (उधार)", "Pending") : t("क्लियर", "Settled"));
            return convertView;
        }
    }
}
