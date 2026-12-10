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
import com.dukantawave.app.model.Bill;
import com.dukantawave.app.model.BillItem;
import com.dukantawave.app.model.Customer;
import com.dukantawave.app.model.Product;
import com.dukantawave.app.util.BillPdfHelper;
import com.dukantawave.app.util.FormatUtils;
import com.dukantawave.app.util.GstUtils;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CreateBillActivity extends BaseActivity {

    public static final String EXTRA_BILL_ID = "extra_bill_id";
    public static final String EXTRA_BILL_TYPE = "extra_bill_type";

    private static final String[] PAY_MODES = new String[]{"Cash", "Online", "UPI", "Other"};
    private static final DecimalFormat DEC2 = new DecimalFormat("0.00");

    private long editBillId = 0;
    private String billType = Bill.TYPE_SIMPLE;
    private long selectedCustomerId = 0;
    private String billDate;
    private String paymentDate;

    private EditText etInvoiceNumber, etBillTime, etCustName, etCustMobile, etCustAddress, etCustGstin;
    private EditText etAmountPaid, etPaymentNotes, etBillNotes;
    private Button btnBillDate, btnPaymentDate;
    private TextView tvBillShopName, tvBillShopGstin, tvBillShopDetails;
    private TextView tvSelectedCustomerTag, tvSummaryBreakup, tvSummaryGrandTotal, tvSummaryWords;
    private TextView tvRemainingAndStatus, tvNoItemsHint;
    private Spinner spCustState, spSupplyType, spPricingMode, spPaymentMode;
    private LinearLayout layoutGstCustomerFields, layoutBillItemsList;
    private CheckBox cbRoundOff;

    private final List<BillItem> items = new ArrayList<BillItem>();
    private final Map<Long, Double> originalEditProductQty = new HashMap<Long, Double>();
    private BillPdfHelper.ShopSnapshot billShopSnapshot;
    private double currentGrandTotal = 0;
    private boolean userEditedAmountPaid = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_bill);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        editBillId = getIntent().getLongExtra(EXTRA_BILL_ID, 0);
        String passedType = getIntent().getStringExtra(EXTRA_BILL_TYPE);
        if (Bill.TYPE_GST.equals(passedType)) {
            billType = Bill.TYPE_GST;
        } else {
            billType = Bill.TYPE_SIMPLE;
        }

        tvBillShopName = findViewById(R.id.tvBillShopName);
        tvBillShopGstin = findViewById(R.id.tvBillShopGstin);
        tvBillShopDetails = findViewById(R.id.tvBillShopDetails);
        TextView lblBillShopHeader = findViewById(R.id.lblBillShopHeader);
        lblBillShopHeader.setText(editBillId > 0
                ? t("दुकान का विवरण (बिल में सहेजा गया)", "Shop Details (Saved on Bill)")
                : t("दुकान का विवरण (स्वतः लोड)", "Shop Details (Auto-loaded)"));

        etInvoiceNumber = findViewById(R.id.etInvoiceNumber);
        btnBillDate = findViewById(R.id.btnBillDate);
        etBillTime = findViewById(R.id.etBillTime);
        tvSelectedCustomerTag = findViewById(R.id.tvSelectedCustomerTag);
        etCustName = findViewById(R.id.etCustName);
        etCustMobile = findViewById(R.id.etCustMobile);
        etCustAddress = findViewById(R.id.etCustAddress);
        etCustGstin = findViewById(R.id.etCustGstin);
        spCustState = findViewById(R.id.spCustState);
        spSupplyType = findViewById(R.id.spSupplyType);
        spPricingMode = findViewById(R.id.spPricingMode);
        layoutGstCustomerFields = findViewById(R.id.layoutGstCustomerFields);
        layoutBillItemsList = findViewById(R.id.layoutBillItemsList);
        tvNoItemsHint = findViewById(R.id.tvNoItemsHint);
        cbRoundOff = findViewById(R.id.cbBillRoundOff);
        tvSummaryBreakup = findViewById(R.id.tvSummaryBreakup);
        tvSummaryGrandTotal = findViewById(R.id.tvSummaryGrandTotal);
        tvSummaryWords = findViewById(R.id.tvSummaryWords);
        etAmountPaid = findViewById(R.id.etAmountPaid);
        tvRemainingAndStatus = findViewById(R.id.tvRemainingAndStatus);
        spPaymentMode = findViewById(R.id.spPaymentMode);
        btnPaymentDate = findViewById(R.id.btnPaymentDate);
        etPaymentNotes = findViewById(R.id.etPaymentNotes);
        etBillNotes = findViewById(R.id.etBillNotes);

        setupSpinners();
        setupListeners();

        if (editBillId > 0) {
            Bill existing = repo.getBillById(editBillId);
            if (existing == null) {
                showToast(t("बिल नहीं मिला", "Bill not found"));
                finish();
                return;
            }
            billType = existing.getBillType();
            loadExistingBill(existing);
            billShopSnapshot = BillPdfHelper.resolveShopSnapshot(existing, appSettings);
        } else {
            billDate = ShopRepository.todayIso();
            paymentDate = billDate;
            btnBillDate.setText(billDate);
            btnPaymentDate.setText(paymentDate);
            etBillTime.setText(ShopRepository.nowTimeStr());
            String prefix = Bill.TYPE_GST.equals(billType) ? appSettings.gstBillPrefix : appSettings.billPrefix;
            etInvoiceNumber.setText(repo.generateNextInvoiceNumber(billType, prefix));
            for (int i = 0; i < GstUtils.INDIAN_STATES.length; i++) {
                if (GstUtils.INDIAN_STATES[i].equalsIgnoreCase(appSettings.shopState)) {
                    spCustState.setSelection(i);
                    break;
                }
            }
            spPricingMode.setSelection(GstUtils.PRICING_INCLUSIVE.equalsIgnoreCase(appSettings.gstPricingMode) ? 1 : 0);
            billShopSnapshot = BillPdfHelper.resolveShopSnapshot(null, appSettings);
        }

        bindShopPreviewCard();
        configureModeVisibility();
        recalculateAndRender();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (editBillId <= 0 && !isFinishing()) {
            billShopSnapshot = BillPdfHelper.resolveShopSnapshot(null, appSettings);
            bindShopPreviewCard();
        }
    }

    private void bindShopPreviewCard() {
        if (billShopSnapshot == null) {
            billShopSnapshot = BillPdfHelper.resolveShopSnapshot(null, appSettings);
        } else if (editBillId <= 0) {
            billShopSnapshot = BillPdfHelper.resolveShopSnapshot(null, appSettings);
        }
        tvBillShopName.setText(billShopSnapshot.shopName);
        if (billShopSnapshot.shopGstin != null && billShopSnapshot.shopGstin.trim().length() > 0) {
            tvBillShopGstin.setVisibility(View.VISIBLE);
            tvBillShopGstin.setText("GSTIN: " + billShopSnapshot.shopGstin.trim());
        } else {
            tvBillShopGstin.setVisibility(View.GONE);
        }
        String details = BillPdfHelper.formatShopDetailsBlock(billShopSnapshot, isHindi);
        if (details.length() > 0) {
            tvBillShopDetails.setVisibility(View.VISIBLE);
            tvBillShopDetails.setText(details);
        } else {
            tvBillShopDetails.setVisibility(View.GONE);
        }
    }

    private void setupSpinners() {
        ArrayAdapter<String> stateAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, GstUtils.INDIAN_STATES);
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCustState.setAdapter(stateAdapter);

        String[] supplies = new String[]{
                t("राज्य के भीतर (Intra: CGST+SGST)", "Intra-State (CGST + SGST)"),
                t("अंतर-राज्यीय (Inter: IGST)", "Inter-State (IGST)")
        };
        ArrayAdapter<String> supAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, supplies);
        supAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spSupplyType.setAdapter(supAdapter);

        String[] pricing = new String[]{
                t("GST अलग (Exclusive)", "GST Exclusive"),
                t("GST शामिल (Inclusive)", "GST Inclusive")
        };
        ArrayAdapter<String> priceAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, pricing);
        priceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPricingMode.setAdapter(priceAdapter);

        ArrayAdapter<String> modeAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, PAY_MODES);
        modeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPaymentMode.setAdapter(modeAdapter);
    }

    private void setupListeners() {
        findViewById(R.id.btnPickExistingCustomer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCustomerPickerDialog();
            }
        });

        tvSelectedCustomerTag.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedCustomerId = 0;
                tvSelectedCustomerTag.setVisibility(View.GONE);
                showToast(t("मैनुअल ग्राहक मोड (खाता लिंक हटाया गया)", "Manual customer mode (customer unlinked)"));
            }
        });

        btnBillDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePicker(billDate, new DateChosen() {
                    @Override
                    public void onPicked(String iso) {
                        billDate = iso;
                        btnBillDate.setText(iso);
                    }
                });
            }
        });

        btnPaymentDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePicker(paymentDate, new DateChosen() {
                    @Override
                    public void onPicked(String iso) {
                        paymentDate = iso;
                        btnPaymentDate.setText(iso);
                    }
                });
            }
        });

        etCustGstin.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s != null && s.length() >= 2) {
                    String matchedState = GstUtils.findStateByGstin(s.toString());
                    if (matchedState.length() > 0) {
                        for (int i = 0; i < GstUtils.INDIAN_STATES.length; i++) {
                            if (GstUtils.INDIAN_STATES[i].equals(matchedState)) {
                                spCustState.setSelection(i);
                                break;
                            }
                        }
                    }
                    autoDetectSupplyType();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        spCustState.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                autoDetectSupplyType();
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

        findViewById(R.id.btnAddExistingItem).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showItemDialog(-1, false);
            }
        });

        findViewById(R.id.btnAddManualItem).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showItemDialog(-1, true);
            }
        });

        cbRoundOff.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                recalculateAndRender();
            }
        });

        findViewById(R.id.btnPayFull).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                userEditedAmountPaid = true;
                etAmountPaid.setText(DEC2.format(currentGrandTotal));
                updatePaymentPreview();
            }
        });

        findViewById(R.id.btnPayZero).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                userEditedAmountPaid = true;
                etAmountPaid.setText("0");
                updatePaymentPreview();
            }
        });

        etAmountPaid.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePaymentPreview();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        etAmountPaid.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    userEditedAmountPaid = true;
                }
            }
        });

        Button btnSave = findViewById(R.id.btnSaveBill);
        btnSave.setText(t("बिल सहेजें (Save Bill)", "Save Bill"));
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveBill();
            }
        });
    }

    private void loadExistingBill(Bill b) {
        etInvoiceNumber.setText(b.getInvoiceNumber());
        billDate = b.getBillDate().length() > 0 ? b.getBillDate() : ShopRepository.todayIso();
        btnBillDate.setText(billDate);
        etBillTime.setText(b.getBillTime());
        selectedCustomerId = b.getCustomerId();
        if (selectedCustomerId > 0) {
            tvSelectedCustomerTag.setVisibility(View.VISIBLE);
            tvSelectedCustomerTag.setText(t("लिंक ग्राहक: ", "Linked Customer: ")
                    + b.getCustomerName() + t(" (हटाने के लिए टैप करें)", " (Tap to unlink)"));
        }
        etCustName.setText(b.getCustomerName());
        etCustMobile.setText(b.getCustomerMobile());
        etCustAddress.setText(b.getCustomerAddress());
        etCustGstin.setText(b.getCustomerGstin());

        for (int i = 0; i < GstUtils.INDIAN_STATES.length; i++) {
            if (GstUtils.INDIAN_STATES[i].equalsIgnoreCase(b.getCustomerState())) {
                spCustState.setSelection(i);
                break;
            }
        }
        spSupplyType.setSelection(GstUtils.SUPPLY_INTER.equalsIgnoreCase(b.getSupplyType()) ? 1 : 0);
        spPricingMode.setSelection(GstUtils.PRICING_INCLUSIVE.equalsIgnoreCase(b.getGstPricingMode()) ? 1 : 0);
        cbRoundOff.setChecked(Math.abs(b.getRoundOff()) > 0.001);

        items.clear();
        originalEditProductQty.clear();
        for (int i = 0; i < b.getItems().size(); i++) {
            BillItem it = b.getItems().get(i);
            items.add(it);
            if (!it.isManual() && it.getProductId() > 0) {
                Double prev = originalEditProductQty.get(it.getProductId());
                originalEditProductQty.put(it.getProductId(), (prev != null ? prev : 0.0) + it.getQuantity());
            }
        }

        userEditedAmountPaid = true;
        etAmountPaid.setText(DEC2.format(b.getAmountPaid()));
        for (int i = 0; i < PAY_MODES.length; i++) {
            if (PAY_MODES[i].equalsIgnoreCase(b.getPaymentMode())) {
                spPaymentMode.setSelection(i);
                break;
            }
        }
        paymentDate = b.getPaymentDate().length() > 0 ? b.getPaymentDate() : billDate;
        btnPaymentDate.setText(paymentDate);
        etPaymentNotes.setText(b.getPaymentNotes());
        etBillNotes.setText(b.getNotes());
    }

    private void configureModeVisibility() {
        TextView tvTitle = findViewById(R.id.tvCreateBillTitle);
        TextView tvBadge = findViewById(R.id.tvCreateBillBadge);
        boolean isGst = Bill.TYPE_GST.equals(billType);
        if (editBillId > 0) {
            tvTitle.setText(isGst ? t("GST बिल संपादित करें", "Edit GST Bill") : t("सादा बिल संपादित करें", "Edit Simple Bill"));
        } else {
            tvTitle.setText(isGst ? t("नया GST बिल", "New GST Bill") : t("नया सादा बिल", "New Simple Bill"));
        }
        tvBadge.setText(isGst ? "GST INVOICE" : "SIMPLE BILL");
        layoutGstCustomerFields.setVisibility(isGst ? View.VISIBLE : View.GONE);
        tvSummaryWords.setVisibility(isGst ? View.VISIBLE : View.GONE);

        ((Button) findViewById(R.id.btnPickExistingCustomer)).setText(t("ग्राहक चुनें", "Select Existing"));
        ((Button) findViewById(R.id.btnAddExistingItem)).setText(t("+ मौजूदा सामान", "+ Existing Product"));
        ((Button) findViewById(R.id.btnAddManualItem)).setText(t("+ मैनुअल सामान", "+ Manual Product"));
    }

    private void autoDetectSupplyType() {
        if (!Bill.TYPE_GST.equals(billType)) return;
        String custState = spCustState.getSelectedItem() != null ? spCustState.getSelectedItem().toString() : "";
        String custGstin = etCustGstin.getText().toString().trim();
        String detected = GstUtils.determineSupplyType(appSettings.shopState, custState, custGstin);
        int targetPos = GstUtils.SUPPLY_INTER.equals(detected) ? 1 : 0;
        if (spSupplyType.getSelectedItemPosition() != targetPos) {
            spSupplyType.setSelection(targetPos);
        }
    }

    private String getCurrentSupplyType() {
        return spSupplyType.getSelectedItemPosition() == 1 ? GstUtils.SUPPLY_INTER : GstUtils.SUPPLY_INTRA;
    }

    private String getCurrentPricingMode() {
        return spPricingMode.getSelectedItemPosition() == 1 ? GstUtils.PRICING_INCLUSIVE : GstUtils.PRICING_EXCLUSIVE;
    }

    private void showCustomerPickerDialog() {
        final List<Customer> customers = repo.getAllCustomers("", "ALL", null);
        if (customers.isEmpty()) {
            showToast(t("कोई ग्राहक सहेजा नहीं गया है। नीचे नाम लिखें।", "No saved customers yet. Enter details manually below."));
            return;
        }
        String[] labels = new String[customers.size() + 1];
        labels[0] = t("-- मैनुअल / नया ग्राहक (लिंक हटाएं) --", "-- Manual / Walk-in Customer (Clear Link) --");
        for (int i = 0; i < customers.size(); i++) {
            Customer c = customers.get(i);
            labels[i + 1] = c.getName() + (c.getMobile().length() > 0 ? " (" + c.getMobile() + ")" : "");
        }
        new AlertDialog.Builder(this)
                .setTitle(t("ग्राहक चुनें", "Select Customer"))
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            selectedCustomerId = 0;
                            tvSelectedCustomerTag.setVisibility(View.GONE);
                        } else {
                            Customer c = customers.get(which - 1);
                            selectedCustomerId = c.getId();
                            etCustName.setText(c.getName());
                            etCustMobile.setText(c.getMobile());
                            etCustAddress.setText(c.getAddress());
                            tvSelectedCustomerTag.setVisibility(View.VISIBLE);
                            tvSelectedCustomerTag.setText(t("लिंक ग्राहक: ", "Linked Customer: ")
                                    + c.getName() + t(" (हटाने के लिए टैप करें)", " (Tap to unlink)"));
                        }
                    }
                })
                .show();
    }

    private void showItemDialog(final int editIndex, boolean defaultManual) {
        final boolean isGst = Bill.TYPE_GST.equals(billType);
        final List<Product> products = repo.getAllProducts("", false, null);
        final BillItem editingItem = editIndex >= 0 ? items.get(editIndex) : null;

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_bill_item, null);
        final RadioGroup rgMode = view.findViewById(R.id.rgItemEntryMode);
        final RadioButton rbExisting = view.findViewById(R.id.rbExistingProduct);
        final RadioButton rbManual = view.findViewById(R.id.rbManualProduct);
        final LinearLayout layoutExisting = view.findViewById(R.id.layoutExistingPicker);
        final Spinner spProducts = view.findViewById(R.id.spDialogProducts);
        final TextView tvStockInfo = view.findViewById(R.id.tvDialogStockInfo);
        final EditText etName = view.findViewById(R.id.etDialogProductName);
        final EditText etImei1 = view.findViewById(R.id.etDialogImei1);
        final EditText etImei2 = view.findViewById(R.id.etDialogImei2);
        final EditText etHsn = view.findViewById(R.id.etDialogHsn);
        final EditText etQty = view.findViewById(R.id.etDialogQty);
        final EditText etRate = view.findViewById(R.id.etDialogRate);
        final EditText etDiscount = view.findViewById(R.id.etDialogDiscount);
        final Spinner spGstRate = view.findViewById(R.id.spDialogGstRate);
        final TextView tvPreview = view.findViewById(R.id.tvDialogLinePreview);

        rbExisting.setText(t("मौजूदा सामान", "Existing Product"));
        rbManual.setText(t("मैनुअल सामान", "Manual Product"));
        etImei1.setHint(t("IMEI 1 (वैकल्पिक)", "IMEI 1 (Optional)"));
        etImei2.setHint(t("IMEI 2 (वैकल्पिक)", "IMEI 2 (Optional)"));
        etHsn.setVisibility(isGst ? View.VISIBLE : View.GONE);
        spGstRate.setVisibility(isGst ? View.VISIBLE : View.GONE);

        // Setup product dropdown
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

        // Setup GST rate dropdown
        final List<Double> gstSlabs = GstUtils.parseGstRates(appSettings.gstRates);
        if (editingItem != null && !gstSlabs.contains(editingItem.getGstRate())) {
            gstSlabs.add(editingItem.getGstRate());
        }
        List<String> gstLabels = new ArrayList<String>();
        for (int i = 0; i < gstSlabs.size(); i++) {
            gstLabels.add("GST " + FormatUtils.formatQty(gstSlabs.get(i)) + "%");
        }
        ArrayAdapter<String> gstAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, gstLabels);
        gstAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spGstRate.setAdapter(gstAdapter);

        final long[] lastSelectedProductId = new long[]{ -1L };

        final Runnable updateDialogPreview = new Runnable() {
            @Override
            public void run() {
                double q = FormatUtils.parseDouble(etQty.getText().toString(), 0);
                double r = FormatUtils.parseDouble(etRate.getText().toString(), 0);
                double d = FormatUtils.parseDouble(etDiscount.getText().toString(), 0);
                double gst = isGst ? gstSlabs.get(spGstRate.getSelectedItemPosition()) : 0;
                GstUtils.TaxBreakup tb = GstUtils.calculateLineTax(
                        q, r, d, gst, isGst, getCurrentSupplyType(), getCurrentPricingMode());
                String sym = appSettings.currencySymbol;
                if (isGst) {
                    String taxSplit = GstUtils.SUPPLY_INTER.equals(getCurrentSupplyType())
                            ? "IGST: " + DEC2.format(tb.igstAmount)
                            : "CGST: " + DEC2.format(tb.cgstAmount) + " + SGST: " + DEC2.format(tb.sgstAmount);
                    tvPreview.setText("Taxable: " + sym + " " + DEC2.format(tb.taxableAmount)
                            + " | " + taxSplit
                            + "\nLine Total: " + sym + " " + DEC2.format(tb.lineTotal));
                } else {
                    tvPreview.setText("Line Total: " + sym + " " + DEC2.format(tb.lineTotal));
                }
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
                    double extraBack = originalEditProductQty.containsKey(p.getId()) ? originalEditProductQty.get(p.getId()) : 0;
                    double effectiveAvail = p.getQuantity() + extraBack;
                    tvStockInfo.setText(t("उपलब्ध स्टॉक: ", "Available Stock: ") + FormatUtils.formatQty(effectiveAvail)
                            + " | Price: " + appSettings.currencySymbol + " " + DEC2.format(p.getSellingPrice()));
                    if (editingItem == null || editingItem.getProductId() != p.getId()) {
                        etName.setText(p.getName());
                        if (etRate.getText().toString().trim().length() == 0 || editingItem == null) {
                            etRate.setText(DEC2.format(p.getSellingPrice()));
                        }
                    }
                }
                updateDialogPreview.run();
            }
        };

        if (editingItem != null) {
            boolean useManual = editingItem.isManual() || products.isEmpty();
            if (useManual) {
                rbManual.setChecked(true);
            } else {
                rbExisting.setChecked(true);
                for (int i = 0; i < products.size(); i++) {
                    if (products.get(i).getId() == editingItem.getProductId()) {
                        spProducts.setSelection(i);
                        lastSelectedProductId[0] = products.get(i).getId();
                        break;
                    }
                }
            }
            etName.setText(editingItem.getProductName());
            etImei1.setText(editingItem.getImei1());
            etImei2.setText(editingItem.getImei2());
            etHsn.setText(editingItem.getHsnSac());
            etQty.setText(FormatUtils.formatQty(editingItem.getQuantity()));
            etRate.setText(DEC2.format(editingItem.getRate()));
            etDiscount.setText(editingItem.getDiscount() > 0 ? DEC2.format(editingItem.getDiscount()) : "0");
            for (int i = 0; i < gstSlabs.size(); i++) {
                if (Math.abs(gstSlabs.get(i) - editingItem.getGstRate()) < 0.01) {
                    spGstRate.setSelection(i);
                    break;
                }
            }
        } else {
            if (defaultManual || products.isEmpty()) {
                rbManual.setChecked(true);
            } else {
                rbExisting.setChecked(true);
                Product firstProd = products.get(0);
                lastSelectedProductId[0] = firstProd.getId();
                etName.setText(firstProd.getName());
                etRate.setText(DEC2.format(firstProd.getSellingPrice()));
                etImei1.setText(firstProd.getImei1());
                etImei2.setText(firstProd.getImei2());
            }
            etQty.setText("1");
            etDiscount.setText("0");
            if (isGst && gstSlabs.contains(18.0)) {
                spGstRate.setSelection(gstSlabs.indexOf(18.0));
            }
        }

        rgMode.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.rbManualProduct) {
                    lastSelectedProductId[0] = -1L;
                    if (editingItem == null) {
                        etName.setText("");
                        etImei1.setText("");
                        etImei2.setText("");
                    }
                } else if (checkedId == R.id.rbExistingProduct && !products.isEmpty()) {
                    Product p = products.get(spProducts.getSelectedItemPosition());
                    if (p.getId() != lastSelectedProductId[0]) {
                        lastSelectedProductId[0] = p.getId();
                        etName.setText(p.getName());
                        etRate.setText(DEC2.format(p.getSellingPrice()));
                        etImei1.setText(p.getImei1());
                        etImei2.setText(p.getImei2());
                    }
                }
                syncModeUi.run();
            }
        });

        spProducts.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view1, int position, long id) {
                if (!products.isEmpty() && rbExisting.isChecked()) {
                    Product p = products.get(position);
                    if (p.getId() != lastSelectedProductId[0]) {
                        lastSelectedProductId[0] = p.getId();
                        etName.setText(p.getName());
                        etRate.setText(DEC2.format(p.getSellingPrice()));
                        etImei1.setText(p.getImei1());
                        etImei2.setText(p.getImei2());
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
                updateDialogPreview.run();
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
                updateDialogPreview.run();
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
                .setTitle(editingItem != null ? t("आइटम संपादित करें", "Edit Item") : t("बिल में आइटम जोड़ें", "Add Bill Item"))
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
                String itemImei1 = etImei1.getText().toString().trim();
                String itemImei2 = etImei2.getText().toString().trim();
                double qty = FormatUtils.parseDouble(etQty.getText().toString(), -1);
                double rate = FormatUtils.parseDouble(etRate.getText().toString(), -1);
                double disc = FormatUtils.parseDouble(etDiscount.getText().toString(), 0);
                if (disc < 0) disc = 0;

                if (name.length() == 0) {
                    showToast(t("कृपया प्रोडक्ट का नाम लिखें", "Product name is required"));
                    return;
                }
                if (itemImei1.length() > 0 && !itemImei1.matches("[0-9]{15}")) {
                    etImei1.setError(t("IMEI 1 ठीक 15 अंकों का होना चाहिए (या खाली छोड़ें)",
                            "IMEI 1 must be exactly 15 digits (or leave empty)"));
                    etImei1.requestFocus();
                    return;
                }
                if (itemImei2.length() > 0 && !itemImei2.matches("[0-9]{15}")) {
                    etImei2.setError(t("IMEI 2 ठीक 15 अंकों का होना चाहिए (या खाली छोड़ें)",
                            "IMEI 2 must be exactly 15 digits (or leave empty)"));
                    etImei2.requestFocus();
                    return;
                }
                if (qty <= 0) {
                    showToast(t("सही मात्रा (Qty > 0) दर्ज करें", "Enter valid quantity (> 0)"));
                    return;
                }
                if (rate < 0) {
                    showToast(t("सही दर (Rate >= 0) दर्ज करें", "Enter valid selling rate"));
                    return;
                }

                long productId = 0;
                if (!isManual && !products.isEmpty()) {
                    Product selectedProd = products.get(spProducts.getSelectedItemPosition());
                    productId = selectedProd.getId();
                    name = selectedProd.getName();

                    // Validate cumulative qty across all existing lines for same product
                    double usedInOtherRows = 0;
                    for (int i = 0; i < items.size(); i++) {
                        if (i == editIndex) continue;
                        BillItem other = items.get(i);
                        if (!other.isManual() && other.getProductId() == productId) {
                            usedInOtherRows += other.getQuantity();
                        }
                    }
                    double prevEditQty = originalEditProductQty.containsKey(productId) ? originalEditProductQty.get(productId) : 0;
                    double maxAllowed = selectedProd.getQuantity() + prevEditQty;
                    if (qty + usedInOtherRows > maxAllowed + 0.0001) {
                        showToast(t("स्टॉक कम है! उपलब्ध: ", "Insufficient stock! Available: ")
                                + FormatUtils.formatQty(Math.max(0, maxAllowed - usedInOtherRows)));
                        return;
                    }
                }

                double gstRate = isGst ? gstSlabs.get(spGstRate.getSelectedItemPosition()) : 0;
                BillItem bi = editingItem != null ? editingItem : new BillItem();
                bi.setManual(isManual);
                bi.setProductId(isManual ? 0 : productId);
                bi.setProductName(name);
                bi.setImei1(itemImei1);
                bi.setImei2(itemImei2);
                bi.setHsnSac(isGst ? etHsn.getText().toString().trim() : "");
                bi.setQuantity(qty);
                bi.setRate(rate);
                bi.setDiscount(Math.min(disc, GstUtils.round2(qty * rate)));
                bi.setGstRate(gstRate);
                applyTaxToItem(bi);

                if (editIndex < 0) {
                    items.add(bi);
                }
                recalculateAndRender();
                dlg.dismiss();
            }
        });
    }

    private void applyTaxToItem(BillItem item) {
        boolean isGst = Bill.TYPE_GST.equals(billType);
        GstUtils.TaxBreakup tb = GstUtils.calculateLineTax(
                item.getQuantity(), item.getRate(), item.getDiscount(),
                item.getGstRate(), isGst, getCurrentSupplyType(), getCurrentPricingMode());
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
        layoutBillItemsList.removeAllViews();
        tvNoItemsHint.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);

        boolean isGst = Bill.TYPE_GST.equals(billType);
        boolean isInter = GstUtils.SUPPLY_INTER.equals(getCurrentSupplyType());
        String sym = appSettings.currencySymbol;
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(10 * density);

        double sumDiscount = 0;
        double sumTaxable = 0;
        double sumCgst = 0;
        double sumSgst = 0;
        double sumIgst = 0;
        double sumGst = 0;
        double sumLines = 0;

        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            BillItem item = items.get(i);
            sumDiscount += item.getDiscount();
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
            tvTitle.setText((i + 1) + ". " + item.getProductName()
                    + (item.isManual() ? " [Manual]" : " [Stock]"));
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
                    .append(" x ").append(DEC2.format(item.getRate()));
            if (item.getDiscount() > 0.009) {
                meta.append("  |  Disc: ").append(DEC2.format(item.getDiscount()));
            }
            if (isGst) {
                if (item.getHsnSac().length() > 0) {
                    meta.append("  |  HSN: ").append(item.getHsnSac());
                }
                meta.append("\nTaxable: ").append(DEC2.format(item.getTaxableAmount()))
                        .append("  |  GST ").append(FormatUtils.formatQty(item.getGstRate())).append("%: ");
                if (isInter) {
                    meta.append("IGST ").append(DEC2.format(item.getIgstAmount()));
                } else {
                    meta.append("CGST ").append(DEC2.format(item.getCgstAmount()))
                            .append(" + SGST ").append(DEC2.format(item.getSgstAmount()));
                }
            }

            TextView tvMeta = new TextView(this);
            tvMeta.setText(meta.toString());
            tvMeta.setTextColor(getResources().getColor(R.color.text_secondary));
            tvMeta.setTextSize(11.5f);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setGravity(Gravity.RIGHT);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            alp.topMargin = Math.round(4 * density);
            actions.setLayoutParams(alp);

            TextView btnEdit = new TextView(this);
            btnEdit.setText(t("संपादित करें", "Edit"));
            btnEdit.setTextColor(getResources().getColor(R.color.slate_blue));
            btnEdit.setTextSize(12f);
            btnEdit.setTypeface(null, Typeface.BOLD);
            btnEdit.setPadding(pad, 4, pad, 4);
            btnEdit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showItemDialog(idx, items.get(idx).isManual());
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
            if (item.getImei1().length() > 0 || item.getImei2().length() > 0) {
                StringBuilder imeiTxt = new StringBuilder();
                if (item.getImei1().length() > 0) {
                    imeiTxt.append("IMEI 1: ").append(item.getImei1());
                }
                if (item.getImei2().length() > 0) {
                    if (imeiTxt.length() > 0) imeiTxt.append("\n");
                    imeiTxt.append("IMEI 2: ").append(item.getImei2());
                }
                TextView tvImei = new TextView(this);
                tvImei.setText(imeiTxt.toString());
                tvImei.setTextColor(getResources().getColor(R.color.primary_teal_dark));
                tvImei.setTextSize(11.5f);
                tvImei.setTypeface(null, Typeface.BOLD);
                tvImei.setPadding(0, Math.round(2 * density), 0, Math.round(2 * density));
                card.addView(tvImei);
            }
            card.addView(tvMeta);
            card.addView(actions);
            layoutBillItemsList.addView(card);
        }

        double rawGrand = GstUtils.round2(sumLines);
        double roundOff = 0;
        if (cbRoundOff.isChecked()) {
            double rounded = Math.round(rawGrand);
            roundOff = GstUtils.round2(rounded - rawGrand);
            currentGrandTotal = rounded;
        } else {
            currentGrandTotal = rawGrand;
        }

        StringBuilder sb = new StringBuilder();
        if (sumDiscount > 0.009) {
            sb.append(t("कुल छूट (Discount): ", "Total Discount: "))
                    .append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumDiscount))).append("\n");
        }
        if (isGst) {
            sb.append(t("कर योग्य राशि (Taxable): ", "Taxable Amount: "))
                    .append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumTaxable))).append("\n");
            if (isInter) {
                sb.append("IGST: ").append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumIgst))).append("\n");
            } else {
                sb.append("CGST: ").append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumCgst)))
                        .append("  |  SGST: ").append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumSgst))).append("\n");
            }
            sb.append(t("कुल GST: ", "Total GST: "))
                    .append(FormatUtils.formatCurrency(sym, GstUtils.round2(sumGst))).append("\n");
        }
        if (Math.abs(roundOff) > 0.001) {
            sb.append("Round Off: ").append(DEC2.format(roundOff));
        }

        tvSummaryBreakup.setText(sb.toString().trim());
        tvSummaryBreakup.setVisibility(sb.length() > 0 ? View.VISIBLE : View.GONE);
        tvSummaryGrandTotal.setText(t("कुल देय राशि: ", "Grand Total: ") + FormatUtils.formatCurrency(sym, currentGrandTotal));
        if (isGst) {
            tvSummaryWords.setText(GstUtils.amountToWords(currentGrandTotal));
        }

        if (!userEditedAmountPaid && editBillId <= 0) {
            etAmountPaid.setText(DEC2.format(currentGrandTotal));
        }
        updatePaymentPreview();
    }

    private void updatePaymentPreview() {
        double paid = Math.max(0, FormatUtils.parseDouble(etAmountPaid.getText().toString(), 0));
        double remaining = GstUtils.round2(Math.max(0, currentGrandTotal - paid));
        String status = remaining <= 0.009 ? Bill.STATUS_PAID
                : (paid > 0.009 ? Bill.STATUS_PARTIAL : Bill.STATUS_UNPAID);
        String sym = appSettings.currencySymbol;
        tvRemainingAndStatus.setText(
                t("शेष बाकी: ", "Remaining Balance: ") + FormatUtils.formatCurrency(sym, remaining)
                        + "   |   " + status);
        tvRemainingAndStatus.setTextColor(getResources().getColor(
                remaining > 0.009 ? R.color.udhar_red : R.color.jama_green));
    }

    private void saveBill() {
        String invoiceNo = etInvoiceNumber.getText().toString().trim();
        String custName = etCustName.getText().toString().trim();
        if (invoiceNo.length() == 0) {
            etInvoiceNumber.setError(t("इनवॉइस नंबर आवश्यक है", "Invoice number is required"));
            etInvoiceNumber.requestFocus();
            return;
        }
        if (custName.length() == 0) {
            etCustName.setError(t("ग्राहक का नाम आवश्यक है", "Customer name is required"));
            etCustName.requestFocus();
            return;
        }
        if (items.isEmpty()) {
            showToast(t("कृपया कम से कम एक आइटम जोड़ें", "Please add at least one item to the bill"));
            return;
        }

        double paid = FormatUtils.parseDouble(etAmountPaid.getText().toString(), 0);
        if (paid < 0) {
            showToast(t("भुगतान राशि शून्य से कम नहीं हो सकती", "Amount paid cannot be negative"));
            return;
        }

        boolean isGst = Bill.TYPE_GST.equals(billType);
        double sumDisc = 0, sumTaxable = 0, sumCgst = 0, sumSgst = 0, sumIgst = 0, sumGst = 0, sumLines = 0;
        for (int i = 0; i < items.size(); i++) {
            BillItem it = items.get(i);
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

        Bill bill = new Bill();
        bill.setId(editBillId);
        bill.setInvoiceNumber(invoiceNo);
        bill.setBillType(billType);
        bill.setBillDate(billDate);
        bill.setBillTime(etBillTime.getText().toString().trim());
        bill.setCustomerId(selectedCustomerId);
        bill.setCustomerName(custName);
        bill.setCustomerMobile(etCustMobile.getText().toString().trim());
        bill.setCustomerAddress(etCustAddress.getText().toString().trim());
        bill.setCustomerGstin(isGst ? etCustGstin.getText().toString().trim().toUpperCase(Locale.US) : "");
        bill.setCustomerState(isGst && spCustState.getSelectedItem() != null
                ? spCustState.getSelectedItem().toString() : "");
        if (billShopSnapshot == null) {
            billShopSnapshot = BillPdfHelper.resolveShopSnapshot(null, appSettings);
        }
        bill.setShopName(billShopSnapshot.shopName);
        bill.setShopPhone(billShopSnapshot.shopPhone);
        bill.setShopPhone2(billShopSnapshot.shopPhone2);
        bill.setShopAddress(billShopSnapshot.shopAddress);
        bill.setShopGstin(billShopSnapshot.shopGstin);
        bill.setShopState(appSettings.shopState);
        bill.setSupplyType(isGst ? getCurrentSupplyType() : GstUtils.SUPPLY_INTRA);
        bill.setGstPricingMode(isGst ? getCurrentPricingMode() : GstUtils.PRICING_EXCLUSIVE);
        bill.setTotalDiscount(GstUtils.round2(sumDisc));
        bill.setTotalTaxable(GstUtils.round2(sumTaxable));
        bill.setTotalCgst(GstUtils.round2(sumCgst));
        bill.setTotalSgst(GstUtils.round2(sumSgst));
        bill.setTotalIgst(GstUtils.round2(sumIgst));
        bill.setTotalGst(GstUtils.round2(sumGst));
        bill.setRoundOff(roundOff);
        bill.setGrandTotal(grand);
        bill.setAmountPaid(GstUtils.round2(paid));
        bill.setPaymentMode(PAY_MODES[spPaymentMode.getSelectedItemPosition()]);
        bill.setPaymentDate(paymentDate);
        bill.setPaymentNotes(etPaymentNotes.getText().toString().trim());
        bill.setNotes(etBillNotes.getText().toString().trim());
        bill.setItems(items);

        try {
            repo.saveBill(bill);
            showToast(t("बिल सफलतापूर्वक सहेजा गया!", "Bill saved successfully!"));
            finish();
        } catch (Exception e) {
            showToast(e.getMessage() != null ? e.getMessage() : "Error saving bill");
        }
    }

    private interface DateChosen {
        void onPicked(String iso);
    }

    private void showDatePicker(String initialIso, final DateChosen cb) {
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
                cb.onPicked(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth));
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }
}
