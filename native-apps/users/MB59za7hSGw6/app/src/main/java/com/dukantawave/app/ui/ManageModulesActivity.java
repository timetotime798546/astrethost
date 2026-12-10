package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.model.ModuleSetting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ManageModulesActivity extends BaseActivity {

    private ListView listModules;
    private List<ModuleSetting> modules = new ArrayList<ModuleSetting>();
    private ModuleAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isStaffSession()) {
            showToast(t("केवल एडमिन अनुमति है", "Admin access only"));
            finish();
            return;
        }
        setContentView(R.layout.activity_manage_modules);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView tvTitle = findViewById(R.id.tvManageModulesTitle);
        tvTitle.setText(t("मॉड्यूल प्रबंधन", "Manage Modules"));

        listModules = findViewById(R.id.listModules);
        adapter = new ModuleAdapter();
        listModules.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        modules = repo.getAllModules();
        adapter.notifyDataSetChanged();
    }

    private void showRenameDialog(final ModuleSetting mod) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 20, 36, 10);

        final EditText etHi = new EditText(this);
        etHi.setHint("Hindi Label");
        etHi.setText(mod.getLabelHi());
        box.addView(etHi);

        final EditText etEn = new EditText(this);
        etEn.setHint("English Label");
        etEn.setText(mod.getLabelEn());
        box.addView(etEn);

        new AlertDialog.Builder(this)
                .setTitle(t("मॉड्यूल नाम बदलें", "Rename Module"))
                .setView(box)
                .setPositiveButton(t("सहेजें", "Save"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String hi = etHi.getText().toString().trim();
                        String en = etEn.getText().toString().trim();
                        if (hi.length() > 0) mod.setLabelHi(hi);
                        if (en.length() > 0) mod.setLabelEn(en);
                        repo.saveModuleSettings(modules);
                        adapter.notifyDataSetChanged();
                    }
                })
                .setNegativeButton(t("रद्द करें", "Cancel"), null)
                .show();
    }

    private class ModuleAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return modules.size();
        }
        @Override
        public Object getItem(int position) {
            return modules.get(position);
        }
        @Override
        public long getItemId(int position) {
            return position;
        }
        @Override
        public View getView(final int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(ManageModulesActivity.this)
                        .inflate(R.layout.item_module_row, parent, false);
            }
            final ModuleSetting m = modules.get(position);
            TextView tvTitle = convertView.findViewById(R.id.tvModuleTitle);
            TextView tvSub = convertView.findViewById(R.id.tvModuleSub);
            Switch swEnabled = convertView.findViewById(R.id.swModuleEnabled);
            Button btnUp = convertView.findViewById(R.id.btnModUp);
            Button btnDown = convertView.findViewById(R.id.btnModDown);
            Button btnRename = convertView.findViewById(R.id.btnRenameModule);
            Button btnFields = convertView.findViewById(R.id.btnModuleFields);

            tvTitle.setText((position + 1) + ". " + m.getDisplayLabel(isHindi));
            tvSub.setText(m.getLabelHi() + " / " + m.getLabelEn() + " (" + m.getModuleKey() + ")");

            swEnabled.setOnCheckedChangeListener(null);
            swEnabled.setChecked(m.isEnabled());
            swEnabled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    m.setEnabled(isChecked);
                    repo.saveModuleSettings(modules);
                }
            });

            btnUp.setEnabled(position > 0);
            btnUp.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (position > 0) {
                        Collections.swap(modules, position, position - 1);
                        repo.saveModuleSettings(modules);
                        notifyDataSetChanged();
                    }
                }
            });

            btnDown.setEnabled(position < modules.size() - 1);
            btnDown.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (position < modules.size() - 1) {
                        Collections.swap(modules, position, position + 1);
                        repo.saveModuleSettings(modules);
                        notifyDataSetChanged();
                    }
                }
            });

            btnRename.setText(t("नाम बदलें", "Rename"));
            btnRename.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showRenameDialog(m);
                }
            });

            btnFields.setText(t("फ़ील्ड्स", "Fields"));
            btnFields.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent i = new Intent(ManageModulesActivity.this, ManageCustomFieldsActivity.class);
                    i.putExtra("module_key", m.getModuleKey());
                    startActivity(i);
                }
            });
            return convertView;
        }
    }
}
