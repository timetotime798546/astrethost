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
import android.widget.ListView;
import android.widget.TextView;

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.model.LedgerTransaction;
import com.smartshop.stockmanager.model.ModuleSetting;
import com.smartshop.stockmanager.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class ExpenseListActivity extends BaseActivity {

    private ListView listView;
    private TextView tvEmptyState;
    private EditText etSearch;
    private List<LedgerTransaction> expenses = new ArrayList<LedgerTransaction>();
    private ExpenseAdapter adapter;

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

        ModuleSetting mod = repo.getModule(ModuleSetting.MOD_EXPENSES);
        TextView tvTitle = findViewById(R.id.tvScreenTitle);
        tvTitle.setText(mod != null ? mod.getDisplayLabel(isHindi) : t("खर्च (Expenses)", "Expenses"));

        Button btnAdd = findViewById(R.id.btnAddNew);
        btnAdd.setText(t("+ नया खर्च", "+ Add Expense"));
        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(ExpenseListActivity.this, DynamicRecordFormActivity.class);
                i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, ModuleSetting.MOD_EXPENSES);
                i.putExtra("tx_type", LedgerTransaction.TYPE_EXPENSE);
                startActivity(i);
            }
        });

        etSearch = findViewById(R.id.etSearch);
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

        listView = findViewById(R.id.listView);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        adapter = new ExpenseAdapter();
        listView.setAdapter(adapter);

        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                final LedgerTransaction tx = expenses.get(position);
                new AlertDialog.Builder(ExpenseListActivity.this)
                        .setTitle(tx.getNote())
                        .setItems(new String[]{t("संपादित करें", "Edit"), t("हटाएं", "Delete")},
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        if (which == 0) {
                                            Intent i = new Intent(ExpenseListActivity.this, DynamicRecordFormActivity.class);
                                            i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, ModuleSetting.MOD_EXPENSES);
                                            i.putExtra(DynamicRecordFormActivity.EXTRA_RECORD_ID, tx.getId());
                                            i.putExtra("tx_type", LedgerTransaction.TYPE_EXPENSE);
                                            startActivity(i);
                                        } else {
                                            confirmAction(t("खर्च हटाएं", "Delete Expense"),
                                                    t("क्या आप यह खर्च हटाना चाहते हैं?", "Delete this expense?"),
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
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        expenses = repo.getTransactions(LedgerTransaction.TYPE_EXPENSE, "", "", etSearch.getText().toString());
        adapter.notifyDataSetChanged();
        tvEmptyState.setVisibility(expenses.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private class ExpenseAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return expenses.size();
        }
        @Override
        public Object getItem(int position) {
            return expenses.get(position);
        }
        @Override
        public long getItemId(int position) {
            return expenses.get(position).getId();
        }
        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(ExpenseListActivity.this)
                        .inflate(R.layout.item_transaction_row, parent, false);
            }
            LedgerTransaction tx = expenses.get(position);
            TextView tvTitle = convertView.findViewById(R.id.tvTxTitle);
            TextView tvMeta = convertView.findViewById(R.id.tvTxMeta);
            TextView tvAmt = convertView.findViewById(R.id.tvTxAmount);

            tvTitle.setText(tx.getNote().length() > 0 ? tx.getNote() : t("दुकान खर्च", "Shop Expense"));
            tvMeta.setText(tx.getTxDate());
            tvAmt.setText(FormatUtils.formatCurrency(appSettings.currencySymbol, tx.getAmount()));
            tvAmt.setTextColor(getResources().getColor(R.color.udhar_red));
            return convertView;
        }
    }
}
