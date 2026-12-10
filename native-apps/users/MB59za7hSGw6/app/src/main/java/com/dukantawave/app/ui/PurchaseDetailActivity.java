package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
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
import com.dukantawave.app.model.PurchaseItem;
import com.dukantawave.app.model.Supplier;
import com.dukantawave.app.model.SupplierPayment;
import com.dukantawave.app.util.BillPdfHelper;
import com.dukantawave.app.util.FormatUtils;
import com.dukantawave.app.util.GstUtils;

import java.text.DecimalFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class PurchaseDetailActivity extends BaseActivity {

    public static final String EXTRA_PURCHASE_ID = "extra_purchase_id";
    private static final DecimalFormat DEC2 = new DecimalFormat("0.00");

    private long purchaseId;
    private Purchase currentPurchase;

    private TextView tvHeader, tvInvoice, tvMeta, tvBreakup, tvGrandTotal, tvPaySummary;
    private LinearLayout layoutItems, layoutPayHistory;
    private Button btnRecordPay;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_purchase_detail);

        purchaseId = getIntent().getLongExtra(EXTRA_PURCHASE_ID, 0);
        if (purchaseId <= 0) {
            finish();
            return;
        }

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        tvHeader = findViewById(R.id.tvPurchDetailHeader);
        tvInvoice = findViewById(R.id.tvPurchDetailInvoice);
        tvMeta = findViewById(R.id.tvPurchDetailMeta);
        tvBreakup = findViewById(R.id.tvPurchDetailBreakup);
        tvGrandTotal = findViewById(R.id.tvPurchDetailGrandTotal);
        tvPaySummary = findViewById(R.id.tvPurchDetailPaySummary);
        layoutItems = findViewById(R.id.layoutPurchDetailItems);
        layoutPayHistory = findViewById(R.id.layoutPurchDetailPayHistory);
        btnRecordPay = findViewById(R.id.btnRecordPurchPayment);

        findViewById(R.id.btnEditPurchase).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(PurchaseDetailActivity.this, CreatePurchaseActivity.class);
                i.putExtra(CreatePurchaseActivity.EXTRA_PURCHASE_ID, purchaseId);
                startActivity(i);
            }
        });

        findViewById(R.id.btnPrintPurchase).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentPurchase != null) {
                    Supplier sup = repo.getSupplierById(currentPurchase.getSupplierId());
                    BillPdfHelper.printPurchaseDocument(PurchaseDetailActivity.this, currentPurchase, sup, appSettings);
                }
            }
        });

        btnRecordPay.setText(t("+ भुगतान दर्ज करें", "+ Record Payment"));
        btnRecordPay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showRecordPaymentDialog();
            }
        });

        Button btnDelete = findViewById(R.id.btnDeletePurchase);
        btnDelete.setText(t("खरीद हटाएं (Delete Purchase)", "Delete Purchase"));
        btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmAction(
                        t("खरीद हटाएं?", "Delete Purchase?"),
                        t("खरीद हटाने पर संबंधित स्टॉक और सप्लायर भुगतान समायोजित हो जाएंगे। क्या आप निश्चित हैं?",
                                "Deleting this purchase will revert added inventory stock and linked payments. Continue?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                repo.deletePurchase(purchaseId);
                                showToast(t("खरीद हटाई गई", "Purchase deleted"));
                                finish();
                            }
                        });
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            loadPurchase();
        }
    }

    private void loadPurchase() {
        currentPurchase = repo.getPurchaseById(purchaseId);
        if (currentPurchase == null) {
            finish();
            return;
        }
        boolean isInter = GstUtils.SUPPLY_INTER.equalsIgnoreCase(currentPurchase.getSupplyType());
        String sym = appSettings.currencySymbol;

        tvHeader.setText(currentPurchase.getInvoiceNumber());
        tvInvoice.setText(currentPurchase.getInvoiceNumber() + " · " + currentPurchase.getSupplierName());

        StringBuilder meta = new StringBuilder();
        meta.append(t("तारीख: ", "Date: ")).append(currentPurchase.getPurchaseDate()).append("\n");
        if (currentPurchase.getSupplierGstin().length() > 0) {
            meta.append("Supplier GSTIN: ").append(currentPurchase.getSupplierGstin()).append("\n");
        }
        if (currentPurchase.getSupplierState().length() > 0) {
            meta.append("State: ").append(currentPurchase.getSupplierState()).append("\n");
        }
        meta.append("Supply: ").append(isInter ? "Inter-State (IGST)" : "Intra-State (CGST + SGST)")
                .append(" · ").append(currentPurchase.getGstPricingMode());
        if (currentPurchase.getNotes().length() > 0) {
            meta.append("\nNotes: ").append(currentPurchase.getNotes());
        }
        tvMeta.setText(meta.toString());

        layoutItems.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(8 * density);
        List<PurchaseItem> items = currentPurchase.getItems();
        for (int i = 0; i < items.size(); i++) {
            PurchaseItem item = items.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.bg_teal_soft);
            row.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Math.round(6 * density);
            row.setLayoutParams(lp);

            TextView t1 = new TextView(this);
            t1.setText((i + 1) + ". " + item.getProductName()
                    + (item.isManual() ? " [Manual]" : " [Stock]")
                    + "   —   " + FormatUtils.formatCurrency(sym, item.getLineTotal()));
            t1.setTextColor(getResources().getColor(R.color.text_primary));
            t1.setTextSize(13.5f);
            t1.setTypeface(null, Typeface.BOLD);

            StringBuilder d = new StringBuilder();
            d.append("Qty: ").append(FormatUtils.formatQty(item.getQuantity()))
                    .append(" x ").append(DEC2.format(item.getPurchaseRate()));
            if (item.getDiscount() > 0.009) d.append(" | Disc: ").append(DEC2.format(item.getDiscount()));
            if (item.getHsnCode().length() > 0) d.append(" | HSN: ").append(item.getHsnCode());
            d.append("\nTaxable: ").append(DEC2.format(item.getTaxableAmount()))
                    .append(" | GST ").append(FormatUtils.formatQty(item.getGstRate())).append("%: ");
            if (isInter) {
                d.append("IGST ").append(DEC2.format(item.getIgstAmount()));
            } else {
                d.append("CGST ").append(DEC2.format(item.getCgstAmount()))
                        .append(" + SGST ").append(DEC2.format(item.getSgstAmount()));
            }

            TextView t2 = new TextView(this);
            t2.setText(d.toString());
            t2.setTextColor(getResources().getColor(R.color.text_secondary));
            t2.setTextSize(12f);

            row.addView(t1);
            row.addView(t2);
            layoutItems.addView(row);
        }

        StringBuilder brk = new StringBuilder();
        if (currentPurchase.getTotalDiscount() > 0.009) {
            brk.append(t("कुल छूट: ", "Total Discount: "))
                    .append(FormatUtils.formatCurrency(sym, currentPurchase.getTotalDiscount())).append("\n");
        }
        brk.append("Taxable Amount: ").append(FormatUtils.formatCurrency(sym, currentPurchase.getTotalTaxable())).append("\n");
        if (isInter) {
            brk.append("IGST: ").append(FormatUtils.formatCurrency(sym, currentPurchase.getTotalIgst())).append("\n");
        } else {
            brk.append("CGST: ").append(FormatUtils.formatCurrency(sym, currentPurchase.getTotalCgst()))
                    .append("  |  SGST: ").append(FormatUtils.formatCurrency(sym, currentPurchase.getTotalSgst())).append("\n");
        }
        brk.append("Total GST: ").append(FormatUtils.formatCurrency(sym, currentPurchase.getTotalGst()));
        if (Math.abs(currentPurchase.getRoundOff()) > 0.001) {
            brk.append("\nRound Off: ").append(DEC2.format(currentPurchase.getRoundOff()));
        }
        tvBreakup.setText(brk.toString());
        tvGrandTotal.setText(t("कुल राशि: ", "Grand Total: ") + FormatUtils.formatCurrency(sym, currentPurchase.getGrandTotal()));

        tvPaySummary.setText(
                t("भुगतान: ", "Paid: ") + FormatUtils.formatCurrency(sym, currentPurchase.getAmountPaid())
                        + "  |  " + t("देय बाकी: ", "Payable: ") + FormatUtils.formatCurrency(sym, currentPurchase.getRemainingPayable())
                        + "  |  " + currentPurchase.getPaymentStatus());
        tvPaySummary.setTextColor(getResources().getColor(
                currentPurchase.getRemainingPayable() > 0.009 ? R.color.udhar_red : R.color.jama_green));
        btnRecordPay.setVisibility(currentPurchase.getRemainingPayable() > 0.009 ? View.VISIBLE : View.GONE);

        layoutPayHistory.removeAllViews();
        List<SupplierPayment> payments = currentPurchase.getPayments();
        if (payments.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(t("कोई भुगतान दर्ज नहीं है", "No payments recorded yet"));
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            empty.setTextSize(12.5f);
            layoutPayHistory.addView(empty);
        } else {
            for (int i = 0; i < payments.size(); i++) {
                SupplierPayment sp = payments.get(i);
                TextView pv = new TextView(this);
                pv.setText(sp.getPaymentDate() + " · " + sp.getPaymentMode() + " · "
                        + FormatUtils.formatCurrency(sym, sp.getAmount())
                        + (sp.getNotes().length() > 0 ? " (" + sp.getNotes() + ")" : ""));
                pv.setTextColor(getResources().getColor(R.color.text_primary));
                pv.setTextSize(12.5f);
                pv.setPadding(0, 4, 0, 4);
                layoutPayHistory.addView(pv);
            }
        }
    }

    private void showRecordPaymentDialog() {
        if (currentPurchase == null) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(32, 20, 32, 10);

        final EditText etAmt = new EditText(this);
        etAmt.setHint(t("राशि (₹)", "Amount (₹)"));
        etAmt.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etAmt.setText(DEC2.format(currentPurchase.getRemainingPayable()));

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
                new DatePickerDialog(PurchaseDetailActivity.this, new DatePickerDialog.OnDateSetListener() {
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

        box.addView(etAmt);
        box.addView(spMode);
        box.addView(btnDate);
        box.addView(etNotes);

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(t("खरीद भुगतान दर्ज करें", "Record Purchase Payment"))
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
                repo.addSupplierPayment(currentPurchase.getSupplierId(), purchaseId, amt,
                        spMode.getSelectedItem().toString(),
                        chosenDate[0], etNotes.getText().toString().trim());
                dlg.dismiss();
                loadPurchase();
                showToast(t("भुगतान सहेजा गया", "Payment recorded"));
            }
        });
    }
}
