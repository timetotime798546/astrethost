package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.db.ShopRepository;
import com.dukantawave.app.engine.DynamicListGenerator;
import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.LedgerTransaction;
import com.dukantawave.app.model.ModuleSetting;
import com.dukantawave.app.model.SalesSummary;
import com.dukantawave.app.util.FormatUtils;
import com.dukantawave.app.util.PrintExportHelper;
import com.dukantawave.app.util.WhatsAppHelper;

import java.util.ArrayList;
import java.util.List;

public class LedgerActivity extends BaseActivity {

    private static final String SALES_RANGE_TODAY = "TODAY";
    private static final String SALES_RANGE_YESTERDAY = "YESTERDAY";
    private static final String SALES_RANGE_MONTH = "MONTH";

    private ListView listView;
    private TextView tvScreenTitle, tvEmptyState;
    private EditText etSearch;
    private LinearLayout layoutFilters;

    // Sales Summary UI
    private LinearLayout layoutSalesSummaryContainer;
    private Button btnSalesToday, btnSalesYesterday, btnSalesMonth;
    private TextView tvSalesSumTotal, tvSalesSumBuyCost, tvSalesSumProfit, tvSalesSumItemsSold;
    private TextView tvSalesLegacyNote, tvSalesHistoryHeader;

    private String currentTypeFilter = "ALL";
    private String currentSalesRange = SALES_RANGE_TODAY;
    private SalesSummary currentSalesSummary = new SalesSummary();
    private List<LedgerTransaction> transactions = new ArrayList<LedgerTransaction>();
    private TxAdapter adapter;

    private static final String[] FILTER_TYPES = new String[]{
            "ALL",
            LedgerTransaction.TYPE_UDHAR,
            LedgerTransaction.TYPE_JAMA,
            LedgerTransaction.TYPE_SALE,
            LedgerTransaction.TYPE_PURCHASE,
            LedgerTransaction.TYPE_CASH_RECEIVED,
            LedgerTransaction.TYPE_CASH_PAYMENT,
            LedgerTransaction.TYPE_EXPENSE
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_generic);

        String passed = getIntent().getStringExtra("type_filter");
        if (passed != null && passed.length() > 0) {
            currentTypeFilter = passed;
        }

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        tvScreenTitle = findViewById(R.id.tvScreenTitle);

        Button btnPrint = findViewById(R.id.btnActionSecondary);
        btnPrint.setVisibility(View.VISIBLE);
        btnPrint.setText("PDF");
        btnPrint.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                printLedger();
            }
        });

        Button btnAdd = findViewById(R.id.btnAddNew);
        btnAdd.setText(t("+ नई प्रविष्टि", "+ Add"));
        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(LedgerActivity.this, DynamicRecordFormActivity.class);
                String mod = "ALL".equals(currentTypeFilter) ? ModuleSetting.MOD_UDHAR
                        : ShopRepository.mapTxTypeToModuleKey(currentTypeFilter);
                i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, mod);
                if (!"ALL".equals(currentTypeFilter)) {
                    i.putExtra("tx_type", currentTypeFilter);
                }
                startActivity(i);
            }
        });

        etSearch = findViewById(R.id.etSearch);
        etSearch.setHint(t("ग्राहक, सामान या नोट खोजें...", "Search customer, product or note..."));
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadData();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        initSalesSummaryViews();

        layoutFilters = findViewById(R.id.layoutDynamicFilters);
        renderTypeFilterButtons();

        listView = findViewById(R.id.listView);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        adapter = new TxAdapter();
        listView.setAdapter(adapter);

        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showTransactionOptions(transactions.get(position));
            }
        });
    }

    private void initSalesSummaryViews() {
        layoutSalesSummaryContainer = findViewById(R.id.layoutSalesSummaryContainer);
        btnSalesToday = findViewById(R.id.btnSalesToday);
        btnSalesYesterday = findViewById(R.id.btnSalesYesterday);
        btnSalesMonth = findViewById(R.id.btnSalesMonth);

        TextView tvLblTotalSales = findViewById(R.id.tvLblTotalSales);
        TextView tvLblTotalBuyCost = findViewById(R.id.tvLblTotalBuyCost);
        TextView tvLblTotalProfit = findViewById(R.id.tvLblTotalProfit);
        TextView tvLblItemsSold = findViewById(R.id.tvLblItemsSold);

        btnSalesToday.setText(t("आज (Today)", "Today"));
        btnSalesYesterday.setText(t("कल (Yesterday)", "Yesterday"));
        btnSalesMonth.setText(t("इस महीने", "This Month"));

        tvLblTotalSales.setText(t("कुल बिक्री (Total Sales)", "Total Sales"));
        tvLblTotalBuyCost.setText(t("कुल खरीद लागत (Buy Cost)", "Total Buy Cost"));
        tvLblTotalProfit.setText(t("कुल लाभ (Total Profit)", "Total Profit"));
        tvLblItemsSold.setText(t("बिके आइटम (Items Sold)", "Items Sold"));

        tvSalesSumTotal = findViewById(R.id.tvSalesSumTotal);
        tvSalesSumBuyCost = findViewById(R.id.tvSalesSumBuyCost);
        tvSalesSumProfit = findViewById(R.id.tvSalesSumProfit);
        tvSalesSumItemsSold = findViewById(R.id.tvSalesSumItemsSold);
        tvSalesLegacyNote = findViewById(R.id.tvSalesLegacyNote);
        tvSalesHistoryHeader = findViewById(R.id.tvSalesHistoryHeader);

        btnSalesToday.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentSalesRange = SALES_RANGE_TODAY;
                updateSalesRangeButtonStyles();
                loadData();
            }
        });
        btnSalesYesterday.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentSalesRange = SALES_RANGE_YESTERDAY;
                updateSalesRangeButtonStyles();
                loadData();
            }
        });
        btnSalesMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentSalesRange = SALES_RANGE_MONTH;
                updateSalesRangeButtonStyles();
                loadData();
            }
        });

        updateSalesRangeButtonStyles();
    }

    private void updateSalesRangeButtonStyles() {
        styleRangeButton(btnSalesToday, SALES_RANGE_TODAY.equals(currentSalesRange));
        styleRangeButton(btnSalesYesterday, SALES_RANGE_YESTERDAY.equals(currentSalesRange));
        styleRangeButton(btnSalesMonth, SALES_RANGE_MONTH.equals(currentSalesRange));
    }

    private void styleRangeButton(Button btn, boolean active) {
        btn.setBackgroundResource(active ? R.drawable.bg_primary_btn : R.drawable.bg_outline_btn);
        btn.setTextColor(getResources().getColor(active ? R.color.white : R.color.primary_teal));
    }

    private String getSalesDateFrom() {
        if (SALES_RANGE_YESTERDAY.equals(currentSalesRange)) {
            return ShopRepository.yesterdayIso();
        }
        if (SALES_RANGE_MONTH.equals(currentSalesRange)) {
            return ShopRepository.monthStartIso();
        }
        return ShopRepository.todayIso();
    }

    private String getSalesDateTo() {
        if (SALES_RANGE_YESTERDAY.equals(currentSalesRange)) {
            return ShopRepository.yesterdayIso();
        }
        if (SALES_RANGE_MONTH.equals(currentSalesRange)) {
            return ShopRepository.monthEndIso();
        }
        return ShopRepository.todayIso();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void renderTypeFilterButtons() {
        layoutFilters.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int gap = Math.round(6 * density);

        for (int i = 0; i < FILTER_TYPES.length; i++) {
            final String type = FILTER_TYPES[i];
            Button btn = new Button(this);
            boolean active = type.equals(currentTypeFilter);
            btn.setBackgroundResource(active ? R.drawable.bg_primary_btn : R.drawable.bg_outline_btn);
            btn.setTextColor(getResources().getColor(active ? R.color.white : R.color.primary_teal));
            btn.setText(type);
            btn.setTextSize(11);
            btn.setStateListAnimator(null);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, Math.round(34 * density));
            lp.rightMargin = gap;
            btn.setLayoutParams(lp);
            btn.setPadding(Math.round(10 * density), 0, Math.round(10 * density), 0);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentTypeFilter = type;
                    renderTypeFilterButtons();
                    loadData();
                }
            });
            layoutFilters.addView(btn);
        }
    }

    private void loadData() {
        boolean isSalesMode = LedgerTransaction.TYPE_SALE.equals(currentTypeFilter);
        tvScreenTitle.setText(isSalesMode
                ? t("बिक्री और लाभ (Sales)", "Sales & Profit")
                : t("हिसाब-किताब / लेज़र", "Hisab-Kitab Ledger"));

        if (isSalesMode) {
            layoutSalesSummaryContainer.setVisibility(View.VISIBLE);
            String dateFrom = getSalesDateFrom();
            String dateTo = getSalesDateTo();
            currentSalesSummary = repo.getSalesSummary(dateFrom, dateTo);
            String sym = appSettings.currencySymbol;

            tvSalesSumTotal.setText(FormatUtils.formatCurrency(sym, currentSalesSummary.totalSales));
            tvSalesSumBuyCost.setText(FormatUtils.formatCurrency(sym, currentSalesSummary.totalBuyCost));
            String profitPrefix = currentSalesSummary.totalProfit > 0 ? "+" : "";
            tvSalesSumProfit.setText(profitPrefix + FormatUtils.formatCurrency(sym, currentSalesSummary.totalProfit));
            tvSalesSumProfit.setTextColor(getResources().getColor(
                    currentSalesSummary.totalProfit < -0.0001 ? R.color.udhar_red : R.color.jama_green));
            tvSalesSumItemsSold.setText(FormatUtils.formatQty(currentSalesSummary.itemsSold));

            if (currentSalesSummary.missingCostCount > 0) {
                tvSalesLegacyNote.setVisibility(View.VISIBLE);
                tvSalesLegacyNote.setText(t(
                        "नोट: " + currentSalesSummary.missingCostCount + " पुरानी बिक्री में खरीद लागत उपलब्ध नहीं है।",
                        "Note: " + currentSalesSummary.missingCostCount + " older sale(s) do not have saved buy cost."));
            } else {
                tvSalesLegacyNote.setVisibility(View.GONE);
            }

            transactions = repo.getTransactions(LedgerTransaction.TYPE_SALE, dateFrom, dateTo, etSearch.getText().toString());
            tvSalesHistoryHeader.setText(t("बिक्री इतिहास (Sales History)", "Sales History")
                    + " (" + transactions.size() + ")");
        } else {
            layoutSalesSummaryContainer.setVisibility(View.GONE);
            transactions = repo.getTransactions(currentTypeFilter, "", "", etSearch.getText().toString());
        }

        adapter.notifyDataSetChanged();
        tvEmptyState.setVisibility(transactions.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showTransactionOptions(final LedgerTransaction tx) {
        String title = LedgerTransaction.TYPE_SALE.equals(tx.getType()) && tx.getEffectiveProductName().length() > 0
                ? tx.getEffectiveProductName() + " · " + FormatUtils.formatCurrency(appSettings.currencySymbol, tx.getAmount())
                : tx.getType() + " · " + FormatUtils.formatCurrency(appSettings.currencySymbol, tx.getAmount());
        String[] opts = new String[]{
                t("संपादित करें (Edit)", "Edit"),
                t("WhatsApp रसीद भेजें", "Share Receipt on WhatsApp"),
                t("हटाएं (Delete)", "Delete")
        };
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(opts, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            Intent i = new Intent(LedgerActivity.this, DynamicRecordFormActivity.class);
                            i.putExtra(DynamicRecordFormActivity.EXTRA_MODULE, ShopRepository.mapTxTypeToModuleKey(tx.getType()));
                            i.putExtra(DynamicRecordFormActivity.EXTRA_RECORD_ID, tx.getId());
                            i.putExtra("tx_type", tx.getType());
                            startActivity(i);
                        } else if (which == 1) {
                            String msg = WhatsAppHelper.buildTransactionReceiptMessage(appSettings, tx, isHindi);
                            WhatsAppHelper.shareToWhatsApp(LedgerActivity.this, "", msg);
                        } else {
                            confirmAction(t("प्रविष्टि हटाएं", "Delete Transaction"),
                                    t("क्या आप यह लेन-देन हटाना चाहते हैं?", "Delete this transaction?"),
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            repo.deleteTransaction(tx.getId());
                                            loadData();
                                        }
                                    });
                        }
                    }
                }).show();
    }

    private void printLedger() {
        List<String> lines = new ArrayList<String>();
        String sym = appSettings.currencySymbol;
        boolean isSalesMode = LedgerTransaction.TYPE_SALE.equals(currentTypeFilter);
        if (isSalesMode) {
            lines.add(appSettings.shopName + " | Sales Report (" + currentSalesRange + ")");
            lines.add("Total Sales: " + FormatUtils.formatCurrency(sym, currentSalesSummary.totalSales)
                    + " | Buy Cost: " + FormatUtils.formatCurrency(sym, currentSalesSummary.totalBuyCost));
            lines.add("Total Profit: " + FormatUtils.formatCurrency(sym, currentSalesSummary.totalProfit)
                    + " | Items Sold: " + FormatUtils.formatQty(currentSalesSummary.itemsSold));
            lines.add("----------------------------------------------------------------------");
            for (int i = 0; i < transactions.size(); i++) {
                LedgerTransaction tx = transactions.get(i);
                String prod = tx.getEffectiveProductName().length() > 0 ? tx.getEffectiveProductName() : "Sale";
                String mode = tx.getPaymentMode().length() > 0 ? " | " + tx.getPaymentMode() : "";
                String cust = tx.getCustomerName().length() > 0 ? " | " + tx.getCustomerName() : "";
                String costPart = tx.isHasCostSnapshot()
                        ? " | Buy: " + FormatUtils.formatCurrency(sym, tx.getBuyPrice())
                        + " | Sell: " + FormatUtils.formatCurrency(sym, tx.getSellingPrice())
                        + " | Profit: " + FormatUtils.formatCurrency(sym, tx.getProfit())
                        : " | Cost N/A";
                lines.add(tx.getTxDate() + " | " + prod
                        + " | Qty: " + FormatUtils.formatQty(tx.getQuantity())
                        + " | Total: " + FormatUtils.formatCurrency(sym, tx.getAmount())
                        + costPart + mode + cust);
            }
            PrintExportHelper.printTextDocument(this, "Sales_" + currentSalesRange,
                    appSettings.shopName + " - Sales", lines);
            return;
        }

        lines.add(appSettings.shopName + " | Filter: " + currentTypeFilter);
        lines.add("----------------------------------------------------------------------");
        for (int i = 0; i < transactions.size(); i++) {
            LedgerTransaction tx = transactions.get(i);
            String modePart = tx.getPaymentMode().length() > 0 ? " | " + tx.getPaymentMode() : "";
            lines.add(tx.getTxDate() + " | " + tx.getType()
                    + (tx.getCustomerName().length() > 0 ? " | " + tx.getCustomerName() : "")
                    + " | " + FormatUtils.formatCurrency(sym, tx.getAmount())
                    + modePart
                    + (tx.getNote().length() > 0 ? " | " + tx.getNote() : ""));
        }
        PrintExportHelper.printTextDocument(this, "Ledger_" + currentTypeFilter,
                appSettings.shopName + " - Ledger", lines);
    }

    private class TxAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return transactions.size();
        }
        @Override
        public Object getItem(int position) {
            return transactions.get(position);
        }
        @Override
        public long getItemId(int position) {
            return transactions.get(position).getId();
        }
        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(LedgerActivity.this)
                        .inflate(R.layout.item_transaction_row, parent, false);
            }
            LedgerTransaction tx = transactions.get(position);
            TextView tvTitle = convertView.findViewById(R.id.tvTxTitle);
            TextView tvMeta = convertView.findViewById(R.id.tvTxMeta);
            TextView tvDyn = convertView.findViewById(R.id.tvTxDynamic);
            TextView tvAmt = convertView.findViewById(R.id.tvTxAmount);
            TextView tvModeBadge = convertView.findViewById(R.id.tvTxPayModeBadge);
            TextView tvRunning = convertView.findViewById(R.id.tvTxRunning);

            String sym = appSettings.currencySymbol;
            String payMode = tx.getPaymentMode();
            if (payMode.length() > 0) {
                boolean isJama = LedgerTransaction.TYPE_JAMA.equals(tx.getType())
                        || LedgerTransaction.TYPE_CASH_RECEIVED.equals(tx.getType());
                boolean isOnline = LedgerTransaction.MODE_ONLINE.equalsIgnoreCase(payMode)
                        || "UPI".equalsIgnoreCase(payMode)
                        || "Bank Transfer".equalsIgnoreCase(payMode);
                tvModeBadge.setVisibility(View.VISIBLE);
                if (LedgerTransaction.MODE_CASH.equalsIgnoreCase(payMode)) {
                    tvModeBadge.setText(isJama
                            ? t("नकद मिला (Cash)", "Got Cash")
                            : t("नकद (Cash)", "Cash"));
                    tvModeBadge.setBackgroundResource(R.drawable.bg_badge_green);
                    tvModeBadge.setTextColor(getResources().getColor(R.color.jama_green));
                } else if (isOnline) {
                    tvModeBadge.setText(LedgerTransaction.MODE_ONLINE.equalsIgnoreCase(payMode)
                            ? (isJama ? t("ऑनलाइन मिला (Online)", "Got Online") : t("ऑनलाइन (Online)", "Online"))
                            : payMode);
                    tvModeBadge.setBackgroundResource(R.drawable.bg_badge_blue);
                    tvModeBadge.setTextColor(getResources().getColor(R.color.slate_blue));
                } else {
                    tvModeBadge.setText(payMode);
                    tvModeBadge.setBackgroundResource(R.drawable.bg_badge_mint);
                    tvModeBadge.setTextColor(getResources().getColor(R.color.primary_teal_dark));
                }
            } else {
                tvModeBadge.setVisibility(View.GONE);
            }

            if (LedgerTransaction.TYPE_SALE.equals(tx.getType())) {
                String prodName = tx.getEffectiveProductName();
                if (prodName.length() == 0) {
                    prodName = t("बिक्री", "Sale");
                }
                String sourceLabel = tx.isManualProduct()
                        ? t("[मैनुअल]", "[Manual]")
                        : (tx.getProductId() > 0 ? t("[स्टॉक]", "[Stock]") : "");
                tvTitle.setText(prodName + (sourceLabel.length() > 0 ? " · " + sourceLabel : ""));

                if (tx.isHasCostSnapshot()) {
                    tvMeta.setText(t("मात्रा: ", "Qty: ") + FormatUtils.formatQty(tx.getQuantity())
                            + " · " + t("खरीद: ", "Buy: ") + FormatUtils.formatCurrency(sym, tx.getBuyPrice())
                            + " · " + t("बिक्री: ", "Sell: ") + FormatUtils.formatCurrency(sym, tx.getSellingPrice())
                            + "\n" + t("कुल लागत: ", "Buy Cost: ") + FormatUtils.formatCurrency(sym, tx.getTotalBuyCost())
                            + " · " + t("कुल बिक्री: ", "Sale: ") + FormatUtils.formatCurrency(sym, tx.getAmount()));
                } else {
                    tvMeta.setText(t("मात्रा: ", "Qty: ") + FormatUtils.formatQty(tx.getQuantity())
                            + " · " + t("खरीद लागत उपलब्ध नहीं", "Buy cost not recorded"));
                }

                StringBuilder details = new StringBuilder();
                details.append(tx.getTxDate());
                if (payMode.length() > 0) {
                    details.append(" · ").append(payMode);
                }
                if (tx.getCustomerName().length() > 0) {
                    details.append(" · ").append(tx.getCustomerName());
                }
                if (tx.getCustomValues() != null) {
                    String billNo = tx.getCustomValues().get("cf_sale_bill_no");
                    if (billNo != null && billNo.trim().length() > 0) {
                        details.append(" · ").append(t("बिल: ", "Bill: ")).append(billNo.trim());
                    }
                }
                if (tx.getNote().length() > 0) {
                    details.append(" · ").append(tx.getNote());
                }
                tvDyn.setText(details.toString());
                tvDyn.setVisibility(View.VISIBLE);

                tvAmt.setText(FormatUtils.formatCurrency(sym, tx.getAmount()));
                tvAmt.setTextColor(getResources().getColor(R.color.primary_teal_dark));

                tvRunning.setVisibility(View.VISIBLE);
                if (tx.isHasCostSnapshot()) {
                    String sign = tx.getProfit() > 0 ? "+" : "";
                    tvRunning.setText(t("लाभ: ", "Profit: ") + sign + FormatUtils.formatCurrency(sym, tx.getProfit()));
                    tvRunning.setTextColor(getResources().getColor(
                            tx.getProfit() < -0.0001 ? R.color.udhar_red : R.color.jama_green));
                } else {
                    tvRunning.setText(t("लाभ: N/A", "Profit: N/A"));
                    tvRunning.setTextColor(getResources().getColor(R.color.text_muted));
                }
                return convertView;
            }

            tvRunning.setVisibility(View.GONE);

            String title = tx.getType();
            if (tx.getCustomerName().length() > 0) title += " · " + tx.getCustomerName();
            else if (tx.getEffectiveProductName().length() > 0) title += " · " + tx.getEffectiveProductName();
            tvTitle.setText(title);

            tvMeta.setText(tx.getTxDate() + (tx.getNote().length() > 0 ? " · " + tx.getNote() : ""));

            List<CustomField> modFields = repo.getFieldsForModule(ShopRepository.mapTxTypeToModuleKey(tx.getType()), true);
            String dyn = DynamicListGenerator.buildCompactSummary(modFields, tx.getCustomValues(),
                    isHindi, sym, 2);
            if (dyn.length() > 0) {
                tvDyn.setText(dyn);
                tvDyn.setVisibility(View.VISIBLE);
            } else {
                tvDyn.setVisibility(View.GONE);
            }

            tvAmt.setText(FormatUtils.formatCurrency(sym, tx.getAmount()));
            boolean isCredit = LedgerTransaction.TYPE_JAMA.equals(tx.getType())
                    || LedgerTransaction.TYPE_CASH_RECEIVED.equals(tx.getType());
            tvAmt.setTextColor(getResources().getColor(isCredit ? R.color.jama_green : R.color.udhar_red));
            return convertView;
        }
    }
}
