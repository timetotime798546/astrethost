package com.smartshop.stockmanager.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.model.DashboardStats;
import com.smartshop.stockmanager.model.Product;
import com.smartshop.stockmanager.util.FormatUtils;
import com.smartshop.stockmanager.util.PrintExportHelper;

import java.util.ArrayList;
import java.util.List;

public class ReportsActivity extends BaseActivity {

    private LinearLayout layoutContent;
    private DashboardStats stats;
    private List<Product> allProducts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView tvTitle = findViewById(R.id.tvReportsTitle);
        tvTitle.setText(t("व्यापार रिपोर्ट्स", "Business Reports"));

        layoutContent = findViewById(R.id.layoutReportsContent);

        findViewById(R.id.btnPrintReport).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                printReport();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderReports();
    }

    private void renderReports() {
        layoutContent.removeAllViews();
        stats = repo.getDashboardStats();
        allProducts = repo.getAllProducts("", false, null);
        String sym = appSettings.currencySymbol;

        double stockValuePurchase = 0;
        double stockValueSelling = 0;
        for (int i = 0; i < allProducts.size(); i++) {
            Product p = allProducts.get(i);
            stockValuePurchase += p.getPurchasePrice() * p.getQuantity();
            stockValueSelling += p.getSellingPrice() * p.getQuantity();
        }

        addReportCard(t("वित्तीय सारांश", "Financial Summary"), new String[][]{
                {t("कुल बिक्री (Sales)", "Total Sales"), FormatUtils.formatCurrency(sym, stats.totalSales)},
                {t("कुल खरीद (Purchase)", "Total Purchase"), FormatUtils.formatCurrency(sym, stats.totalPurchase)},
                {t("कुल खर्च (Expenses)", "Total Expenses"), FormatUtils.formatCurrency(sym, stats.totalExpenses)},
                {t("कुल उधार (Udhar)", "Total Udhar"), FormatUtils.formatCurrency(sym, stats.totalUdhar)},
                {t("कुल जमा (Jama)", "Total Jama"), FormatUtils.formatCurrency(sym, stats.totalJama)},
                {t("बाकी राशि (उधार - जमा)", "Pending Balance (Udhar - Jama)"), FormatUtils.formatCurrency(sym, stats.pendingBalance)}
        });

        addReportCard(t("स्टॉक और इन्वेंटरी रिपोर्ट", "Inventory Valuation"), new String[][]{
                {t("कुल ग्राहक", "Total Customers"), String.valueOf(stats.totalCustomers)},
                {t("कुल सामान", "Total Products"), String.valueOf(stats.totalProducts)},
                {t("कम स्टॉक आइटम", "Low Stock Items"), String.valueOf(stats.lowStockCount)},
                {t("स्टॉक खरीद मूल्य", "Stock Value (Purchase)"), FormatUtils.formatCurrency(sym, stockValuePurchase)},
                {t("स्टॉक बिक्री मूल्य", "Stock Value (Selling)"), FormatUtils.formatCurrency(sym, stockValueSelling)}
        });
    }

    private void addReportCard(String title, String[][] rows) {
        LinearLayout card = new LinearLayout(this);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(30, 26, 30, 26);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = 24;

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(16);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(getResources().getColor(R.color.text_primary));
        tvTitle.setPadding(0, 0, 0, 14);
        card.addView(tvTitle);

        for (int i = 0; i < rows.length; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 10, 0, 10);

            TextView k = new TextView(this);
            k.setText(rows[i][0]);
            k.setTextSize(13);
            k.setTextColor(getResources().getColor(R.color.text_secondary));
            k.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView v = new TextView(this);
            v.setText(rows[i][1]);
            v.setTextSize(14);
            v.setTypeface(null, Typeface.BOLD);
            v.setTextColor(getResources().getColor(R.color.text_primary));

            row.addView(k);
            row.addView(v);
            card.addView(row);
        }
        layoutContent.addView(card, lp);
    }

    private void printReport() {
        if (stats == null) return;
        String sym = appSettings.currencySymbol;
        List<String> lines = new ArrayList<String>();
        lines.add(appSettings.shopName + " - Business Report");
        lines.add("----------------------------------------------------------------------");
        lines.add("Total Sales: " + FormatUtils.formatCurrency(sym, stats.totalSales));
        lines.add("Total Purchase: " + FormatUtils.formatCurrency(sym, stats.totalPurchase));
        lines.add("Total Expenses: " + FormatUtils.formatCurrency(sym, stats.totalExpenses));
        lines.add("Total Udhar: " + FormatUtils.formatCurrency(sym, stats.totalUdhar));
        lines.add("Total Jama: " + FormatUtils.formatCurrency(sym, stats.totalJama));
        lines.add("Pending Balance: " + FormatUtils.formatCurrency(sym, stats.pendingBalance));
        lines.add("Total Customers: " + stats.totalCustomers + " | Total Products: " + stats.totalProducts);
        lines.add("Low Stock Items: " + stats.lowStockCount);
        PrintExportHelper.printTextDocument(this, "Business_Report", appSettings.shopName + " - Report", lines);
    }
}
