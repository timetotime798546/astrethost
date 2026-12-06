package com.krishnaflower.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.krishnaflower.app.R;
import com.krishnaflower.app.data.DatabaseHelper;
import com.krishnaflower.app.model.Bill;
import com.krishnaflower.app.model.ShopSettings;
import com.krishnaflower.app.util.LanguageManager;
import com.krishnaflower.app.util.TrialManager;

import java.util.List;
import java.util.Locale;

public class MainActivity extends BaseActivity {

    private DatabaseHelper db;
    private TextView tvLangToggle;
    private TextView tvShopSubtitle;
    private TextView tvTotalSales;
    private TextView tvPendingBalance;
    private TextView tvTotalCustomers;
    private TextView tvEmptyRecent;
    private RecyclerView rvRecentBills;

    private LinearLayout layoutTrialBanner;
    private TextView tvTrialBannerText;
    private TextView tvActivateNowLink;

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            updateTrialBanner();
            if (!TrialManager.isLifetimeActivated(MainActivity.this)) {
                timerHandler.postDelayed(this, 1000L);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = DatabaseHelper.getInstance(this);

        tvLangToggle = findViewById(R.id.tvLangToggle);
        tvShopSubtitle = findViewById(R.id.tvShopSubtitle);
        tvTotalSales = findViewById(R.id.tvTotalSales);
        tvPendingBalance = findViewById(R.id.tvPendingBalance);
        tvTotalCustomers = findViewById(R.id.tvTotalCustomers);
        tvEmptyRecent = findViewById(R.id.tvEmptyRecentBills);
        rvRecentBills = findViewById(R.id.rvRecentBills);
        layoutTrialBanner = findViewById(R.id.layoutTrialBanner);
        tvTrialBannerText = findViewById(R.id.tvTrialBannerText);
        tvActivateNowLink = findViewById(R.id.tvActivateNowLink);

        rvRecentBills.setLayoutManager(new LinearLayoutManager(this));
        rvRecentBills.setNestedScrollingEnabled(false);

        tvLangToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                LanguageManager.toggleLanguage(MainActivity.this);
                recreate();
            }
        });

        findViewById(R.id.btnQuickNewBill).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, NewBillActivity.class));
            }
        });

        findViewById(R.id.btnQuickCustomers).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, CustomersActivity.class));
            }
        });

        findViewById(R.id.btnQuickSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });

        tvActivateNowLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ActivationActivity.class));
            }
        });

        // Bottom Navigation clicks
        findViewById(R.id.navNewBill).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, NewBillActivity.class));
            }
        });
        findViewById(R.id.navCustomers).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, CustomersActivity.class));
            }
        });
        findViewById(R.id.navSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing()) return;

        tvLangToggle.setText(LanguageManager.isHindi(this) ? "हिं | EN" : "EN | हिं");
        loadDashboardData();
        updateTrialBanner();
        timerHandler.removeCallbacks(timerRunnable);
        if (!TrialManager.isLifetimeActivated(this)) {
            timerHandler.postDelayed(timerRunnable, 1000L);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        timerHandler.removeCallbacks(timerRunnable);
    }

    private void updateTrialBanner() {
        if (TrialManager.isLifetimeActivated(this)) {
            layoutTrialBanner.setVisibility(View.GONE);
            return;
        }
        long remaining = TrialManager.getRemainingTrialMs(this);
        if (remaining <= 0L) {
            timerHandler.removeCallbacks(timerRunnable);
            Intent intent = new Intent(this, ActivationActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }
        layoutTrialBanner.setVisibility(View.VISIBLE);
        String formatted = TrialManager.formatRemainingTime(remaining);
        tvTrialBannerText.setText(getString(R.string.trial_banner_prefix) + " " + formatted);
    }

    private void loadDashboardData() {
        ShopSettings shop = db.getShopSettings();
        String shopName = shop.getShopName().trim().length() > 0 ? shop.getShopName().trim() : "Krishna Flower";
        String city = shop.getCity().trim();
        tvShopSubtitle.setText(city.length() > 0 ? shopName + " · " + city : shopName);

        tvTotalSales.setText("₹ " + formatCurrency(db.getTotalSales()));
        tvPendingBalance.setText("₹ " + formatCurrency(db.getTotalPendingBalance()));
        tvTotalCustomers.setText(String.valueOf(db.getTotalCustomerCount()));

        List<Bill> recent = db.getRecentBills(10);
        if (recent.isEmpty()) {
            tvEmptyRecent.setVisibility(View.VISIBLE);
            rvRecentBills.setVisibility(View.GONE);
        } else {
            tvEmptyRecent.setVisibility(View.GONE);
            rvRecentBills.setVisibility(View.VISIBLE);
            rvRecentBills.setAdapter(new RecentBillsAdapter(recent, new RecentBillsAdapter.OnBillClickListener() {
                @Override
                public void onBillClick(Bill bill) {
                    Intent i = new Intent(MainActivity.this, BillPreviewActivity.class);
                    i.putExtra(BillPreviewActivity.EXTRA_BILL_ID, bill.getId());
                    startActivity(i);
                }
            }));
        }
    }

    private String formatCurrency(double value) {
        if (Math.abs(value - Math.round(value)) < 0.01) {
            return String.format(Locale.US, "%d", Math.round(value));
        }
        return String.format(Locale.US, "%.2f", value);
    }
}
