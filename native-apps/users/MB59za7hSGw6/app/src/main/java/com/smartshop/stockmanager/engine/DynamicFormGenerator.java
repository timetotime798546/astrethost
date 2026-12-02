package com.smartshop.stockmanager.engine;

import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.model.CustomField;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DynamicFormGenerator {

    private final Context context;
    private final boolean isHindi;
    private final String currencySymbol;
    private final Map<String, View> inputViews;
    private final List<CustomField> activeFields;

    public DynamicFormGenerator(Context context, boolean isHindi, String currencySymbol) {
        this.context = context;
        this.isHindi = isHindi;
        this.currencySymbol = (currencySymbol != null && currencySymbol.length() > 0) ? currencySymbol : "₹";
        this.inputViews = new HashMap<String, View>();
        this.activeFields = new ArrayList<CustomField>();
    }

    public void renderFields(LinearLayout container, List<CustomField> fields,
                             Map<String, String> existingValues, boolean includeCoreFields) {
        container.removeAllViews();
        inputViews.clear();
        activeFields.clear();

        if (fields == null) return;

        for (int i = 0; i < fields.size(); i++) {
            final CustomField field = fields.get(i);
            if (!field.isEnabled()) {
                continue;
            }
            if (!includeCoreFields && field.isCoreField()) {
                continue;
            }
            activeFields.add(field);

            String currentVal = null;
            if (existingValues != null && existingValues.containsKey(field.getFieldId())) {
                currentVal = existingValues.get(field.getFieldId());
            } else {
                currentVal = field.getDefaultValue();
            }
            if (currentVal == null) currentVal = "";

            LinearLayout fieldWrapper = new LinearLayout(context);
            fieldWrapper.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams wrapperLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            wrapperLp.bottomMargin = dp(14);
            fieldWrapper.setLayoutParams(wrapperLp);

            String type = field.getFieldType();

            if (CustomField.TYPE_CHECKBOX.equals(type)) {
                CheckBox cb = new CheckBox(context);
                cb.setText(buildLabelText(field));
                cb.setTextSize(15);
                cb.setTextColor(context.getResources().getColor(R.color.text_primary));
                cb.setChecked("true".equalsIgnoreCase(currentVal) || "1".equals(currentVal));
                cb.setPadding(dp(4), dp(8), dp(4), dp(8));
                fieldWrapper.addView(cb);
                inputViews.put(field.getFieldId(), cb);
            } else {
                TextView label = new TextView(context);
                label.setText(buildLabelText(field));
                label.setTextSize(13);
                label.setTypeface(null, Typeface.BOLD);
                label.setTextColor(context.getResources().getColor(R.color.text_secondary));
                LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lblLp.bottomMargin = dp(6);
                label.setLayoutParams(lblLp);
                fieldWrapper.addView(label);

                if (CustomField.TYPE_DROPDOWN.equals(type)) {
                    Spinner spinner = new Spinner(context);
                    spinner.setBackgroundResource(R.drawable.bg_input);
                    spinner.setPadding(dp(10), dp(10), dp(10), dp(10));
                    List<String> options = field.getParsedDropdownOptions();
                    List<String> spinnerItems = new ArrayList<String>();
                    if (!field.isRequired()) {
                        spinnerItems.add(isHindi ? "-- चुनें --" : "-- Select --");
                    }
                    spinnerItems.addAll(options);
                    ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                            context, android.R.layout.simple_spinner_item, spinnerItems);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinner.setAdapter(adapter);

                    int selectIdx = 0;
                    for (int j = 0; j < spinnerItems.size(); j++) {
                        if (spinnerItems.get(j).equalsIgnoreCase(currentVal)) {
                            selectIdx = j;
                            break;
                        }
                    }
                    spinner.setSelection(selectIdx);
                    fieldWrapper.addView(spinner);
                    inputViews.put(field.getFieldId(), spinner);
                } else if (CustomField.TYPE_DATE.equals(type)) {
                    final EditText dateInput = createStyledEditText(currentVal,
                            isHindi ? "तारीख चुनें (YYYY-MM-DD)" : "Select Date (YYYY-MM-DD)");
                    dateInput.setFocusable(false);
                    dateInput.setClickable(true);
                    dateInput.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showDatePicker(dateInput);
                        }
                    });
                    fieldWrapper.addView(dateInput);
                    inputViews.put(field.getFieldId(), dateInput);
                } else if (CustomField.TYPE_CURRENCY.equals(type)) {
                    LinearLayout row = new LinearLayout(context);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setBackgroundResource(R.drawable.bg_input);
                    row.setPadding(dp(12), dp(2), dp(12), dp(2));

                    TextView prefix = new TextView(context);
                    prefix.setText(currencySymbol + " ");
                    prefix.setTextSize(16);
                    prefix.setTypeface(null, Typeface.BOLD);
                    prefix.setTextColor(context.getResources().getColor(R.color.primary_teal));
                    row.addView(prefix);

                    EditText et = new EditText(context);
                    et.setBackground(null);
                    et.setText(currentVal);
                    et.setHint("0.00");
                    et.setTextSize(15);
                    et.setTextColor(context.getResources().getColor(R.color.text_primary));
                    et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                    et.setPadding(dp(4), dp(10), dp(4), dp(10));
                    LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    et.setLayoutParams(etLp);
                    row.addView(et);

                    fieldWrapper.addView(row);
                    inputViews.put(field.getFieldId(), et);
                } else {
                    EditText et = createStyledEditText(currentVal, field.getDisplayLabel(isHindi));
                    if (CustomField.TYPE_NUMBER.equals(type)) {
                        et.setInputType(InputType.TYPE_CLASS_NUMBER);
                    } else if (CustomField.TYPE_DECIMAL.equals(type)) {
                        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                    } else if (CustomField.TYPE_PHONE.equals(type)) {
                        et.setInputType(InputType.TYPE_CLASS_PHONE);
                    } else if (CustomField.TYPE_MULTILINE.equals(type)) {
                        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
                        et.setMinLines(3);
                        et.setGravity(Gravity.TOP | Gravity.START);
                    } else {
                        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
                    }
                    fieldWrapper.addView(et);
                    inputViews.put(field.getFieldId(), et);
                }
            }
            container.addView(fieldWrapper);
        }
    }

    private String buildLabelText(CustomField field) {
        String lbl = field.getDisplayLabel(isHindi);
        if (field.isRequired()) {
            return lbl + " *";
        }
        return lbl;
    }

    private EditText createStyledEditText(String value, String hint) {
        EditText et = new EditText(context);
        et.setBackgroundResource(R.drawable.bg_input);
        et.setPadding(dp(12), dp(11), dp(12), dp(11));
        et.setText(value);
        et.setHint(hint);
        et.setTextSize(15);
        et.setTextColor(context.getResources().getColor(R.color.text_primary));
        et.setHintTextColor(context.getResources().getColor(R.color.text_muted));
        return et;
    }

    private void showDatePicker(final EditText target) {
        Calendar cal = Calendar.getInstance();
        String existing = target.getText().toString().trim();
        if (existing.length() == 10 && existing.charAt(4) == '-' && existing.charAt(7) == '-') {
            try {
                int y = Integer.parseInt(existing.substring(0, 4));
                int m = Integer.parseInt(existing.substring(5, 7)) - 1;
                int d = Integer.parseInt(existing.substring(8, 10));
                cal.set(y, m, d);
            } catch (NumberFormatException ignored) {
            }
        }
        DatePickerDialog dialog = new DatePickerDialog(context, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                String formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                target.setText(formatted);
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    public boolean validate() {
        for (int i = 0; i < activeFields.size(); i++) {
            CustomField field = activeFields.get(i);
            if (!field.isRequired()) continue;
            View v = inputViews.get(field.getFieldId());
            if (v instanceof EditText) {
                EditText et = (EditText) v;
                String val = et.getText().toString().trim();
                if (val.length() == 0) {
                    String err = isHindi
                            ? field.getDisplayLabel(true) + " आवश्यक है"
                            : field.getDisplayLabel(false) + " is required";
                    et.setError(err);
                    et.requestFocus();
                    return false;
                }
            } else if (v instanceof Spinner) {
                Spinner sp = (Spinner) v;
                if (sp.getSelectedItem() == null || sp.getSelectedItem().toString().startsWith("--")) {
                    return false;
                }
            }
        }
        return true;
    }

    public Map<String, String> collectValues() {
        Map<String, String> result = new HashMap<String, String>();
        for (int i = 0; i < activeFields.size(); i++) {
            CustomField field = activeFields.get(i);
            View v = inputViews.get(field.getFieldId());
            if (v instanceof CheckBox) {
                result.put(field.getFieldId(), ((CheckBox) v).isChecked() ? "true" : "false");
            } else if (v instanceof Spinner) {
                Object sel = ((Spinner) v).getSelectedItem();
                String val = sel != null ? sel.toString() : "";
                if (val.startsWith("--")) val = "";
                result.put(field.getFieldId(), val);
            } else if (v instanceof EditText) {
                result.put(field.getFieldId(), ((EditText) v).getText().toString().trim());
            }
        }
        return result;
    }

    public String getValue(String fieldId) {
        View v = inputViews.get(fieldId);
        if (v instanceof CheckBox) {
            return ((CheckBox) v).isChecked() ? "true" : "false";
        } else if (v instanceof Spinner) {
            Object sel = ((Spinner) v).getSelectedItem();
            String val = sel != null ? sel.toString() : "";
            return val.startsWith("--") ? "" : val;
        } else if (v instanceof EditText) {
            return ((EditText) v).getText().toString().trim();
        }
        return "";
    }

    private int dp(int value) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round(value * density);
    }
}
