package com.kiranadukanmanager.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class MainActivity extends Activity {

    private TextView tvTodaySales;
    private TextView tvUdharTotal;
    private TextView tvLowStockCount;
    private TextView tvTotalCustomers;

    private DataManager dataManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dataManager = new DataManager(this);

        tvTodaySales = findViewById(R.id.tvTodaySales);
        tvUdharTotal = findViewById(R.id.tvUdharTotal);
        tvLowStockCount = findViewById(R.id.tvLowStockCount);
        tvTotalCustomers = findViewById(R.id.tvTotalCustomers);

        LinearLayout btnNavBilling = findViewById(R.id.btnNavBilling);
        LinearLayout btnNavKhata = findViewById(R.id.btnNavKhata);
        LinearLayout btnNavInventory = findViewById(R.id.btnNavInventory);
        LinearLayout btnNavHistory = findViewById(R.id.btnNavHistory);

        btnNavBilling.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, BillingActivity.class));
            }
        });

        btnNavKhata.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, CustomerKhataActivity.class));
            }
        });

        btnNavInventory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, InventoryActivity.class));
            }
        });

        btnNavHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HistoryActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardStats();
    }

    private void loadDashboardStats() {
        double todaySales = dataManager.getTodaySalesTotal();
        double udharPending = dataManager.getTotalUdharOutstanding();
        int lowStock = dataManager.getLowStockCount();
        int customerCount = dataManager.getCustomers().size();

        tvTodaySales.setText(String.format(Locale.US, "₹ %.2f", todaySales));
        tvUdharTotal.setText(String.format(Locale.US, "₹ %.2f", udharPending));
        tvLowStockCount.setText(lowStock + (lowStock == 1 ? " Item" : " Items"));
        tvTotalCustomers.setText(customerCount + (customerCount == 1 ? " Customer" : " Customers"));
    }
}