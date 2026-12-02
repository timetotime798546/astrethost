package com.smartshop.stockmanager.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.license.TrialActivationManager;
import com.smartshop.stockmanager.model.DashboardStats;
import com.smartshop.stockmanager.model.LedgerTransaction;
import com.smartshop.stockmanager.model.ModuleSetting;
import com.smartshop.stockmanager.util.BrandingManager;
import com.smartshop.stockmanager.util.FormatUtils;
import com.smartshop.stockmanager.util.LauncherAliasHelper;
import com.smartshop.stockmanager.util.LocaleHelper;

import java.util.List;

public class MainActivity extends BaseActivity {

    private ImageView ivShopLogo;
    private TextView tvShopTitle, tvShopSubtitle, tvTrialCountdown;
    private TextView tvPendingBalance, tvTotalSales, tvTotalPurchase, tvTotalUdhar, tvTotalJama;
    private TextView tvTotalCustomers, tvTotalProducts, tvLowStockCount;
    private LinearLayout layoutTrialBanner, layoutModuleShortcuts, layoutRecentTransactions, bottomNavContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        LauncherAliasHelper.ensureSingleAliasActive(this);

        ivShopLogo = findViewById(R.id.ivShopLogo);
        tvShopTitle = findViewById(R.id.tvShopTitle);
        tvShopSubtitle = findViewById(R.id.tvShopSubtitle);
        layoutTrialBanner = findViewById(R.id.layoutTrialBanner);
        tvTrialCountdown = findViewById(R.id.tvTrialCountdown);
        tvPendingBalance = findViewById(R.id.tvPendingBalance);
        tvTotalSales = findViewById(R.id.tvTotalSales);
        tvTotalPurchase = findViewById(R.id.tvTotalPurchase);
        tvTotalUdhar = findViewById(R.id.tvTotalUdhar);
        tvTotalJama = findViewById(R.id.tvTotalJama);
        tvTotalCustomers = findViewById(R.id.tvTotalCustomers);
        tvTotalProducts = findViewById(R.id.tvTotalProducts);
        tvLowStockCount = findViewById(R.id.tvLowStockCount);

        layoutModuleShortcuts = findViewById(R.id.layoutModuleShortcuts);
        layoutRecentTransactions = findViewById(R.id.layoutRecentTransactions);
        bottomNavContainer = findViewById(R.id.bottomNavContainer);

        Button btnBannerActivate = findViewById(R.id.btnBannerActivate);
        btnBannerActivate.setText(t("अनलॉक करें", "Activate"));
        btnBannerActivate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ActivationActivity.class));
            }
        });

        Button btnToggleLang = findViewById(R.id.btnToggleLang);
        btnToggleLang.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String nextLang = isHindi ? "en" : "hi";
                LocaleHelper.applyLocale(MainActivity.this, nextLang);
                repo.setLanguage(nextLang);
                recreate();
            }
        });

        Button btnHeaderSettings = findViewById(R.id.btnHeaderSettings);
        btnHeaderSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });

        findViewById(R.id.cardCustomersCount).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openModule(ModuleSetting.MOD_CUSTOMERS);
            }
        });
        findViewById(R.id.cardProductsCount).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openModule(ModuleSetting.MOD_PRODUCTS);
            }
        });
        findViewById(R.id.cardLowStock).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, ProductListActivity.class);
                i.putExtra("low_stock_only", true);
                startActivity(i);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            refreshDashboard();
        }
    }

    @Override
    protected void onTrialStateUpdated(boolean lifetimeActivated, long remainingMs) {
        if (layoutTrialBanner == null || tvTrialCountdown == null) {
            return;
        }
        if (lifetimeActivated) {
            layoutTrialBanner.setVisibility(View.GONE);
        } else {
            layoutTrialBanner.setVisibility(View.VISIBLE);
            String formatted = TrialActivationManager.formatCountdown(remainingMs);
            tvTrialCountdown.setText(t(
                    "15-मिनट मुफ़्त ट्रायल शेष: " + formatted,
                    "Free Trial Remaining: " + formatted));
        }
    }

    private void refreshDashboard() {
        reloadAppSettings();
        tvShopTitle.setText(BrandingManager.getAppName(this));
        tvShopSubtitle.setText(appSettings.shopName + " · " + appSettings.businessType);

        Bitmap customLogo = BrandingManager.loadLogoBitmap(this);
        if (customLogo != null) {
            ivShopLogo.setImageBitmap(customLogo);
        } else {
            ivShopLogo.setImageResource(R.drawable.ic_launcher_vector);
        }

        DashboardStats stats = repo.getDashboardStats();
        String sym = appSettings.currencySymbol;

        tvPendingBalance.setText(FormatUtils.formatCurrency(sym, stats.pendingBalance));
        tvPendingBalance.setTextColor(getResources().getColor(
                stats.pendingBalance > 0 ? R.color.udhar_red : R.color.jama_green));

        tvTotalSales.setText(FormatUtils.formatCurrency(sym, stats.totalSales));
        tvTotalPurchase.setText(FormatUtils.formatCurrency(sym, stats.totalPurchase));
        tvTotalUdhar.setText(FormatUtils.formatCurrency(sym, stats.totalUdhar));
        tvTotalJama.setText(FormatUtils.formatCurrency(sym, stats.totalJama));
        tvTotalCustomers.setText(String.valueOf(stats.totalCustomers));
        tvTotalProducts.setText(String.valueOf(stats.totalProducts));
        tvLowStockCount.setText(String.valueOf(stats.lowStockCount));

        renderEnabledModules();
        renderRecentTransactions();
        renderBottomNavigation();
    }

    private void renderEnabledModules() {
        layoutModuleShortcuts.removeAllViews();
        List<ModuleSetting> modules = repo.getEnabledModules();
        if (modules.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(t("कोई मॉड्यूल सक्रिय नहीं है। सेटिंग्स से चालू करें।", "No active modules. Enable in Settings."));
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            layoutModuleShortcuts.addView(empty);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        int gap = Math.round(8 * density);
        int pad = Math.round(12 * density);

        LinearLayout currentRow = null;
        for (int i = 0; i < modules.size(); i++) {
            final ModuleSetting mod = modules.get(i);
            if (i % 2 == 0) {
                currentRow = new LinearLayout(this);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rowLp.bottomMargin = gap;
                currentRow.setLayoutParams(rowLp);
                layoutModuleShortcuts.addView(currentRow);
            }

            LinearLayout card = new LinearLayout(this);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 2 == 0) cardLp.rightMargin = gap / 2;
            else cardLp.leftMargin = gap / 2;
            card.setLayoutParams(cardLp);

            TextView title = new TextView(this);
            title.setText(mod.getDisplayLabel(isHindi));
            title.setTextSize(14);
            title.setTypeface(null, Typeface.BOLD);
            title.setTextColor(getResources().getColor(R.color.text_primary));
            title.setSingleLine(true);

            TextView actionHint = new TextView(this);
            actionHint.setText(t("खोलें →", "Open →"));
            actionHint.setTextSize(11);
            actionHint.setTextColor(getResources().getColor(R.color.primary_teal));

            card.addView(title);
            card.addView(actionHint);
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openModule(mod.getModuleKey());
                }
            });
            currentRow.addView(card);
        }

        if (modules.size() % 2 == 1 && currentRow != null) {
            View spacer = new View(this);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
            currentRow.addView(spacer);
        }
    }

    private void renderRecentTransactions() {
        layoutRecentTransactions.removeAllViews();
        List<LedgerTransaction> recent = repo.getRecentTransactions(6);
        if (recent.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(t("अभी कोई लेन-देन नहीं हुआ है", "No transactions recorded yet"));
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            empty.setPadding(0, 12, 0, 12);
            layoutRecentTransactions.addView(empty);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(12 * density);
        int gap = Math.round(6 * density);

        for (int i = 0; i < recent.size(); i++) {
            final LedgerTransaction tx = recent.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setBackgroundResource(R.drawable.bg_card);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            row.setLayoutParams(lp);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView title = new TextView(this);
            String who = tx.getCustomerName().length() > 0 ? tx.getCustomerName() : tx.getProductName();
            if (who.length() == 0) who = tx.getNote();
            title.setText(tx.getType() + (who.length() > 0 ? " · " + who : ""));
            title.setTextSize(13);
            title.setTypeface(null, Typeface.BOLD);
            title.setTextColor(getResources().getColor(R.color.text_primary));

            TextView sub = new TextView(this);
            sub.setText(tx.getTxDate() + (tx.getNote().length() > 0 ? " · " + tx.getNote() : ""));
            sub.setTextSize(11);
            sub.setTextColor(getResources().getColor(R.color.text_secondary));

            left.addView(title);
            left.addView(sub);

            TextView amt = new TextView(this);
            amt.setText(FormatUtils.formatCurrency(appSettings.currencySymbol, tx.getAmount()));
            amt.setTextSize(14);
            amt.setTypeface(null, Typeface.BOLD);
            boolean isCredit = LedgerTransaction.TYPE_JAMA.equals(tx.getType())
                    || LedgerTransaction.TYPE_SALE.equals(tx.getType());
            amt.setTextColor(getResources().getColor(isCredit ? R.color.jama_green : R.color.udhar_red));

            row.addView(left);
            row.addView(amt);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openModule(ModuleSetting.MOD_UDHAR);
                }
            });
            layoutRecentTransactions.addView(row);
        }
    }

    private void renderBottomNavigation() {
        bottomNavContainer.removeAllViews();
        addNavTab(t("होम", "Home"), true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshDashboard();
            }
        });

        ModuleSetting custMod = repo.getModule(ModuleSetting.MOD_CUSTOMERS);
        if (custMod != null && custMod.isEnabled()) {
            addNavTab(custMod.getDisplayLabel(isHindi), false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openModule(ModuleSetting.MOD_CUSTOMERS);
                }
            });
        }

        ModuleSetting prodMod = repo.getModule(ModuleSetting.MOD_PRODUCTS);
        if (prodMod != null && prodMod.isEnabled()) {
            addNavTab(prodMod.getDisplayLabel(isHindi), false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openModule(ModuleSetting.MOD_PRODUCTS);
                }
            });
        }

        ModuleSetting udharMod = repo.getModule(ModuleSetting.MOD_UDHAR);
        ModuleSetting jamaMod = repo.getModule(ModuleSetting.MOD_JAMA);
        if ((udharMod != null && udharMod.isEnabled()) || (jamaMod != null && jamaMod.isEnabled())) {
            addNavTab(t("हिसाब", "Ledger"), false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, LedgerActivity.class));
                }
            });
        }

        addNavTab(t("सेटिंग्स", "Settings"), false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
    }

    private void addNavTab(String label, boolean active, View.OnClickListener listener) {
        TextView tab = new TextView(this);
        tab.setText(label);
        tab.setGravity(Gravity.CENTER);
        tab.setTextSize(12);
        tab.setSingleLine(true);
        tab.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        tab.setTextColor(getResources().getColor(active ? R.color.primary_teal : R.color.text_secondary));
        tab.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        tab.setOnClickListener(listener);
        bottomNavContainer.addView(tab);
    }

    private void openModule(String moduleKey) {
        if (ModuleSetting.MOD_CUSTOMERS.equals(moduleKey)) {
            startActivity(new Intent(this, CustomerListActivity.class));
        } else if (ModuleSetting.MOD_PRODUCTS.equals(moduleKey)) {
            startActivity(new Intent(this, ProductListActivity.class));
        } else if (ModuleSetting.MOD_SALES.equals(moduleKey)) {
            Intent i = new Intent(this, LedgerActivity.class);
            i.putExtra("type_filter", LedgerTransaction.TYPE_SALE);
            startActivity(i);
        } else if (ModuleSetting.MOD_PURCHASES.equals(moduleKey)) {
            Intent i = new Intent(this, LedgerActivity.class);
            i.putExtra("type_filter", LedgerTransaction.TYPE_PURCHASE);
            startActivity(i);
        } else if (ModuleSetting.MOD_UDHAR.equals(moduleKey)) {
            Intent i = new Intent(this, LedgerActivity.class);
            i.putExtra("type_filter", LedgerTransaction.TYPE_UDHAR);
            startActivity(i);
        } else if (ModuleSetting.MOD_JAMA.equals(moduleKey)) {
            Intent i = new Intent(this, LedgerActivity.class);
            i.putExtra("type_filter", LedgerTransaction.TYPE_JAMA);
            startActivity(i);
        } else if (ModuleSetting.MOD_STOCK_IN.equals(moduleKey) || ModuleSetting.MOD_STOCK_OUT.equals(moduleKey)) {
            Intent i = new Intent(this, StockManagementActivity.class);
            i.putExtra("default_mode", ModuleSetting.MOD_STOCK_OUT.equals(moduleKey) ? "STOCK_OUT" : "STOCK_IN");
            startActivity(i);
        } else if (ModuleSetting.MOD_EXPENSES.equals(moduleKey)) {
            startActivity(new Intent(this, ExpenseListActivity.class));
        } else if (ModuleSetting.MOD_REPORTS.equals(moduleKey)) {
            startActivity(new Intent(this, ReportsActivity.class));
        }
    }
}
