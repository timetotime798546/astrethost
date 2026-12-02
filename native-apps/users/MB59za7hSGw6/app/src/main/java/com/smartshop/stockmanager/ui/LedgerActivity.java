package com.smartshop.stockmanager.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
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
import com.smartshop.stockmanager.db.ShopRepository;
import com.smartshop.stockmanager.engine.DynamicListGenerator;
import com.smartshop.stockmanager.model.CustomField;
import com.smartshop.stockmanager.model.LedgerTransaction;
import com.smartshop.stockmanager.model.ModuleSetting;
import com.smartshop.stockmanager.util.FormatUtils;
import com.smartshop.stockmanager.util.PrintExportHelper;
import com.smartshop.stockmanager.util.WhatsAppHelper;

import java.util.ArrayList;
import java.util.List;

public class LedgerActivity extends BaseActivity {

    private ListView listView;
    private TextView tvEmptyState;
    private EditText etSearch;
    private LinearLayout layoutFilters;
    private String currentTypeFilter = "ALL";
    private List<LedgerTransaction> transactions = new ArrayList<LedgerTransaction>();
    private TxAdapter adapter;

    private static final String[] FILTER_TYPES = new String[]{
            "ALL",
            LedgerTransaction.TYPE_UDHAR,
            LedgerTransaction.TYPE_JAMA,
            LedgerTransaction.TYPE_SALE,
            LedgerTransaction.TYPE_PURCHASE,
            LedgerTransaction.TYPE_CASH_RECEIVED,
            LedgerTransaction.TYPE_CASH_PAYMENT,
            LedgerTransaction.TYPE_EXPENSE
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_generic);

        String passed = getIntent().getStringExtra("type_filter");
        if (passed != null && passed.length() > 0) {
            currentTypeFilter = passed;
        }

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView tvTitle = findViewById(R.id.tvScreenTitle);
        tvTitle.setText(t("हिसाब-किताब / लेज़र", "Hisab-Kitab Ledger"));

        Button btnPrint = findViewById(R.id.btnActionSecondary);
        btnPrint.setVisibility(View.VISIBLE);
        btnPrint.setText("PDF");
        btnPrint.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                printLedger();
            }
        });

        Button btnAdd = findViewById(R.id.btnAddNew);
        btnAdd.setText(t("+ नई प्रविष्टि", "+ Add"));
        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(LedgerActivity.this, DynamicRecordFormActivity.class);
                String mod = "ALL".equals(currentTypeFilter) ? ModuleSetting.MOD_UDHAR
                        : ShopRepository.mapTxTypeToModuleKey(currentTypeFilter);
                i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, mod);
                if (!"ALL".equals(currentTypeFilter)) {
                    i.putExtra("tx_type", currentTypeFilter);
                }
                startActivity(i);
            }
        });

        etSearch = findViewById(R.id.etSearch);
        etSearch.setHint(t("ग्राहक, सामान या नोट खोजें...", "Search customer, product or note..."));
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

        layoutFilters = findViewById(R.id.layoutDynamicFilters);
        renderTypeFilterButtons();

        listView = findViewById(R.id.listView);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        adapter = new TxAdapter();
        listView.setAdapter(adapter);

        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showTransactionOptions(transactions.get(position));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void renderTypeFilterButtons() {
        layoutFilters.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int gap = Math.round(6 * density);

        for (int i = 0; i < FILTER_TYPES.length; i++) {
            final String type = FILTER_TYPES[i];
            Button btn = new Button(this);
            boolean active = type.equals(currentTypeFilter);
            btn.setBackgroundResource(active ? R.drawable.bg_primary_btn : R.drawable.bg_outline_btn);
            btn.setTextColor(getResources().getColor(active ? R.color.white : R.color.primary_teal));
            btn.setText(type);
            btn.setTextSize(11);
            btn.setStateListAnimator(null);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, Math.round(34 * density));
            lp.rightMargin = gap;
            btn.setLayoutParams(lp);
            btn.setPadding(Math.round(10 * density), 0, Math.round(10 * density), 0);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentTypeFilter = type;
                    renderTypeFilterButtons();
                    loadData();
                }
            });
            layoutFilters.addView(btn);
        }
    }

    private void loadData() {
        transactions = repo.getTransactions(currentTypeFilter, "", "", etSearch.getText().toString());
        adapter.notifyDataSetChanged();
        tvEmptyState.setVisibility(transactions.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showTransactionOptions(final LedgerTransaction tx) {
        String[] opts = new String[]{
                t("संपादित करें (Edit)", "Edit"),
                t("WhatsApp रसीद भेजें", "Share Receipt on WhatsApp"),
                t("हटाएं (Delete)", "Delete")
        };
        new AlertDialog.Builder(this)
                .setTitle(tx.getType() + " · " + FormatUtils.formatCurrency(appSettings.currencySymbol, tx.getAmount()))
                .setItems(opts, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            Intent i = new Intent(LedgerActivity.this, DynamicRecordFormActivity.class);
                            i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, ShopRepository.mapTxTypeToModuleKey(tx.getType()));
                            i.putExtra(DynamicRecordFormActivity.EXTRA_RECORD_ID, tx.getId());
                            i.putExtra("tx_type", tx.getType());
                            startActivity(i);
                        } else if (which == 1) {
                            String msg = WhatsAppHelper.buildTransactionReceiptMessage(appSettings, tx, isHindi);
                            WhatsAppHelper.shareToWhatsApp(LedgerActivity.this, "", msg);
                        } else {
                            confirmAction(t("प्रविष्टि हटाएं", "Delete Transaction"),
                                    t("क्या आप यह लेन-देन हटाना चाहते हैं?", "Delete this transaction?"),
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            repo.deleteTransaction(tx.getId());
                                            loadData();
                                        }
                                    });
                        }
                    }
                }).show();
    }

    private void printLedger() {
        List<String> lines = new ArrayList<String>();
        lines.add(appSettings.shopName + " | Filter: " + currentTypeFilter);
        lines.add("----------------------------------------------------------------------");
        for (int i = 0; i < transactions.size(); i++) {
            LedgerTransaction tx = transactions.get(i);
            lines.add(tx.getTxDate() + " | " + tx.getType()
                    + (tx.getCustomerName().length() > 0 ? " | " + tx.getCustomerName() : "")
                    + " | " + FormatUtils.formatCurrency(appSettings.currencySymbol, tx.getAmount())
                    + (tx.getNote().length() > 0 ? " | " + tx.getNote() : ""));
        }
        PrintExportHelper.printTextDocument(this, "Ledger_" + currentTypeFilter,
                appSettings.shopName + " - Ledger", lines);
    }

    private class TxAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return transactions.size();
        }
        @Override
        public Object getItem(int position) {
            return transactions.get(position);
        }
        @Override
        public long getItemId(int position) {
            return transactions.get(position).getId();
        }
        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(LedgerActivity.this)
                        .inflate(R.layout.item_transaction_row, parent, false);
            }
            LedgerTransaction tx = transactions.get(position);
            TextView tvTitle = convertView.findViewById(R.id.tvTxTitle);
            TextView tvMeta = convertView.findViewById(R.id.tvTxMeta);
            TextView tvDyn = convertView.findViewById(R.id.tvTxDynamic);
            TextView tvAmt = convertView.findViewById(R.id.tvTxAmount);

            String title = tx.getType();
            if (tx.getCustomerName().length() > 0) title += " · " + tx.getCustomerName();
            else if (tx.getProductName().length() > 0) title += " · " + tx.getProductName();
            tvTitle.setText(title);

            tvMeta.setText(tx.getTxDate() + (tx.getNote().length() > 0 ? " · " + tx.getNote() : ""));

            List<CustomField> modFields = repo.getFieldsForModule(ShopRepository.mapTxTypeToModuleKey(tx.getType()), true);
            String dyn = DynamicListGenerator.buildCompactSummary(modFields, tx.getCustomValues(),
                    isHindi, appSettings.currencySymbol, 2);
            if (dyn.length() > 0) {
                tvDyn.setText(dyn);
                tvDyn.setVisibility(View.VISIBLE);
            } else {
                tvDyn.setVisibility(View.GONE);
            }

            tvAmt.setText(FormatUtils.formatCurrency(appSettings.currencySymbol, tx.getAmount()));
            boolean isCredit = LedgerTransaction.TYPE_JAMA.equals(tx.getType())
                    || LedgerTransaction.TYPE_SALE.equals(tx.getType())
                    || LedgerTransaction.TYPE_CASH_RECEIVED.equals(tx.getType());
            tvAmt.setTextColor(getResources().getColor(isCredit ? R.color.jama_green : R.color.udhar_red));
            return convertView;
        }
    }
}
