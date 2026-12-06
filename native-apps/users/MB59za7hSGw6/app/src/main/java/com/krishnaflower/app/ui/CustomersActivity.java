package com.krishnaflower.app.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.krishnaflower.app.R;
import com.krishnaflower.app.data.DatabaseHelper;
import com.krishnaflower.app.model.Customer;

import java.util.List;

public class CustomersActivity extends BaseActivity {

    private DatabaseHelper db;
    private EditText etSearch;
    private RecyclerView rvCustomers;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customers);

        db = DatabaseHelper.getInstance(this);
        etSearch = findViewById(R.id.etSearchCustomer);
        rvCustomers = findViewById(R.id.rvCustomers);
        tvEmpty = findViewById(R.id.tvEmptyCustomers);
        rvCustomers.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnAddCustomer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCustomerDialog(null);
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshList();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            refreshList();
        }
    }

    private void refreshList() {
        String query = etSearch.getText().toString();
        List<Customer> list = db.getAllCustomers(query);
        if (list.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvCustomers.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvCustomers.setVisibility(View.VISIBLE);
            rvCustomers.setAdapter(new CustomersAdapter(list, new CustomersAdapter.CustomerActionListener() {
                @Override
                public void onCustomerClick(Customer customer) {
                    Intent i = new Intent(CustomersActivity.this, CustomerDetailActivity.class);
                    i.putExtra(CustomerDetailActivity.EXTRA_CUSTOMER_ID, customer.getId());
                    startActivity(i);
                }

                @Override
                public void onEditCustomer(Customer customer) {
                    showCustomerDialog(customer);
                }

                @Override
                public void onDeleteCustomer(final Customer customer) {
                    new AlertDialog.Builder(CustomersActivity.this)
                            .setTitle(R.string.delete_customer_title)
                            .setMessage(customer.getName())
                            .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    db.deleteCustomer(customer.getId());
                                    refreshList();
                                }
                            })
                            .setNegativeButton(R.string.cancel, null)
                            .show();
                }
            }));
        }
    }

    private void showCustomerDialog(final Customer existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_customer, null);
        final EditText etName = view.findViewById(R.id.etDlgCustomerName);
        final EditText etPhone = view.findViewById(R.id.etDlgCustomerPhone);
        final EditText etAddress = view.findViewById(R.id.etDlgCustomerAddress);
        final EditText etBalance = view.findViewById(R.id.etDlgCustomerBalance);

        if (existing != null) {
            etName.setText(existing.getName());
            etPhone.setText(existing.getPhone());
            etAddress.setText(existing.getAddress());
            etBalance.setText(String.valueOf(existing.getBalance()));
        }

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? R.string.add_customer : R.string.edit_customer)
                .setView(view)
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String name = etName.getText().toString().trim();
                        if (name.length() == 0) {
                            Toast.makeText(CustomersActivity.this, R.string.err_customer_name_required, Toast.LENGTH_SHORT).show();
                            return;
                        }
                        Customer c = existing != null ? existing : new Customer();
                        c.setName(name);
                        c.setPhone(etPhone.getText().toString().trim());
                        c.setAddress(etAddress.getText().toString().trim());
                        try {
                            String balStr = etBalance.getText().toString().trim();
                            c.setBalance(balStr.length() > 0 ? Double.parseDouble(balStr) : 0.0);
                        } catch (NumberFormatException e) {
                            c.setBalance(0.0);
                        }
                        db.insertOrUpdateCustomer(c);
                        refreshList();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
