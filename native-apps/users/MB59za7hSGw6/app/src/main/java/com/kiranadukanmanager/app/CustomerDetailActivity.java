package com.kiranadukanmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CustomerDetailActivity extends Activity {

    private DataManager dataManager;
    private String customerId;
    private Customer currentCustomer;

    private TextView tvDetailCustName;
    private TextView tvDetailCustPhone;
    private TextView tvDetailUdharBalance;
    private ListView listViewKhataEntries;
    private EntryAdapter adapter;

    private final List<KhataEntry> entryList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_detail);

        dataManager = new DataManager(this);
        customerId = getIntent().getStringExtra("CUSTOMER_ID");

        tvDetailCustName = findViewById(R.id.tvDetailCustName);
        tvDetailCustPhone = findViewById(R.id.tvDetailCustPhone);
        tvDetailUdharBalance = findViewById(R.id.tvDetailUdharBalance);
        listViewKhataEntries = findViewById(R.id.listViewKhataEntries);
        Button btnSendReminder = findViewById(R.id.btnSendReminder);
        Button btnAddUdhar = findViewById(R.id.btnAddUdhar);
        Button btnAddJama = findViewById(R.id.btnAddJama);

        adapter = new EntryAdapter();
        listViewKhataEntries.setAdapter(adapter);

        btnSendReminder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendUdharReminder();
            }
        });

        btnAddUdhar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddEntryDialog("UDHAR");
            }
        });

        btnAddJama.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddEntryDialog("JAMA");
            }
        });

        loadCustomerData();
    }

    private void loadCustomerData() {
        if (customerId == null) return;
        currentCustomer = dataManager.getCustomerById(customerId);
        if (currentCustomer == null) return;

        tvDetailCustName.setText(currentCustomer.getName());
        tvDetailCustPhone.setText("📞 " + (currentCustomer.getPhone().isEmpty() ? "No Phone Recorded" : currentCustomer.getPhone()));
        tvDetailUdharBalance.setText(String.format(Locale.US, "₹ %.2f", currentCustomer.getTotalUdhar()));

        entryList.clear();
        entryList.addAll(dataManager.getKhataEntriesForCustomer(customerId));
        adapter.notifyDataSetChanged();
    }

    private void showAddEntryDialog(final String type) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_khata_entry, null);
        builder.setView(view);

        TextView tvTitle = view.findViewById(R.id.tvDlgKhataTitle);
        final EditText etAmount = view.findViewById(R.id.etKhataAmount);
        final EditText etNote = view.findViewById(R.id.etKhataNote);

        if ("UDHAR".equals(type)) {
            tvTitle.setText("🔴 Add Udhar (+)");
            tvTitle.setTextColor(0xFFC62828);
        } else {
            tvTitle.setText("🟢 Add Payment / Jama (-)");
            tvTitle.setTextColor(0xFF2E7D32);
        }

        builder.setPositiveButton("Save", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String amtStr = etAmount.getText().toString().trim();
                String note = etNote.getText().toString().trim();

                if (amtStr.isEmpty()) {
                    Toast.makeText(CustomerDetailActivity.this, "Enter valid amount!", Toast.LENGTH_SHORT).show();
                    return;
                }

                double amount = 0.0;
                try {
                    amount = Double.parseDouble(amtStr);
                } catch (Exception ignored) {}

                if (amount <= 0) {
                    Toast.makeText(CustomerDetailActivity.this, "Amount must be greater than 0", Toast.LENGTH_SHORT).show();
                    return;
                }

                String dateStr = new SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US).format(new Date());
                KhataEntry entry = new KhataEntry(
                        "khata_" + System.currentTimeMillis(),
                        currentCustomer.getId(),
                        currentCustomer.getName(),
                        amount,
                        type,
                        note.isEmpty() ? ("UDHAR".equals(type) ? "Manual Udhar Entry" : "Jama Payment Received") : note,
                        dateStr
                );

                dataManager.saveKhataEntry(entry);
                loadCustomerData();
                Toast.makeText(CustomerDetailActivity.this, "Transaction recorded!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void sendUdharReminder() {
        if (currentCustomer == null) return;
        if (currentCustomer.getTotalUdhar() <= 0) {
            Toast.makeText(this, "Customer has zero pending Udhar!", Toast.LENGTH_SHORT).show();
            return;
        }

        String msg = "Namaste " + currentCustomer.getName() + " ji,\nYour outstanding Udhar balance at our Kirana Store is ₹ " +
                String.format(Locale.US, "%.2f", currentCustomer.getTotalUdhar()) + ".\nPlease pay at your earliest convenience. Thank you!";

        try {
            Intent smsIntent = new Intent(Intent.ACTION_VIEW);
            smsIntent.setData(Uri.parse("smsto:" + currentCustomer.getPhone()));
            smsIntent.putExtra("sms_body", msg);
            startActivity(smsIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open messaging application", Toast.LENGTH_SHORT).show();
        }
    }

    private class EntryAdapter extends BaseAdapter {

        @Override
        public int getCount() { return entryList.size(); }

        @Override
        public KhataEntry getItem(int position) { return entryList.get(position); }

        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(CustomerDetailActivity.this).inflate(R.layout.item_khata_entry, parent, false);
            }

            KhataEntry entry = getItem(position);

            TextView tvNote = convertView.findViewById(R.id.tvEntryNote);
            TextView tvDate = convertView.findViewById(R.id.tvEntryDate);
            TextView tvAmount = convertView.findViewById(R.id.tvEntryAmount);

            tvNote.setText(entry.getNote());
            tvDate.setText(entry.getDate());

            if ("UDHAR".equals(entry.getType())) {
                tvAmount.setText(String.format(Locale.US, "+ ₹ %.2f", entry.getAmount()));
                tvAmount.setTextColor(0xFFC62828);
            } else {
                tvAmount.setText(String.format(Locale.US, "- ₹ %.2f", entry.getAmount()));
                tvAmount.setTextColor(0xFF2E7D32);
            }

            return convertView;
        }
    }
}