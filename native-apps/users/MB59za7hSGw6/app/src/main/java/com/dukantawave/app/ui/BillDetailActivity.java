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
import com.dukantawave.app.model.Bill;
import com.dukantawave.app.model.BillItem;
import com.dukantawave.app.model.BillPayment;
import com.dukantawave.app.util.BillPdfHelper;
import com.dukantawave.app.util.FormatUtils;
import com.dukantawave.app.util.GstUtils;

import java.text.DecimalFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BillDetailActivity extends BaseActivity {

    public static final String EXTRA_BILL_ID = "extra_bill_id";
    private static final DecimalFormat DEC2 = new DecimalFormat("0.00");

    private long billId;
    private Bill currentBill;

    private TextView tvDetailShopName, tvDetailShopGstin, tvDetailShopMeta;
    private TextView tvHeader, tvInvoiceNo, tvTypeBadge, tvMeta;
    private TextView tvBreakup, tvGrandTotal, tvWords, tvPaySummary;
    private LinearLayout layoutItems, layoutPayHistory;
    private Button btnRecordPayment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bill_detail);

        billId = getIntent().getLongExtra(EXTRA_BILL_ID, 0);
        if (billId <= 0) {
            finish();
            return;
        }

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        tvDetailShopName = findViewById(R.id.tvDetailShopName);
        tvDetailShopGstin = findViewById(R.id.tvDetailShopGstin);
        tvDetailShopMeta = findViewById(R.id.tvDetailShopMeta);
        tvHeader = findViewById(R.id.tvBillDetailHeader);
        tvInvoiceNo = findViewById(R.id.tvDetailInvoiceNo);
        tvTypeBadge = findViewById(R.id.tvDetailBillTypeBadge);
        tvMeta = findViewById(R.id.tvDetailMeta);
        tvBreakup = findViewById(R.id.tvDetailBreakup);
        tvGrandTotal = findViewById(R.id.tvDetailGrandTotal);
        tvWords = findViewById(R.id.tvDetailWords);
        tvPaySummary = findViewById(R.id.tvDetailPaySummary);
        layoutItems = findViewById(R.id.layoutDetailItems);
        layoutPayHistory = findViewById(R.id.layoutDetailPaymentHistory);
        btnRecordPayment = findViewById(R.id.btnRecordBillPayment);

        findViewById(R.id.btnEditBill).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(BillDetailActivity.this, CreateBillActivity.class);
                i.putExtra(CreateBillActivity.EXTRA_BILL_ID, billId);
                startActivity(i);
            }
        });

        findViewById(R.id.btnBillOpenPdf).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentBill != null) {
                    BillPdfHelper.openBillPdf(BillDetailActivity.this, currentBill, appSettings);
                }
            }
        });

        findViewById(R.id.btnBillSharePdf).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentBill != null) {
                    BillPdfHelper.shareBillPdf(BillDetailActivity.this, currentBill, appSettings);
                }
            }
        });

        findViewById(R.id.btnBillWhatsAppPdf).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentBill != null) {
                    BillPdfHelper.shareBillPdfToWhatsApp(BillDetailActivity.this, currentBill, appSettings);
                }
            }
        });

        findViewById(R.id.btnBillPrint).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentBill != null) {
                    BillPdfHelper.printBillPdf(BillDetailActivity.this, currentBill, appSettings);
                }
            }
        });

        btnRecordPayment.setText(t("+ भुगतान दर्ज करें", "+ Record Payment"));
        btnRecordPayment.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showRecordPaymentDialog();
            }
        });

        Button btnDelete = findViewById(R.id.btnDeleteBill);
        btnDelete.setText(t("बिल हटाएं (Delete Bill)", "Delete Bill"));
        btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmAction(
                        t("बिल हटाएं?", "Delete Bill?"),
                        t("बिल हटाने पर स्टॉक और ग्राहक बकाया वापस समायोजित हो जाएगा। क्या आप निश्चित हैं?",
                                "Deleting this bill will revert inventory stock and customer balance. Continue?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                repo.deleteBill(billId);
                                showToast(t("बिल हटाया गया", "Bill deleted"));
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
            loadBill();
        }
    }

    private void loadBill() {
        currentBill = repo.getBillById(billId);
        if (currentBill == null) {
            finish();
            return;
        }
        boolean isGst = currentBill.isGstBill();
        boolean isInter = GstUtils.SUPPLY_INTER.equalsIgnoreCase(currentBill.getSupplyType());
        String sym = appSettings.currencySymbol;

        BillPdfHelper.ShopSnapshot snap = BillPdfHelper.resolveShopSnapshot(currentBill, appSettings);
        tvDetailShopName.setText(snap.shopName);
        if (snap.shopGstin != null && snap.shopGstin.trim().length() > 0) {
            tvDetailShopGstin.setVisibility(View.VISIBLE);
            tvDetailShopGstin.setText("GSTIN: " + snap.shopGstin.trim());
        } else {
            tvDetailShopGstin.setVisibility(View.GONE);
        }
        String shopMetaText = BillPdfHelper.formatShopDetailsBlock(snap, isHindi);
        if (shopMetaText.length() > 0) {
            tvDetailShopMeta.setVisibility(View.VISIBLE);
            tvDetailShopMeta.setText(shopMetaText);
        } else {
            tvDetailShopMeta.setVisibility(View.GONE);
        }

        tvHeader.setText(currentBill.getInvoiceNumber());
        tvInvoiceNo.setText(currentBill.getInvoiceNumber());
        tvTypeBadge.setText(isGst ? "GST INVOICE" : "SIMPLE BILL");

        StringBuilder meta = new StringBuilder();
        meta.append(t("तारीख: ", "Date: ")).append(currentBill.getBillDate())
                .append("  ").append(currentBill.getBillTime()).append("\n");
        meta.append(t("ग्राहक: ", "Customer: ")).append(currentBill.getCustomerName());
        if (currentBill.getCustomerId() > 0) meta.append(" [Linked]");
        if (currentBill.getCustomerMobile().length() > 0) {
            meta.append("\n").append(t("मोबाइल: ", "Mobile: ")).append(currentBill.getCustomerMobile());
        }
        if (currentBill.getCustomerAddress().length() > 0) {
            meta.append("\n").append(t("पता: ", "Address: ")).append(currentBill.getCustomerAddress());
        }
        if (isGst) {
            if (currentBill.getCustomerGstin().length() > 0) {
                meta.append("\nCustomer GSTIN: ").append(currentBill.getCustomerGstin());
            }
            if (currentBill.getCustomerState().length() > 0) {
                meta.append("\nPlace of Supply: ").append(currentBill.getCustomerState());
            }
            meta.append("\nSupply: ").append(isInter ? "Inter-State (IGST)" : "Intra-State (CGST + SGST)")
                    .append(" · ").append(currentBill.getGstPricingMode());
        }
        if (currentBill.getNotes().length() > 0) {
            meta.append("\nNotes: ").append(currentBill.getNotes());
        }
        tvMeta.setText(meta.toString());

        layoutItems.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(8 * density);
        List<BillItem> items = currentBill.getItems();
        for (int i = 0; i < items.size(); i++) {
            BillItem item = items.get(i);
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
                    .append(" x ").append(DEC2.format(item.getRate()));
            if (item.getDiscount() > 0.009) {
                d.append(" | Disc: ").append(DEC2.format(item.getDiscount()));
            }
            if (isGst) {
                if (item.getHsnSac().length() > 0) {
                    d.append(" | HSN: ").append(item.getHsnSac());
                }
                d.append("\nTaxable: ").append(DEC2.format(item.getTaxableAmount()))
                        .append(" | GST ").append(FormatUtils.formatQty(item.getGstRate())).append("%: ");
                if (isInter) {
                    d.append("IGST ").append(DEC2.format(item.getIgstAmount()));
                } else {
                    d.append("CGST ").append(DEC2.format(item.getCgstAmount()))
                            .append(" + SGST ").append(DEC2.format(item.getSgstAmount()));
                }
            }
            TextView t2 = new TextView(this);
            t2.setText(d.toString());
            t2.setTextColor(getResources().getColor(R.color.text_secondary));
            t2.setTextSize(12f);

            row.addView(t1);
            if (item.getImei1().length() > 0 || item.getImei2().length() > 0) {
                StringBuilder imeiTxt = new StringBuilder();
                if (item.getImei1().length() > 0) {
                    imeiTxt.append("IMEI 1: ").append(item.getImei1());
                }
                if (item.getImei2().length() > 0) {
                    if (imeiTxt.length() > 0) imeiTxt.append("\n");
                    imeiTxt.append("IMEI 2: ").append(item.getImei2());
                }
                TextView tvImei = new TextView(this);
                tvImei.setText(imeiTxt.toString());
                tvImei.setTextColor(getResources().getColor(R.color.primary_teal_dark));
                tvImei.setTextSize(12f);
                tvImei.setTypeface(null, Typeface.BOLD);
                tvImei.setPadding(0, Math.round(2 * density), 0, Math.round(2 * density));
                row.addView(tvImei);
            }
            row.addView(t2);
            layoutItems.addView(row);
        }

        StringBuilder brk = new StringBuilder();
        if (currentBill.getTotalDiscount() > 0.009) {
            brk.append(t("कुल छूट: ", "Total Discount: "))
                    .append(FormatUtils.formatCurrency(sym, currentBill.getTotalDiscount())).append("\n");
        }
        if (isGst) {
            brk.append("Taxable Amount: ").append(FormatUtils.formatCurrency(sym, currentBill.getTotalTaxable())).append("\n");
            if (isInter) {
                brk.append("IGST: ").append(FormatUtils.formatCurrency(sym, currentBill.getTotalIgst())).append("\n");
            } else {
                brk.append("CGST: ").append(FormatUtils.formatCurrency(sym, currentBill.getTotalCgst()))
                        .append("  |  SGST: ").append(FormatUtils.formatCurrency(sym, currentBill.getTotalSgst())).append("\n");
            }
            brk.append("Total GST: ").append(FormatUtils.formatCurrency(sym, currentBill.getTotalGst())).append("\n");
        }
        if (Math.abs(currentBill.getRoundOff()) > 0.001) {
            brk.append("Round Off: ").append(DEC2.format(currentBill.getRoundOff()));
        }
        tvBreakup.setText(brk.toString().trim());
        tvBreakup.setVisibility(brk.length() > 0 ? View.VISIBLE : View.GONE);
        tvGrandTotal.setText(t("कुल राशि: ", "Grand Total: ") + FormatUtils.formatCurrency(sym, currentBill.getGrandTotal()));
        if (isGst) {
            tvWords.setVisibility(View.VISIBLE);
            tvWords.setText(GstUtils.amountToWords(currentBill.getGrandTotal()));
        } else {
            tvWords.setVisibility(View.GONE);
        }

        tvPaySummary.setText(
                t("प्राप्त: ", "Paid: ") + FormatUtils.formatCurrency(sym, currentBill.getAmountPaid())
                        + "  |  " + t("बाकी: ", "Balance: ") + FormatUtils.formatCurrency(sym, currentBill.getRemainingBalance())
                        + "  |  " + currentBill.getPaymentStatus());
        tvPaySummary.setTextColor(getResources().getColor(
                currentBill.getRemainingBalance() > 0.009 ? R.color.udhar_red : R.color.jama_green));
        btnRecordPayment.setVisibility(currentBill.getRemainingBalance() > 0.009 ? View.VISIBLE : View.GONE);

        layoutPayHistory.removeAllViews();
        List<BillPayment> payments = currentBill.getPayments();
        if (payments.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(t("कोई भुगतान दर्ज नहीं है", "No payments recorded yet"));
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            empty.setTextSize(12.5f);
            layoutPayHistory.addView(empty);
        } else {
            for (int i = 0; i < payments.size(); i++) {
                BillPayment p = payments.get(i);
                TextView pv = new TextView(this);
                pv.setText(p.getPaymentDate() + " · " + p.getPaymentMode() + " · "
                        + FormatUtils.formatCurrency(sym, p.getAmount())
                        + (p.getNotes().length() > 0 ? " (" + p.getNotes() + ")" : ""));
                pv.setTextColor(getResources().getColor(R.color.text_primary));
                pv.setTextSize(12.5f);
                pv.setPadding(0, 4, 0, 4);
                layoutPayHistory.addView(pv);
            }
        }
    }

    private void showRecordPaymentDialog() {
        if (currentBill == null) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(32, 20, 32, 10);

        final EditText etAmt = new EditText(this);
        etAmt.setHint(t("राशि (₹)", "Amount (₹)"));
        etAmt.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etAmt.setText(DEC2.format(currentBill.getRemainingBalance()));

        final Spinner spMode = new Spinner(this);
        String[] modes = new String[]{"Cash", "Online", "UPI", "Other"};
        ArrayAdapter<String> ma = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, modes);
        ma.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMode.setAdapter(ma);

        final String[] chosenDate = new String[]{ShopRepository.todayIso()};
        final Button btnDate = new Button(this);
        btnDate.setText(chosenDate[0]);
        btnDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar c = Calendar.getInstance();
                new DatePickerDialog(BillDetailActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        chosenDate[0] = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                        btnDate.setText(chosenDate[0]);
                    }
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        final EditText etNotes = new EditText(this);
        etNotes.setHint(t("नोट (वैकल्पिक)", "Payment notes (optional)"));

        box.addView(etAmt);
        box.addView(spMode);
        box.addView(btnDate);
        box.addView(etNotes);

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(t("बिल भुगतान दर्ज करें", "Record Bill Payment"))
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
                repo.addBillPayment(billId, amt, spMode.getSelectedItem().toString(),
                        chosenDate[0], etNotes.getText().toString().trim());
                dlg.dismiss();
                loadBill();
                showToast(t("भुगतान सहेजा गया", "Payment recorded"));
            }
        });
    }
}
