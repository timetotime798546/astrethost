package com.dukantawave.app.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.api.WorkerApiClient;
import com.dukantawave.app.license.TrialActivationManager;
import com.dukantawave.app.model.DashboardStats;
import com.dukantawave.app.model.LedgerTransaction;
import com.dukantawave.app.model.ModuleSetting;
import com.dukantawave.app.util.AuthSessionManager;
import com.dukantawave.app.util.BrandingManager;
import com.dukantawave.app.util.FormatUtils;
import com.dukantawave.app.util.LauncherAliasHelper;
import com.dukantawave.app.util.LocaleHelper;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends BaseActivity {

    private ImageView ivShopLogo;
    private TextView tvShopTitle, tvShopSubtitle, tvTrialCountdown, tvPendingSubtitle;
    private TextView tvLangEnPill, tvLangHiPill;
    private TextView tvMainRoleBadge, tvMainUserInfo;
    private TextView lblOverviewCustCount, tvOverviewCustCount, lblOverviewCashCount, tvOverviewCashCount;
    private TextView lblOverviewOnlineCount, tvOverviewOnlineCount, lblOverviewStaffCount, tvOverviewStaffCount;
    private TextView lblRecentTx;
    private Button btnMainLogout;
    private TextView tvPendingBalance, tvTotalSales, tvTotalPurchase, tvTotalUdhar, tvTotalJama;
    private TextView tvTotalCustomers, tvTotalProducts, tvLowStockCount;
    private LinearLayout layoutTrialBanner, layoutOverviewStaffLimit, layoutAdminFinanceSection;
    private LinearLayout layoutModuleShortcuts, layoutRecentTransactions, bottomNavContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        LauncherAliasHelper.ensureSingleAliasActive(this);

        ivShopLogo = findViewById(R.id.ivShopLogo);
        tvShopTitle = findViewById(R.id.tvShopTitle);
        tvShopSubtitle = findViewById(R.id.tvShopSubtitle);
        tvPendingSubtitle = findViewById(R.id.tvPendingSubtitle);
        tvLangEnPill = findViewById(R.id.tvLangEnPill);
        tvLangHiPill = findViewById(R.id.tvLangHiPill);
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

        tvMainRoleBadge = findViewById(R.id.tvMainRoleBadge);
        tvMainUserInfo = findViewById(R.id.tvMainUserInfo);
        btnMainLogout = findViewById(R.id.btnMainLogout);
        lblOverviewCustCount = findViewById(R.id.lblOverviewCustCount);
        tvOverviewCustCount = findViewById(R.id.tvOverviewCustCount);
        lblOverviewCashCount = findViewById(R.id.lblOverviewCashCount);
        tvOverviewCashCount = findViewById(R.id.tvOverviewCashCount);
        lblOverviewOnlineCount = findViewById(R.id.lblOverviewOnlineCount);
        tvOverviewOnlineCount = findViewById(R.id.tvOverviewOnlineCount);
        layoutOverviewStaffLimit = findViewById(R.id.layoutOverviewStaffLimit);
        lblOverviewStaffCount = findViewById(R.id.lblOverviewStaffCount);
        tvOverviewStaffCount = findViewById(R.id.tvOverviewStaffCount);
        layoutAdminFinanceSection = findViewById(R.id.layoutAdminFinanceSection);
        lblRecentTx = findViewById(R.id.lblRecentTx);

        layoutModuleShortcuts = findViewById(R.id.layoutModuleShortcuts);
        layoutRecentTransactions = findViewById(R.id.layoutRecentTransactions);
        bottomNavContainer = findViewById(R.id.bottomNavContainer);

        btnMainLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmLogout();
            }
        });

        Button btnBannerActivate = findViewById(R.id.btnBannerActivate);
        btnBannerActivate.setText(t("अनलॉक करें", "Activate"));
        btnBannerActivate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ActivationActivity.class));
            }
        });

        View btnToggleLang = findViewById(R.id.btnToggleLang);
        btnToggleLang.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String nextLang = isHindi ? "en" : "hi";
                LocaleHelper.applyLocale(MainActivity.this, nextLang);
                repo.setLanguage(nextLang);
                recreate();
            }
        });

        View btnHeaderSettings = findViewById(R.id.btnHeaderSettings);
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
        tvShopSubtitle.setText(appSettings.shopName + " - " + appSettings.businessType);
        tvPendingSubtitle.setText(t("ग्राहकों से कुल लेने योग्य राशि", "Net receivable balance"));
        updateLanguagePill();

        Bitmap customLogo = BrandingManager.loadLogoBitmap(this);
        if (customLogo != null) {
            ivShopLogo.setImageBitmap(customLogo);
        } else {
            ivShopLogo.setImageResource(R.drawable.ic_launcher_vector);
        }

        boolean staffMode = isStaffSession();
        if (staffMode) {
            tvMainRoleBadge.setText(t("स्टाफ (STAFF)", "STAFF"));
            tvMainRoleBadge.setBackgroundResource(R.drawable.bg_badge_blue);
            tvMainRoleBadge.setTextColor(getResources().getColor(R.color.slate_blue));
            lblOverviewCustCount.setText(t("मेरे ग्राहक", "My Customers"));
            layoutOverviewStaffLimit.setVisibility(View.GONE);
            layoutAdminFinanceSection.setVisibility(View.GONE);
            lblRecentTx.setVisibility(View.GONE);
            layoutRecentTransactions.setVisibility(View.GONE);
        } else {
            tvMainRoleBadge.setText(t("एडमिन (ADMIN)", "ADMIN"));
            tvMainRoleBadge.setBackgroundResource(R.drawable.bg_badge_mint);
            tvMainRoleBadge.setTextColor(getResources().getColor(R.color.primary_teal_dark));
            lblOverviewCustCount.setText(t("कुल ग्राहक", "Customers"));
            layoutOverviewStaffLimit.setVisibility(View.VISIBLE);
            lblOverviewStaffCount.setText(t("स्टाफ सीमा", "Staff Limit"));
            layoutAdminFinanceSection.setVisibility(View.VISIBLE);
            lblRecentTx.setVisibility(View.VISIBLE);
            layoutRecentTransactions.setVisibility(View.VISIBLE);
        }

        String userSummary = currentSession != null ? currentSession.getName() : "";
        if (currentSession != null && currentSession.getLoginId().length() > 0) {
            userSummary += " · " + currentSession.getLoginId();
        }
        tvMainUserInfo.setText(userSummary);
        btnMainLogout.setText(t("लॉगआउट", "Logout"));
        lblOverviewCashCount.setText(t("नकद (Cash)", "Cash"));
        lblOverviewOnlineCount.setText(t("ऑनलाइन (Online)", "Online"));

        updateLocalOverviewCounts();
        if (!staffMode) {
            updateAdminFinanceSummary();
        }

        renderEnabledModules();
        if (!staffMode) {
            renderRecentTransactions();
        }
        renderBottomNavigation();
        syncRemoteOverview();
    }

    private void updateAdminFinanceSummary() {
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
    }

    private void updateLocalOverviewCounts() {
        int[] counts = repo.getCustomerCashOnlineCounts(currentSession);
        tvOverviewCustCount.setText(String.valueOf(counts[0]));
        tvOverviewCashCount.setText(String.valueOf(counts[1]));
        tvOverviewOnlineCount.setText(String.valueOf(counts[2]));
        if (!isStaffSession()) {
            tvOverviewStaffCount.setText(repo.getStaffCount() + " / " + WorkerApiClient.MAX_STAFF_MEMBERS);
            tvTotalCustomers.setText(String.valueOf(counts[0]));
        }
    }

    private void syncRemoteOverview() {
        if (currentSession == null || !currentSession.isLoggedIn()) return;
        WorkerApiClient.fetchCustomers(currentSession, new WorkerApiClient.CustomerListCallback() {
            @Override
            public void onComplete(WorkerApiClient.CustomerListResponse response) {
                if (isFinishing() || !response.success) return;
                repo.upsertSyncedCustomers(response.customers, currentSession);
                updateLocalOverviewCounts();
                if (!isStaffSession()) {
                    updateAdminFinanceSummary();
                    renderRecentTransactions();
                }
            }
        });

        if (isAdminSession()) {
            WorkerApiClient.fetchStaff(new WorkerApiClient.StaffListCallback() {
                @Override
                public void onComplete(WorkerApiClient.StaffListResponse response) {
                    if (isFinishing() || !response.success) return;
                    repo.upsertSyncedStaff(response.staffList);
                    tvOverviewStaffCount.setText(response.totalMembers + " / " + response.maxMembers);
                }
            });
        }
    }

    private void confirmLogout() {
        confirmAction(
                t("लॉगआउट करें?", "Logout?"),
                t("क्या आप अपने खाते से लॉगआउट करना चाहते हैं?", "Are you sure you want to logout from your account?"),
                new Runnable() {
                    @Override
                    public void run() {
                        WorkerApiClient.logout(null);
                        AuthSessionManager.clearSession(MainActivity.this);
                        Intent i = new Intent(MainActivity.this, LoginActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                        finish();
                    }
                });
    }

    private void updateLanguagePill() {
        if (tvLangEnPill == null || tvLangHiPill == null) {
            return;
        }
        if (isHindi) {
            tvLangEnPill.setBackgroundColor(0x00000000);
            tvLangEnPill.setTextColor(getResources().getColor(R.color.header_subtitle));
            tvLangHiPill.setBackgroundResource(R.drawable.bg_logo_frame);
            tvLangHiPill.setTextColor(getResources().getColor(R.color.primary_teal_dark));
        } else {
            tvLangEnPill.setBackgroundResource(R.drawable.bg_logo_frame);
            tvLangEnPill.setTextColor(getResources().getColor(R.color.primary_teal_dark));
            tvLangHiPill.setBackgroundColor(0x00000000);
            tvLangHiPill.setTextColor(getResources().getColor(R.color.header_subtitle));
        }
    }

    private void renderEnabledModules() {
        layoutModuleShortcuts.removeAllViews();
        List<ModuleSetting> modules;
        if (isStaffSession()) {
            modules = new ArrayList<ModuleSetting>();
            ModuleSetting custMod = repo.getModule(ModuleSetting.MOD_CUSTOMERS);
            if (custMod == null) {
                custMod = new ModuleSetting(ModuleSetting.MOD_CUSTOMERS, "ग्राहक", "Customers", 1, true);
            }
            modules.add(custMod);
        } else {
            modules = repo.getEnabledModules();
        }
        if (modules.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(t("कोई मॉड्यूल सक्रिय नहीं है। सेटिंग्स से चालू करें।", "No active modules. Enable in Settings."));
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            layoutModuleShortcuts.addView(empty);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        int gap = Math.round(10 * density);
        int pad = Math.round(12 * density);
        int badgeSize = Math.round(38 * density);
        int iconSize = Math.round(19 * density);
        int chevronSize = Math.round(16 * density);
        int minHeight = Math.round(64 * density);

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
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setMinimumHeight(minHeight);
            card.setElevation(2 * density);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 2 == 0) cardLp.rightMargin = gap / 2;
            else cardLp.leftMargin = gap / 2;
            card.setLayoutParams(cardLp);

            FrameLayout badge = new FrameLayout(this);
            LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(badgeSize, badgeSize);
            badgeLp.rightMargin = Math.round(10 * density);
            badge.setLayoutParams(badgeLp);
            badge.setBackgroundResource(getModuleBadgeDrawable(mod.getModuleKey()));

            ImageView icon = new ImageView(this);
            FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(iconSize, iconSize);
            iconLp.gravity = Gravity.CENTER;
            icon.setLayoutParams(iconLp);
            icon.setImageResource(getModuleIconDrawable(mod.getModuleKey()));
            icon.setColorFilter(getResources().getColor(getModuleIconColor(mod.getModuleKey())), PorterDuff.Mode.SRC_IN);
            badge.addView(icon);

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView title = new TextView(this);
            title.setText(mod.getDisplayLabel(isHindi));
            title.setTextSize(13.5f);
            title.setTypeface(null, Typeface.BOLD);
            title.setTextColor(getResources().getColor(R.color.text_primary));
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);

            TextView actionHint = new TextView(this);
            actionHint.setText(t("खोलें", "Open"));
            actionHint.setTextSize(11);
            actionHint.setTextColor(getResources().getColor(R.color.text_secondary));

            textCol.addView(title);
            textCol.addView(actionHint);

            ImageView chevron = new ImageView(this);
            LinearLayout.LayoutParams chevLp = new LinearLayout.LayoutParams(chevronSize, chevronSize);
            chevLp.leftMargin = Math.round(4 * density);
            chevron.setLayoutParams(chevLp);
            chevron.setImageResource(R.drawable.ic_chevron_right);
            chevron.setColorFilter(getResources().getColor(R.color.text_muted), PorterDuff.Mode.SRC_IN);

            card.addView(badge);
            card.addView(textCol);
            card.addView(chevron);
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
            LinearLayout.LayoutParams spacerLp = new LinearLayout.LayoutParams(0, 1, 1f);
            spacerLp.leftMargin = gap / 2;
            spacer.setLayoutParams(spacerLp);
            currentRow.addView(spacer);
        }
    }

    private int getModuleIconDrawable(String key) {
        if (ModuleSetting.MOD_CUSTOMERS.equals(key)) return R.drawable.ic_users;
        if (ModuleSetting.MOD_STAFF.equals(key)) return R.drawable.ic_staff;
        if (ModuleSetting.MOD_PRODUCTS.equals(key)) return R.drawable.ic_package;
        if (ModuleSetting.MOD_SALES.equals(key)) return R.drawable.ic_trending_up;
        if (ModuleSetting.MOD_PURCHASES.equals(key)) return R.drawable.ic_shopping_bag;
        if (ModuleSetting.MOD_UDHAR.equals(key)) return R.drawable.ic_arrow_up_right;
        if (ModuleSetting.MOD_JAMA.equals(key)) return R.drawable.ic_arrow_down_left;
        if (ModuleSetting.MOD_STOCK_IN.equals(key)) return R.drawable.ic_stock_in;
        if (ModuleSetting.MOD_STOCK_OUT.equals(key)) return R.drawable.ic_stock_out;
        if (ModuleSetting.MOD_EXPENSES.equals(key)) return R.drawable.ic_expense_wallet;
        if (ModuleSetting.MOD_REPORTS.equals(key)) return R.drawable.ic_bar_chart;
        if (ModuleSetting.MOD_BILL.equals(key)) return R.drawable.ic_bill;
        if (ModuleSetting.MOD_SUPPLIER.equals(key)) return R.drawable.ic_supplier;
        return R.drawable.ic_ledger;
    }

    private int getModuleBadgeDrawable(String key) {
        if (ModuleSetting.MOD_CUSTOMERS.equals(key)) return R.drawable.bg_badge_mint;
        if (ModuleSetting.MOD_STAFF.equals(key)) return R.drawable.bg_badge_mint;
        if (ModuleSetting.MOD_PRODUCTS.equals(key)) return R.drawable.bg_badge_blue;
        if (ModuleSetting.MOD_SALES.equals(key)) return R.drawable.bg_badge_green;
        if (ModuleSetting.MOD_PURCHASES.equals(key)) return R.drawable.bg_badge_indigo;
        if (ModuleSetting.MOD_UDHAR.equals(key)) return R.drawable.bg_badge_red;
        if (ModuleSetting.MOD_JAMA.equals(key)) return R.drawable.bg_badge_green;
        if (ModuleSetting.MOD_STOCK_IN.equals(key)) return R.drawable.bg_badge_cyan;
        if (ModuleSetting.MOD_STOCK_OUT.equals(key)) return R.drawable.bg_badge_amber;
        if (ModuleSetting.MOD_EXPENSES.equals(key)) return R.drawable.bg_badge_rose;
        if (ModuleSetting.MOD_REPORTS.equals(key)) return R.drawable.bg_badge_purple;
        if (ModuleSetting.MOD_BILL.equals(key)) return R.drawable.bg_badge_blue;
        if (ModuleSetting.MOD_SUPPLIER.equals(key)) return R.drawable.bg_badge_indigo;
        return R.drawable.bg_badge_mint;
    }

    private int getModuleIconColor(String key) {
        if (ModuleSetting.MOD_CUSTOMERS.equals(key)) return R.color.primary_teal;
        if (ModuleSetting.MOD_STAFF.equals(key)) return R.color.primary_teal;
        if (ModuleSetting.MOD_PRODUCTS.equals(key)) return R.color.slate_blue;
        if (ModuleSetting.MOD_SALES.equals(key)) return R.color.jama_green;
        if (ModuleSetting.MOD_PURCHASES.equals(key)) return R.color.indigo_accent;
        if (ModuleSetting.MOD_UDHAR.equals(key)) return R.color.udhar_red;
        if (ModuleSetting.MOD_JAMA.equals(key)) return R.color.jama_green;
        if (ModuleSetting.MOD_STOCK_IN.equals(key)) return R.color.cyan_accent;
        if (ModuleSetting.MOD_STOCK_OUT.equals(key)) return R.color.accent_amber;
        if (ModuleSetting.MOD_EXPENSES.equals(key)) return R.color.rose_accent;
        if (ModuleSetting.MOD_REPORTS.equals(key)) return R.color.purple_accent;
        if (ModuleSetting.MOD_BILL.equals(key)) return R.color.slate_blue;
        if (ModuleSetting.MOD_SUPPLIER.equals(key)) return R.color.indigo_accent;
        return R.color.primary_teal;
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
        int gap = Math.round(8 * density);

        for (int i = 0; i < recent.size(); i++) {
            final LedgerTransaction tx = recent.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setBackgroundResource(R.drawable.bg_card);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setElevation(density);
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

            LinearLayout rightCol = new LinearLayout(this);
            rightCol.setOrientation(LinearLayout.VERTICAL);
            rightCol.setGravity(Gravity.END);

            TextView amt = new TextView(this);
            amt.setText(FormatUtils.formatCurrency(appSettings.currencySymbol, tx.getAmount()));
            amt.setFontFeatureSettings("tnum");
            amt.setTextSize(14);
            amt.setTypeface(null, Typeface.BOLD);
            boolean isCredit = LedgerTransaction.TYPE_JAMA.equals(tx.getType())
                    || LedgerTransaction.TYPE_SALE.equals(tx.getType());
            amt.setTextColor(getResources().getColor(isCredit ? R.color.jama_green : R.color.udhar_red));
            rightCol.addView(amt);

            String payMode = tx.getPaymentMode();
            if (payMode != null && payMode.length() > 0) {
                TextView modeBadge = new TextView(this);
                boolean isOnline = LedgerTransaction.MODE_ONLINE.equalsIgnoreCase(payMode);
                modeBadge.setText(isOnline ? t("ऑनलाइन", "Online") : t("नकद", "Cash"));
                modeBadge.setTextSize(10);
                modeBadge.setTypeface(null, Typeface.BOLD);
                modeBadge.setBackgroundResource(isOnline ? R.drawable.bg_badge_blue : R.drawable.bg_badge_green);
                modeBadge.setTextColor(getResources().getColor(isOnline ? R.color.slate_blue : R.color.jama_green));
                int hPad = Math.round(7 * density);
                int vPad = Math.round(2 * density);
                modeBadge.setPadding(hPad, vPad, hPad, vPad);
                LinearLayout.LayoutParams modeLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                modeLp.topMargin = Math.round(3 * density);
                modeBadge.setLayoutParams(modeLp);
                rightCol.addView(modeBadge);
            }

            row.addView(left);
            row.addView(rightCol);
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
        addNavTab(t("होम", "Home"), R.drawable.ic_home, true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshDashboard();
            }
        });

        ModuleSetting custMod = repo.getModule(ModuleSetting.MOD_CUSTOMERS);
        if (isStaffSession() || (custMod != null && custMod.isEnabled())) {
            String custLabel = custMod != null ? custMod.getDisplayLabel(isHindi) : t("ग्राहक", "Customers");
            addNavTab(custLabel, R.drawable.ic_users, false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openModule(ModuleSetting.MOD_CUSTOMERS);
                }
            });
        }

        if (!isStaffSession()) {
            ModuleSetting prodMod = repo.getModule(ModuleSetting.MOD_PRODUCTS);
            if (prodMod != null && prodMod.isEnabled()) {
                addNavTab(prodMod.getDisplayLabel(isHindi), R.drawable.ic_package, false, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openModule(ModuleSetting.MOD_PRODUCTS);
                    }
                });
            }

            ModuleSetting udharMod = repo.getModule(ModuleSetting.MOD_UDHAR);
            ModuleSetting jamaMod = repo.getModule(ModuleSetting.MOD_JAMA);
            if ((udharMod != null && udharMod.isEnabled()) || (jamaMod != null && jamaMod.isEnabled())) {
                addNavTab(t("हिसाब", "Ledger"), R.drawable.ic_ledger, false, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(MainActivity.this, LedgerActivity.class));
                    }
                });
            }
        }

        addNavTab(t("सेटिंग्स", "Settings"), R.drawable.ic_settings, false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
    }

    private void addNavTab(String label, int iconResId, boolean active, View.OnClickListener listener) {
        float density = getResources().getDisplayMetrics().density;
        int pillWidth = Math.round(48 * density);
        int pillHeight = Math.round(28 * density);
        int iconSize = Math.round(20 * density);

        LinearLayout tab = new LinearLayout(this);
        tab.setOrientation(LinearLayout.VERTICAL);
        tab.setGravity(Gravity.CENTER);
        tab.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        tab.setOnClickListener(listener);

        FrameLayout pill = new FrameLayout(this);
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(pillWidth, pillHeight);
        pill.setLayoutParams(pillLp);
        if (active) {
            pill.setBackgroundResource(R.drawable.bg_nav_active_pill);
        }

        ImageView iv = new ImageView(this);
        FrameLayout.LayoutParams ivLp = new FrameLayout.LayoutParams(iconSize, iconSize);
        ivLp.gravity = Gravity.CENTER;
        iv.setLayoutParams(ivLp);
        iv.setImageResource(iconResId);
        int tintColor = getResources().getColor(active ? R.color.primary_teal : R.color.nav_inactive);
        iv.setColorFilter(tintColor, PorterDuff.Mode.SRC_IN);
        pill.addView(iv);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(10.5f);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        tv.setTextColor(tintColor);
        LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tvLp.topMargin = Math.round(2 * density);
        tv.setLayoutParams(tvLp);

        tab.addView(pill);
        tab.addView(tv);
        bottomNavContainer.addView(tab);
    }

    private void openModule(String moduleKey) {
        if (isStaffSession() && !ModuleSetting.MOD_CUSTOMERS.equals(moduleKey)) {
            showToast(t("केवल एडमिन अनुमति है", "Admin access only"));
            return;
        }
        if (ModuleSetting.MOD_CUSTOMERS.equals(moduleKey)) {
            startActivity(new Intent(this, CustomerListActivity.class));
        } else if (ModuleSetting.MOD_STAFF.equals(moduleKey)) {
            startActivity(new Intent(this, StaffListActivity.class));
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
        } else if (ModuleSetting.MOD_BILL.equals(moduleKey)) {
            startActivity(new Intent(this, BillListActivity.class));
        } else if (ModuleSetting.MOD_SUPPLIER.equals(moduleKey)) {
            startActivity(new Intent(this, SupplierListActivity.class));
        }
    }
}
