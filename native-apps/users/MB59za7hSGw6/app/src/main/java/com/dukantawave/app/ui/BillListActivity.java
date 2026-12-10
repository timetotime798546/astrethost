package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.db.ShopRepository;
import com.dukantawave.app.model.Bill;
import com.dukantawave.app.util.FormatUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BillListActivity extends BaseActivity {

    private EditText etSearch;
    private Button btnFilterAll, btnFilterSimple, btnFilterGst, btnCustomDate;
    private Spinner spDatePreset;
    private TextView tvTotalAmt, tvPaidAmt, tvDueAmt, tvEmpty;
    private ListView lvBills;

    private String billTypeFilter = "ALL";
    private String dateFrom = "";
    private String dateTo = "";
    private final List<Bill> bills = new ArrayList<Bill>();
    private BillAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bill_list);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView tvTitle = findViewById(R.id.tvBillListTitle);
        tvTitle.setText(t("बिल / इनवॉइस (Billing)", "Bills & Invoices"));

        Button btnNewBill = findViewById(R.id.btnNewBill);
        btnNewBill.setText(t("+ नया बिल", "+ Create Bill"));
        btnNewBill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showBillTypePicker();
            }
        });

        etSearch = findViewById(R.id.etBillSearch);
        etSearch.setHint(t("बिल नं., ग्राहक, मोबाइल या IMEI से खोजें...", "Search Invoice No, Customer, Mobile or IMEI..."));
        btnFilterAll = findViewById(R.id.btnFilterAllBills);
        btnFilterSimple = findViewById(R.id.btnFilterSimpleBills);
        btnFilterGst = findViewById(R.id.btnFilterGstBills);
        spDatePreset = findViewById(R.id.spBillDatePreset);
        btnCustomDate = findViewById(R.id.btnBillCustomDate);

        btnFilterAll.setText(t("सभी", "All"));
        btnFilterSimple.setText(t("सादा बिल", "Simple Bill"));
        btnFilterGst.setText(t("GST बिल", "GST Bill"));
        btnCustomDate.setText(t("तारीख चुनें", "Date Range"));

        ((TextView) findViewById(R.id.lblSummaryTotal)).setText(t("कुल बिल राशि", "Total Billed"));
        ((TextView) findViewById(R.id.lblSummaryPaid)).setText(t("प्राप्त राशि", "Received"));
        ((TextView) findViewById(R.id.lblSummaryDue)).setText(t("बकाया राशि", "Pending Due"));

        tvTotalAmt = findViewById(R.id.tvBillsTotalAmt);
        tvPaidAmt = findViewById(R.id.tvBillsPaidAmt);
        tvDueAmt = findViewById(R.id.tvBillsDueAmt);
        tvEmpty = findViewById(R.id.tvBillsEmpty);
        tvEmpty.setText(t("कोई बिल नहीं मिला। नया Simple या GST बिल बनाने के लिए '+ नया बिल' दबाएं।",
                "No bills found. Tap '+ Create Bill' to create a Simple or GST Bill."));

        lvBills = findViewById(R.id.lvBills);
        adapter = new BillAdapter();
        lvBills.setAdapter(adapter);
        lvBills.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Bill b = bills.get(position);
                Intent i = new Intent(BillListActivity.this, BillDetailActivity.class);
                i.putExtra(BillDetailActivity.EXTRA_BILL_ID, b.getId());
                startActivity(i);
            }
        });

        btnFilterAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                billTypeFilter = "ALL";
                updateTypeButtons();
                loadBills();
            }
        });
        btnFilterSimple.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                billTypeFilter = Bill.TYPE_SIMPLE;
                updateTypeButtons();
                loadBills();
            }
        });
        btnFilterGst.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                billTypeFilter = Bill.TYPE_GST;
                updateTypeButtons();
                loadBills();
            }
        });

        String[] datePresets = new String[]{
                t("सभी तारीखें", "All Dates"),
                t("आज", "Today"),
                t("यह महीना", "This Month"),
                t("कस्टम तारीख", "Custom Range")
        };
        ArrayAdapter<String> presetAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, datePresets);
        presetAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDatePreset.setAdapter(presetAdapter);
        spDatePreset.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    dateFrom = "";
                    dateTo = "";
                    btnCustomDate.setText(t("तारीख चुनें", "Date Range"));
                    loadBills();
                } else if (position == 1) {
                    dateFrom = ShopRepository.todayIso();
                    dateTo = ShopRepository.todayIso();
                    btnCustomDate.setText(dateFrom);
                    loadBills();
                } else if (position == 2) {
                    dateFrom = ShopRepository.monthStartIso();
                    dateTo = ShopRepository.monthEndIso();
                    btnCustomDate.setText(dateFrom + " ..");
                    loadBills();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnCustomDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDateRange();
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadBills();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        updateTypeButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            loadBills();
        }
    }

    private void showBillTypePicker() {
        String[] choices = new String[]{
                t("सादा बिल (Simple Bill - Non-GST)", "Simple Bill (Non-GST)"),
                t("GST बिल (Tax Invoice - CGST/SGST/IGST)", "GST Bill (Tax Invoice)")
        };
        new AlertDialog.Builder(this)
                .setTitle(t("बिल का प्रकार चुनें", "Select Bill Type"))
                .setItems(choices, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Intent i = new Intent(BillListActivity.this, CreateBillActivity.class);
                        i.putExtra(CreateBillActivity.EXTRA_BILL_TYPE,
                                which == 1 ? Bill.TYPE_GST : Bill.TYPE_SIMPLE);
                        startActivity(i);
                    }
                })
                .setNegativeButton(t("रद्द करें", "Cancel"), null)
                .show();
    }

    private void pickDateRange() {
        final Calendar cal = Calendar.getInstance();
        DatePickerDialog fromDlg = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                final String fromStr = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                DatePickerDialog toDlg = new DatePickerDialog(BillListActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view2, int y2, int m2, int d2) {
                        String toStr = String.format(Locale.US, "%04d-%02d-%02d", y2, m2 + 1, d2);
                        dateFrom = fromStr;
                        dateTo = toStr;
                        spDatePreset.setSelection(3);
                        btnCustomDate.setText(dateFrom + " -> " + dateTo);
                        loadBills();
                    }
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
                toDlg.setTitle(t("तक की तारीख (To Date)", "To Date"));
                toDlg.show();
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        fromDlg.setTitle(t("शुरुआती तारीख (From Date)", "From Date"));
        fromDlg.show();
    }

    private void updateTypeButtons() {
        styleFilterButton(btnFilterAll, "ALL".equals(billTypeFilter));
        styleFilterButton(btnFilterSimple, Bill.TYPE_SIMPLE.equals(billTypeFilter));
        styleFilterButton(btnFilterGst, Bill.TYPE_GST.equals(billTypeFilter));
    }

    private void styleFilterButton(Button btn, boolean active) {
        if (active) {
            btn.setBackgroundResource(R.drawable.bg_primary_btn);
            btn.setTextColor(getResources().getColor(R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_outline_btn);
            btn.setTextColor(getResources().getColor(R.color.primary_teal));
        }
    }

    private void loadBills() {
        String q = etSearch.getText().toString().trim();
        bills.clear();
        bills.addAll(repo.getAllBills(q, billTypeFilter, dateFrom, dateTo));

        double total = 0;
        double paid = 0;
        double due = 0;
        for (int i = 0; i < bills.size(); i++) {
            Bill b = bills.get(i);
            total += b.getGrandTotal();
            paid += b.getAmountPaid();
            due += b.getRemainingBalance();
        }
        String sym = appSettings.currencySymbol;
        tvTotalAmt.setText(FormatUtils.formatCurrency(sym, total));
        tvPaidAmt.setText(FormatUtils.formatCurrency(sym, paid));
        tvDueAmt.setText(FormatUtils.formatCurrency(sym, due));

        adapter.notifyDataSetChanged();
        if (bills.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            lvBills.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            lvBills.setVisibility(View.VISIBLE);
        }
    }

    private class BillAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return bills.size();
        }

        @Override
        public Object getItem(int position) {
            return bills.get(position);
        }

        @Override
        public long getItemId(int position) {
            return bills.get(position).getId();
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(BillListActivity.this)
                        .inflate(R.layout.item_bill_row, parent, false);
            }
            Bill b = bills.get(position);
            TextView tvInv = convertView.findViewById(R.id.tvRowInvoiceNo);
            TextView tvType = convertView.findViewById(R.id.tvRowBillType);
            TextView tvStatus = convertView.findViewById(R.id.tvRowPayStatus);
            TextView tvCust = convertView.findViewById(R.id.tvRowCustomer);
            TextView tvMeta = convertView.findViewById(R.id.tvRowMeta);
            TextView tvRowImei = convertView.findViewById(R.id.tvRowImei);
            TextView tvTotal = convertView.findViewById(R.id.tvRowGrandTotal);
            TextView tvBal = convertView.findViewById(R.id.tvRowBalance);

            tvInv.setText(b.getInvoiceNumber());
            if (b.isGstBill()) {
                tvType.setText("GST");
                tvType.setBackgroundResource(R.drawable.bg_badge_blue);
                tvType.setTextColor(getResources().getColor(R.color.slate_blue));
            } else {
                tvType.setText("SIMPLE");
                tvType.setBackgroundResource(R.drawable.bg_badge_mint);
                tvType.setTextColor(getResources().getColor(R.color.primary_teal_dark));
            }

            String st = b.getPaymentStatus();
            tvStatus.setText(st);
            if (Bill.STATUS_PAID.equals(st)) {
                tvStatus.setBackgroundResource(R.drawable.bg_badge_green);
                tvStatus.setTextColor(getResources().getColor(R.color.jama_green));
            } else if (Bill.STATUS_PARTIAL.equals(st)) {
                tvStatus.setBackgroundResource(R.drawable.bg_badge_amber);
                tvStatus.setTextColor(getResources().getColor(R.color.warning_text));
            } else {
                tvStatus.setBackgroundResource(R.drawable.bg_badge_red);
                tvStatus.setTextColor(getResources().getColor(R.color.udhar_red));
            }

            tvCust.setText(b.getCustomerName()
                    + (b.getCustomerMobile().length() > 0 ? " (" + b.getCustomerMobile() + ")" : ""));
            tvMeta.setText(b.getBillDate() + " " + b.getBillTime() + " · " + b.getPaymentMode());
            if (b.getImeiHistorySummary().length() > 0) {
                tvRowImei.setVisibility(View.VISIBLE);
                tvRowImei.setText(b.getImeiHistorySummary());
            } else {
                tvRowImei.setVisibility(View.GONE);
            }

            String sym = appSettings.currencySymbol;
            tvTotal.setText(FormatUtils.formatCurrency(sym, b.getGrandTotal()));
            if (b.getRemainingBalance() > 0.009) {
                tvBal.setText(t("बकाया: ", "Due: ") + FormatUtils.formatCurrency(sym, b.getRemainingBalance()));
                tvBal.setTextColor(getResources().getColor(R.color.udhar_red));
            } else {
                tvBal.setText(t("पूर्ण भुगतान", "Fully Paid"));
                tvBal.setTextColor(getResources().getColor(R.color.jama_green));
            }
            return convertView;
        }
    }
}
