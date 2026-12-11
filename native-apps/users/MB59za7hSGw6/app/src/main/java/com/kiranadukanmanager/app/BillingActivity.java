package com.kiranadukanmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BillingActivity extends Activity {

    private DataManager dataManager;
    private Spinner spinnerItems;
    private Spinner spinnerCustomer;
    private EditText etQuantity;
    private EditText etDiscount;
    private LinearLayout containerCart;
    private TextView tvSubtotal;
    private TextView tvNetTotal;
    private RadioGroup rgPaymentMode;
    private LinearLayout layoutCustomerSelect;

    private List<KiranaItem> inventoryList;
    private List<Customer> customerList;
    private final List<CartItem> cartList = new ArrayList<>();

    private double calculatedSubtotal = 0.0;
    private double calculatedNetTotal = 0.0;

    private static class CartItem {
        KiranaItem item;
        double quantity;

        CartItem(KiranaItem item, double quantity) {
            this.item = item;
            this.quantity = quantity;
        }

        double getLineTotal() {
            return item.getPrice() * quantity;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_billing);

        dataManager = new DataManager(this);

        spinnerItems = findViewById(R.id.spinnerItems);
        spinnerCustomer = findViewById(R.id.spinnerCustomer);
        etQuantity = findViewById(R.id.etQuantity);
        etDiscount = findViewById(R.id.etDiscount);
        containerCart = findViewById(R.id.containerCart);
        tvSubtotal = findViewById(R.id.tvSubtotal);
        tvNetTotal = findViewById(R.id.tvNetTotal);
        rgPaymentMode = findViewById(R.id.rgPaymentMode);
        layoutCustomerSelect = findViewById(R.id.layoutCustomerSelect);
        Button btnAddItem = findViewById(R.id.btnAddItem);
        Button btnCompleteBill = findViewById(R.id.btnCompleteBill);

        loadSpinners();

        rgPaymentMode.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.rbUdhar) {
                    layoutCustomerSelect.setVisibility(View.VISIBLE);
                } else {
                    layoutCustomerSelect.setVisibility(View.GONE);
                }
            }
        });

        btnAddItem.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addItemToCart();
            }
        });

        etDiscount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                recalculateBill();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnCompleteBill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                processCheckout();
            }
        });
    }

    private void loadSpinners() {
        inventoryList = dataManager.getInventory();
        List<String> itemNames = new ArrayList<>();
        for (int i = 0; i < inventoryList.size(); i++) {
            KiranaItem item = inventoryList.get(i);
            itemNames.add(item.getName() + " (₹" + item.getPrice() + "/" + item.getUnit() + ")");
        }
        ArrayAdapter<String> itemAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, itemNames);
        spinnerItems.setAdapter(itemAdapter);

        customerList = dataManager.getCustomers();
        List<String> customerNames = new ArrayList<>();
        for (int i = 0; i < customerList.size(); i++) {
            Customer c = customerList.get(i);
            customerNames.add(c.getName() + " (Pending: ₹" + c.getTotalUdhar() + ")");
        }
        ArrayAdapter<String> customerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, customerNames);
        spinnerCustomer.setAdapter(customerAdapter);
    }

    private void addItemToCart() {
        int selectedIndex = spinnerItems.getSelectedItemPosition();
        if (selectedIndex < 0 || selectedIndex >= inventoryList.size()) {
            Toast.makeText(this, "Please select a valid item", Toast.LENGTH_SHORT).show();
            return;
        }

        String qtyStr = etQuantity.getText().toString().trim();
        if (qtyStr.isEmpty()) {
            Toast.makeText(this, "Enter quantity", Toast.LENGTH_SHORT).show();
            return;
        }

        double qty;
        try {
            qty = Double.parseDouble(qtyStr);
        } catch (Exception e) {
            Toast.makeText(this, "Invalid quantity", Toast.LENGTH_SHORT).show();
            return;
        }

        if (qty <= 0) {
            Toast.makeText(this, "Quantity must be greater than 0", Toast.LENGTH_SHORT).show();
            return;
        }

        KiranaItem selectedItem = inventoryList.get(selectedIndex);

        // Check if item already exists in cart
        boolean existing = false;
        for (int i = 0; i < cartList.size(); i++) {
            if (cartList.get(i).item.getId().equals(selectedItem.getId())) {
                cartList.get(i).quantity += qty;
                existing = true;
                break;
            }
        }

        if (!existing) {
            cartList.add(new CartItem(selectedItem, qty));
        }

        etQuantity.setText("");
        renderCartUI();
        recalculateBill();
    }

    private void renderCartUI() {
        containerCart.removeAllViews();
        if (cartList.isEmpty()) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("No items added yet. Choose from above and tap '+ Add Item'.");
            emptyTv.setTextColor(0xFF888888);
            emptyTv.setPadding(12, 12, 12, 12);
            containerCart.addView(emptyTv);
            return;
        }

        for (int i = 0; i < cartList.size(); i++) {
            final int index = i;
            final CartItem cartItem = cartList.get(i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(8, 8, 8, 8);

            TextView tvInfo = new TextView(this);
            tvInfo.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tvInfo.setText(cartItem.item.getName() + "\n" + cartItem.quantity + " " + cartItem.item.getUnit() + " x ₹" + cartItem.item.getPrice() + " = ₹" + String.format(Locale.US, "%.2f", cartItem.getLineTotal()));
            tvInfo.setTextColor(0xFF333333);
            tvInfo.setTextSize(13);

            TextView btnRemove = new TextView(this);
            btnRemove.setText("❌ Remove");
            btnRemove.setTextColor(0xFFC62828);
            btnRemove.setPadding(10, 4, 10, 4);
            btnRemove.setClickable(true);
            btnRemove.setFocusable(true);
            btnRemove.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cartList.remove(index);
                    renderCartUI();
                    recalculateBill();
                }
            });

            row.addView(tvInfo);
            row.addView(btnRemove);
            containerCart.addView(row);
        }
    }

    private void recalculateBill() {
        calculatedSubtotal = 0.0;
        for (int i = 0; i < cartList.size(); i++) {
            calculatedSubtotal += cartList.get(i).getLineTotal();
        }

        double discount = 0.0;
        String discStr = etDiscount.getText().toString().trim();
        if (!discStr.isEmpty()) {
            try {
                discount = Double.parseDouble(discStr);
            } catch (Exception ignored) {}
        }

        calculatedNetTotal = calculatedSubtotal - discount;
        if (calculatedNetTotal < 0) calculatedNetTotal = 0;

        tvSubtotal.setText(String.format(Locale.US, "₹ %.2f", calculatedSubtotal));
        tvNetTotal.setText(String.format(Locale.US, "₹ %.2f", calculatedNetTotal));
    }

    private void processCheckout() {
        if (cartList.isEmpty()) {
            Toast.makeText(this, "Cart is empty! Add items first.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isUdhar = rgPaymentMode.getCheckedRadioButtonId() == R.id.rbUdhar;
        Customer selectedCustomer = null;

        if (isUdhar) {
            int custIdx = spinnerCustomer.getSelectedItemPosition();
            if (custIdx < 0 || custIdx >= customerList.size()) {
                Toast.makeText(this, "Select customer for Udhar entry!", Toast.LENGTH_SHORT).show();
                return;
            }
            selectedCustomer = customerList.get(custIdx);
        }

        double discount = 0.0;
        try {
            discount = Double.parseDouble(etDiscount.getText().toString().trim());
        } catch (Exception ignored) {}

        // Build item summary string
        StringBuilder summaryBuilder = new StringBuilder();
        for (int i = 0; i < cartList.size(); i++) {
            CartItem ci = cartList.get(i);
            summaryBuilder.append(ci.item.getName()).append(" (").append(ci.quantity).append(" ").append(ci.item.getUnit()).append("), ");
            
            // Deduct Stock Qty locally
            double newQty = ci.item.getStockQty() - ci.quantity;
            if (newQty < 0) newQty = 0;
            ci.item.setStockQty(newQty);
            dataManager.addOrUpdateItem(ci.item);
        }

        String summary = summaryBuilder.toString();
        if (summary.endsWith(", ")) summary = summary.substring(0, summary.length() - 2);

        String dateStr = new SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US).format(new Date());
        String billId = "bill_" + System.currentTimeMillis();

        String custName = selectedCustomer != null ? selectedCustomer.getName() : "Cash Sale";
        String custPhone = selectedCustomer != null ? selectedCustomer.getPhone() : "";

        BillRecord record = new BillRecord(
                billId,
                custName,
                custPhone,
                calculatedSubtotal,
                discount,
                calculatedNetTotal,
                isUdhar ? "UDHAR" : "CASH",
                dateStr,
                summary
        );

        dataManager.saveBill(record);

        if (isUdhar && selectedCustomer != null) {
            KhataEntry khata = new KhataEntry(
                    "khata_" + System.currentTimeMillis(),
                    selectedCustomer.getId(),
                    selectedCustomer.getName(),
                    calculatedNetTotal,
                    "UDHAR",
                    "POS Bill #" + billId.substring(billId.length() - 5),
                    dateStr
            );
            dataManager.saveKhataEntry(khata);
        }

        new AlertDialog.Builder(this)
                .setTitle("Bill Generated Successfully!")
                .setMessage("Bill ID: " + billId + "\nCustomer: " + custName + "\nNet Amount: ₹ " + String.format(Locale.US, "%.2f", calculatedNetTotal) + "\nPayment: " + (isUdhar ? "Udhar Khata" : "Cash"))
                .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        finish();
                    }
                })
                .show();
    }
}