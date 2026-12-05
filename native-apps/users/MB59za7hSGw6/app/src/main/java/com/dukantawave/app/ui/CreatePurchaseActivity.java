package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.db.ShopRepository;
import com.dukantawave.app.model.Product;
import com.dukantawave.app.model.Purchase;
import com.dukantawave.app.model.PurchaseItem;
import com.dukantawave.app.model.Supplier;
import com.dukantawave.app.util.FormatUtils;
import com.dukantawave.app.util.GstUtils;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class CreatePurchaseActivity extends BaseActivity {

    public static final String EXTRA_SUPPLIER_ID = "extra_supplier_id";
    public static final String EXTRA_PURCHASE_ID = "extra_purchase_id";

    private static final String[] PAY_MODES = new String[]{"Cash", "UPI", "Other"};
    private static final DecimalFormat DEC2 = new DecimalFormat("0.00");

    private long editPurchaseId = 0;
    private long presetSupplierId = 0;
    private String purchaseDate;
    private String paymentDate;

    private Spinner spSupplier, spSupplyType, spPricingMode, spPayMode;
    private EditText etInvoiceNo, etPaid, etPayNotes, etNotes;
    private Button btnPurchaseDate, btnPayDate;
    private LinearLayout layoutItems;
    private TextView tvNoItems, tvBreakup, tvGrandTotal, tvRemaining;
    private CheckBox cbRoundOff;

    private List<Supplier> suppliers = new ArrayList<Supplier>();
    private final List<PurchaseItem> items = new ArrayList<PurchaseItem>();
    private double currentGrandTotal = 0;
    private boolean userEditedPaid = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_purchase);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        editPurchaseId = getIntent().getLongExtra(EXTRA_PURCHASE_ID, 0);
        presetSupplierId = getIntent().getLongExtra(EXTRA_SUPPLIER_ID, 0);

        spSupplier = findViewById(R.id.spPurchaseSupplier);
        etInvoiceNo = findViewById(R.id.etPurchaseInvoiceNo);
        btnPurchaseDate = findViewById(R.id.btnPurchaseDate);
        spSupplyType = findViewById(R.id.spPurchaseSupplyType);
        spPricingMode = findViewById(R.id.spPurchasePricingMode);
        layoutItems = findViewById(R.id.layoutPurchaseItemsList);
        tvNoItems = findViewById(R.id.tvPurchaseNoItems);
        cbRoundOff = findViewById(R.id.cbPurchaseRoundOff);
        tvBreakup = findViewById(R.id.tvPurchaseBreakup);
        tvGrandTotal = findViewById(R.id.tvPurchaseGrandTotal);
        etPaid = findViewById(R.id.etPurchasePaid);
        tvRemaining = findViewById(R.id.tvPurchaseRemaining);
        spPayMode = findViewById(R.id.spPurchasePayMode);
        btnPayDate = findViewById(R.id.btnPurchasePayDate);
        etPayNotes = findViewById(R.id.etPurchasePayNotes);
        etNotes = findViewById(R.id.etPurchaseNotes);

        suppliers = repo.getAllSuppliers("");
        if (suppliers.isEmpty()) {
            showToast(t("कृपया पहले एक सप्लायर जोड़ें", "Please add a supplier first"));
            finish();
            return;
        }

        setupSpinners();
        setupListeners();

        TextView tvTitle = findViewById(R.id.tvCreatePurchaseTitle);
        if (editPurchaseId > 0) {
            tvTitle.setText(t("खरीद बिल संपादित करें", "Edit Purchase Entry"));
            Purchase existing = repo.getPurchaseById(editPurchaseId);
            if (existing == null) {
                finish();
                return;
            }
            loadExistingPurchase(existing);
        } else {
            tvTitle.setText(t("नई खरीद दर्ज करें", "New Purchase Entry"));
            purchaseDate = ShopRepository.todayIso();
            paymentDate = purchaseDate;
            btnPurchaseDate.setText(purchaseDate);
            btnPayDate.setText(paymentDate);
            if (presetSupplierId > 0) {
                for (int i = 0; i < suppliers.size(); i++) {
                    if (suppliers.get(i).getId() == presetSupplierId) {
                        spSupplier.setSelection(i);
                        break;
                    }
                }
            }
            spPricingMode.setSelection(GstUtils.PRICING_INCLUSIVE.equalsIgnoreCase(appSettings.gstPricingMode) ? 1 : 0);
            autoDetectSupplyType();
        }

        ((Button) findViewById(R.id.btnAddPurchaseExisting)).setText(t("+ मौजूदा सामान (स्टॉक +)", "+ Existing Product"));
        ((Button) findViewById(R.id.btnAddPurchaseManual)).setText(t("+ मैनुअल सामान", "+ Manual Product"));
        ((Button) findViewById(R.id.btnSavePurchase)).setText(t("खरीद सहेजें (Save Purchase)", "Save Purchase"));

        recalculateAndRender();
    }

    private void setupSpinners() {
        List<String> supLabels = new ArrayList<String>();
        for (int i = 0; i < suppliers.size(); i++) {
            Supplier s = suppliers.get(i);
            supLabels.add(s.getName() + (s.getGstin().length() > 0 ? " (" + s.getGstin() + ")" : ""));
        }
        ArrayAdapter<String> supAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, supLabels);
        supAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spSupplier.setAdapter(supAdapter);

        ArrayAdapter<String> supplyAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item,
                new String[]{
                        t("राज्य के भीतर (Intra: CGST+SGST)", "Intra-State (CGST + SGST)"),
                        t("अंतर-राज्यीय (Inter: IGST)", "Inter-State (IGST)")
                });
        supplyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spSupplyType.setAdapter(supplyAdapter);

        ArrayAdapter<String> priceAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item,
                new String[]{t("GST अलग (Exclusive)", "GST Exclusive"), t("GST शामिल (Inclusive)", "GST Inclusive")});
        priceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPricingMode.setAdapter(priceAdapter);

        ArrayAdapter<String> modeAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, PAY_MODES);
        modeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPayMode.setAdapter(modeAdapter);
    }

    private void setupListeners() {
        spSupplier.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (editPurchaseId <= 0) {
                    autoDetectSupplyType();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        spSupplyType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                recalculateAllItems();
                recalculateAndRender();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        spPricingMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                recalculateAllItems();
                recalculateAndRender();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnPurchaseDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDate(purchaseDate, new DatePickCb() {
                    @Override
                    public void onDate(String iso) {
                        purchaseDate = iso;
                        btnPurchaseDate.setText(iso);
                    }
                });
            }
        });

        btnPayDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDate(paymentDate, new DatePickCb() {
                    @Override
                    public void onDate(String iso) {
                        paymentDate = iso;
                        btnPayDate.setText(iso);
                    }
                });
            }
        });

        findViewById(R.id.btnAddPurchaseExisting).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPurchaseItemDialog(-1, false);
            }
        });

        findViewById(R.id.btnAddPurchaseManual).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPurchaseItemDialog(-1, true);
            }
        });

        cbRoundOff.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                recalculateAndRender();
            }
        });

        findViewById(R.id.btnPurchasePayFull).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                userEditedPaid = true;
                etPaid.setText(DEC2.format(currentGrandTotal));
                updatePayPreview();
            }
        });

        findViewById(R.id.btnPurchasePayZero).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                userEditedPaid = true;
                etPaid.setText("0");
                updatePayPreview();
            }
        });

        etPaid.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) userEditedPaid = true;
            }
        });

        etPaid.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePayPreview();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        findViewById(R.id.btnSavePurchase).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                savePurchase();
            }
        });
    }

    private void loadExistingPurchase(Purchase p) {
        for (int i = 0; i < suppliers.size(); i++) {
            if (suppliers.get(i).getId() == p.getSupplierId()) {
                spSupplier.setSelection(i);
                break;
            }
        }
        etInvoiceNo.setText(p.getInvoiceNumber());
        purchaseDate = p.getPurchaseDate().length() > 0 ? p.getPurchaseDate() : ShopRepository.todayIso();
        btnPurchaseDate.setText(purchaseDate);
        spSupplyType.setSelection(GstUtils.SUPPLY_INTER.equalsIgnoreCase(p.getSupplyType()) ? 1 : 0);
        spPricingMode.setSelection(GstUtils.PRICING_INCLUSIVE.equalsIgnoreCase(p.getGstPricingMode()) ? 1 : 0);
        cbRoundOff.setChecked(Math.abs(p.getRoundOff()) > 0.001);

        items.clear();
        items.addAll(p.getItems());

        userEditedPaid = true;
        etPaid.setText(DEC2.format(p.getAmountPaid()));
        for (int i = 0; i < PAY_MODES.length; i++) {
            if (PAY_MODES[i].equalsIgnoreCase(p.getPaymentMode())) {
                spPayMode.setSelection(i);
                break;
            }
        }
        paymentDate = p.getPaymentDate().length() > 0 ? p.getPaymentDate() : purchaseDate;
        btnPayDate.setText(paymentDate);
        etPayNotes.setText(p.getPaymentNotes());
        etNotes.setText(p.getNotes());
    }

    private void autoDetectSupplyType() {
        Supplier s = suppliers.get(spSupplier.getSelectedItemPosition());
        String detected = GstUtils.determineSupplyType(appSettings.shopState, s.getState(), s.getGstin());
        spSupplyType.setSelection(GstUtils.SUPPLY_INTER.equals(detected) ? 1 : 0);
    }

    private String getSupplyType() {
        return spSupplyType.getSelectedItemPosition() == 1 ? GstUtils.SUPPLY_INTER : GstUtils.SUPPLY_INTRA;
    }

    private String getPricingMode() {
        return spPricingMode.getSelectedItemPosition() == 1 ? GstUtils.PRICING_INCLUSIVE : GstUtils.PRICING_EXCLUSIVE;
    }

    private void showPurchaseItemDialog(final int editIndex, boolean defaultManual) {
        final List<Product> products = repo.getAllProducts("", false, null);
        final PurchaseItem editing = editIndex >= 0 ? items.get(editIndex) : null;

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_bill_item, null);
        final RadioGroup rgMode = view.findViewById(R.id.rgItemEntryMode);
        final RadioButton rbExisting = view.findViewById(R.id.rbExistingProduct);
        final RadioButton rbManual = view.findViewById(R.id.rbManualProduct);
        final LinearLayout layoutExisting = view.findViewById(R.id.layoutExistingPicker);
        final Spinner spProducts = view.findViewById(R.id.spDialogProducts);
        final TextView tvStockInfo = view.findViewById(R.id.tvDialogStockInfo);
        final EditText etName = view.findViewById(R.id.etDialogProductName);
        final EditText etHsn = view.findViewById(R.id.etDialogHsn);
        final EditText etQty = view.findViewById(R.id.etDialogQty);
        final EditText etRate = view.findViewById(R.id.etDialogRate);
        final EditText etDiscount = view.findViewById(R.id.etDialogDiscount);
        final Spinner spGstRate = view.findViewById(R.id.spDialogGstRate);
        final TextView tvPreview = view.findViewById(R.id.tvDialogLinePreview);

        rbExisting.setText(t("मौजूदा सामान", "Existing Product"));
        rbManual.setText(t("मैनुअल सामान", "Manual Product"));
        etHsn.setHint(t("HSN कोड (वैकल्पिक)", "HSN Code (Optional)"));
        etRate.setHint(t("खरीद दर (Purchase Rate ₹) *", "Purchase Rate (₹) *"));

        List<String> prodLabels = new ArrayList<String>();
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            prodLabels.add(p.getName() + " [" + FormatUtils.formatQty(p.getQuantity()) + "]");
        }
        if (prodLabels.isEmpty()) {
            prodLabels.add(t("-- कोई प्रोडक्ट नहीं --", "-- No inventory products --"));
        }
        ArrayAdapter<String> prodAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, prodLabels);
        prodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spProducts.setAdapter(prodAdapter);

        final List<Double> gstSlabs = GstUtils.parseGstRates(appSettings.gstRates);
        if (editing != null && !gstSlabs.contains(editing.getGstRate())) {
            gstSlabs.add(editing.getGstRate());
        }
        List<String> gstLabels = new ArrayList<String>();
        for (int i = 0; i < gstSlabs.size(); i++) {
            gstLabels.add("GST " + FormatUtils.formatQty(gstSlabs.get(i)) + "%");
        }
        ArrayAdapter<String> gstAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, gstLabels);
        gstAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spGstRate.setAdapter(gstAdapter);

        final Runnable updatePreview = new Runnable() {
            @Override
            public void run() {
                double q = FormatUtils.parseDouble(etQty.getText().toString(), 0);
                double r = FormatUtils.parseDouble(etRate.getText().toString(), 0);
                double d = FormatUtils.parseDouble(etDiscount.getText().toString(), 0);
                double gst = gstSlabs.get(spGstRate.getSelectedItemPosition());
                GstUtils.TaxBreakup tb = GstUtils.calculateLineTax(
                        q, r, d, gst, gst > 0.0001, getSupplyType(), getPricingMode());
                String sym = appSettings.currencySymbol;
                String taxSplit = GstUtils.SUPPLY_INTER.equals(getSupplyType())
                        ? "IGST: " + DEC2.format(tb.igstAmount)
                        : "CGST: " + DEC2.format(tb.cgstAmount) + " + SGST: " + DEC2.format(tb.sgstAmount);
                tvPreview.setText("Taxable: " + sym + " " + DEC2.format(tb.taxableAmount)
                        + " | " + taxSplit
                        + "\nLine Total: " + sym + " " + DEC2.format(tb.lineTotal));
            }
        };

        final Runnable syncModeUi = new Runnable() {
            @Override
            public void run() {
                boolean manual = rbManual.isChecked() || products.isEmpty();
                layoutExisting.setVisibility(manual ? View.GONE : View.VISIBLE);
                etName.setEnabled(manual);
                if (!manual && !products.isEmpty()) {
                    Product p = products.get(spProducts.getSelectedItemPosition());
                    tvStockInfo.setText(t("वर्तमान स्टॉक: ", "Current Stock: ")
                            + FormatUtils.formatQty(p.getQuantity())
                            + " | Buy Price: " + appSettings.currencySymbol + " " + DEC2.format(p.getPurchasePrice()));
                    if (editing == null || editing.getProductId() != p.getId()) {
                        etName.setText(p.getName());
                        if (etRate.getText().toString().trim().length() == 0 || editing == null) {
                            etRate.setText(DEC2.format(p.getPurchasePrice()));
                        }
                    }
                }
                updatePreview.run();
            }
        };

        if (editing != null) {
            boolean useManual = editing.isManual() || products.isEmpty();
            if (useManual) {
                rbManual.setChecked(true);
            } else {
                rbExisting.setChecked(true);
                for (int i = 0; i < products.size(); i++) {
                    if (products.get(i).getId() == editing.getProductId()) {
                        spProducts.setSelection(i);
                        break;
                    }
                }
            }
            etName.setText(editing.getProductName());
            etHsn.setText(editing.getHsnCode());
            etQty.setText(FormatUtils.formatQty(editing.getQuantity()));
            etRate.setText(DEC2.format(editing.getPurchaseRate()));
            etDiscount.setText(editing.getDiscount() > 0 ? DEC2.format(editing.getDiscount()) : "0");
            for (int i = 0; i < gstSlabs.size(); i++) {
                if (Math.abs(gstSlabs.get(i) - editing.getGstRate()) < 0.01) {
                    spGstRate.setSelection(i);
                    break;
                }
            }
        } else {
            if (defaultManual || products.isEmpty()) rbManual.setChecked(true);
            else rbExisting.setChecked(true);
            etQty.setText("1");
            etDiscount.setText("0");
            if (gstSlabs.contains(18.0)) spGstRate.setSelection(gstSlabs.indexOf(18.0));
        }

        rgMode.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.rbManualProduct && editing == null) etName.setText("");
                syncModeUi.run();
            }
        });

        spProducts.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view1, int position, long id) {
                if (!products.isEmpty() && rbExisting.isChecked()) {
                    Product p = products.get(position);
                    etName.setText(p.getName());
                    if (editing == null || editing.getProductId() != p.getId()) {
                        etRate.setText(DEC2.format(p.getPurchasePrice()));
                    }
                    syncModeUi.run();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        spGstRate.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view1, int position, long id) {
                updatePreview.run();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePreview.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        etQty.addTextChangedListener(watcher);
        etRate.addTextChangedListener(watcher);
        etDiscount.addTextChangedListener(watcher);
        syncModeUi.run();

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(editing != null ? t("आइटम संपादित करें", "Edit Purchase Item") : t("खरीद आइटम जोड़ें", "Add Purchase Item"))
                .setView(view)
                .setPositiveButton(t("जोड़ें", "Save Item"), null)
                .setNegativeButton(t("रद्द करें", "Cancel"), null)
                .create();
        dlg.show();

        dlg.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean isManual = rbManual.isChecked() || products.isEmpty();
                String name = etName.getText().toString().trim();
                double qty = FormatUtils.parseDouble(etQty.getText().toString(), -1);
                double rate = FormatUtils.parseDouble(etRate.getText().toString(), -1);
                double disc = Math.max(0, FormatUtils.parseDouble(etDiscount.getText().toString(), 0));

                if (name.length() == 0) {
                    showToast(t("प्रोडक्ट का नाम आवश्यक है", "Product name is required"));
                    return;
                }
                if (qty <= 0) {
                    showToast(t("सही मात्रा (Qty > 0) दर्ज करें", "Enter valid quantity (> 0)"));
                    return;
                }
                if (rate < 0) {
                    showToast(t("सही खरीद दर दर्ज करें", "Enter valid purchase rate"));
                    return;
                }

                long productId = 0;
                if (!isManual && !products.isEmpty()) {
                    Product p = products.get(spProducts.getSelectedItemPosition());
                    productId = p.getId();
                    name = p.getName();
                }

                double gstRate = gstSlabs.get(spGstRate.getSelectedItemPosition());
                PurchaseItem pi = editing != null ? editing : new PurchaseItem();
                pi.setManual(isManual);
                pi.setProductId(isManual ? 0 : productId);
                pi.setProductName(name);
                pi.setHsnCode(etHsn.getText().toString().trim());
                pi.setQuantity(qty);
                pi.setPurchaseRate(rate);
                pi.setDiscount(Math.min(disc, GstUtils.round2(qty * rate)));
                pi.setGstRate(gstRate);
                applyTaxToItem(pi);

                if (editIndex < 0) items.add(pi);
                recalculateAndRender();
                dlg.dismiss();
            }
        });
    }

    private void applyTaxToItem(PurchaseItem item) {
        boolean hasGst = item.getGstRate() > 0.0001;
        GstUtils.TaxBreakup tb = GstUtils.calculateLineTax(
                item.getQuantity(), item.getPurchaseRate(), item.getDiscount(),
                item.getGstRate(), hasGst, getSupplyType(), getPricingMode());
        item.setTaxableAmount(tb.taxableAmount);
        item.setCgstAmount(tb.cgstAmount);
        item.setSgstAmount(tb.sgstAmount);
        item.setIgstAmount(tb.igstAmount);
        item.setTotalGst(tb.totalGst);
        item.setLineTotal(tb.lineTotal);
    }

    private void recalculateAllItems() {
        for (int i = 0; i < items.size(); i++) {
            applyTaxToItem(items.get(i));
        }
    }

    private void recalculateAndRender() {
        layoutItems.removeAllViews();
        tvNoItems.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);

        boolean isInter = GstUtils.SUPPLY_INTER.equals(getSupplyType());
        String sym = appSettings.currencySymbol;
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(10 * density);

        double sumDisc = 0, sumTaxable = 0, sumCgst = 0, sumSgst = 0, sumIgst = 0, sumGst = 0, sumLines = 0;
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            PurchaseItem item = items.get(i);
            sumDisc += item.getDiscount();
            sumTaxable += item.getTaxableAmount();
            sumCgst += item.getCgstAmount();
            sumSgst += item.getSgstAmount();
            sumIgst += item.getIgstAmount();
            sumGst += item.getTotalGst();
            sumLines += item.getLineTotal();

            LinearLayout card = new LinearLayout(this);
            card.setBackgroundResource(R.drawable.bg_teal_soft);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Math.round(8 * density);
            card.setLayoutParams(lp);

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView tvTitle = new TextView(this);
            tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tvTitle.setText((i + 1) + ". " + item.getProductName() + (item.isManual() ? " [Manual]" : " [Stock +]"));
            tvTitle.setTextColor(getResources().getColor(R.color.text_primary));
            tvTitle.setTextSize(13.5f);
            tvTitle.setTypeface(null, Typeface.BOLD);

            TextView tvAmt = new TextView(this);
            tvAmt.setText(FormatUtils.formatCurrency(sym, item.getLineTotal()));
            tvAmt.setTextColor(getResources().getColor(R.color.primary_teal_dark));
            tvAmt.setTextSize(14f);
            tvAmt.setTypeface(null, Typeface.BOLD);

            top.addView(tvTitle);
            top.addView(tvAmt);

            StringBuilder meta = new StringBuilder();
            meta.append("Qty: ").append(FormatUtils.formatQty(item.getQuantity()))
                    .append(" x ").append(DEC2.format(item.getPurchaseRate()));
            if (item.getDiscount() > 0.009) meta.append(" | Disc: ").append(DEC2.format(item.getDiscount()));
            if (item.getHsnCode().length() > 0) meta.append(" | HSN: ").append(item.getHsnCode());
            meta.append("\nTaxable: ").append(DEC2.format(item.getTaxableAmount()))
                    .append(" | GST ").append(FormatUtils.formatQty(item.getGstRate())).append("%: ");
            if (isInter) {
                meta.append("IGST ").append(DEC2.format(item.getIgstAmount()));
            } else {
                meta.append("CGST ").append(DEC2.format(item.getCgstAmount()))
                        .append(" + SGST ").append(DEC2.format(item.getSgstAmount()));
            }

            TextView tvMeta = new TextView(this);
            tvMeta.setText(meta.toString());
            tvMeta.setTextColor(getResources().getColor(R.color.text_secondary));
            tvMeta.setTextSize(11.5f);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setGravity(Gravity.RIGHT);

            TextView btnEdit = new TextView(this);
            btnEdit.setText(t("संपादित करें", "Edit"));
            btnEdit.setTextColor(getResources().getColor(R.color.slate_blue));
            btnEdit.setTextSize(12f);
            btnEdit.setTypeface(null, Typeface.BOLD);
            btnEdit.setPadding(pad, 4, pad, 4);
            btnEdit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showPurchaseItemDialog(idx, items.get(idx).isManual());
                }
            });

            TextView btnRemove = new TextView(this);
            btnRemove.setText(t("हटाएं", "Remove"));
            btnRemove.setTextColor(getResources().getColor(R.color.udhar_red));
            btnRemove.setTextSize(12f);
            btnRemove.setTypeface(null, Typeface.BOLD);
            btnRemove.setPadding(pad, 4, 4, 4);
            btnRemove.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    items.remove(idx);
                    recalculateAndRender();
                }
            });

            actions.addView(btnEdit);
            actions.addView(btnRemove);

            card.addView(top);
            card.addView(tvMeta);
            card.addView(actions);
            layoutItems.addView(card);
        }

        double rawGrand = GstUtils.round2(sumLines);
        double roundOff = cbRoundOff.isChecked() ? GstUtils.round2(Math.round(rawGrand) - rawGrand) : 0;
        currentGrandTotal = GstUtils.round2(rawGrand + roundOff);

        StringBuilder sb = new StringBuilder();
        if (sumDisc > 0.009) {
            sb.append(t("कुल छूट: ", "Total Discount: "))
                    .append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumDisc))).append("\n");
        }
        sb.append("Taxable Amount: ").append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumTaxable))).append("\n");
        if (isInter) {
            sb.append("IGST: ").append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumIgst))).append("\n");
        } else {
            sb.append("CGST: ").append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumCgst)))
                    .append("  |  SGST: ").append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumSgst))).append("\n");
        }
        sb.append("Total GST: ").append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumGst)));
        if (Math.abs(roundOff) > 0.001) {
            sb.append("\nRound Off: ").append(DEC2.format(roundOff));
        }

        tvBreakup.setText(sb.toString());
        tvGrandTotal.setText(t("कुल खरीद राशि: ", "Grand Total: ") + FormatUtils.formatCurrency(sym, currentGrandTotal));

        if (!userEditedPaid && editPurchaseId <= 0) {
            etPaid.setText(DEC2.format(currentGrandTotal));
        }
        updatePayPreview();
    }

    private void updatePayPreview() {
        double paid = Math.max(0, FormatUtils.parseDouble(etPaid.getText().toString(), 0));
        double rem = GstUtils.round2(Math.max(0, currentGrandTotal - paid));
        String status = rem <= 0.009 ? Purchase.STATUS_PAID
                : (paid > 0.009 ? Purchase.STATUS_PARTIAL : Purchase.STATUS_UNPAID);
        tvRemaining.setText(t("देय बाकी: ", "Remaining Payable: ")
                + FormatUtils.formatCurrency(appSettings.currencySymbol, rem) + "   |   " + status);
        tvRemaining.setTextColor(getResources().getColor(
                rem > 0.009 ? R.color.udhar_red : R.color.jama_green));
    }

    private void savePurchase() {
        String invNo = etInvoiceNo.getText().toString().trim();
        if (invNo.length() == 0) {
            etInvoiceNo.setError(t("खरीद बिल नंबर आवश्यक है", "Purchase invoice number is required"));
            etInvoiceNo.requestFocus();
            return;
        }
        if (items.isEmpty()) {
            showToast(t("कृपया कम से कम एक आइटम जोड़ें", "Add at least one item"));
            return;
        }
        double paid = FormatUtils.parseDouble(etPaid.getText().toString(), 0);
        if (paid < 0) {
            showToast(t("भुगतान राशि शून्य से कम नहीं हो सकती", "Amount paid cannot be negative"));
            return;
        }

        Supplier sup = suppliers.get(spSupplier.getSelectedItemPosition());
        double sumDisc = 0, sumTaxable = 0, sumCgst = 0, sumSgst = 0, sumIgst = 0, sumGst = 0, sumLines = 0;
        for (int i = 0; i < items.size(); i++) {
            PurchaseItem it = items.get(i);
            sumDisc += it.getDiscount();
            sumTaxable += it.getTaxableAmount();
            sumCgst += it.getCgstAmount();
            sumSgst += it.getSgstAmount();
            sumIgst += it.getIgstAmount();
            sumGst += it.getTotalGst();
            sumLines += it.getLineTotal();
        }
        double rawGrand = GstUtils.round2(sumLines);
        double roundOff = cbRoundOff.isChecked() ? GstUtils.round2(Math.round(rawGrand) - rawGrand) : 0;
        double grand = GstUtils.round2(rawGrand + roundOff);

        Purchase p = new Purchase();
        p.setId(editPurchaseId);
        p.setSupplierId(sup.getId());
        p.setSupplierName(sup.getName());
        p.setSupplierGstin(sup.getGstin());
        p.setSupplierState(sup.getState());
        p.setInvoiceNumber(invNo);
        p.setPurchaseDate(purchaseDate);
        p.setSupplyType(getSupplyType());
        p.setGstPricingMode(getPricingMode());
        p.setTotalDiscount(GstUtils.round2(sumDisc));
        p.setTotalTaxable(GstUtils.round2(sumTaxable));
        p.setTotalCgst(GstUtils.round2(sumCgst));
        p.setTotalSgst(GstUtils.round2(sumSgst));
        p.setTotalIgst(GstUtils.round2(sumIgst));
        p.setTotalGst(GstUtils.round2(sumGst));
        p.setRoundOff(roundOff);
        p.setGrandTotal(grand);
        p.setAmountPaid(GstUtils.round2(paid));
        p.setPaymentMode(PAY_MODES[spPayMode.getSelectedItemPosition()]);
        p.setPaymentDate(paymentDate);
        p.setPaymentNotes(etPayNotes.getText().toString().trim());
        p.setNotes(etNotes.getText().toString().trim());
        p.setItems(items);

        try {
            repo.savePurchase(p);
            showToast(t("खरीद सफलतापूर्वक सहेजी गई!", "Purchase saved successfully!"));
            finish();
        } catch (Exception e) {
            showToast(e.getMessage() != null ? e.getMessage() : "Error saving purchase");
        }
    }

    private interface DatePickCb {
        void onDate(String iso);
    }

    private void pickDate(String initialIso, final DatePickCb cb) {
        Calendar cal = Calendar.getInstance();
        try {
            String[] p = initialIso.split("-");
            if (p.length == 3) {
                cal.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
            }
        } catch (Exception ignored) {
        }
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                cb.onDate(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth));
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }
}
