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
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.model.Supplier;
import com.dukantawave.app.util.FormatUtils;
import com.dukantawave.app.util.GstUtils;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SupplierListActivity extends BaseActivity {

    private static final DecimalFormat DEC2 = new DecimalFormat("0.00");

    private EditText etSearch;
    private TextView tvTotalPurchases, tvTotalPaid, tvTotalPayable, tvEmpty;
    private ListView lvSuppliers;
    private final List<Supplier> suppliers = new ArrayList<Supplier>();
    private SupplierAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_supplier_list);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView tvTitle = findViewById(R.id.tvSupplierListTitle);
        tvTitle.setText(t("सप्लायर / खरीद (Suppliers)", "Suppliers & Purchases"));

        Button btnAdd = findViewById(R.id.btnAddSupplier);
        btnAdd.setText(t("+ सप्लायर जोड़ें", "+ Add Supplier"));
        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSupplierFormDialog(SupplierListActivity.this, null, new Runnable() {
                    @Override
                    public void run() {
                        loadSuppliers();
                    }
                });
            }
        });

        etSearch = findViewById(R.id.etSupplierSearch);
        etSearch.setHint(t("सप्लायर का नाम, मोबाइल या GSTIN खोजें...", "Search Supplier Name, Mobile, GSTIN..."));

        ((TextView) findViewById(R.id.lblSupTotalPurchases)).setText(t("कुल खरीद", "Purchases"));
        ((TextView) findViewById(R.id.lblSupTotalPaid)).setText(t("कुल भुगतान", "Paid"));
        ((TextView) findViewById(R.id.lblSupTotalPayable)).setText(t("देय राशि (Payable)", "Payable"));

        tvTotalPurchases = findViewById(R.id.tvSupTotalPurchases);
        tvTotalPaid = findViewById(R.id.tvSupTotalPaid);
        tvTotalPayable = findViewById(R.id.tvSupTotalPayable);
        tvEmpty = findViewById(R.id.tvSuppliersEmpty);
        tvEmpty.setText(t("अभी कोई सप्लायर नहीं जुड़ा है। शुरू करने के लिए '+ सप्लायर जोड़ें' दबाएं।",
                "No suppliers yet. Tap '+ Add Supplier' to get started."));

        lvSuppliers = findViewById(R.id.lvSuppliers);
        adapter = new SupplierAdapter();
        lvSuppliers.setAdapter(adapter);
        lvSuppliers.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Supplier s = suppliers.get(position);
                Intent i = new Intent(SupplierListActivity.this, SupplierDetailActivity.class);
                i.putExtra(SupplierDetailActivity.EXTRA_SUPPLIER_ID, s.getId());
                startActivity(i);
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadSuppliers();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            loadSuppliers();
        }
    }

    private void loadSuppliers() {
        String q = etSearch.getText().toString().trim();
        suppliers.clear();
        suppliers.addAll(repo.getAllSuppliers(q));

        double purch = 0;
        double paid = 0;
        double payable = 0;
        for (int i = 0; i < suppliers.size(); i++) {
            Supplier s = suppliers.get(i);
            purch += s.getTotalPurchases();
            paid += s.getTotalPayments();
            payable += s.getOutstandingBalance();
        }
        String sym = appSettings.currencySymbol;
        tvTotalPurchases.setText(FormatUtils.formatCurrency(sym, purch));
        tvTotalPaid.setText(FormatUtils.formatCurrency(sym, paid));
        tvTotalPayable.setText(FormatUtils.formatCurrency(sym, payable));

        adapter.notifyDataSetChanged();
        if (suppliers.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            lvSuppliers.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            lvSuppliers.setVisibility(View.VISIBLE);
        }
    }

    public static void showSupplierFormDialog(final BaseActivity activity, final Supplier existing, final Runnable onSaved) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_supplier, null);
        final EditText etName = view.findViewById(R.id.etSupDialogName);
        final EditText etMobile = view.findViewById(R.id.etSupDialogMobile);
        final EditText etAddress = view.findViewById(R.id.etSupDialogAddress);
        final EditText etGstin = view.findViewById(R.id.etSupDialogGstin);
        final Spinner spState = view.findViewById(R.id.spSupDialogState);
        final EditText etOpening = view.findViewById(R.id.etSupDialogOpening);
        final EditText etNotes = view.findViewById(R.id.etSupDialogNotes);

        ArrayAdapter<String> stateAdapter = new ArrayAdapter<String>(
                activity, android.R.layout.simple_spinner_item, GstUtils.INDIAN_STATES);
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spState.setAdapter(stateAdapter);

        String defaultState = activity.appSettings != null ? activity.appSettings.shopState : "09 - Uttar Pradesh";
        if (existing != null) {
            etName.setText(existing.getName());
            etMobile.setText(existing.getMobile());
            etAddress.setText(existing.getAddress());
            etGstin.setText(existing.getGstin());
            etOpening.setText(existing.getOpeningBalance() != 0 ? DEC2.format(existing.getOpeningBalance()) : "0");
            etNotes.setText(existing.getNotes());
            if (existing.getState().length() > 0) defaultState = existing.getState();
        } else {
            etOpening.setText("0");
        }
        for (int i = 0; i < GstUtils.INDIAN_STATES.length; i++) {
            if (GstUtils.INDIAN_STATES[i].equalsIgnoreCase(defaultState)) {
                spState.setSelection(i);
                break;
            }
        }

        etGstin.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s != null && s.length() >= 2) {
                    String matched = GstUtils.findStateByGstin(s.toString());
                    if (matched.length() > 0) {
                        for (int i = 0; i < GstUtils.INDIAN_STATES.length; i++) {
                            if (GstUtils.INDIAN_STATES[i].equals(matched)) {
                                spState.setSelection(i);
                                break;
                            }
                        }
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        final AlertDialog dlg = new AlertDialog.Builder(activity)
                .setTitle(existing != null
                        ? activity.t("सप्लायर संपादित करें", "Edit Supplier")
                        : activity.t("नया सप्लायर जोड़ें", "Add Supplier"))
                .setView(view)
                .setPositiveButton(activity.t("सहेजें", "Save"), null)
                .setNegativeButton(activity.t("रद्द करें", "Cancel"), null)
                .create();
        dlg.show();

        dlg.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = etName.getText().toString().trim();
                if (name.length() == 0) {
                    activity.showToast(activity.t("सप्लायर का नाम आवश्यक है", "Supplier name is required"));
                    return;
                }
                Supplier s = existing != null ? existing : new Supplier();
                s.setName(name);
                s.setMobile(etMobile.getText().toString().trim());
                s.setAddress(etAddress.getText().toString().trim());
                s.setGstin(etGstin.getText().toString().trim().toUpperCase(Locale.US));
                s.setState(spState.getSelectedItem() != null ? spState.getSelectedItem().toString() : "");
                s.setOpeningBalance(FormatUtils.parseDouble(etOpening.getText().toString(), 0));
                s.setNotes(etNotes.getText().toString().trim());
                activity.repo.saveSupplier(s);
                dlg.dismiss();
                if (onSaved != null) onSaved.run();
                activity.showToast(activity.t("सप्लायर सहेजा गया", "Supplier saved"));
            }
        });
    }

    private class SupplierAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return suppliers.size();
        }

        @Override
        public Object getItem(int position) {
            return suppliers.get(position);
        }

        @Override
        public long getItemId(int position) {
            return suppliers.get(position).getId();
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(SupplierListActivity.this)
                        .inflate(R.layout.item_supplier_row, parent, false);
            }
            Supplier s = suppliers.get(position);
            TextView tvName = convertView.findViewById(R.id.tvRowSupName);
            TextView tvMeta = convertView.findViewById(R.id.tvRowSupMeta);
            TextView tvStats = convertView.findViewById(R.id.tvRowSupStats);
            TextView tvPayableLbl = convertView.findViewById(R.id.tvRowSupPayableLbl);
            TextView tvPayable = convertView.findViewById(R.id.tvRowSupPayable);

            tvName.setText(s.getName());
            StringBuilder meta = new StringBuilder();
            if (s.getMobile().length() > 0) meta.append(s.getMobile());
            if (s.getGstin().length() > 0) {
                if (meta.length() > 0) meta.append(" · ");
                meta.append("GSTIN: ").append(s.getGstin());
            }
            if (meta.length() == 0 && s.getAddress().length() > 0) {
                meta.append(s.getAddress());
            }
            tvMeta.setText(meta.length() > 0 ? meta.toString() : t("सप्लायर खाता", "Supplier Account"));

            String sym = appSettings.currencySymbol;
            tvStats.setText(t("खरीद: ", "Bills: ") + s.getPurchaseCount()
                    + "  ·  " + FormatUtils.formatCurrency(sym, s.getTotalPurchases())
                    + "  ·  " + t("भुगतान: ", "Paid: ") + FormatUtils.formatCurrency(sym, s.getTotalPayments()));

            tvPayableLbl.setText(t("देय शेष", "Payable"));
            tvPayable.setText(FormatUtils.formatCurrency(sym, s.getOutstandingBalance()));
            tvPayable.setTextColor(getResources().getColor(
                    s.getOutstandingBalance() > 0.009 ? R.color.udhar_red : R.color.jama_green));
            return convertView;
        }
    }
}
