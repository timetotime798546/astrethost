package com.kiranadukanmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CustomerKhataActivity extends Activity {

    private DataManager dataManager;
    private ListView listViewCustomers;
    private EditText etSearchCustomer;
    private CustomerAdapter adapter;

    private List<Customer> fullCustomerList = new ArrayList<>();
    private final List<Customer> displayList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_khata);

        dataManager = new DataManager(this);
        listViewCustomers = findViewById(R.id.listViewCustomers);
        etSearchCustomer = findViewById(R.id.etSearchCustomer);
        Button btnAddCustomer = findViewById(R.id.btnAddCustomer);

        adapter = new CustomerAdapter();
        listViewCustomers.setAdapter(adapter);

        btnAddCustomer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddCustomerDialog();
            }
        });

        etSearchCustomer.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterCustomers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCustomers();
    }

    private void loadCustomers() {
        fullCustomerList = dataManager.getCustomers();
        filterCustomers(etSearchCustomer.getText().toString());
    }

    private void filterCustomers(String query) {
        displayList.clear();
        String q = query.toLowerCase().trim();
        for (int i = 0; i < fullCustomerList.size(); i++) {
            Customer c = fullCustomerList.get(i);
            if (c.getName().toLowerCase().contains(q) || c.getPhone().contains(q)) {
                displayList.add(c);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void showAddCustomerDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_customer, null);
        builder.setView(view);

        final EditText etName = view.findViewById(R.id.etCustDlgName);
        final EditText etPhone = view.findViewById(R.id.etCustDlgPhone);
        final EditText etBalance = view.findViewById(R.id.etCustDlgBalance);

        builder.setPositiveButton("Add Customer", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String name = etName.getText().toString().trim();
                String phone = etPhone.getText().toString().trim();
                String balStr = etBalance.getText().toString().trim();

                if (name.isEmpty()) {
                    Toast.makeText(CustomerKhataActivity.this, "Name is required!", Toast.LENGTH_SHORT).show();
                    return;
                }

                double initialBal = 0.0;
                if (!balStr.isEmpty()) {
                    try {
                        initialBal = Double.parseDouble(balStr);
                    } catch (Exception ignored) {}
                }

                String id = "cust_" + System.currentTimeMillis();
                Customer customer = new Customer(id, name, phone, initialBal);
                dataManager.addOrUpdateCustomer(customer);
                loadCustomers();
                Toast.makeText(CustomerKhataActivity.this, "Customer added!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private class CustomerAdapter extends BaseAdapter {

        @Override
        public int getCount() { return displayList.size(); }

        @Override
        public Customer getItem(int position) { return displayList.get(position); }

        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(CustomerKhataActivity.this).inflate(R.layout.item_customer, parent, false);
            }

            final Customer c = getItem(position);

            TextView tvName = convertView.findViewById(R.id.tvCustName);
            TextView tvPhone = convertView.findViewById(R.id.tvCustPhone);
            TextView tvBalance = convertView.findViewById(R.id.tvCustBalance);

            tvName.setText(c.getName());
            tvPhone.setText("📞 " + (c.getPhone().isEmpty() ? "No phone" : c.getPhone()));
            tvBalance.setText(String.format(Locale.US, "₹ %.2f", c.getTotalUdhar()));

            if (c.getTotalUdhar() > 0) {
                tvBalance.setTextColor(0xFFC62828);
            } else {
                tvBalance.setTextColor(0xFF2E7D32);
            }

            convertView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent intent = new Intent(CustomerKhataActivity.this, CustomerDetailActivity.class);
                    intent.putExtra("CUSTOMER_ID", c.getId());
                    startActivity(intent);
                }
            });

            return convertView;
        }
    }
}