package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.ModuleSetting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class ManageCustomFieldsActivity extends BaseActivity {

    private Spinner spModuleFilter;
    private ListView listCustomFields;
    private List<ModuleSetting> modules = new ArrayList<ModuleSetting>();
    private List<CustomField> fields = new ArrayList<CustomField>();
    private String selectedModuleKey = ModuleSetting.MOD_PRODUCTS;
    private FieldAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isStaffSession()) {
            showToast(t("केवल एडमिन अनुमति है", "Admin access only"));
            finish();
            return;
        }
        setContentView(R.layout.activity_manage_custom_fields);

        String preselectedMod = getIntent().getStringExtra("module_key");
        if (preselectedMod != null && preselectedMod.length() > 0) {
            selectedModuleKey = preselectedMod;
        }

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView tvTitle = findViewById(R.id.tvManageFieldsTitle);
        tvTitle.setText(t("कस्टम फ़ील्ड प्रबंधन", "Manage Custom Fields"));

        spModuleFilter = findViewById(R.id.spModuleFilter);
        listCustomFields = findViewById(R.id.listCustomFields);
        adapter = new FieldAdapter();
        listCustomFields.setAdapter(adapter);

        modules = repo.getAllModules();
        List<String> modNames = new ArrayList<String>();
        int selIdx = 0;
        for (int i = 0; i < modules.size(); i++) {
            ModuleSetting m = modules.get(i);
            modNames.add(m.getDisplayLabel(isHindi) + " (" + m.getModuleKey() + ")");
            if (m.getModuleKey().equals(selectedModuleKey)) {
                selIdx = i;
            }
        }
        ArrayAdapter<String> modAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, modNames);
        modAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spModuleFilter.setAdapter(modAdapter);
        spModuleFilter.setSelection(selIdx);

        spModuleFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedModuleKey = modules.get(position).getModuleKey();
                loadFields();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        findViewById(R.id.btnAddCustomField).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showFieldDialog(null);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFields();
    }

    private void loadFields() {
        fields = repo.getFieldsForModule(selectedModuleKey, false);
        adapter.notifyDataSetChanged();
    }

    private void showFieldDialog(final CustomField existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_custom_field, null);
        final EditText etFieldName = view.findViewById(R.id.etFieldName);
        final EditText etLabelHi = view.findViewById(R.id.etLabelHi);
        final EditText etLabelEn = view.findViewById(R.id.etLabelEn);
        final Spinner spFieldType = view.findViewById(R.id.spFieldType);
        final EditText etDefaultValue = view.findViewById(R.id.etDefaultValue);
        final EditText etDropdownOptions = view.findViewById(R.id.etDropdownOptions);
        final CheckBox cbRequired = view.findViewById(R.id.cbRequired);
        final CheckBox cbEnabled = view.findViewById(R.id.cbEnabled);

        final String[] allTypes = CustomField.getAllFieldTypes();
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, allTypes);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFieldType.setAdapter(typeAdapter);

        if (existing != null) {
            etFieldName.setText(existing.getFieldName());
            etLabelHi.setText(existing.getFieldLabelHi());
            etLabelEn.setText(existing.getFieldLabelEn());
            etDefaultValue.setText(existing.getDefaultValue());
            etDropdownOptions.setText(existing.getDropdownOptions());
            cbRequired.setChecked(existing.isRequired());
            cbEnabled.setChecked(existing.isEnabled());
            for (int i = 0; i < allTypes.length; i++) {
                if (allTypes[i].equals(existing.getFieldType())) {
                    spFieldType.setSelection(i);
                    break;
                }
            }
            if (existing.isCoreField()) {
                spFieldType.setEnabled(false);
            }
        }

        spFieldType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) {
                boolean isDropdown = CustomField.TYPE_DROPDOWN.equals(allTypes[pos]);
                etDropdownOptions.setVisibility(isDropdown ? View.VISIBLE : View.GONE);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        String title = existing == null
                ? t("नया कस्टम फ़ील्ड जोड़ें", "Add Custom Field")
                : t("कस्टम फ़ील्ड संपादित करें", "Edit Custom Field");

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(view)
                .setPositiveButton(t("सहेजें", "Save"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String hi = etLabelHi.getText().toString().trim();
                        String en = etLabelEn.getText().toString().trim();
                        String fName = etFieldName.getText().toString().trim();
                        if (hi.length() == 0 && en.length() == 0) {
                            showToast(t("फ़ील्ड लेबल लिखें", "Enter field label"));
                            return;
                        }
                        if (hi.length() == 0) hi = en;
                        if (en.length() == 0) en = hi;
                        if (fName.length() == 0) {
                            fName = en.toLowerCase(Locale.US).replaceAll("[^a-z0-9]+", "_");
                        }

                        CustomField target = existing != null ? existing : new CustomField();
                        target.setModuleKey(selectedModuleKey);
                        target.setFieldName(fName);
                        target.setFieldLabelHi(hi);
                        target.setFieldLabelEn(en);
                        if (!target.isCoreField()) {
                            target.setFieldType(allTypes[spFieldType.getSelectedItemPosition()]);
                        }
                        target.setDefaultValue(etDefaultValue.getText().toString().trim());
                        target.setDropdownOptions(etDropdownOptions.getText().toString().trim());
                        target.setRequired(cbRequired.isChecked());
                        target.setEnabled(cbEnabled.isChecked());

                        repo.saveCustomField(target);
                        loadFields();
                        showToast(t("फ़ील्ड सहेजा गया", "Field saved"));
                    }
                })
                .setNegativeButton(t("रद्द करें", "Cancel"), null)
                .show();
    }

    private class FieldAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return fields.size();
        }
        @Override
        public Object getItem(int position) {
            return fields.get(position);
        }
        @Override
        public long getItemId(int position) {
            return position;
        }
        @Override
        public View getView(final int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(ManageCustomFieldsActivity.this)
                        .inflate(R.layout.item_custom_field_row, parent, false);
            }
            final CustomField f = fields.get(position);
            TextView tvLabel = convertView.findViewById(R.id.tvFieldLabel);
            TextView tvMeta = convertView.findViewById(R.id.tvFieldMeta);
            Switch swEnabled = convertView.findViewById(R.id.swFieldEnabled);
            Button btnUp = convertView.findViewById(R.id.btnMoveUp);
            Button btnDown = convertView.findViewById(R.id.btnMoveDown);
            Button btnEdit = convertView.findViewById(R.id.btnEditField);
            Button btnDelete = convertView.findViewById(R.id.btnDeleteField);

            tvLabel.setText((position + 1) + ". " + f.getDisplayLabel(isHindi));
            tvMeta.setText(f.getFieldType()
                    + " · ID: " + f.getFieldId()
                    + (f.isRequired() ? " · " + t("आवश्यक", "Required") : " · " + t("वैकल्पिक", "Optional"))
                    + (f.isCoreField() ? " · Core" : ""));

            swEnabled.setOnCheckedChangeListener(null);
            swEnabled.setChecked(f.isEnabled());
            // Keep primary name fields always enabled so records always have titles
            boolean isPrimaryName = "core_cust_name".equals(f.getFieldId()) || "core_prod_name".equals(f.getFieldId());
            swEnabled.setEnabled(!isPrimaryName);
            swEnabled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    f.setEnabled(isChecked);
                    repo.saveCustomField(f);
                    showToast(isChecked ? t("फ़ील्ड सक्रिय", "Field enabled")
                            : t("फ़ील्ड छिपाया गया (डेटा सुरक्षित है)", "Field hidden (saved data preserved)"));
                }
            });

            btnUp.setEnabled(position > 0);
            btnUp.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (position > 0) {
                        Collections.swap(fields, position, position - 1);
                        repo.updateCustomFieldOrder(fields);
                        notifyDataSetChanged();
                    }
                }
            });

            btnDown.setEnabled(position < fields.size() - 1);
            btnDown.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (position < fields.size() - 1) {
                        Collections.swap(fields, position, position + 1);
                        repo.updateCustomFieldOrder(fields);
                        notifyDataSetChanged();
                    }
                }
            });

            btnEdit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showFieldDialog(f);
                }
            });

            btnDelete.setVisibility(f.isCoreField() ? View.GONE : View.VISIBLE);
            btnDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmAction(
                            t("फ़ील्ड हमेशा के लिए हटाएं?", "Delete Custom Field?"),
                            t("चेतावनी: इस फ़ील्ड को हटाने से सभी रिकॉर्ड्स में इस फ़ील्ड का सहेजा गया डेटा भी हमेशा के लिए हट जाएगा। केवल छिपाने के लिए ऊपर स्विच बंद करें। क्या आप हटाना चाहते हैं?",
                                    "Warning: Deleting this field will permanently delete all stored values associated with this field across all records. To only hide it without losing data, toggle it off instead. Continue?"),
                            new Runnable() {
                                @Override
                                public void run() {
                                    repo.deleteCustomFieldAndValues(f.getFieldId());
                                    loadFields();
                                    showToast(t("फ़ील्ड और उसका डेटा हटाया गया", "Field and associated data deleted"));
                                }
                            });
                }
            });
            return convertView;
        }
    }
}
