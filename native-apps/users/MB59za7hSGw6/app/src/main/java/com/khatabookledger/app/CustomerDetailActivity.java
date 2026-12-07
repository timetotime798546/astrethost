package com.khatabookledger.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CustomerDetailActivity extends Activity {

    private String customerId, customerName, customerPhone, customerAddress;

    private TextView tvNameHeader, tvPhoneHeader, tvAddressHeader, tvCustomerNetBalance, tvEmptyTransactions;
    private Button btnYouGave, btnYouGot, btnCallCustomer, btnDeleteCustomer;
    private ListView lvTransactions;

    private BackendApi backendApi;
    private List<Transaction> transactionList = new ArrayList<>();
    private TransactionAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_detail);

        backendApi = new BackendApi(this);

        Intent intent = getIntent();
        customerId = intent.getStringExtra("CUSTOMER_ID");
        customerName = intent.getStringExtra("CUSTOMER_NAME");
        customerPhone = intent.getStringExtra("CUSTOMER_PHONE");
        customerAddress = intent.getStringExtra("CUSTOMER_ADDRESS");

        tvNameHeader = findViewById(R.id.tvNameHeader);
        tvPhoneHeader = findViewById(R.id.tvPhoneHeader);
        tvAddressHeader = findViewById(R.id.tvAddressHeader);
        tvCustomerNetBalance = findViewById(R.id.tvCustomerNetBalance);
        tvEmptyTransactions = findViewById(R.id.tvEmptyTransactions);

        btnYouGave = findViewById(R.id.btnYouGave);
        btnYouGot = findViewById(R.id.btnYouGot);
        btnCallCustomer = findViewById(R.id.btnCallCustomer);
        btnDeleteCustomer = findViewById(R.id.btnDeleteCustomer);
        lvTransactions = findViewById(R.id.lvTransactions);

        tvNameHeader.setText(customerName);
        tvPhoneHeader.setText(customerPhone.isEmpty() ? "No Phone Number" : customerPhone);
        tvAddressHeader.setText(customerAddress.isEmpty() ? "" : customerAddress);

        adapter = new TransactionAdapter(this, transactionList);
        lvTransactions.setAdapter(adapter);

        btnYouGave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddTransactionDialog("gave");
            }
        });

        btnYouGot.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddTransactionDialog("got");
            }
        });

        btnCallCustomer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (customerPhone != null && !customerPhone.isEmpty()) {
                    Intent callIntent = new Intent(Intent.ACTION_DIAL);
                    callIntent.setData(Uri.parse("tel:" + customerPhone));
                    startActivity(callIntent);
                } else {
                    Toast.makeText(CustomerDetailActivity.this, "No phone number available", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnDeleteCustomer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDeleteCustomer();
            }
        });

        lvTransactions.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                Transaction tx = transactionList.get(position);
                confirmDeleteTransaction(tx.getId());
                return true;
            }
        });

        loadCustomerTransactions();
    }

    private void loadCustomerTransactions() {
        backendApi.getRecords("transactions", new BackendApi.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                transactionList.clear();
                try {
                    if (response.has("records")) {
                        JSONArray records = response.getJSONArray("records");
                        for (int i = 0; i < records.length(); i++) {
                            JSONObject rec = records.getJSONObject(i);
                            String id = rec.optString("id", "");
                            JSONObject data = rec.getJSONObject("data");
                            String custId = data.optString("customer_id", "");

                            if (customerId.equals(custId)) {
                                String type = data.optString("type", "gave");
                                double amount = data.optDouble("amount", 0.0);
                                String note = data.optString("note", "");
                                String date = data.optString("date", "");

                                transactionList.add(new Transaction(id, custId, type, amount, note, date));
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

                // Execute Native Java Calculation for this customer
                calculateCustomerBalance();
            }

            @Override
            public void onError(String errorMessage) {
                Toast.makeText(CustomerDetailActivity.this, "Error loading ledger: " + errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * MANDATORY OFFLINE CALCULATION:
     * Computes individual customer balance from fetched transaction log.
     */
    private void calculateCustomerBalance() {
        double totalGave = 0.0;
        double totalGot = 0.0;

        for (Transaction tx : transactionList) {
            if ("gave".equalsIgnoreCase(tx.getType())) {
                totalGave += tx.getAmount();
            } else if ("got".equalsIgnoreCase(tx.getType())) {
                totalGot += tx.getAmount();
            }
        }

        double net = totalGave - totalGot;
        if (net > 0) {
            tvCustomerNetBalance.setText(String.format(Locale.US, "You'll Get ₹%.2f", net));
            tvCustomerNetBalance.setTextColor(0xFF1B5E20); // Green
        } else if (net < 0) {
            tvCustomerNetBalance.setText(String.format(Locale.US, "You'll Give ₹%.2f", Math.abs(net)));
            tvCustomerNetBalance.setTextColor(0xFFB71C1C); // Red
        } else {
            tvCustomerNetBalance.setText("Settled (₹0.00)");
            tvCustomerNetBalance.setTextColor(0xFF757575);
        }

        adapter.notifyDataSetChanged();

        if (transactionList.isEmpty()) {
            tvEmptyTransactions.setVisibility(View.VISIBLE);
            lvTransactions.setVisibility(View.GONE);
        } else {
            tvEmptyTransactions.setVisibility(View.GONE);
            lvTransactions.setVisibility(View.VISIBLE);
        }
    }

    private void showAddTransactionDialog(final String type) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("gave".equalsIgnoreCase(type) ? "YOU GAVE (DEBIT)" : "YOU GOT (CREDIT)");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_transaction, null);
        final EditText etAmount = view.findViewById(R.id.etTxAmount);
        final EditText etNote = view.findViewById(R.id.etTxNote);

        builder.setView(view);

        builder.setPositiveButton("Save Entry", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String amountStr = etAmount.getText().toString().trim();
                String note = etNote.getText().toString().trim();

                if (amountStr.isEmpty()) {
                    Toast.makeText(CustomerDetailActivity.this, "Enter valid amount", Toast.LENGTH_SHORT).show();
                    return;
                }

                double amount = 0.0;
                try {
                    amount = Double.parseDouble(amountStr);
                } catch (Exception e) {
                    Toast.makeText(CustomerDetailActivity.this, "Invalid number format", Toast.LENGTH_SHORT).show();
                    return;
                }

                SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US);
                String currentDateStr = sdf.format(new Date());

                try {
                    JSONObject data = new JSONObject();
                    data.put("customer_id", customerId);
                    data.put("type", type);
                    data.put("amount", amount);
                    data.put("note", note);
                    data.put("date", currentDateStr);

                    backendApi.createRecord("transactions", data, new BackendApi.ApiCallback() {
                        @Override
                        public void onSuccess(JSONObject response) {
                            Toast.makeText(CustomerDetailActivity.this, "Entry saved!", Toast.LENGTH_SHORT).show();
                            loadCustomerTransactions();
                        }

                        @Override
                        public void onError(String errorMessage) {
                            Toast.makeText(CustomerDetailActivity.this, "Error: " + errorMessage, Toast.LENGTH_LONG).show();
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

    private void confirmDeleteTransaction(final String txId) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Entry")
                .setMessage("Are you sure you want to delete this transaction?")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        backendApi.deleteRecord(txId, new BackendApi.ApiCallback() {
                            @Override
                            public void onSuccess(JSONObject response) {
                                Toast.makeText(CustomerDetailActivity.this, "Transaction deleted", Toast.LENGTH_SHORT).show();
                                loadCustomerTransactions();
                            }

                            @Override
                            public void onError(String errorMessage) {
                                Toast.makeText(CustomerDetailActivity.this, "Failed to delete: " + errorMessage, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDeleteCustomer() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Customer")
                .setMessage("Delete " + customerName + " and remove from ledger?")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        backendApi.deleteRecord(customerId, new BackendApi.ApiCallback() {
                            @Override
                            public void onSuccess(JSONObject response) {
                                Toast.makeText(CustomerDetailActivity.this, "Customer deleted", Toast.LENGTH_SHORT).show();
                                finish();
                            }

                            @Override
                            public void onError(String errorMessage) {
                                Toast.makeText(CustomerDetailActivity.this, "Error deleting: " + errorMessage, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}