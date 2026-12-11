package com.kiranadukanmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends Activity {

    private DataManager dataManager;
    private TextView tvHistoryTotalSum;
    private ListView listViewBills;
    private BillAdapter adapter;

    private final List<BillRecord> billList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        dataManager = new DataManager(this);
        tvHistoryTotalSum = findViewById(R.id.tvHistoryTotalSum);
        listViewBills = findViewById(R.id.listViewBills);

        adapter = new BillAdapter();
        listViewBills.setAdapter(adapter);

        loadBills();
    }

    private void loadBills() {
        billList.clear();
        billList.addAll(dataManager.getBills());

        double grandTotal = 0.0;
        for (int i = 0; i < billList.size(); i++) {
            grandTotal += billList.get(i).getNetAmount();
        }

        tvHistoryTotalSum.setText(String.format(Locale.US, "Total Recorded Sales: ₹ %.2f (%d Bills)", grandTotal, billList.size()));
        adapter.notifyDataSetChanged();
    }

    private class BillAdapter extends BaseAdapter {

        @Override
        public int getCount() { return billList.size(); }

        @Override
        public BillRecord getItem(int position) { return billList.get(position); }

        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(HistoryActivity.this).inflate(R.layout.item_bill, parent, false);
            }

            final BillRecord bill = getItem(position);

            TextView tvBillId = convertView.findViewById(R.id.tvBillId);
            TextView tvBillMode = convertView.findViewById(R.id.tvBillMode);
            TextView tvBillCustomer = convertView.findViewById(R.id.tvBillCustomer);
            TextView tvBillItems = convertView.findViewById(R.id.tvBillItems);
            TextView tvBillDate = convertView.findViewById(R.id.tvBillDate);
            TextView tvBillAmount = convertView.findViewById(R.id.tvBillAmount);

            tvBillId.setText("Receipt #" + bill.getId());
            tvBillCustomer.setText("Customer: " + bill.getCustomerName() + (bill.getCustomerPhone().isEmpty() ? "" : " (" + bill.getCustomerPhone() + ")"));
            tvBillItems.setText("Items: " + (bill.getItemsSummary().isEmpty() ? "General Sale" : bill.getItemsSummary()));
            tvBillDate.setText(bill.getDate());
            tvBillAmount.setText(String.format(Locale.US, "₹ %.2f", bill.getNetAmount()));

            if ("UDHAR".equalsIgnoreCase(bill.getPaymentMode())) {
                tvBillMode.setText("UDHAR");
                tvBillMode.setBackgroundResource(R.drawable.bg_badge_red);
                tvBillMode.setTextColor(0xFFC62828);
            } else {
                tvBillMode.setText("CASH");
                tvBillMode.setBackgroundResource(R.drawable.bg_badge_green);
                tvBillMode.setTextColor(0xFF2E7D32);
            }

            convertView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    new AlertDialog.Builder(HistoryActivity.this)
                            .setTitle("Receipt Details")
                            .setMessage("Bill ID: " + bill.getId() + "\nDate: " + bill.getDate() + "\nCustomer: " + bill.getCustomerName() + "\nPayment: " + bill.getPaymentMode() +
                                    "\n\nSubtotal: ₹ " + String.format(Locale.US, "%.2f", bill.getTotalAmount()) +
                                    "\nDiscount: ₹ " + String.format(Locale.US, "%.2f", bill.getDiscountAmount()) +
                                    "\nNet Total: ₹ " + String.format(Locale.US, "%.2f", bill.getNetAmount()) +
                                    "\n\nItems:\n" + bill.getItemsSummary())
                            .setPositiveButton("Close", null)
                            .show();
                }
            });

            return convertView;
        }
    }
}