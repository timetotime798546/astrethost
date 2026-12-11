package com.kiranadukanmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class InventoryActivity extends Activity {

    private DataManager dataManager;
    private ListView listViewInventory;
    private EditText etSearchItem;
    private InventoryAdapter adapter;

    private List<KiranaItem> fullItemList = new ArrayList<>();
    private final List<KiranaItem> displayList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inventory);

        dataManager = new DataManager(this);
        listViewInventory = findViewById(R.id.listViewInventory);
        etSearchItem = findViewById(R.id.etSearchItem);
        Button btnAddNewItem = findViewById(R.id.btnAddNewItem);

        adapter = new InventoryAdapter();
        listViewInventory.setAdapter(adapter);

        btnAddNewItem.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddEditItemDialog(null);
            }
        });

        etSearchItem.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterList(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        loadInventoryData();
    }

    private void loadInventoryData() {
        fullItemList = dataManager.getInventory();
        filterList(etSearchItem.getText().toString());
    }

    private void filterList(String query) {
        displayList.clear();
        String q = query.toLowerCase().trim();
        for (int i = 0; i < fullItemList.size(); i++) {
            KiranaItem item = fullItemList.get(i);
            if (item.getName().toLowerCase().contains(q) || item.getCategory().toLowerCase().contains(q)) {
                displayList.add(item);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void showAddEditItemDialog(final KiranaItem existingItem) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_item, null);
        builder.setView(dialogView);

        final EditText etName = dialogView.findViewById(R.id.etDlgItemName);
        final EditText etCategory = dialogView.findViewById(R.id.etDlgCategory);
        final EditText etPrice = dialogView.findViewById(R.id.etDlgPrice);
        final EditText etUnit = dialogView.findViewById(R.id.etDlgUnit);
        final EditText etStock = dialogView.findViewById(R.id.etDlgStock);

        if (existingItem != null) {
            etName.setText(existingItem.getName());
            etCategory.setText(existingItem.getCategory());
            etPrice.setText(String.valueOf(existingItem.getPrice()));
            etUnit.setText(existingItem.getUnit());
            etStock.setText(String.valueOf(existingItem.getStockQty()));
        }

        builder.setPositiveButton("Save Item", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String name = etName.getText().toString().trim();
                String category = etCategory.getText().toString().trim();
                String priceStr = etPrice.getText().toString().trim();
                String unit = etUnit.getText().toString().trim();
                String stockStr = etStock.getText().toString().trim();

                if (name.isEmpty() || priceStr.isEmpty()) {
                    Toast.makeText(InventoryActivity.this, "Item name and price are required!", Toast.LENGTH_SHORT).show();
                    return;
                }

                double price = 0;
                double stock = 0;
                try {
                    price = Double.parseDouble(priceStr);
                    stock = stockStr.isEmpty() ? 0 : Double.parseDouble(stockStr);
                } catch (Exception ignored) {}

                String id = (existingItem != null) ? existingItem.getId() : "itm_" + System.currentTimeMillis();
                KiranaItem newItem = new KiranaItem(id, name, category.isEmpty() ? "General" : category, price, stock, unit.isEmpty() ? "pcs" : unit);
                dataManager.addOrUpdateItem(newItem);
                loadInventoryData();
                Toast.makeText(InventoryActivity.this, "Item saved successfully", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private class InventoryAdapter extends BaseAdapter {

        @Override
        public int getCount() { return displayList.size(); }

        @Override
        public KiranaItem getItem(int position) { return displayList.get(position); }

        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(InventoryActivity.this).inflate(R.layout.item_inventory, parent, false);
            }

            final KiranaItem item = getItem(position);

            TextView tvItemName = convertView.findViewById(R.id.tvItemName);
            TextView tvItemCategory = convertView.findViewById(R.id.tvItemCategory);
            TextView tvItemPrice = convertView.findViewById(R.id.tvItemPrice);
            TextView tvStockBadge = convertView.findViewById(R.id.tvStockBadge);
            Button btnStockMinus = convertView.findViewById(R.id.btnStockMinus);
            Button btnStockPlus = convertView.findViewById(R.id.btnStockPlus);

            tvItemName.setText(item.getName());
            tvItemCategory.setText(item.getCategory());
            tvItemPrice.setText(String.format(Locale.US, "Price: ₹ %.2f / %s", item.getPrice(), item.getUnit()));

            double stock = item.getStockQty();
            tvStockBadge.setText(String.format(Locale.US, "Stock: %.1f %s", stock, item.getUnit()));

            if (stock < 5.0) {
                tvStockBadge.setBackgroundResource(R.drawable.bg_badge_red);
                tvStockBadge.setTextColor(0xFFC62828);
            } else {
                tvStockBadge.setBackgroundResource(R.drawable.bg_badge_green);
                tvStockBadge.setTextColor(0xFF2E7D32);
            }

            btnStockPlus.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    item.setStockQty(item.getStockQty() + 1.0);
                    dataManager.addOrUpdateItem(item);
                    loadInventoryData();
                }
            });

            btnStockMinus.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (item.getStockQty() > 0) {
                        item.setStockQty(item.getStockQty() - 1.0);
                        dataManager.addOrUpdateItem(item);
                        loadInventoryData();
                    }
                }
            });

            convertView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showAddEditItemDialog(item);
                }
            });

            return convertView;
        }
    }
}