package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.db.ShopRepository;
import com.dukantawave.app.model.Purchase;
import com.dukantawave.app.model.Supplier;
import com.dukantawave.app.model.SupplierPayment;
import com.dukantawave.app.util.FormatUtils;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class SupplierDetailActivity extends BaseActivity {

    public static final String EXTRA_SUPPLIER_ID = "extra_supplier_id";
    private static final DecimalFormat DEC2 = new DecimalFormat("0.00");

    private long supplierId;
    private Supplier supplier;

    private TextView tvName, tvMeta, tvPurchases, tvPayments, tvOutstanding;
    private EditText etSearch;
    private Button btnDateRange, btnTabPurchases, btnTabPayments;
    private LinearLayout layoutHistory;

    private String dateFrom = "";
    private String dateTo = "";
    private boolean showPaymentTab = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_supplier_detail);

        supplierId = getIntent().getLongExtra(EXTRA_SUPPLIER_ID, 0);
        if (supplierId <= 0) {
            finish();
            return;
        }

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        tvName = findViewById(R.id.tvSupDetailName);
        tvMeta = findViewById(R.id.tvSupDetailMeta);
        tvPurchases = findViewById(R.id.tvSupDetailPurchases);
        tvPayments = findViewById(R.id.tvSupDetailPayments);
        tvOutstanding = findViewById(R.id.tvSupDetailOutstanding);
        etSearch = findViewById(R.id.etPurchSearch);
        btnDateRange = findViewById(R.id.btnPurchDateRange);
        btnTabPurchases = findViewById(R.id.btnTabPurchases);
        btnTabPayments = findViewById(R.id.btnTabSupPayments);
        layoutHistory = findViewById(R.id.layoutSupplierHistory);

        ((TextView) findViewById(R.id.lblDetailTotalPurch)).setText(t("कुल खरीद", "Total Purchases"));
        ((TextView) findViewById(R.id.lblDetailTotalPaid)).setText(t("कुल भुगतान", "Total Payments"));
        ((TextView) findViewById(R.id.lblDetailOutstanding)).setText(t("देय बाकी", "Outstanding"));

        Button btnEdit = findViewById(R.id.btnEditSupplier);
        btnEdit.setText(t("संपादित करें", "Edit"));
        btnEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (supplier != null) {
                    SupplierListActivity.showSupplierFormDialog(SupplierDetailActivity.this, supplier, new Runnable() {
                        @Override
                        public void run() {
                            refreshAll();
                        }
                    });
                }
            }
        });

        Button btnNewPurchase = findViewById(R.id.btnNewPurchase);
        btnNewPurchase.setText(t("+ नई खरीद", "+ New Purchase"));
        btnNewPurchase.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(SupplierDetailActivity.this, CreatePurchaseActivity.class);
                i.putExtra(CreatePurchaseActivity.EXTRA_SUPPLIER_ID, supplierId);
                startActivity(i);
            }
        });

        Button btnPay = findViewById(R.id.btnRecordSupPayment);
        btnPay.setText(t("+ भुगतान", "+ Payment"));
        btnPay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showRecordPaymentDialog();
            }
        });

        Button btnDelete = findViewById(R.id.btnDeleteSupplier);
        btnDelete.setText(t("हटाएं", "Delete"));
        btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmAction(
                        t("सप्लायर हटाएं?", "Delete Supplier?"),
                        t("क्या आप इस सप्लायर को हटाना चाहते हैं?", "Are you sure you want to delete this supplier?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    repo.deleteSupplier(supplierId);
                                    showToast(t("सप्लायर हटाया गया", "Supplier deleted"));
                                    finish();
                                } catch (IllegalStateException e) {
                                    showToast(t("इस सप्लायर के खरीद बिल या भुगतान रिकॉर्ड मौजूद हैं, इसलिए इसे हटाया नहीं जा सकता।",
                                            "Cannot delete supplier: existing purchases or payments are linked."));
                                }
                            }
                        });
            }
        });

        etSearch.setHint(t("खरीद बिल नंबर या नोट से खोजें...", "Search Purchase Invoice No / Notes..."));
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderHistory();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnDateRange.setText(t("तारीख से फ़िल्टर", "Filter by Date"));
        btnDateRange.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDateRange();
            }
        });

        Button btnClearDate = findViewById(R.id.btnPurchClearDate);
        btnClearDate.setText(t("रीसेट", "Clear"));
        btnClearDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dateFrom = "";
                dateTo = "";
                btnDateRange.setText(t("तारीख से फ़िल्टर", "Filter by Date"));
                renderHistory();
            }
        });

        btnTabPurchases.setText(t("खरीद इतिहास", "Purchase History"));
        btnTabPayments.setText(t("भुगतान इतिहास", "Payment History"));
        btnTabPurchases.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPaymentTab = false;
                updateTabButtons();
                renderHistory();
            }
        });
        btnTabPayments.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPaymentTab = true;
                updateTabButtons();
                renderHistory();
            }
        });

        updateTabButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            refreshAll();
        }
    }

    private void refreshAll() {
        supplier = repo.getSupplierById(supplierId);
        if (supplier == null) {
            finish();
            return;
        }
        String sym = appSettings.currencySymbol;
        tvName.setText(supplier.getName());

        StringBuilder meta = new StringBuilder();
        if (supplier.getMobile().length() > 0) meta.append(t("मोबाइल: ", "Mobile: ")).append(supplier.getMobile()).append("\n");
        if (supplier.getAddress().length() > 0) meta.append(t("पता: ", "Address: ")).append(supplier.getAddress()).append("\n");
        if (supplier.getGstin().length() > 0) meta.append("GSTIN: ").append(supplier.getGstin()).append("\n");
        if (supplier.getState().length() > 0) meta.append(t("राज्य: ", "State: ")).append(supplier.getState()).append("\n");
        if (Math.abs(supplier.getOpeningBalance()) > 0.009) {
            meta.append(t("शुरुआती शेष: ", "Opening Balance: "))
                    .append(FormatUtils.formatCurrency(sym, supplier.getOpeningBalance())).append("\n");
        }
        if (supplier.getNotes().length() > 0) meta.append(t("नोट: ", "Notes: ")).append(supplier.getNotes());
        tvMeta.setText(meta.toString().trim());

        tvPurchases.setText(FormatUtils.formatCurrency(sym, supplier.getTotalPurchases()));
        tvPayments.setText(FormatUtils.formatCurrency(sym, supplier.getTotalPayments()));
        tvOutstanding.setText(FormatUtils.formatCurrency(sym, supplier.getOutstandingBalance()));
        tvOutstanding.setTextColor(getResources().getColor(
                supplier.getOutstandingBalance() > 0.009 ? R.color.udhar_red : R.color.jama_green));

        renderHistory();
    }

    private void updateTabButtons() {
        styleTab(btnTabPurchases, !showPaymentTab);
        styleTab(btnTabPayments, showPaymentTab);
    }

    private void styleTab(Button btn, boolean active) {
        if (active) {
            btn.setBackgroundResource(R.drawable.bg_primary_btn);
            btn.setTextColor(getResources().getColor(R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_outline_btn);
            btn.setTextColor(getResources().getColor(R.color.primary_teal));
        }
    }

    private void renderHistory() {
        layoutHistory.removeAllViews();
        String q = etSearch.getText().toString().trim();
        String sym = appSettings.currencySymbol;
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(12 * density);

        if (!showPaymentTab) {
            List<Purchase> list = repo.getPurchasesForSupplier(supplierId, q, dateFrom, dateTo);
            if (list.isEmpty()) {
                TextView empty = new TextView(this);
                empty.setText(t("कोई खरीद बिल नहीं मिला", "No purchase records found"));
                empty.setTextColor(getResources().getColor(R.color.text_muted));
                empty.setPadding(0, 16, 0, 16);
                layoutHistory.addView(empty);
                return;
            }
            for (int i = 0; i < list.size(); i++) {
                final Purchase p = list.get(i);
                LinearLayout card = new LinearLayout(this);
                card.setBackgroundResource(R.drawable.bg_card);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(pad, pad, pad, pad);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = Math.round(8 * density);
                card.setLayoutParams(lp);

                TextView t1 = new TextView(this);
                t1.setText(p.getInvoiceNumber() + "  ·  " + FormatUtils.formatCurrency(sym, p.getGrandTotal()));
                t1.setTextColor(getResources().getColor(R.color.text_primary));
                t1.setTextSize(14.5f);
                t1.setTypeface(null, Typeface.BOLD);

                TextView t2 = new TextView(this);
                t2.setText(p.getPurchaseDate() + "  ·  " + t("भुगतान: ", "Paid: ")
                        + FormatUtils.formatCurrency(sym, p.getAmountPaid())
                        + "  ·  " + t("बाकी: ", "Due: ")
                        + FormatUtils.formatCurrency(sym, p.getRemainingPayable())
                        + " (" + p.getPaymentStatus() + ")");
                t2.setTextColor(getResources().getColor(
                        p.getRemainingPayable() > 0.009 ? R.color.udhar_red : R.color.jama_green));
                t2.setTextSize(12f);

                card.addView(t1);
                card.addView(t2);
                card.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(SupplierDetailActivity.this, PurchaseDetailActivity.class);
                        intent.putExtra(PurchaseDetailActivity.EXTRA_PURCHASE_ID, p.getId());
                        startActivity(intent);
                    }
                });
                layoutHistory.addView(card);
            }
        } else {
            List<SupplierPayment> pays = repo.getSupplierPayments(supplierId);
            String ql = q.toLowerCase(Locale.US);
            int shown = 0;
            for (int i = 0; i < pays.size(); i++) {
                SupplierPayment sp = pays.get(i);
                if (dateFrom.length() > 0 && sp.getPaymentDate().compareTo(dateFrom) < 0) continue;
                if (dateTo.length() > 0 && sp.getPaymentDate().compareTo(dateTo) > 0) continue;
                if (ql.length() > 0
                        && !sp.getPaymentMode().toLowerCase(Locale.US).contains(ql)
                        && !sp.getNotes().toLowerCase(Locale.US).contains(ql)) {
                    continue;
                }
                shown++;
                LinearLayout card = new LinearLayout(this);
                card.setBackgroundResource(R.drawable.bg_card);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(pad, pad, pad, pad);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = Math.round(8 * density);
                card.setLayoutParams(lp);

                TextView t1 = new TextView(this);
                t1.setText(FormatUtils.formatCurrency(sym, sp.getAmount()) + "  ·  " + sp.getPaymentMode());
                t1.setTextColor(getResources().getColor(R.color.jama_green));
                t1.setTextSize(14.5f);
                t1.setTypeface(null, Typeface.BOLD);

                TextView t2 = new TextView(this);
                t2.setText(sp.getPaymentDate() + (sp.getNotes().length() > 0 ? "  ·  " + sp.getNotes() : ""));
                t2.setTextColor(getResources().getColor(R.color.text_secondary));
                t2.setTextSize(12f);

                card.addView(t1);
                card.addView(t2);
                layoutHistory.addView(card);
            }
            if (shown == 0) {
                TextView empty = new TextView(this);
                empty.setText(t("कोई भुगतान रिकॉर्ड नहीं मिला", "No supplier payments found"));
                empty.setTextColor(getResources().getColor(R.color.text_muted));
                empty.setPadding(0, 16, 0, 16);
                layoutHistory.addView(empty);
            }
        }
    }

    private void showRecordPaymentDialog() {
        if (supplier == null) return;
        final List<Purchase> allPurchases = repo.getPurchasesForSupplier(supplierId, "", "", "");
        final List<Purchase> duePurchases = new ArrayList<Purchase>();
        List<String> labels = new ArrayList<String>();
        labels.add(t("सामान्य सप्लायर भुगतान (General Account)", "General Supplier Payment"));
        String sym = appSettings.currencySymbol;
        for (int i = 0; i < allPurchases.size(); i++) {
            Purchase p = allPurchases.get(i);
            if (p.getRemainingPayable() > 0.009) {
                duePurchases.add(p);
                labels.add(p.getInvoiceNumber() + " (Due: " + FormatUtils.formatCurrency(sym, p.getRemainingPayable()) + ")");
            }
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(32, 20, 32, 10);

        final Spinner spTargetPurchase = new Spinner(this);
        ArrayAdapter<String> pa = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, labels);
        pa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTargetPurchase.setAdapter(pa);

        final EditText etAmt = new EditText(this);
        etAmt.setHint(t("राशि (₹)", "Amount (₹)"));
        etAmt.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (supplier.getOutstandingBalance() > 0) {
            etAmt.setText(DEC2.format(supplier.getOutstandingBalance()));
        }

        final Spinner spMode = new Spinner(this);
        ArrayAdapter<String> ma = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item,
                new String[]{"Cash", "UPI", "Other"});
        ma.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMode.setAdapter(ma);

        final String[] chosenDate = new String[]{ShopRepository.todayIso()};
        final Button btnDate = new Button(this);
        btnDate.setText(chosenDate[0]);
        btnDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar c = Calendar.getInstance();
                new DatePickerDialog(SupplierDetailActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        chosenDate[0] = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                        btnDate.setText(chosenDate[0]);
                    }
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        final EditText etNotes = new EditText(this);
        etNotes.setHint(t("नोट (वैकल्पिक)", "Notes (optional)"));

        box.addView(spTargetPurchase);
        box.addView(etAmt);
        box.addView(spMode);
        box.addView(btnDate);
        box.addView(etNotes);

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(t("सप्लायर भुगतान दर्ज करें", "Record Supplier Payment"))
                .setView(box)
                .setPositiveButton(t("सहेजें", "Save"), null)
                .setNegativeButton(t("रद्द करें", "Cancel"), null)
                .create();
        dlg.show();

        dlg.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                double amt = FormatUtils.parseDouble(etAmt.getText().toString(), 0);
                if (amt <= 0) {
                    showToast(t("सही राशि दर्ज करें", "Enter valid amount"));
                    return;
                }
                int pos = spTargetPurchase.getSelectedItemPosition();
                long purchaseId = pos > 0 ? duePurchases.get(pos - 1).getId() : 0;
                repo.addSupplierPayment(supplierId, purchaseId, amt,
                        spMode.getSelectedItem().toString(),
                        chosenDate[0],
                        etNotes.getText().toString().trim());
                dlg.dismiss();
                refreshAll();
                showToast(t("भुगतान सहेजा गया", "Payment recorded"));
            }
        });
    }

    private void pickDateRange() {
        final Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                final String fromStr = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                new DatePickerDialog(SupplierDetailActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view2, int y2, int m2, int d2) {
                        dateFrom = fromStr;
                        dateTo = String.format(Locale.US, "%04d-%02d-%02d", y2, m2 + 1, d2);
                        btnDateRange.setText(dateFrom + " -> " + dateTo);
                        renderHistory();
                    }
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }
}
