package com.smartshop.stockmanager.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.engine.DynamicListGenerator;
import com.smartshop.stockmanager.model.CustomField;
import com.smartshop.stockmanager.model.Customer;
import com.smartshop.stockmanager.model.LedgerTransaction;
import com.smartshop.stockmanager.model.ModuleSetting;
import com.smartshop.stockmanager.util.FormatUtils;
import com.smartshop.stockmanager.util.PrintExportHelper;
import com.smartshop.stockmanager.util.WhatsAppHelper;

import java.util.ArrayList;
import java.util.List;

public class CustomerDetailActivity extends BaseActivity {

    private long customerId;
    private Customer customer;
    private List<LedgerTransaction> ledgerList = new ArrayList<LedgerTransaction>();

    private TextView tvCustomerName, tvCustomerMeta, tvCustUdhar, tvCustJama, tvCustPending;
    private LinearLayout layoutDynamicDetails, layoutCustomerLedger;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_detail);

        customerId = getIntent().getLongExtra("customer_id", 0);
        if (customerId <= 0) {
            finish();
            return;
        }

        tvCustomerName = findViewById(R.id.tvCustomerName);
        tvCustomerMeta = findViewById(R.id.tvCustomerMeta);
        tvCustUdhar = findViewById(R.id.tvCustUdhar);
        tvCustJama = findViewById(R.id.tvCustJama);
        tvCustPending = findViewById(R.id.tvCustPending);
        layoutDynamicDetails = findViewById(R.id.layoutDynamicDetails);
        layoutCustomerLedger = findViewById(R.id.layoutCustomerLedger);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnEditCustomer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(CustomerDetailActivity.this, DynamicRecordFormActivity.class);
                i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, ModuleSetting.MOD_CUSTOMERS);
                i.putExtra(DynamicRecordFormActivity.EXTRA_RECORD_ID, customerId);
                startActivity(i);
            }
        });

        findViewById(R.id.btnAddUdhar).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openTransactionForm(LedgerTransaction.TYPE_UDHAR);
            }
        });

        findViewById(R.id.btnAddJama).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openTransactionForm(LedgerTransaction.TYPE_JAMA);
            }
        });

        findViewById(R.id.btnShareWhatsApp).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (customer == null) return;
                String[] options = new String[]{
                        t("पूरा खाता विवरण भेजें", "Share Full Statement"),
                        t("उधार भुगतान रिमाइंडर भेजें", "Send Udhar Reminder")
                };
                new AlertDialog.Builder(CustomerDetailActivity.this)
                        .setTitle("WhatsApp")
                        .setItems(options, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                String msg = (which == 0)
                                        ? WhatsAppHelper.buildCustomerStatementMessage(appSettings, customer, ledgerList, isHindi)
                                        : WhatsAppHelper.buildUdharReminderMessage(appSettings, customer, isHindi);
                                WhatsAppHelper.shareToWhatsApp(CustomerDetailActivity.this, customer.getMobile(), msg);
                            }
                        }).show();
            }
        });

        findViewById(R.id.btnPrintStatement).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                printStatement();
            }
        });

        findViewById(R.id.btnDeleteCustomer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmAction(t("ग्राहक हटाएं", "Delete Customer"),
                        t("क्या आप इस ग्राहक और उसके सभी लेन-देन हटाना चाहते हैं?",
                                "Delete this customer and all their ledger transactions?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                repo.deleteCustomer(customerId);
                                showToast(t("ग्राहक हटाया गया", "Customer deleted"));
                                finish();
                            }
                        });
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCustomer();
    }

    private void loadCustomer() {
        customer = repo.getCustomerById(customerId);
        if (customer == null) {
            finish();
            return;
        }
        String sym = appSettings.currencySymbol;
        tvCustomerName.setText(customer.getName());
        String meta = customer.getMobile();
        if (customer.getAddress().length() > 0) {
            meta = (meta.length() > 0 ? meta + " | " : "") + customer.getAddress();
        }
        if (customer.getOpeningBalance() != 0) {
            meta += (meta.length() > 0 ? "\n" : "") + t("शुरुआती बाकी: ", "Opening: ")
                    + FormatUtils.formatCurrency(sym, customer.getOpeningBalance());
        }
        tvCustomerMeta.setText(meta.length() > 0 ? meta : t("ग्राहक विवरण", "Customer Profile"));

        tvCustUdhar.setText(FormatUtils.formatCurrency(sym, customer.getTotalUdhar()));
        tvCustJama.setText(FormatUtils.formatCurrency(sym, customer.getTotalJama()));
        tvCustPending.setText(FormatUtils.formatCurrency(sym, customer.getPendingBalance()));
        tvCustPending.setTextColor(getResources().getColor(
                customer.getPendingBalance() > 0 ? R.color.udhar_red : R.color.jama_green));

        List<CustomField> fields = repo.getFieldsForModule(ModuleSetting.MOD_CUSTOMERS, true);
        DynamicListGenerator.renderDetailRows(this, layoutDynamicDetails, fields, customer.getCustomValues(), isHindi, sym);

        ledgerList = repo.getCustomerLedgerWithRunningBalance(customerId);
        renderLedgerRows();
    }

    private void renderLedgerRows() {
        layoutCustomerLedger.removeAllViews();
        if (ledgerList.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(t("इस ग्राहक का अभी कोई लेन-देन नहीं है", "No transactions for this customer yet"));
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            layoutCustomerLedger.addView(empty);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(12 * density);
        int gap = Math.round(8 * density);
        String sym = appSettings.currencySymbol;

        for (int i = 0; i < ledgerList.size(); i++) {
            final LedgerTransaction tx = ledgerList.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(tx.getType() + " · " + tx.getTxDate());
            tvTitle.setTextSize(14);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(getResources().getColor(R.color.text_primary));

            TextView tvNote = new TextView(this);
            tvNote.setText(tx.getNote().length() > 0 ? tx.getNote() : t("कोई नोट नहीं", "No note"));
            tvNote.setTextSize(12);
            tvNote.setTextColor(getResources().getColor(R.color.text_secondary));

            left.addView(tvTitle);
            left.addView(tvNote);

            LinearLayout right = new LinearLayout(this);
            right.setOrientation(LinearLayout.VERTICAL);
            right.setGravity(Gravity.END);

            TextView tvAmt = new TextView(this);
            tvAmt.setText(FormatUtils.formatCurrency(sym, tx.getAmount()));
            tvAmt.setTextSize(15);
            tvAmt.setTypeface(null, Typeface.BOLD);
            boolean isUdhar = LedgerTransaction.TYPE_UDHAR.equals(tx.getType());
            tvAmt.setTextColor(getResources().getColor(isUdhar ? R.color.udhar_red : R.color.jama_green));

            TextView tvRun = new TextView(this);
            tvRun.setText(t("बाकी: ", "Bal: ") + FormatUtils.formatCurrency(sym, tx.getRunningBalance()));
            tvRun.setTextSize(11);
            tvRun.setTextColor(getResources().getColor(R.color.text_muted));

            right.addView(tvAmt);
            right.addView(tvRun);

            card.addView(left);
            card.addView(right);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showTransactionActions(tx);
                }
            });
            layoutCustomerLedger.addView(card);
        }
    }

    private void showTransactionActions(final LedgerTransaction tx) {
        String[] actions = new String[]{
                t("संपादित करें (Edit)", "Edit"),
                t("WhatsApp रसीद भेजें", "Share Receipt on WhatsApp"),
                t("हटाएं (Delete)", "Delete")
        };
        new AlertDialog.Builder(this)
                .setTitle(tx.getType() + " - " + FormatUtils.formatCurrency(appSettings.currencySymbol, tx.getAmount()))
                .setItems(actions, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            Intent i = new Intent(CustomerDetailActivity.this, DynamicRecordFormActivity.class);
                            i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, ModuleSetting.MOD_UDHAR);
                            i.putExtra(DynamicRecordFormActivity.EXTRA_RECORD_ID, tx.getId());
                            i.putExtra("tx_type", tx.getType());
                            i.putExtra("customer_id", customerId);
                            startActivity(i);
                        } else if (which == 1) {
                            String msg = WhatsAppHelper.buildTransactionReceiptMessage(appSettings, tx, isHindi);
                            WhatsAppHelper.shareToWhatsApp(CustomerDetailActivity.this, customer.getMobile(), msg);
                        } else {
                            confirmAction(t("लेन-देन हटाएं", "Delete Transaction"),
                                    t("क्या आप यह प्रविष्टि हटाना चाहते हैं?", "Delete this transaction?"),
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            repo.deleteTransaction(tx.getId());
                                            loadCustomer();
                                        }
                                    });
                        }
                    }
                }).show();
    }

    private void openTransactionForm(String type) {
        Intent i = new Intent(this, DynamicRecordFormActivity.class);
        i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE,
                LedgerTransaction.TYPE_JAMA.equals(type) ? ModuleSetting.MOD_JAMA : ModuleSetting.MOD_UDHAR);
        i.putExtra("tx_type", type);
        i.putExtra("customer_id", customerId);
        startActivity(i);
    }

    private void printStatement() {
        if (customer == null) return;
        String sym = appSettings.currencySymbol;
        List<String> lines = new ArrayList<String>();
        lines.add(appSettings.shopName + " | " + appSettings.shopPhone);
        lines.add("Customer: " + customer.getName() + " (" + customer.getMobile() + ")");
        lines.add("Total Udhar: " + FormatUtils.formatCurrency(sym, customer.getTotalUdhar())
                + " | Total Jama: " + FormatUtils.formatCurrency(sym, customer.getTotalJama()));
        lines.add("Pending Balance: " + FormatUtils.formatCurrency(sym, customer.getPendingBalance()));
        lines.add("----------------------------------------------------------------------");
        for (int i = 0; i < ledgerList.size(); i++) {
            LedgerTransaction tx = ledgerList.get(i);
            lines.add(tx.getTxDate() + " | " + tx.getType() + " | "
                    + FormatUtils.formatCurrency(sym, tx.getAmount())
                    + " | Bal: " + FormatUtils.formatCurrency(sym, tx.getRunningBalance())
                    + (tx.getNote().length() > 0 ? " | " + tx.getNote() : ""));
        }
        PrintExportHelper.printTextDocument(this, "Statement_" + customer.getName(),
                "Customer Statement - " + customer.getName(), lines);
    }
}
