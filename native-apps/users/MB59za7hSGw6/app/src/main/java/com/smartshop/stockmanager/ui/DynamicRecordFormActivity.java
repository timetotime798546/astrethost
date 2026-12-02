package com.smartshop.stockmanager.ui;

import android.app.DatePickerDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.db.ShopRepository;
import com.smartshop.stockmanager.engine.DynamicFormGenerator;
import com.smartshop.stockmanager.model.CustomField;
import com.smartshop.stockmanager.model.Customer;
import com.smartshop.stockmanager.model.LedgerTransaction;
import com.smartshop.stockmanager.model.ModuleSetting;
import com.smartshop.stockmanager.model.Product;
import com.smartshop.stockmanager.util.FormatUtils;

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
    private DynamicFormGenerator coreFormGen;
    private DynamicFormGenerator customFormGen;

    // Transaction form controls
    private Spinner spTxType, spTxCustomer, spTxProduct;
    private EditText etTxQty, etTxAmount, etTxDate, etTxNote;
    private List<Customer> allCustomers = new ArrayList<Customer>();
    private List<Product> allProducts = new ArrayList<Product>();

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
            tvTitle.setText(isEdit ? t("ग्राहक संपादित करें", "Edit Customer") : t("नया ग्राहक जोड़ें", "Add Customer"));
            Customer existing = isEdit ? repo.getCustomerById(recordId) : null;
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
        } else {
            tvTitle.setText(isEdit ? t("लेन-देन संपादित करें", "Edit Transaction") : t("नया लेन-देन", "New Transaction"));
            LedgerTransaction existing = isEdit ? repo.getTransactionById(recordId) : null;
            buildTransactionCoreFields(existing);
            String targetMod = ShopRepository.mapTxTypeToModuleKey(
                    existing != null ? existing.getType() : (initialTxType != null ? initialTxType : LedgerTransaction.TYPE_UDHAR));
            List<CustomField> txFields = repo.getFieldsForModule(targetMod, true);
            customFormGen = new DynamicFormGenerator(this, isHindi, appSettings.currencySymbol);
            customFormGen.renderFields(layoutCustomFields, txFields,
                    existing != null ? existing.getCustomValues() : null, false);
        }
    }

    private void buildTransactionCoreFields(LedgerTransaction existing) {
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

        addLabel(t("लेन-देन का प्रकार *", "Transaction Type *"));
        spTxType = new Spinner(this);
        spTxType.setBackgroundResource(R.drawable.bg_input);
        spTxType.setPadding(dp(10), dp(10), dp(10), dp(10));
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, txTypes);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTxType.setAdapter(typeAdapter);
        String targetType = existing != null ? existing.getType()
                : (initialTxType != null ? initialTxType : LedgerTransaction.TYPE_UDHAR);
        for (int i = 0; i < txTypes.length; i++) {
            if (txTypes[i].equals(targetType)) {
                spTxType.setSelection(i);
                break;
            }
        }
        layoutCoreFields.addView(spTxType, marginLp());

        // Customer selector
        allCustomers = repo.getAllCustomers("", "ALL", null);
        List<String> custNames = new ArrayList<String>();
        custNames.add(t("-- ग्राहक चुनें (वैकल्पिक) --", "-- Select Customer (Optional) --"));
        for (int i = 0; i < allCustomers.size(); i++) {
            custNames.add(allCustomers.get(i).getName());
        }
        addLabel(t("ग्राहक", "Customer"));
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

        // Product selector
        allProducts = repo.getAllProducts("", false, null);
        List<String> prodNames = new ArrayList<String>();
        prodNames.add(t("-- सामान चुनें (वैकल्पिक) --", "-- Select Product (Optional) --"));
        for (int i = 0; i < allProducts.size(); i++) {
            Product p = allProducts.get(i);
            prodNames.add(p.getName() + " (Qty: " + FormatUtils.formatQty(p.getQuantity()) + ")");
        }
        addLabel(t("सामान (स्टॉक अपडेट के लिए)", "Product (Auto updates stock)"));
        spTxProduct = new Spinner(this);
        spTxProduct.setBackgroundResource(R.drawable.bg_input);
        spTxProduct.setPadding(dp(10), dp(10), dp(10), dp(10));
        ArrayAdapter<String> prodAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, prodNames);
        prodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTxProduct.setAdapter(prodAdapter);
        if (existing != null && existing.getProductId() > 0) {
            for (int i = 0; i < allProducts.size(); i++) {
                if (allProducts.get(i).getId() == existing.getProductId()) {
                    spTxProduct.setSelection(i + 1);
                    break;
                }
            }
        }
        layoutCoreFields.addView(spTxProduct, marginLp());

        addLabel(t("मात्रा (Quantity)", "Quantity"));
        etTxQty = createEdit(existing != null && existing.getQuantity() > 0 ? FormatUtils.formatQty(existing.getQuantity()) : "1",
                "1", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layoutCoreFields.addView(etTxQty, marginLp());

        addLabel(t("राशि (Amount) *", "Amount *"));
        etTxAmount = createEdit(existing != null ? FormatUtils.formatQty(existing.getAmount()) : "",
                "0.00", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layoutCoreFields.addView(etTxAmount, marginLp());

        spTxProduct.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0 && etTxAmount.getText().toString().trim().length() == 0) {
                    Product p = allProducts.get(position - 1);
                    double q = FormatUtils.parseDouble(etTxQty.getText().toString(), 1);
                    String tType = spTxType.getSelectedItem().toString();
                    double unitPrice = LedgerTransaction.TYPE_PURCHASE.equals(tType) ? p.getPurchasePrice() : p.getSellingPrice();
                    etTxAmount.setText(FormatUtils.formatQty(unitPrice * q));
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        addLabel(t("तारीख (Date)", "Date"));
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

        addLabel(t("नोट / विवरण", "Note / Description"));
        etTxNote = createEdit(existing != null ? existing.getNote() : "",
                t("नोट लिखें...", "Write note..."),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        layoutCoreFields.addView(etTxNote, marginLp());
    }

    private void handleSave() {
        if (ModuleSetting.MOD_CUSTOMERS.equals(moduleKey)) {
            if (!coreFormGen.validate()) return;
            Map<String, String> vals = coreFormGen.collectValues();
            String name = vals.get("core_cust_name");
            if (name == null || name.trim().length() == 0) {
                showToast(t("ग्राहक का नाम आवश्यक है", "Customer name is required"));
                return;
            }
            Customer c = recordId > 0 ? repo.getCustomerById(recordId) : new Customer();
            if (c == null) c = new Customer();
            c.setName(name);
            c.setMobile(vals.containsKey("core_cust_mobile") ? vals.get("core_cust_mobile") : c.getMobile());
            c.setAddress(vals.containsKey("core_cust_address") ? vals.get("core_cust_address") : c.getAddress());
            if (vals.containsKey("core_cust_opening")) {
                c.setOpeningBalance(FormatUtils.parseDouble(vals.get("core_cust_opening"), 0));
            }
            c.setCustomValues(vals);
            repo.saveCustomer(c);
            showToast(t("ग्राहक सहेजा गया", "Customer saved"));
            finish();
        } else if (ModuleSetting.MOD_PRODUCTS.equals(moduleKey)) {
            if (!coreFormGen.validate()) return;
            Map<String, String> vals = coreFormGen.collectValues();
            String name = vals.get("core_prod_name");
            if (name == null || name.trim().length() == 0) {
                showToast(t("सामान का नाम आवश्यक है", "Product name is required"));
                return;
            }
            Product p = recordId > 0 ? repo.getProductById(recordId) : new Product();
            if (p == null) p = new Product();
            p.setName(name);
            if (vals.containsKey("core_prod_code")) p.setCode(vals.get("core_prod_code"));
            if (vals.containsKey("core_prod_barcode")) p.setBarcode(vals.get("core_prod_barcode"));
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
            double amount = FormatUtils.parseDouble(etTxAmount.getText().toString(), 0);
            if (amount <= 0) {
                etTxAmount.setError(t("सही राशि दर्ज करें", "Enter valid amount"));
                etTxAmount.requestFocus();
                return;
            }
            if (customFormGen != null && !customFormGen.validate()) return;

            LedgerTransaction tx = recordId > 0 ? repo.getTransactionById(recordId) : new LedgerTransaction();
            if (tx == null) tx = new LedgerTransaction();
            tx.setType(spTxType.getSelectedItem().toString());
            int custIdx = spTxCustomer.getSelectedItemPosition();
            tx.setCustomerId(custIdx > 0 ? allCustomers.get(custIdx - 1).getId() : 0);
            int prodIdx = spTxProduct.getSelectedItemPosition();
            tx.setProductId(prodIdx > 0 ? allProducts.get(prodIdx - 1).getId() : 0);
            tx.setQuantity(tx.getProductId() > 0 ? FormatUtils.parseDouble(etTxQty.getText().toString(), 1) : 0);
            tx.setAmount(amount);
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

    private void addLabel(String text) {
        TextView lbl = new TextView(this);
        lbl.setText(text);
        lbl.setTextSize(13);
        lbl.setTypeface(null, Typeface.BOLD);
        lbl.setTextColor(getResources().getColor(R.color.text_secondary));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(4);
        layoutCoreFields.addView(lbl, lp);
    }

    private EditText createEdit(String val, String hint, int inputType) {
        EditText et = new EditText(this);
        et.setBackgroundResource(R.drawable.bg_input);
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        et.setText(val);
        et.setHint(hint);
        et.setInputType(inputType);
        et.setTextSize(15);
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
