package com.dukantawave.app.ui;

import android.app.DatePickerDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.api.WorkerApiClient;
import com.dukantawave.app.db.ShopRepository;
import com.dukantawave.app.engine.DynamicFormGenerator;
import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.Customer;
import com.dukantawave.app.model.LedgerTransaction;
import com.dukantawave.app.model.ModuleSetting;
import com.dukantawave.app.model.Product;
import com.dukantawave.app.util.FormatUtils;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DynamicRecordFormActivity extends BaseActivity {

    public static final String EXTRA_MODULE = "extra_module";
    public static final String EXTRA_RECORD_ID = "extra_record_id";

    private String moduleKey;
    private long recordId;
    private String initialTxType;
    private long preselectedCustomerId;

    private LinearLayout layoutCoreFields, layoutCustomFields;
    private LinearLayout layoutProductImeiSection;
    private EditText etProdImei1, etProdImei2;
    private EditText etCustEmail;
    private RadioButton rbCustCash, rbCustOnline;
    private DynamicFormGenerator coreFormGen;
    private DynamicFormGenerator customFormGen;

    // Transaction form controls
    private Spinner spTxType, spTxCustomer, spTxProduct;
    private EditText etTxQty, etTxAmount, etTxDate, etTxNote;
    private LinearLayout layoutSaleProductModeSection, layoutStockProductSection, layoutManualProductSection;
    private LinearLayout layoutSalePricingSection, layoutGenericAmountSection;
    private RadioGroup rgSaleProductMode, rgTxPaymentMode;
    private RadioButton rbSaleExistingProduct, rbSaleManualProduct, rbTxModeCash, rbTxModeOnline;
    private EditText etManualProductName, etSaleBuyPrice, etSaleSellingPrice;
    private TextView tvSaleBuyPriceHint, tvCalcTotalBuyCost, tvCalcTotalSaleAmount, tvCalcProfit;
    private TextView lblTxQty, lblTxPaymentMode;

    private List<Customer> allCustomers = new ArrayList<Customer>();
    private List<Product> allProducts = new ArrayList<Product>();
    private LedgerTransaction editingTransaction;
    private String currentRenderedCustomMod = "";
    private boolean suppressProductListener = false;
    private boolean suppressTypeListener = false;
    private boolean isSubmittingCustomer = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dynamic_form);

        moduleKey = getIntent().getStringExtra(EXTRA_MODULE);
        if (moduleKey == null) moduleKey = ModuleSetting.MOD_CUSTOMERS;
        recordId = getIntent().getLongExtra(EXTRA_RECORD_ID, 0);
        initialTxType = getIntent().getStringExtra("tx_type");
        preselectedCustomerId = getIntent().getLongExtra("customer_id", 0);

        layoutCoreFields = findViewById(R.id.layoutCoreFields);
        layoutProductImeiSection = findViewById(R.id.layoutProductImeiSection);
        etProdImei1 = findViewById(R.id.etProdImei1);
        etProdImei2 = findViewById(R.id.etProdImei2);
        layoutCustomFields = findViewById(R.id.layoutCustomFields);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnCancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnSave).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleSave();
            }
        });

        setupForm();
    }

    private void setupForm() {
        TextView tvTitle = findViewById(R.id.tvFormTitle);
        boolean isEdit = recordId > 0;

        if (ModuleSetting.MOD_CUSTOMERS.equals(moduleKey)) {
            layoutProductImeiSection.setVisibility(View.GONE);
            tvTitle.setText(isEdit ? t("ग्राहक संपादित करें", "Edit Customer") : t("नया ग्राहक जोड़ें", "Add Customer"));
            Customer existing = isEdit ? repo.getCustomerById(recordId) : null;
            if (isEdit && isStaffSession() && existing != null
                    && existing.getAddedByMemberId() != currentSession.getUserId()) {
                showToast(t("आप केवल अपने जोड़े गए ग्राहक संपादित कर सकते हैं", "You can only edit customers you added"));
                finish();
                return;
            }
            Map<String, String> values = new HashMap<String, String>();
            if (existing != null) {
                values.put("core_cust_name", existing.getName());
                values.put("core_cust_mobile", existing.getMobile());
                values.put("core_cust_address", existing.getAddress());
                values.put("core_cust_opening", FormatUtils.formatQty(existing.getOpeningBalance()));
                values.putAll(existing.getCustomValues());
            }
            List<CustomField> allFields = repo.getFieldsForModule(ModuleSetting.MOD_CUSTOMERS, true);
            coreFormGen = new DynamicFormGenerator(this, isHindi, appSettings.currencySymbol);
            coreFormGen.renderFields(layoutCoreFields, allFields, values, true);

            addLabel(layoutCoreFields, t("ईमेल (वैकल्पिक)", "Email (Optional)"));
            etCustEmail = createEdit(existing != null ? existing.getEmail() : "",
                    t("ग्राहक ईमेल पता (वैकल्पिक)", "Customer email address (optional)"),
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            layoutCoreFields.addView(etCustEmail, marginLp());

            addLabel(layoutCoreFields, t("भुगतान प्रकार (Cash / Online) *", "Payment Mark (Cash / Online) *"));
            RadioGroup rgCustPay = new RadioGroup(this);
            rgCustPay.setOrientation(RadioGroup.HORIZONTAL);
            rgCustPay.setBackgroundResource(R.drawable.bg_input);
            rgCustPay.setPadding(dp(8), dp(6), dp(8), dp(6));

            rbCustCash = new RadioButton(this);
            rbCustCash.setId(View.generateViewId());
            rbCustCash.setText(t("नकद (Cash)", "Cash"));
            rbCustCash.setTextSize(14);
            rbCustCash.setTypeface(null, Typeface.BOLD);
            rbCustCash.setTextColor(getResources().getColor(R.color.jama_green));
            rbCustCash.setLayoutParams(new RadioGroup.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            rbCustOnline = new RadioButton(this);
            rbCustOnline.setId(View.generateViewId());
            rbCustOnline.setText(t("ऑनलाइन (Online)", "Online"));
            rbCustOnline.setTextSize(14);
            rbCustOnline.setTypeface(null, Typeface.BOLD);
            rbCustOnline.setTextColor(getResources().getColor(R.color.slate_blue));
            rbCustOnline.setLayoutParams(new RadioGroup.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            rgCustPay.addView(rbCustCash);
            rgCustPay.addView(rbCustOnline);
            if (existing != null && Customer.MODE_ONLINE.equalsIgnoreCase(existing.getPaymentMode())) {
                rbCustOnline.setChecked(true);
            } else {
                rbCustCash.setChecked(true);
            }
            layoutCoreFields.addView(rgCustPay, marginLp());
        } else if (ModuleSetting.MOD_PRODUCTS.equals(moduleKey)) {
            tvTitle.setText(isEdit ? t("सामान संपादित करें", "Edit Product") : t("नया सामान जोड़ें", "Add Product"));
            Product existing = isEdit ? repo.getProductById(recordId) : null;
            Map<String, String> values = new HashMap<String, String>();
            if (existing != null) {
                values.put("core_prod_name", existing.getName());
                values.put("core_prod_code", existing.getCode());
                values.put("core_prod_barcode", existing.getBarcode());
                values.put("core_prod_purchase", FormatUtils.formatQty(existing.getPurchasePrice()));
                values.put("core_prod_selling", FormatUtils.formatQty(existing.getSellingPrice()));
                values.put("core_prod_qty", FormatUtils.formatQty(existing.getQuantity()));
                values.put("core_prod_low_limit", FormatUtils.formatQty(existing.getLowStockLimit()));
                values.put("core_prod_category", existing.getCategory());
                values.put("core_prod_desc", existing.getDescription());
                values.putAll(existing.getCustomValues());
            }
            List<CustomField> allFields = repo.getFieldsForModule(ModuleSetting.MOD_PRODUCTS, true);
            coreFormGen = new DynamicFormGenerator(this, isHindi, appSettings.currencySymbol);
            coreFormGen.renderFields(layoutCoreFields, allFields, values, true);

            layoutProductImeiSection.setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.lblProductImeiSection)).setText(
                    t("IMEI विवरण (वैकल्पिक)", "IMEI Details (Optional)"));
            ((TextView) findViewById(R.id.tvProductImeiHint)).setText(
                    t("मोबाइल/इलेक्ट्रॉनिक्स सामान के लिए वैकल्पिक 15-अंकीय IMEI नंबर। लागू न होने पर खाली छोड़ें।",
                            "Optional 15-digit IMEI numbers for mobile/electronics items. Leave empty if not applicable."));
            ((TextView) findViewById(R.id.lblProdImei1)).setText(t("IMEI 1 (वैकल्पिक)", "IMEI 1 (Optional)"));
            ((TextView) findViewById(R.id.lblProdImei2)).setText(t("IMEI 2 (वैकल्पिक)", "IMEI 2 (Optional)"));
            etProdImei1.setHint(t("15-अंकीय IMEI 1 (वैकल्पिक)", "15-digit IMEI 1 (Optional)"));
            etProdImei2.setHint(t("15-अंकीय IMEI 2 (वैकल्पिक)", "15-digit IMEI 2 (Optional)"));
            if (existing != null) {
                etProdImei1.setText(existing.getImei1());
                etProdImei2.setText(existing.getImei2());
            }
        } else {
            layoutProductImeiSection.setVisibility(View.GONE);
            tvTitle.setText(isEdit ? t("लेन-देन संपादित करें", "Edit Transaction") : t("नया लेन-देन", "New Transaction"));
            editingTransaction = isEdit ? repo.getTransactionById(recordId) : null;
            buildTransactionCoreFields(editingTransaction);
            String targetType = editingTransaction != null
                    ? editingTransaction.getType()
                    : (initialTxType != null ? initialTxType : LedgerTransaction.TYPE_UDHAR);
            renderTransactionCustomFields(ShopRepository.mapTxTypeToModuleKey(targetType),
                    editingTransaction != null ? editingTransaction.getCustomValues() : null);
        }
    }

    private void renderTransactionCustomFields(String targetMod, Map<String, String> existingValues) {
        if (targetMod.equals(currentRenderedCustomMod)) {
            return;
        }
        currentRenderedCustomMod = targetMod;
        List<CustomField> txFields = repo.getFieldsForModule(targetMod, true);
        customFormGen = new DynamicFormGenerator(this, isHindi, appSettings.currencySymbol);
        customFormGen.renderFields(layoutCustomFields, txFields, existingValues, false);
    }

    private void buildTransactionCoreFields(final LedgerTransaction existing) {
        layoutCoreFields.removeAllViews();

        final String[] txTypes = new String[]{
                LedgerTransaction.TYPE_UDHAR,
                LedgerTransaction.TYPE_JAMA,
                LedgerTransaction.TYPE_SALE,
                LedgerTransaction.TYPE_PURCHASE,
                LedgerTransaction.TYPE_CASH_RECEIVED,
                LedgerTransaction.TYPE_CASH_PAYMENT,
                LedgerTransaction.TYPE_EXPENSE
        };

        addLabel(layoutCoreFields, t("लेन-देन का प्रकार *", "Transaction Type *"));
        spTxType = new Spinner(this);
        spTxType.setBackgroundResource(R.drawable.bg_input);
        spTxType.setPadding(dp(10), dp(10), dp(10), dp(10));
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, txTypes);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTxType.setAdapter(typeAdapter);
        String targetType = existing != null ? existing.getType()
                : (initialTxType != null ? initialTxType : LedgerTransaction.TYPE_UDHAR);
        suppressTypeListener = true;
        for (int i = 0; i < txTypes.length; i++) {
            if (txTypes[i].equals(targetType)) {
                spTxType.setSelection(i);
                break;
            }
        }
        layoutCoreFields.addView(spTxType, marginLp());

        // Customer selector
        allCustomers = repo.getCustomersForSession(currentSession, "", "ALL", null);
        List<String> custNames = new ArrayList<String>();
        custNames.add(t("-- ग्राहक चुनें (वैकल्पिक) --", "-- Select Customer (Optional) --"));
        for (int i = 0; i < allCustomers.size(); i++) {
            custNames.add(allCustomers.get(i).getName());
        }
        addLabel(layoutCoreFields, t("ग्राहक", "Customer"));
        spTxCustomer = new Spinner(this);
        spTxCustomer.setBackgroundResource(R.drawable.bg_input);
        spTxCustomer.setPadding(dp(10), dp(10), dp(10), dp(10));
        ArrayAdapter<String> custAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, custNames);
        custAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTxCustomer.setAdapter(custAdapter);
        long selCustId = existing != null ? existing.getCustomerId() : preselectedCustomerId;
        for (int i = 0; i < allCustomers.size(); i++) {
            if (allCustomers.get(i).getId() == selCustId) {
                spTxCustomer.setSelection(i + 1);
                break;
            }
        }
        layoutCoreFields.addView(spTxCustomer, marginLp());

        // SALE Product Entry Mode selector (Option A: Existing Stock Product vs Option B: Manual Product)
        layoutSaleProductModeSection = new LinearLayout(this);
        layoutSaleProductModeSection.setOrientation(LinearLayout.VERTICAL);
        addLabel(layoutSaleProductModeSection, t("सामान प्रविष्टि विकल्प *", "Product Entry Option *"));

        rgSaleProductMode = new RadioGroup(this);
        rgSaleProductMode.setOrientation(RadioGroup.VERTICAL);
        rgSaleProductMode.setBackgroundResource(R.drawable.bg_card);
        rgSaleProductMode.setPadding(dp(10), dp(8), dp(10), dp(8));

        rbSaleExistingProduct = new RadioButton(this);
        rbSaleExistingProduct.setId(View.generateViewId());
        rbSaleExistingProduct.setText(t("मौजूदा सामान चुनें (स्टॉक कम होगा)", "Select Existing Product (Updates Stock)"));
        rbSaleExistingProduct.setTextSize(14);
        rbSaleExistingProduct.setTextColor(getResources().getColor(R.color.text_primary));
        rbSaleExistingProduct.setPadding(dp(4), dp(6), dp(4), dp(6));

        rbSaleManualProduct = new RadioButton(this);
        rbSaleManualProduct.setId(View.generateViewId());
        rbSaleManualProduct.setText(t("मैनुअल सामान (स्टॉक/लिस्ट में नहीं जुड़ेगा)", "Manual Product (No Stock Change)"));
        rbSaleManualProduct.setTextSize(14);
        rbSaleManualProduct.setTextColor(getResources().getColor(R.color.text_primary));
        rbSaleManualProduct.setPadding(dp(4), dp(6), dp(4), dp(6));

        rgSaleProductMode.addView(rbSaleExistingProduct);
        rgSaleProductMode.addView(rbSaleManualProduct);
        layoutSaleProductModeSection.addView(rgSaleProductMode, marginLp());
        layoutCoreFields.addView(layoutSaleProductModeSection);

        // Option A: Existing Product spinner section
        layoutStockProductSection = new LinearLayout(this);
        layoutStockProductSection.setOrientation(LinearLayout.VERTICAL);
        allProducts = repo.getAllProducts("", false, null);
        List<String> prodNames = new ArrayList<String>();
        prodNames.add(t("-- सामान चुनें --", "-- Select Product --"));
        for (int i = 0; i < allProducts.size(); i++) {
            Product p = allProducts.get(i);
            prodNames.add(p.getName() + " (Qty: " + FormatUtils.formatQty(p.getQuantity()) + ")");
        }
        addLabel(layoutStockProductSection, t("सामान (स्टॉक अपडेट के लिए)", "Product (Auto updates stock)"));
        spTxProduct = new Spinner(this);
        spTxProduct.setBackgroundResource(R.drawable.bg_input);
        spTxProduct.setPadding(dp(10), dp(10), dp(10), dp(10));
        ArrayAdapter<String> prodAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, prodNames);
        prodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTxProduct.setAdapter(prodAdapter);
        suppressProductListener = true;
        if (existing != null && !existing.isManualProduct() && existing.getProductId() > 0) {
            for (int i = 0; i < allProducts.size(); i++) {
                if (allProducts.get(i).getId() == existing.getProductId()) {
                    spTxProduct.setSelection(i + 1);
                    break;
                }
            }
        }
        layoutStockProductSection.addView(spTxProduct, marginLp());
        layoutCoreFields.addView(layoutStockProductSection);

        // Option B: Manual Product Name section
        layoutManualProductSection = new LinearLayout(this);
        layoutManualProductSection.setOrientation(LinearLayout.VERTICAL);
        addLabel(layoutManualProductSection, t("सामान का नाम (मैनुअल) *", "Product Name (Manual) *"));
        etManualProductName = createEdit(existing != null ? existing.getManualProductName() : "",
                t("सामान का नाम लिखें...", "Enter product name..."),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        layoutManualProductSection.addView(etManualProductName, marginLp());
        layoutCoreFields.addView(layoutManualProductSection);

        // Quantity field
        lblTxQty = addLabel(layoutCoreFields, t("मात्रा (Quantity) *", "Quantity *"));
        etTxQty = createEdit(existing != null && existing.getQuantity() > 0 ? FormatUtils.formatQty(existing.getQuantity()) : "1",
                "1", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layoutCoreFields.addView(etTxQty, marginLp());

        // SALE Pricing & Live Profit Calculation section
        layoutSalePricingSection = new LinearLayout(this);
        layoutSalePricingSection.setOrientation(LinearLayout.VERTICAL);

        addLabel(layoutSalePricingSection, t("खरीद मूल्य प्रति यूनिट (Buy Price) *", "Buy Price (Per Unit) *"));
        etSaleBuyPrice = createEdit("", "0.00", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        LinearLayout.LayoutParams buyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buyLp.bottomMargin = dp(2);
        layoutSalePricingSection.addView(etSaleBuyPrice, buyLp);

        tvSaleBuyPriceHint = new TextView(this);
        tvSaleBuyPriceHint.setTextSize(11);
        tvSaleBuyPriceHint.setTextColor(getResources().getColor(R.color.text_muted));
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.bottomMargin = dp(10);
        layoutSalePricingSection.addView(tvSaleBuyPriceHint, hintLp);

        addLabel(layoutSalePricingSection, t("बिक्री मूल्य प्रति यूनिट (Selling Price) *", "Selling Price (Per Unit) *"));
        etSaleSellingPrice = createEdit("", "0.00", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layoutSalePricingSection.addView(etSaleSellingPrice, marginLp());

        // Live Totals & Profit summary box
        LinearLayout calcCard = new LinearLayout(this);
        calcCard.setOrientation(LinearLayout.VERTICAL);
        calcCard.setBackgroundResource(R.drawable.bg_hero_card);
        calcCard.setPadding(dp(14), dp(12), dp(14), dp(12));

        TextView calcHeader = new TextView(this);
        calcHeader.setText(t("बिक्री व लाभ हिसाब (Live Calculation)", "Sale & Profit Breakdown"));
        calcHeader.setTextSize(12);
        calcHeader.setTypeface(null, Typeface.BOLD);
        calcHeader.setTextColor(getResources().getColor(R.color.primary_teal_dark));
        calcHeader.setPadding(0, 0, 0, dp(8));
        calcCard.addView(calcHeader);

        tvCalcTotalBuyCost = addSummaryLine(calcCard, t("कुल खरीद लागत (Total Buy Cost)", "Total Buy Cost"), false);
        tvCalcTotalSaleAmount = addSummaryLine(calcCard, t("कुल बिक्री राशि (Total Sale Amount)", "Total Sale Amount"), true);
        tvCalcProfit = addSummaryLine(calcCard, t("लाभ (Profit)", "Profit"), true);

        layoutSalePricingSection.addView(calcCard, marginLp());
        layoutCoreFields.addView(layoutSalePricingSection);

        // Generic Amount section (used when tx type != SALE)
        layoutGenericAmountSection = new LinearLayout(this);
        layoutGenericAmountSection.setOrientation(LinearLayout.VERTICAL);
        addLabel(layoutGenericAmountSection, t("राशि (Amount) *", "Amount *"));
        etTxAmount = createEdit(existing != null ? FormatUtils.formatQty(existing.getAmount()) : "",
                "0.00", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layoutGenericAmountSection.addView(etTxAmount, marginLp());
        layoutCoreFields.addView(layoutGenericAmountSection);

        // Initialize SALE values if editing or pre-selected
        if (existing != null && LedgerTransaction.TYPE_SALE.equals(existing.getType())) {
            if (existing.isManualProduct()) {
                rbSaleManualProduct.setChecked(true);
            } else {
                rbSaleExistingProduct.setChecked(true);
            }
            if (existing.isHasCostSnapshot()) {
                etSaleBuyPrice.setText(FormatUtils.formatQty(existing.getBuyPrice()));
                etSaleSellingPrice.setText(FormatUtils.formatQty(existing.getSellingPrice()));
            } else {
                if (!existing.isManualProduct() && existing.getProductId() > 0) {
                    Product p = findProductById(existing.getProductId());
                    if (p != null) {
                        etSaleBuyPrice.setText(FormatUtils.formatQty(p.getPurchasePrice()));
                    }
                }
                if (existing.getQuantity() > 0 && existing.getAmount() > 0) {
                    etSaleSellingPrice.setText(FormatUtils.formatQty(existing.getAmount() / existing.getQuantity()));
                }
            }
        } else {
            rbSaleExistingProduct.setChecked(true);
        }

        // Payment Mode ("Cash" / "Online") selector for customer payment & transaction entries
        lblTxPaymentMode = addLabel(layoutCoreFields, t("भुगतान माध्यम (Payment Mode)", "Payment Mode"));
        rgTxPaymentMode = new RadioGroup(this);
        rgTxPaymentMode.setOrientation(RadioGroup.HORIZONTAL);
        rgTxPaymentMode.setBackgroundResource(R.drawable.bg_input);
        rgTxPaymentMode.setPadding(dp(8), dp(6), dp(8), dp(6));

        rbTxModeCash = new RadioButton(this);
        rbTxModeCash.setId(View.generateViewId());
        rbTxModeCash.setText(t("नकद (Cash)", "Cash"));
        rbTxModeCash.setTextSize(14);
        rbTxModeCash.setTypeface(null, Typeface.BOLD);
        rbTxModeCash.setTextColor(getResources().getColor(R.color.jama_green));
        rbTxModeCash.setLayoutParams(new RadioGroup.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        rbTxModeOnline = new RadioButton(this);
        rbTxModeOnline.setId(View.generateViewId());
        rbTxModeOnline.setText(t("ऑनलाइन (Online)", "Online"));
        rbTxModeOnline.setTextSize(14);
        rbTxModeOnline.setTypeface(null, Typeface.BOLD);
        rbTxModeOnline.setTextColor(getResources().getColor(R.color.slate_blue));
        rbTxModeOnline.setLayoutParams(new RadioGroup.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        rgTxPaymentMode.addView(rbTxModeCash);
        rgTxPaymentMode.addView(rbTxModeOnline);

        String existingMode = existing != null ? existing.getPaymentMode() : "";
        if (LedgerTransaction.MODE_ONLINE.equalsIgnoreCase(existingMode)
                || "UPI".equalsIgnoreCase(existingMode)
                || "Bank Transfer".equalsIgnoreCase(existingMode)) {
            rbTxModeOnline.setChecked(true);
        } else {
            rbTxModeCash.setChecked(true);
        }
        layoutCoreFields.addView(rgTxPaymentMode, marginLp());

        // Date field
        addLabel(layoutCoreFields, t("तारीख (Date)", "Date"));
        etTxDate = createEdit(existing != null ? existing.getTxDate() : ShopRepository.todayIso(),
                "YYYY-MM-DD", InputType.TYPE_CLASS_TEXT);
        etTxDate.setFocusable(false);
        etTxDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar cal = Calendar.getInstance();
                new DatePickerDialog(DynamicRecordFormActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int y, int m, int d) {
                        etTxDate.setText(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d));
                    }
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
            }
        });
        layoutCoreFields.addView(etTxDate, marginLp());

        // Note field
        addLabel(layoutCoreFields, t("नोट / विवरण", "Note / Description"));
        etTxNote = createEdit(existing != null ? existing.getNote() : "",
                t("नोट लिखें...", "Write note..."),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        layoutCoreFields.addView(etTxNote, marginLp());

        // Wire listeners
        TextWatcher saleCalcWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateSaleLiveCalculations();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        };
        etTxQty.addTextChangedListener(saleCalcWatcher);
        etSaleBuyPrice.addTextChangedListener(saleCalcWatcher);
        etSaleSellingPrice.addTextChangedListener(saleCalcWatcher);

        rgSaleProductMode.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                applySaleProductModeUi();
                if (checkedId == rbSaleExistingProduct.getId()) {
                    applySelectedProductPricesToSale();
                } else {
                    if (editingTransaction == null || !editingTransaction.isManualProduct()) {
                        if (etSaleBuyPrice.getText().toString().trim().length() == 0
                                || (spTxProduct.getSelectedItemPosition() > 0 && !etSaleBuyPrice.isEnabled())) {
                            etSaleBuyPrice.setText("");
                        }
                    }
                }
                updateSaleLiveCalculations();
            }
        });

        spTxProduct.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressProductListener) {
                    suppressProductListener = false;
                    return;
                }
                String tType = spTxType.getSelectedItem().toString();
                if (LedgerTransaction.TYPE_SALE.equals(tType)) {
                    applySelectedProductPricesToSale();
                    updateSaleLiveCalculations();
                } else if (position > 0 && etTxAmount.getText().toString().trim().length() == 0) {
                    Product p = allProducts.get(position - 1);
                    double q = FormatUtils.parseDouble(etTxQty.getText().toString(), 1);
                    double unitPrice = LedgerTransaction.TYPE_PURCHASE.equals(tType) ? p.getPurchasePrice() : p.getSellingPrice();
                    etTxAmount.setText(FormatUtils.formatQty(unitPrice * q));
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        spTxType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressTypeListener) {
                    suppressTypeListener = false;
                    return;
                }
                String selectedType = spTxType.getSelectedItem().toString();
                updateTransactionTypeUi();
                Map<String, String> existingCustom = customFormGen != null ? customFormGen.collectValues() : null;
                renderTransactionCustomFields(ShopRepository.mapTxTypeToModuleKey(selectedType), existingCustom);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Initial UI sync without waiting for spinner callbacks
        updateTransactionTypeUi();
        spTxType.post(new Runnable() {
            @Override
            public void run() {
                suppressTypeListener = false;
                suppressProductListener = false;
            }
        });
    }

    private void updateTransactionTypeUi() {
        String tType = spTxType.getSelectedItem().toString();
        boolean isSale = LedgerTransaction.TYPE_SALE.equals(tType);
        boolean isIncomingPayment = LedgerTransaction.TYPE_JAMA.equals(tType)
                || LedgerTransaction.TYPE_CASH_RECEIVED.equals(tType);
        boolean isPurePaymentOrExpense = isIncomingPayment
                || LedgerTransaction.TYPE_CASH_PAYMENT.equals(tType)
                || LedgerTransaction.TYPE_EXPENSE.equals(tType);
        boolean hasLinkedProduct = editingTransaction != null && editingTransaction.getProductId() > 0;

        layoutSaleProductModeSection.setVisibility(isSale ? View.VISIBLE : View.GONE);
        layoutSalePricingSection.setVisibility(isSale ? View.VISIBLE : View.GONE);
        layoutGenericAmountSection.setVisibility(isSale ? View.GONE : View.VISIBLE);

        if (isSale) {
            applySaleProductModeUi();
            updateSaleLiveCalculations();
            lblTxQty.setVisibility(View.VISIBLE);
            etTxQty.setVisibility(View.VISIBLE);
        } else if (isPurePaymentOrExpense && !hasLinkedProduct) {
            suppressProductListener = true;
            spTxProduct.setSelection(0);
            layoutStockProductSection.setVisibility(View.GONE);
            layoutManualProductSection.setVisibility(View.GONE);
            lblTxQty.setVisibility(View.GONE);
            etTxQty.setVisibility(View.GONE);
        } else {
            layoutStockProductSection.setVisibility(View.VISIBLE);
            layoutManualProductSection.setVisibility(View.GONE);
            lblTxQty.setVisibility(View.VISIBLE);
            etTxQty.setVisibility(View.VISIBLE);
        }

        if (lblTxPaymentMode != null && rbTxModeCash != null && rbTxModeOnline != null) {
            if (isIncomingPayment) {
                lblTxPaymentMode.setText(t("भुगतान माध्यम (कैसे मिला) *", "Payment Method (Got via) *"));
                rbTxModeCash.setText(t("नकद मिला (Cash)", "Got Cash"));
                rbTxModeOnline.setText(t("ऑनलाइन मिला (Online)", "Got Online"));
            } else {
                lblTxPaymentMode.setText(t("भुगतान माध्यम (Payment Mode)", "Payment Mode"));
                rbTxModeCash.setText(t("नकद (Cash)", "Cash"));
                rbTxModeOnline.setText(t("ऑनलाइन (Online)", "Online"));
            }
        }
    }

    private void applySaleProductModeUi() {
        boolean manual = rbSaleManualProduct.isChecked();
        layoutStockProductSection.setVisibility(manual ? View.GONE : View.VISIBLE);
        layoutManualProductSection.setVisibility(manual ? View.VISIBLE : View.GONE);

        if (manual) {
            etSaleBuyPrice.setEnabled(true);
            etSaleBuyPrice.setFocusable(true);
            etSaleBuyPrice.setFocusableInTouchMode(true);
            etSaleBuyPrice.setTextColor(getResources().getColor(R.color.text_primary));
            tvSaleBuyPriceHint.setText(t("मैनुअल सामान का खरीद मूल्य दर्ज करें", "Enter buy price per unit for manual item"));
        } else {
            etSaleBuyPrice.setEnabled(false);
            etSaleBuyPrice.setFocusable(false);
            etSaleBuyPrice.setFocusableInTouchMode(false);
            etSaleBuyPrice.setTextColor(getResources().getColor(R.color.text_secondary));
            tvSaleBuyPriceHint.setText(t("प्रोडक्ट रिकॉर्ड से अपने-आप लिया गया (बदला नहीं जाएगा)",
                    "Auto-retrieved from selected product record"));
        }
    }

    private void applySelectedProductPricesToSale() {
        if (rbSaleManualProduct.isChecked()) return;
        int pos = spTxProduct.getSelectedItemPosition();
        if (pos <= 0 || pos - 1 >= allProducts.size()) {
            etSaleBuyPrice.setText("");
            etSaleSellingPrice.setText("");
            return;
        }
        Product p = allProducts.get(pos - 1);
        etSaleBuyPrice.setText(FormatUtils.formatQty(p.getPurchasePrice()));
        etSaleSellingPrice.setText(FormatUtils.formatQty(p.getSellingPrice()));
    }

    private void updateSaleLiveCalculations() {
        if (tvCalcTotalBuyCost == null) return;
        double qty = Math.max(0, FormatUtils.parseDouble(etTxQty.getText().toString(), 0));
        double buy = Math.max(0, FormatUtils.parseDouble(etSaleBuyPrice.getText().toString(), 0));
        double sell = Math.max(0, FormatUtils.parseDouble(etSaleSellingPrice.getText().toString(), 0));

        double totalBuy = roundMoney(qty * buy);
        double totalSale = roundMoney(qty * sell);
        double profit = roundMoney(totalSale - totalBuy);

        String sym = appSettings.currencySymbol;
        tvCalcTotalBuyCost.setText(FormatUtils.formatCurrency(sym, totalBuy));
        tvCalcTotalSaleAmount.setText(FormatUtils.formatCurrency(sym, totalSale));
        tvCalcProfit.setText((profit > 0 ? "+" : "") + FormatUtils.formatCurrency(sym, profit));
        tvCalcProfit.setTextColor(getResources().getColor(
                profit < -0.0001 ? R.color.udhar_red : R.color.jama_green));
    }

    private Product findProductById(long productId) {
        for (int i = 0; i < allProducts.size(); i++) {
            if (allProducts.get(i).getId() == productId) {
                return allProducts.get(i);
            }
        }
        return null;
    }

    private TextView addSummaryLine(LinearLayout parent, String labelText, boolean boldRow) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(3), 0, dp(3));

        TextView k = new TextView(this);
        k.setText(labelText);
        k.setTextSize(boldRow ? 14 : 13);
        k.setTypeface(null, boldRow ? Typeface.BOLD : Typeface.NORMAL);
        k.setTextColor(getResources().getColor(R.color.text_secondary));
        k.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView v = new TextView(this);
        v.setTextSize(boldRow ? 15 : 14);
        v.setTypeface(null, Typeface.BOLD);
        v.setTextColor(getResources().getColor(R.color.text_primary));
        v.setFontFeatureSettings("tnum");

        row.addView(k);
        row.addView(v);
        parent.addView(row);
        return v;
    }

    private Double parseStrictNumber(EditText et) {
        String raw = et.getText().toString().trim().replace(",", "");
        if (raw.length() == 0) return null;
        try {
            double val = Double.parseDouble(raw);
            if (Double.isNaN(val) || Double.isInfinite(val)) return null;
            return val;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private double roundMoney(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private void handleSave() {
        if (ModuleSetting.MOD_CUSTOMERS.equals(moduleKey)) {
            if (isSubmittingCustomer) return;
            if (!coreFormGen.validate()) return;
            Map<String, String> vals = coreFormGen.collectValues();
            String name = vals.get("core_cust_name");
            if (name == null || name.trim().length() == 0) {
                showToast(t("ग्राहक का नाम आवश्यक है", "Customer name is required"));
                return;
            }
            String mobile = vals.containsKey("core_cust_mobile") && vals.get("core_cust_mobile") != null
                    ? vals.get("core_cust_mobile") : "";
            String address = vals.containsKey("core_cust_address") && vals.get("core_cust_address") != null
                    ? vals.get("core_cust_address") : "";

            Customer loaded = recordId > 0 ? repo.getCustomerById(recordId) : null;
            boolean mergedWithExisting = false;
            if (recordId <= 0) {
                loaded = repo.findMatchingCustomer(name, mobile, currentSession);
                if (loaded != null) {
                    mergedWithExisting = true;
                }
            }
            final Customer c = loaded != null ? loaded : new Customer();
            if (recordId > 0 && loaded == null) {
                finish();
                return;
            }
            if ((recordId > 0 || mergedWithExisting) && isStaffSession()
                    && c.getAddedByMemberId() > 0
                    && c.getAddedByMemberId() != currentSession.getUserId()) {
                showToast(t("आप केवल अपने जोड़े गए ग्राहक संपादित कर सकते हैं", "You can only edit customers you added"));
                return;
            }

            c.setName(name.trim());
            if (mobile.trim().length() > 0 || recordId > 0 || !mergedWithExisting) {
                c.setMobile(mobile.trim());
            }
            if (address.trim().length() > 0 || recordId > 0 || !mergedWithExisting) {
                c.setAddress(address.trim());
            }
            if (etCustEmail != null) {
                String enteredEmail = etCustEmail.getText().toString().trim();
                if (enteredEmail.length() > 0 || recordId > 0 || !mergedWithExisting) {
                    c.setEmail(enteredEmail);
                }
            }
            if (rbCustOnline != null && rbCustOnline.isChecked()) {
                c.setPaymentMode(Customer.MODE_ONLINE);
            } else {
                c.setPaymentMode(Customer.MODE_CASH);
            }
            if (c.getAddedByMemberId() <= 0 && currentSession != null && currentSession.getUserId() > 0) {
                c.setAddedByMemberId(currentSession.getUserId());
                c.setAddedByName(currentSession.getName());
            }
            if (vals.containsKey("core_cust_opening")) {
                double enteredOpening = FormatUtils.parseDouble(vals.get("core_cust_opening"), 0);
                if (recordId > 0 || !mergedWithExisting || enteredOpening != 0) {
                    c.setOpeningBalance(enteredOpening);
                }
            }
            if (mergedWithExisting && c.getCustomValues() != null && !c.getCustomValues().isEmpty()) {
                Map<String, String> mergedCustom = new HashMap<String, String>(c.getCustomValues());
                mergedCustom.putAll(vals);
                c.setCustomValues(mergedCustom);
            } else {
                c.setCustomValues(vals);
            }

            final boolean isExistingUpdate = mergedWithExisting;
            final Button btnSave = findViewById(R.id.btnSave);
            isSubmittingCustomer = true;
            if (btnSave != null) btnSave.setEnabled(false);

            WorkerApiClient.ApiCallback saveCallback = new WorkerApiClient.ApiCallback() {
                @Override
                public void onComplete(WorkerApiClient.ApiResult result) {
                    if (isFinishing()) return;
                    if (result.success) {
                        if (result.json != null) {
                            JSONObject custObj = result.json.optJSONObject("customer");
                            if (custObj != null) {
                                long rid = custObj.optLong("id", 0);
                                if (rid > 0) c.setRemoteId(rid);
                            }
                        }
                        repo.saveCustomer(c);
                        showToast(isExistingUpdate
                                ? t("मौजूदा ग्राहक अपडेट किया गया", "Existing customer updated")
                                : t("ग्राहक सहेजा गया", "Customer saved"));
                        finish();
                    } else if (result.networkError) {
                        repo.saveCustomer(c);
                        showToast(t("ऑफ़लाइन सहेजा गया", "Customer saved locally (offline)"));
                        finish();
                    } else {
                        isSubmittingCustomer = false;
                        if (btnSave != null) btnSave.setEnabled(true);
                        showToast(result.errorMessage.length() > 0
                                ? result.errorMessage
                                : t("ग्राहक सहेजने में त्रुटि", "Failed to save customer"));
                    }
                }
            };

            if (c.getRemoteId() > 0) {
                WorkerApiClient.updateCustomer(c.getRemoteId(), c, currentSession, saveCallback);
            } else {
                WorkerApiClient.createCustomer(c, currentSession, saveCallback);
            }
        } else if (ModuleSetting.MOD_PRODUCTS.equals(moduleKey)) {
            if (!coreFormGen.validate()) return;
            Map<String, String> vals = coreFormGen.collectValues();
            String name = vals.get("core_prod_name");
            if (name == null || name.trim().length() == 0) {
                showToast(t("सामान का नाम आवश्यक है", "Product name is required"));
                return;
            }
            String imei1 = etProdImei1 != null ? etProdImei1.getText().toString().trim() : "";
            String imei2 = etProdImei2 != null ? etProdImei2.getText().toString().trim() : "";
            if (imei1.length() > 0 && !imei1.matches("[0-9]{15}")) {
                etProdImei1.setError(t("IMEI 1 ठीक 15 अंकों का होना चाहिए (या खाली छोड़ें)",
                        "IMEI 1 must be exactly 15 digits (or leave empty)"));
                etProdImei1.requestFocus();
                return;
            }
            if (imei2.length() > 0 && !imei2.matches("[0-9]{15}")) {
                etProdImei2.setError(t("IMEI 2 ठीक 15 अंकों का होना चाहिए (या खाली छोड़ें)",
                        "IMEI 2 must be exactly 15 digits (or leave empty)"));
                etProdImei2.requestFocus();
                return;
            }
            Product p = recordId > 0 ? repo.getProductById(recordId) : new Product();
            if (p == null) p = new Product();
            p.setName(name);
            if (vals.containsKey("core_prod_code")) p.setCode(vals.get("core_prod_code"));
            if (vals.containsKey("core_prod_barcode")) p.setBarcode(vals.get("core_prod_barcode"));
            p.setImei1(imei1);
            p.setImei2(imei2);
            if (vals.containsKey("core_prod_purchase")) p.setPurchasePrice(FormatUtils.parseDouble(vals.get("core_prod_purchase"), 0));
            if (vals.containsKey("core_prod_selling")) p.setSellingPrice(FormatUtils.parseDouble(vals.get("core_prod_selling"), 0));
            if (vals.containsKey("core_prod_qty")) p.setQuantity(FormatUtils.parseDouble(vals.get("core_prod_qty"), 0));
            if (vals.containsKey("core_prod_low_limit")) p.setLowStockLimit(FormatUtils.parseDouble(vals.get("core_prod_low_limit"), 5));
            if (vals.containsKey("core_prod_category")) p.setCategory(vals.get("core_prod_category"));
            if (vals.containsKey("core_prod_desc")) p.setDescription(vals.get("core_prod_desc"));
            p.setCustomValues(vals);
            repo.saveProduct(p);
            showToast(t("सामान सहेजा गया", "Product saved"));
            finish();
        } else {
            String txType = spTxType.getSelectedItem().toString();
            int custIdx = spTxCustomer.getSelectedItemPosition();
            long customerId = custIdx > 0 ? allCustomers.get(custIdx - 1).getId() : 0;

            if (LedgerTransaction.TYPE_SALE.equals(txType)) {
                boolean isManual = rbSaleManualProduct.isChecked();
                String manualName = "";
                long productId = 0;

                if (isManual) {
                    manualName = etManualProductName.getText().toString().trim();
                    if (manualName.length() == 0) {
                        etManualProductName.setError(t("सामान का नाम लिखें", "Enter product name"));
                        etManualProductName.requestFocus();
                        return;
                    }
                } else {
                    int prodIdx = spTxProduct.getSelectedItemPosition();
                    if (prodIdx <= 0) {
                        showToast(t("कृपया मौजूदा सामान चुनें या मैनुअल विकल्प चुनें",
                                "Please select an existing product or switch to Manual Product"));
                        return;
                    }
                    productId = allProducts.get(prodIdx - 1).getId();
                }

                Double qtyObj = parseStrictNumber(etTxQty);
                if (qtyObj == null || qtyObj <= 0) {
                    etTxQty.setError(t("सही मात्रा (> 0) दर्ज करें", "Enter valid quantity (> 0)"));
                    etTxQty.requestFocus();
                    return;
                }

                Double buyObj = parseStrictNumber(etSaleBuyPrice);
                if (buyObj == null || buyObj < 0) {
                    etSaleBuyPrice.setError(t("सही खरीद मूल्य (>= 0) दर्ज करें", "Enter valid buy price (>= 0)"));
                    if (etSaleBuyPrice.isEnabled()) etSaleBuyPrice.requestFocus();
                    return;
                }

                Double sellObj = parseStrictNumber(etSaleSellingPrice);
                if (sellObj == null || sellObj <= 0) {
                    etSaleSellingPrice.setError(t("सही बिक्री मूल्य (> 0) दर्ज करें", "Enter valid selling price (> 0)"));
                    etSaleSellingPrice.requestFocus();
                    return;
                }

                if (customFormGen != null && !customFormGen.validate()) return;

                double qty = qtyObj;
                double buyPrice = buyObj;
                double sellingPrice = sellObj;
                double totalBuyCost = roundMoney(qty * buyPrice);
                double totalSaleAmount = roundMoney(qty * sellingPrice);
                double profit = roundMoney(totalSaleAmount - totalBuyCost);

                LedgerTransaction tx = recordId > 0 ? repo.getTransactionById(recordId) : new LedgerTransaction();
                if (tx == null) tx = new LedgerTransaction();
                tx.setType(LedgerTransaction.TYPE_SALE);
                tx.setCustomerId(customerId);
                tx.setManualProduct(isManual);
                tx.setManualProductName(isManual ? manualName : "");
                tx.setProductId(isManual ? 0 : productId);
                tx.setQuantity(qty);
                tx.setBuyPrice(buyPrice);
                tx.setSellingPrice(sellingPrice);
                tx.setTotalBuyCost(totalBuyCost);
                tx.setAmount(totalSaleAmount);
                tx.setProfit(profit);
                tx.setHasCostSnapshot(true);
                tx.setPaymentMode(rbTxModeOnline != null && rbTxModeOnline.isChecked()
                        ? LedgerTransaction.MODE_ONLINE : LedgerTransaction.MODE_CASH);
                tx.setTxDate(etTxDate.getText().toString().trim());
                tx.setNote(etTxNote.getText().toString().trim());
                if (customFormGen != null) {
                    tx.setCustomValues(customFormGen.collectValues());
                }
                repo.saveTransaction(tx);
                showToast(t("बिक्री सहेजी गई", "Sale saved"));
                finish();
                return;
            }

            double amount = FormatUtils.parseDouble(etTxAmount.getText().toString(), 0);
            if (amount <= 0) {
                etTxAmount.setError(t("सही राशि दर्ज करें", "Enter valid amount"));
                etTxAmount.requestFocus();
                return;
            }
            if (customFormGen != null && !customFormGen.validate()) return;

            LedgerTransaction tx = recordId > 0 ? repo.getTransactionById(recordId) : new LedgerTransaction();
            if (tx == null) tx = new LedgerTransaction();
            tx.setType(txType);
            tx.setCustomerId(customerId);
            tx.setManualProduct(false);
            tx.setManualProductName("");
            int prodIdx = spTxProduct.getSelectedItemPosition();
            tx.setProductId(prodIdx > 0 ? allProducts.get(prodIdx - 1).getId() : 0);
            tx.setQuantity(tx.getProductId() > 0 ? FormatUtils.parseDouble(etTxQty.getText().toString(), 1) : 0);
            tx.setBuyPrice(0);
            tx.setSellingPrice(0);
            tx.setTotalBuyCost(0);
            tx.setProfit(0);
            tx.setHasCostSnapshot(false);
            tx.setAmount(amount);
            tx.setPaymentMode(rbTxModeOnline != null && rbTxModeOnline.isChecked()
                    ? LedgerTransaction.MODE_ONLINE : LedgerTransaction.MODE_CASH);
            tx.setTxDate(etTxDate.getText().toString().trim());
            tx.setNote(etTxNote.getText().toString().trim());
            if (customFormGen != null) {
                tx.setCustomValues(customFormGen.collectValues());
            }
            repo.saveTransaction(tx);
            showToast(t("लेन-देन सहेजा गया", "Transaction saved"));
            finish();
        }
    }

    private TextView addLabel(LinearLayout target, String text) {
        TextView lbl = new TextView(this);
        lbl.setText(text);
        lbl.setTextSize(13);
        lbl.setTypeface(null, Typeface.BOLD);
        lbl.setTextColor(getResources().getColor(R.color.text_secondary));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(4);
        target.addView(lbl, lp);
        return lbl;
    }

    private EditText createEdit(String val, String hint, int inputType) {
        EditText et = new EditText(this);
        et.setBackgroundResource(R.drawable.bg_input);
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        et.setText(val);
        et.setHint(hint);
        et.setInputType(inputType);
        et.setTextSize(15);
        et.setTextColor(getResources().getColor(R.color.text_primary));
        return et;
    }

    private LinearLayout.LayoutParams marginLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        return lp;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
