package com.khatabookledger.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private TextView tvTotalGive, tvTotalGet, tvNetBalance;
    private EditText etSearchCustomer;
    private ListView lvCustomers;
    private Button btnAddCustomer, btnLogout;
    private TextView tvEmptyState;

    private BackendApi backendApi;
    private List<Customer> allCustomers = new ArrayList<>();
    private List<Customer> filteredCustomers = new ArrayList<>();
    private List<Transaction> allTransactions = new ArrayList<>();
    private CustomerAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        backendApi = new BackendApi(this);

        tvTotalGive = findViewById(R.id.tvTotalGive);
        tvTotalGet = findViewById(R.id.tvTotalGet);
        tvNetBalance = findViewById(R.id.tvNetBalance);
        etSearchCustomer = findViewById(R.id.etSearchCustomer);
        lvCustomers = findViewById(R.id.lvCustomers);
        btnAddCustomer = findViewById(R.id.btnAddCustomer);
        btnLogout = findViewById(R.id.btnLogout);
        tvEmptyState = findViewById(R.id.tvEmptyState);

        adapter = new CustomerAdapter(this, filteredCustomers);
        lvCustomers.setAdapter(adapter);

        btnAddCustomer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddCustomerDialog();
            }
        });

        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                backendApi.clearToken();
                Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                startActivity(intent);
                finish();
            }
        });

        lvCustomers.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Customer selected = filteredCustomers.get(position);
                Intent intent = new Intent(MainActivity.this, CustomerDetailActivity.class);
                intent.putExtra("CUSTOMER_ID", selected.getId());
                intent.putExtra("CUSTOMER_NAME", selected.getName());
                intent.putExtra("CUSTOMER_PHONE", selected.getPhone());
                intent.putExtra("CUSTOMER_ADDRESS", selected.getAddress());
                startActivity(intent);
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
        loadDataFromBackend();
    }

    private void loadDataFromBackend() {
        // Fetch customers first, then transactions
        backendApi.getRecords("customers", new BackendApi.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                allCustomers.clear();
                try {
                    if (response.has("records")) {
                        JSONArray records = response.getJSONArray("records");
                        for (int i = 0; i < records.length(); i++) {
                            JSONObject rec = records.getJSONObject(i);
                            String id = rec.optString("id", "");
                            JSONObject data = rec.getJSONObject("data");
                            String name = data.optString("name", "");
                            String phone = data.optString("phone", "");
                            String address = data.optString("address", "");

                            allCustomers.add(new Customer(id, name, phone, address));
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

                // Fetch transactions to aggregate totals locally
                loadTransactionsAndCalculate();
            }

            @Override
            public void onError(String errorMessage) {
                Toast.makeText(MainActivity.this, "Failed to load customers: " + errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadTransactionsAndCalculate() {
        backendApi.getRecords("transactions", new BackendApi.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                allTransactions.clear();
                try {
                    if (response.has("records")) {
                        JSONArray records = response.getJSONArray("records");
                        for (int i = 0; i < records.length(); i++) {
                            JSONObject rec = records.getJSONObject(i);
                            String id = rec.optString("id", "");
                            JSONObject data = rec.getJSONObject("data");
                            String custId = data.optString("customer_id", "");
                            String type = data.optString("type", "gave");
                            double amount = data.optDouble("amount", 0.0);
                            String note = data.optString("note", "");
                            String date = data.optString("date", "");

                            allTransactions.add(new Transaction(id, custId, type, amount, note, date));
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

                // Execute Native Java Local Calculation for balances
                calculateBalances();
            }

            @Override
            public void onError(String errorMessage) {
                calculateBalances(); // Calculate even if transaction fetch fails
            }
        });
    }

    /**
     * MANDATORY OFFLINE CALCULATION:
     * Aggregate total gave/got per customer and grand totals across all customers.
     */
    private void calculateBalances() {
        double grandTotalGive = 0.0;
        double grandTotalGet = 0.0;

        for (Customer customer : allCustomers) {
            double cGave = 0.0;
            double cGot = 0.0;

            for (Transaction tx : allTransactions) {
                if (tx.getCustomerId().equals(customer.getId())) {
                    if ("gave".equalsIgnoreCase(tx.getType())) {
                        cGave += tx.getAmount();
                    } else if ("got".equalsIgnoreCase(tx.getType())) {
                        cGot += tx.getAmount();
                    }
                }
            }

            customer.setTotalGave(cGave);
            customer.setTotalGot(cGot);

            double net = customer.getNetBalance();
            if (net > 0) {
                grandTotalGet += net;
            } else if (net < 0) {
                grandTotalGive += Math.abs(net);
            }
        }

        tvTotalGive.setText(String.format(Locale.US, "₹%.2f", grandTotalGive));
        tvTotalGet.setText(String.format(Locale.US, "₹%.2f", grandTotalGet));

        double netBalance = grandTotalGet - grandTotalGive;
        if (netBalance >= 0) {
            tvNetBalance.setText(String.format(Locale.US, "+₹%.2f", netBalance));
        } else {
            tvNetBalance.setText(String.format(Locale.US, "-₹%.2f", Math.abs(netBalance)));
        }

        filterCustomers(etSearchCustomer.getText().toString());
    }

    private void filterCustomers(String query) {
        filteredCustomers.clear();
        String q = query.trim().toLowerCase(Locale.US);

        for (Customer c : allCustomers) {
            if (q.isEmpty() || c.getName().toLowerCase(Locale.US).contains(q) || c.getPhone().contains(q)) {
                filteredCustomers.add(c);
            }
        }

        adapter.notifyDataSetChanged();

        if (filteredCustomers.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            lvCustomers.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            lvCustomers.setVisibility(View.VISIBLE);
        }
    }

    private void showAddCustomerDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add New Customer");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_customer, null);
        final EditText etName = view.findViewById(R.id.etCustName);
        final EditText etPhone = view.findViewById(R.id.etCustPhone);
        final EditText etAddress = view.findViewById(R.id.etCustAddress);

        builder.setView(view);

        builder.setPositiveButton("Save Customer", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String name = etName.getText().toString().trim();
                String phone = etPhone.getText().toString().trim();
                String address = etAddress.getText().toString().trim();

                if (name.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Customer name is required", Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    JSONObject data = new JSONObject();
                    data.put("name", name);
                    data.put("phone", phone);
                    data.put("address", address);

                    backendApi.createRecord("customers", data, new BackendApi.ApiCallback() {
                        @Override
                        public void onSuccess(JSONObject response) {
                            Toast.makeText(MainActivity.this, "Customer Added!", Toast.LENGTH_SHORT).show();
                            loadDataFromBackend();
                        }

                        @Override
                        public void onError(String errorMessage) {
                            Toast.makeText(MainActivity.this, "Failed: " + errorMessage, Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }
}