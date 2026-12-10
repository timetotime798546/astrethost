package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.api.WorkerApiClient;
import com.dukantawave.app.db.ShopRepository;
import com.dukantawave.app.engine.DynamicListGenerator;
import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.Customer;
import com.dukantawave.app.model.LedgerTransaction;
import com.dukantawave.app.model.ModuleSetting;
import com.dukantawave.app.util.FormatUtils;
import com.dukantawave.app.util.PrintExportHelper;
import com.dukantawave.app.util.WhatsAppHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class CustomerDetailActivity extends BaseActivity {

    private long customerId;
    private Customer customer;
    private List<LedgerTransaction> ledgerList = new ArrayList<LedgerTransaction>();

    private TextView tvCustomerName, tvCustomerMeta, tvCustUdhar, tvCustJama, tvCustPending, tvCustJamaSplit;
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
        tvCustJamaSplit = findViewById(R.id.tvCustJamaSplit);
        layoutDynamicDetails = findViewById(R.id.layoutDynamicDetails);
        layoutCustomerLedger = findViewById(R.id.layoutCustomerLedger);

        ((TextView) findViewById(R.id.lblCustCustomFields)).setText(t("विवरण", "Details"));
        ((TextView) findViewById(R.id.lblLedgerHistory)).setText(t("हिसाब-किताब बही", "Hisab-Kitab Ledger"));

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

        Button btnAddUdhar = findViewById(R.id.btnAddUdhar);
        btnAddUdhar.setText(t("+ उधार", "+ Udhar"));
        btnAddUdhar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openTransactionForm(LedgerTransaction.TYPE_UDHAR);
            }
        });

        Button btnAddJama = findViewById(R.id.btnAddJama);
        btnAddJama.setText(t("+ जमा (Cash / Online)", "+ Jama (Cash / Online)"));
        btnAddJama.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCustomerJamaDialog(null);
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
                                if (which == 0) {
                                    String msg = WhatsAppHelper.buildCustomerStatementMessage(
                                            appSettings, customer, ledgerList, isHindi);
                                    WhatsAppHelper.shareToWhatsApp(
                                            CustomerDetailActivity.this, customer.getMobile(), msg);
                                } else {
                                    String msg = WhatsAppHelper.buildUdharReminderMessage(
                                            appSettings, customer, isHindi);
                                    WhatsAppHelper.shareReminderWithOfflineQr(
                                            CustomerDetailActivity.this, customer.getMobile(),
                                            msg, isAdminSession(), isHindi);
                                }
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
                if (customer == null) return;
                if (isStaffSession() && customer.getAddedByMemberId() != currentSession.getUserId()) {
                    showToast(t("आप केवल अपने जोड़े गए ग्राहक हटा सकते हैं", "You can only delete customers you added"));
                    return;
                }
                confirmAction(t("ग्राहक हटाएं", "Delete Customer"),
                        t("क्या आप इस ग्राहक और उसके सभी लेन-देन हटाना चाहते हैं?",
                                "Delete this customer and all their ledger transactions?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                if (customer.getRemoteId() > 0) {
                                    WorkerApiClient.deleteCustomer(customer.getRemoteId(), currentSession,
                                            new WorkerApiClient.ApiCallback() {
                                                @Override
                                                public void onComplete(WorkerApiClient.ApiResult result) {
                                                    if (result.success || result.networkError) {
                                                        repo.deleteCustomer(customerId);
                                                        showToast(t("ग्राहक हटाया गया", "Customer deleted"));
                                                        finish();
                                                    } else {
                                                        showToast(result.errorMessage.length() > 0
                                                                ? result.errorMessage
                                                                : t("ग्राहक हटाने में त्रुटि", "Failed to delete customer"));
                                                    }
                                                }
                                            });
                                } else {
                                    repo.deleteCustomer(customerId);
                                    showToast(t("ग्राहक हटाया गया", "Customer deleted"));
                                    finish();
                                }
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
        if (isStaffSession() && customer.getAddedByMemberId() != currentSession.getUserId()) {
            showToast(t("आप केवल अपने जोड़े गए ग्राहक देख सकते हैं", "You can only view customers you added"));
            finish();
            return;
        }
        String sym = appSettings.currencySymbol;
        tvCustomerName.setText(customer.getName());
        StringBuilder meta = new StringBuilder();
        if (customer.getMobile().length() > 0) meta.append(customer.getMobile());
        if (customer.getEmail().length() > 0) {
            if (meta.length() > 0) meta.append(" | ");
            meta.append(customer.getEmail());
        }
        if (customer.getAddress().length() > 0) {
            if (meta.length() > 0) meta.append(" | ");
            meta.append(customer.getAddress());
        }
        String payLbl = Customer.MODE_ONLINE.equalsIgnoreCase(customer.getPaymentMode())
                ? t("ऑनलाइन (Online)", "Online")
                : t("नकद (Cash)", "Cash");
        if (meta.length() > 0) meta.append("\n");
        meta.append(t("भुगतान माध्यम: ", "Payment Mark: ")).append(payLbl);
        if (customer.getAddedByName().length() > 0) {
            meta.append("  ·  ").append(t("जोड़ा: ", "Added by: ")).append(customer.getAddedByName());
        }
        if (customer.getOpeningBalance() != 0) {
            meta.append("\n").append(t("शुरुआती बाकी: ", "Opening: "))
                    .append(FormatUtils.formatCurrency(sym, customer.getOpeningBalance()));
        }
        tvCustomerMeta.setText(meta.length() > 0 ? meta.toString() : t("ग्राहक विवरण", "Customer Profile"));

        tvCustUdhar.setText(FormatUtils.formatCurrency(sym, customer.getTotalUdhar()));
        tvCustJama.setText(FormatUtils.formatCurrency(sym, customer.getTotalJama()));
        tvCustPending.setText(FormatUtils.formatCurrency(sym, customer.getPendingBalance()));
        tvCustPending.setTextColor(getResources().getColor(
                customer.getPendingBalance() > 0 ? R.color.udhar_red : R.color.jama_green));

        List<CustomField> fields = repo.getFieldsForModule(ModuleSetting.MOD_CUSTOMERS, true);
        DynamicListGenerator.renderDetailRows(this, layoutDynamicDetails, fields, customer.getCustomValues(), isHindi, sym);

        ledgerList = repo.getCustomerLedgerWithRunningBalance(customerId);
        updateJamaSplitSummary();
        renderLedgerRows();
    }

    private void updateJamaSplitSummary() {
        if (tvCustJamaSplit == null) return;
        double cashJama = 0;
        double onlineJama = 0;
        boolean hasJamaTx = false;
        for (int i = 0; i < ledgerList.size(); i++) {
            LedgerTransaction tx = ledgerList.get(i);
            if (LedgerTransaction.TYPE_JAMA.equals(tx.getType())) {
                hasJamaTx = true;
                String mode = tx.getPaymentMode();
                if (LedgerTransaction.MODE_ONLINE.equalsIgnoreCase(mode)
                        || "UPI".equalsIgnoreCase(mode)
                        || "Bank Transfer".equalsIgnoreCase(mode)) {
                    onlineJama += tx.getAmount();
                } else if (LedgerTransaction.MODE_CASH.equalsIgnoreCase(mode)) {
                    cashJama += tx.getAmount();
                }
            }
        }
        if (hasJamaTx && (cashJama > 0 || onlineJama > 0)) {
            String sym = appSettings.currencySymbol;
            tvCustJamaSplit.setVisibility(View.VISIBLE);
            tvCustJamaSplit.setText(t("जमा माध्यम — नकद: ", "Jama Split — Cash: ")
                    + FormatUtils.formatCurrency(sym, cashJama)
                    + "  ·  "
                    + t("ऑनलाइन: ", "Online: ")
                    + FormatUtils.formatCurrency(sym, onlineJama));
        } else {
            tvCustJamaSplit.setVisibility(View.GONE);
        }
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

            String payMode = tx.getPaymentMode();
            if (payMode.length() > 0) {
                boolean isJama = LedgerTransaction.TYPE_JAMA.equals(tx.getType())
                        || LedgerTransaction.TYPE_CASH_RECEIVED.equals(tx.getType());
                boolean isOnline = LedgerTransaction.MODE_ONLINE.equalsIgnoreCase(payMode)
                        || "UPI".equalsIgnoreCase(payMode)
                        || "Bank Transfer".equalsIgnoreCase(payMode);
                TextView tvModeBadge = new TextView(this);
                if (LedgerTransaction.MODE_CASH.equalsIgnoreCase(payMode)) {
                    tvModeBadge.setText(isJama
                            ? t("नकद मिला (Cash)", "Got Cash")
                            : t("नकद (Cash)", "Cash"));
                    tvModeBadge.setBackgroundResource(R.drawable.bg_badge_green);
                    tvModeBadge.setTextColor(getResources().getColor(R.color.jama_green));
                } else if (isOnline) {
                    tvModeBadge.setText(LedgerTransaction.MODE_ONLINE.equalsIgnoreCase(payMode)
                            ? (isJama ? t("ऑनलाइन मिला (Online)", "Got Online") : t("ऑनलाइन (Online)", "Online"))
                            : payMode);
                    tvModeBadge.setBackgroundResource(R.drawable.bg_badge_blue);
                    tvModeBadge.setTextColor(getResources().getColor(R.color.slate_blue));
                } else {
                    tvModeBadge.setText(payMode);
                    tvModeBadge.setBackgroundResource(R.drawable.bg_badge_mint);
                    tvModeBadge.setTextColor(getResources().getColor(R.color.primary_teal_dark));
                }
                tvModeBadge.setTextSize(10.5f);
                tvModeBadge.setTypeface(null, Typeface.BOLD);
                tvModeBadge.setPadding(Math.round(8 * density), Math.round(2 * density),
                        Math.round(8 * density), Math.round(2 * density));
                LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                badgeLp.topMargin = Math.round(4 * density);
                left.addView(tvModeBadge, badgeLp);
            }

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
                            if (LedgerTransaction.TYPE_JAMA.equals(tx.getType()) && tx.getProductId() <= 0) {
                                showCustomerJamaDialog(tx);
                            } else {
                                Intent i = new Intent(CustomerDetailActivity.this, DynamicRecordFormActivity.class);
                                i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE,
                                        ShopRepository.mapTxTypeToModuleKey(tx.getType()));
                                i.putExtra(DynamicRecordFormActivity.EXTRA_RECORD_ID, tx.getId());
                                i.putExtra("tx_type", tx.getType());
                                i.putExtra("customer_id", customerId);
                                startActivity(i);
                            }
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

    private void showCustomerJamaDialog(final LedgerTransaction existingJama) {
        if (customer == null) return;
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_customer_jama, null);

        TextView tvHint = view.findViewById(R.id.tvCustJamaCustHint);
        TextView lblAmt = view.findViewById(R.id.lblCustJamaAmt);
        TextView lblMode = view.findViewById(R.id.lblCustJamaMode);
        TextView lblDate = view.findViewById(R.id.lblCustJamaDate);
        TextView lblNote = view.findViewById(R.id.lblCustJamaNote);

        final EditText etAmt = view.findViewById(R.id.etCustJamaAmt);
        final RadioButton rbCash = view.findViewById(R.id.rbCustJamaCash);
        final RadioButton rbOnline = view.findViewById(R.id.rbCustJamaOnline);
        final Button btnDate = view.findViewById(R.id.btnCustJamaDate);
        final EditText etNote = view.findViewById(R.id.etCustJamaNote);

        String sym = appSettings.currencySymbol;
        tvHint.setText(customer.getName() + " · " + t("बाकी: ", "Pending: ")
                + FormatUtils.formatCurrency(sym, customer.getPendingBalance()));
        lblAmt.setText(t("जमा राशि (" + sym + ") *", "Jama Amount (" + sym + ") *"));
        lblMode.setText(t("भुगतान माध्यम (कैसे मिला) *", "Payment Method (Got via) *"));
        lblDate.setText(t("तारीख", "Date"));
        lblNote.setText(t("नोट (वैकल्पिक)", "Note (Optional)"));
        rbCash.setText(t("नकद मिला (Cash)", "Got Cash"));
        rbOnline.setText(t("ऑनलाइन मिला (Online)", "Got Online"));
        etNote.setHint(t("बिल जमा / किस्त / नकद या UPI विवरण (वैकल्पिक)",
                "Bill settlement / part payment / UPI ref (Optional)"));

        final String[] selectedDate = new String[]{
                existingJama != null && existingJama.getTxDate().length() > 0
                        ? existingJama.getTxDate() : ShopRepository.todayIso()
        };
        btnDate.setText(selectedDate[0]);
        btnDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar cal = Calendar.getInstance();
                new DatePickerDialog(CustomerDetailActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker datePicker, int y, int m, int d) {
                        selectedDate[0] = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
                        btnDate.setText(selectedDate[0]);
                    }
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        if (existingJama != null) {
            etAmt.setText(FormatUtils.formatQty(existingJama.getAmount()));
            etNote.setText(existingJama.getNote());
            String mode = existingJama.getPaymentMode();
            if (LedgerTransaction.MODE_ONLINE.equalsIgnoreCase(mode)
                    || "UPI".equalsIgnoreCase(mode)
                    || "Bank Transfer".equalsIgnoreCase(mode)) {
                rbOnline.setChecked(true);
            } else {
                rbCash.setChecked(true);
            }
        } else {
            rbCash.setChecked(true);
        }

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(existingJama == null
                        ? t("ग्राहक जमा जोड़ें (Cash / Online)", "Record Customer Jama")
                        : t("जमा प्रविष्टि संपादित करें", "Edit Customer Jama"))
                .setView(view)
                .setPositiveButton(t("सहेजें", "Save"), null)
                .setNegativeButton(t("रद्द करें", "Cancel"), null)
                .create();

        dlg.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface dialog) {
                dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        double amt = FormatUtils.parseDouble(etAmt.getText().toString(), 0);
                        if (amt <= 0) {
                            etAmt.setError(t("सही जमा राशि दर्ज करें", "Enter valid Jama amount"));
                            etAmt.requestFocus();
                            return;
                        }
                        LedgerTransaction tx = existingJama != null ? existingJama : new LedgerTransaction();
                        tx.setType(LedgerTransaction.TYPE_JAMA);
                        tx.setCustomerId(customerId);
                        tx.setManualProduct(false);
                        tx.setManualProductName("");
                        tx.setProductId(0);
                        tx.setQuantity(0);
                        tx.setAmount(amt);
                        tx.setPaymentMode(rbOnline.isChecked()
                                ? LedgerTransaction.MODE_ONLINE : LedgerTransaction.MODE_CASH);
                        tx.setTxDate(selectedDate[0]);
                        tx.setNote(etNote.getText().toString().trim());
                        repo.saveTransaction(tx);
                        customer.setPaymentMode(rbOnline.isChecked() ? Customer.MODE_ONLINE : Customer.MODE_CASH);
                        repo.saveCustomer(customer);
                        if (customer.getRemoteId() > 0) {
                            WorkerApiClient.updateCustomer(customer.getRemoteId(), customer, currentSession, null);
                        }
                        dlg.dismiss();
                        showToast(t("जमा सहेजा गया (" + tx.getPaymentMode() + ")",
                                "Jama saved (" + tx.getPaymentMode() + ")"));
                        loadCustomer();
                    }
                });
            }
        });
        dlg.show();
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
            String modePart = tx.getPaymentMode().length() > 0 ? " | " + tx.getPaymentMode() : "";
            lines.add(tx.getTxDate() + " | " + tx.getType() + " | "
                    + FormatUtils.formatCurrency(sym, tx.getAmount())
                    + modePart
                    + " | Bal: " + FormatUtils.formatCurrency(sym, tx.getRunningBalance())
                    + (tx.getNote().length() > 0 ? " | " + tx.getNote() : ""));
        }
        PrintExportHelper.printTextDocument(this, "Statement_" + customer.getName(),
                "Customer Statement - " + customer.getName(), lines);
    }
}
