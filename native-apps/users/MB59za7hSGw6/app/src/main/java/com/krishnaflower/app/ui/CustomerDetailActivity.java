package com.krishnaflower.app.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.krishnaflower.app.R;
import com.krishnaflower.app.data.DatabaseHelper;
import com.krishnaflower.app.model.Bill;
import com.krishnaflower.app.model.Customer;
import com.krishnaflower.app.model.PaymentEntry;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CustomerDetailActivity extends BaseActivity {

    public static final String EXTRA_CUSTOMER_ID = "extra_customer_id";

    private DatabaseHelper db;
    private long customerId;
    private Customer customer;

    private TextView tvName;
    private TextView tvPhoneCity;
    private TextView tvBalance;
    private RecyclerView rvBills;
    private LinearLayout layoutPayments;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_detail);

        db = DatabaseHelper.getInstance(this);
        customerId = getIntent().getLongExtra(EXTRA_CUSTOMER_ID, 0L);

        tvName = findViewById(R.id.tvCustDetailName);
        tvPhoneCity = findViewById(R.id.tvCustDetailMeta);
        tvBalance = findViewById(R.id.tvCustDetailBalance);
        rvBills = findViewById(R.id.rvCustBills);
        layoutPayments = findViewById(R.id.layoutPaymentHistory);

        rvBills.setLayoutManager(new LinearLayoutManager(this));
        rvBills.setNestedScrollingEnabled(false);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnCreateBillForCustomer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(CustomerDetailActivity.this, NewBillActivity.class);
                i.putExtra("customer_id", customerId);
                startActivity(i);
            }
        });

        findViewById(R.id.btnRecordPayment).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPaymentDialog();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            loadDetails();
        }
    }

    private void loadDetails() {
        customer = db.getCustomerById(customerId);
        if (customer == null) {
            finish();
            return;
        }
        tvName.setText(customer.getName());
        String meta = customer.getPhone()
                + (customer.getPhone().length() > 0 && customer.getAddress().length() > 0 ? " · " : "")
                + customer.getAddress();
        tvPhoneCity.setText(meta.length() > 0 ? meta : "-");
        tvBalance.setText("₹ " + String.format(Locale.US, "%.0f", customer.getBalance()));

        List<Bill> bills = db.getBillsForCustomer(customerId);
        rvBills.setAdapter(new RecentBillsAdapter(bills, new RecentBillsAdapter.OnBillClickListener() {
            @Override
            public void onBillClick(Bill bill) {
                Intent i = new Intent(CustomerDetailActivity.this, BillPreviewActivity.class);
                i.putExtra(BillPreviewActivity.EXTRA_BILL_ID, bill.getId());
                startActivity(i);
            }
        }));

        layoutPayments.removeAllViews();
        List<PaymentEntry> payments = db.getCustomerPayments(customerId);
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH);
        for (int i = 0; i < payments.size(); i++) {
            PaymentEntry p = payments.get(i);
            TextView tv = new TextView(this);
            tv.setText("₹" + String.format(Locale.US, "%.0f", p.getAmount())
                    + " · " + sdf.format(new Date(p.getPaidAtMillis()))
                    + (p.getNote().length() > 0 ? " (" + p.getNote() + ")" : ""));
            tv.setTextSize(13f);
            tv.setTextColor(getResources().getColor(R.color.text_secondary));
            tv.setPadding(0, 8, 0, 8);
            layoutPayments.addView(tv);
        }
    }

    private void showPaymentDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_record_payment, null);
        final EditText etAmount = view.findViewById(R.id.etPayAmount);
        final EditText etNote = view.findViewById(R.id.etPayNote);

        new AlertDialog.Builder(this)
                .setTitle(R.string.record_payment)
                .setView(view)
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String amtStr = etAmount.getText().toString().trim();
                        if (amtStr.length() == 0) {
                            return;
                        }
                        try {
                            double amt = Double.parseDouble(amtStr);
                            if (amt > 0) {
                                db.recordCustomerPayment(customerId, amt, etNote.getText().toString().trim());
                                Toast.makeText(CustomerDetailActivity.this, R.string.payment_recorded, Toast.LENGTH_SHORT).show();
                                loadDetails();
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
