package com.krishnaflower.app.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.krishnaflower.app.R;
import com.krishnaflower.app.data.DatabaseHelper;
import com.krishnaflower.app.model.Bill;
import com.krishnaflower.app.model.BillItem;
import com.krishnaflower.app.model.Customer;
import com.krishnaflower.app.util.LanguageManager;
import com.krishnaflower.app.util.NumberToWordsHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NewBillActivity extends BaseActivity {

    private DatabaseHelper db;
    private long selectedCustomerId = 0L;

    private TextView tvBillNumber;
    private TextView tvBillDate;
    private EditText etCustomerName;
    private EditText etCustomerPhone;
    private EditText etCustomerCity;
    private LinearLayout containerItems;
    private EditText etExtraLabel;
    private EditText etExtraAmount;
    private EditText etReceivedAmount;
    private TextView tvSubTotal;
    private TextView tvGrandTotal;
    private TextView tvBalanceDue;
    private TextView tvAmountInWords;

    private final List<View> itemRowViews = new ArrayList<View>();
    private long billDateMillis;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_bill);

        db = DatabaseHelper.getInstance(this);
        billDateMillis = System.currentTimeMillis();

        tvBillNumber = findViewById(R.id.tvBillNumber);
        tvBillDate = findViewById(R.id.tvBillDate);
        etCustomerName = findViewById(R.id.etCustomerName);
        etCustomerPhone = findViewById(R.id.etCustomerPhone);
        etCustomerCity = findViewById(R.id.etCustomerCity);
        containerItems = findViewById(R.id.containerBillItems);
        etExtraLabel = findViewById(R.id.etExtraChargeLabel);
        etExtraAmount = findViewById(R.id.etExtraChargeAmount);
        etReceivedAmount = findViewById(R.id.etReceivedAmount);
        tvSubTotal = findViewById(R.id.tvSubTotal);
        tvGrandTotal = findViewById(R.id.tvGrandTotal);
        tvBalanceDue = findViewById(R.id.tvBalanceDue);
        tvAmountInWords = findViewById(R.id.tvAmountInWords);

        tvBillNumber.setText(db.generateNextBillNumber());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.ENGLISH);
        tvBillDate.setText(sdf.format(new Date(billDateMillis)));

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnPickCustomer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCustomerPickerDialog();
            }
        });

        findViewById(R.id.btnAddLineItem).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addItemRow();
            }
        });

        findViewById(R.id.btnSaveAndGenerateBill).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveAndProceed();
            }
        });

        TextWatcher recalcWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                recalculateTotals();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };
        etExtraAmount.addTextChangedListener(recalcWatcher);
        etReceivedAmount.addTextChangedListener(recalcWatcher);

        // Pre-populate if launched from a Customer Detail screen
        long preCustId = getIntent().getLongExtra("customer_id", 0L);
        if (preCustId > 0) {
            Customer c = db.getCustomerById(preCustId);
            if (c != null) {
                applyCustomer(c);
            }
        }

        // Start with 1 blank item row
        addItemRow();
        recalculateTotals();
    }

    private void showCustomerPickerDialog() {
        final List<Customer> customers = db.getAllCustomers("");
        if (customers.isEmpty()) {
            Toast.makeText(this, R.string.no_customers_saved, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[customers.size()];
        for (int i = 0; i < customers.size(); i++) {
            Customer c = customers.get(i);
            labels[i] = c.getName() + (c.getAddress().length() > 0 ? " (" + c.getAddress() + ")" : "");
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.select_customer)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        applyCustomer(customers.get(which));
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void applyCustomer(Customer c) {
        selectedCustomerId = c.getId();
        etCustomerName.setText(c.getName());
        etCustomerPhone.setText(c.getPhone());
        etCustomerCity.setText(c.getAddress());
    }

    private void addItemRow() {
        final View row = LayoutInflater.from(this).inflate(R.layout.item_bill_row_input, containerItems, false);
        final EditText etName = row.findViewById(R.id.etItemName);
        final EditText etQty = row.findViewById(R.id.etItemQty);
        final Spinner spUnit = row.findViewById(R.id.spinnerItemUnit);
        final EditText etRate = row.findViewById(R.id.etItemRate);
        final TextView tvLineTotal = row.findViewById(R.id.tvItemLineTotal);
        ImageButton btnRemove = row.findViewById(R.id.btnRemoveItem);

        String[] units = LanguageManager.isHindi(this)
                ? new String[]{"किलो (Kg)", "नग (Pcs)", "बोरी (Bag)", "पेटी (Box)", "गड्डी (Bunch)", "दर्जन (Doz)"}
                : new String[]{"Kg", "Pcs", "Bag", "Box", "Bunch", "Dozen"};
        ArrayAdapter<String> unitAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, units);
        unitAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spUnit.setAdapter(unitAdapter);

        TextWatcher rowWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                double q = parseDoubleSafe(etQty.getText().toString());
                double r = parseDoubleSafe(etRate.getText().toString());
                tvLineTotal.setText("₹ " + formatMoney(q * r));
                recalculateTotals();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };
        etQty.addTextChangedListener(rowWatcher);
        etRate.addTextChangedListener(rowWatcher);

        btnRemove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (itemRowViews.size() <= 1) {
                    etName.setText("");
                    etQty.setText("");
                    etRate.setText("");
                    tvLineTotal.setText("₹ 0");
                } else {
                    containerItems.removeView(row);
                    itemRowViews.remove(row);
                }
                recalculateTotals();
            }
        });

        containerItems.addView(row);
        itemRowViews.add(row);
    }

    private void recalculateTotals() {
        double subTotal = 0.0;
        for (int i = 0; i < itemRowViews.size(); i++) {
            View row = itemRowViews.get(i);
            EditText etQty = row.findViewById(R.id.etItemQty);
            EditText etRate = row.findViewById(R.id.etItemRate);
            subTotal += parseDoubleSafe(etQty.getText().toString()) * parseDoubleSafe(etRate.getText().toString());
        }

        double extra = parseDoubleSafe(etExtraAmount.getText().toString());
        double grand = subTotal + extra;
        double received = parseDoubleSafe(etReceivedAmount.getText().toString());
        double balance = Math.max(0.0, grand - received);

        tvSubTotal.setText("₹ " + formatMoney(subTotal));
        tvGrandTotal.setText("₹ " + formatMoney(grand));
        tvBalanceDue.setText("₹ " + formatMoney(balance));

        boolean isHindi = LanguageManager.isHindi(this);
        tvAmountInWords.setText(NumberToWordsHelper.convertRupees(grand, isHindi));
    }

    private void saveAndProceed() {
        String custName = etCustomerName.getText().toString().trim();
        if (custName.length() == 0) {
            custName = LanguageManager.isHindi(this) ? "नकद ग्राहक" : "Walk-in Customer";
        }

        List<BillItem> validItems = new ArrayList<BillItem>();
        double subTotal = 0.0;
        for (int i = 0; i < itemRowViews.size(); i++) {
            View row = itemRowViews.get(i);
            EditText etName = row.findViewById(R.id.etItemName);
            EditText etQty = row.findViewById(R.id.etItemQty);
            Spinner spUnit = row.findViewById(R.id.spinnerItemUnit);
            EditText etRate = row.findViewById(R.id.etItemRate);

            String itemName = etName.getText().toString().trim();
            double qty = parseDoubleSafe(etQty.getText().toString());
            double rate = parseDoubleSafe(etRate.getText().toString());

            if (itemName.length() > 0 && qty > 0) {
                String unitRaw = spUnit.getSelectedItem() != null ? spUnit.getSelectedItem().toString() : "Kg";
                BillItem item = new BillItem(itemName, qty, unitRaw, rate);
                validItems.add(item);
                subTotal += item.getLineTotal();
            }
        }

        if (validItems.isEmpty()) {
            Toast.makeText(this, R.string.err_add_at_least_one_item, Toast.LENGTH_SHORT).show();
            return;
        }

        double extra = parseDoubleSafe(etExtraAmount.getText().toString());
        double grand = subTotal + extra;
        double received = parseDoubleSafe(etReceivedAmount.getText().toString());
        double balanceDue = Math.max(0.0, grand - received);

        Bill bill = new Bill();
        bill.setBillNumber(tvBillNumber.getText().toString().trim());
        bill.setCustomerId(selectedCustomerId);
        bill.setCustomerName(custName);
        bill.setCustomerPhone(etCustomerPhone.getText().toString().trim());
        bill.setCustomerCity(etCustomerCity.getText().toString().trim());
        bill.setBillDateMillis(billDateMillis);
        bill.setSubTotal(subTotal);
        bill.setExtraChargeLabel(etExtraLabel.getText().toString().trim());
        bill.setExtraChargeAmount(extra);
        bill.setGrandTotal(grand);
        bill.setReceivedAmount(received);
        bill.setBalanceDue(balanceDue);
        bill.setItems(validItems);

        long savedId = db.saveBill(bill);
        Intent previewIntent = new Intent(this, BillPreviewActivity.class);
        previewIntent.putExtra(BillPreviewActivity.EXTRA_BILL_ID, savedId);
        startActivity(previewIntent);
        finish();
    }

    private double parseDoubleSafe(String s) {
        if (s == null || s.trim().length() == 0) {
            return 0.0;
        }
        try {
            return Double.parseDouble(s.trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private String formatMoney(double val) {
        if (Math.abs(val - Math.round(val)) < 0.01) {
            return String.format(Locale.US, "%d", Math.round(val));
        }
        return String.format(Locale.US, "%.2f", val);
    }
}
