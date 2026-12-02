package com.smartshop.stockmanager.engine;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.model.CustomField;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DynamicFilterHelper {

    public interface OnFilterChangedListener {
        void onFiltersChanged(Map<String, String> activeFilters);
    }

    public static void renderDynamicFilters(Context context, LinearLayout container,
                                            List<CustomField> fields, boolean isHindi,
                                            final OnFilterChangedListener listener) {
        container.removeAllViews();
        final Map<String, String> selectedFilters = new HashMap<String, String>();
        if (fields == null) return;

        float density = context.getResources().getDisplayMetrics().density;
        int marginEnd = Math.round(8 * density);
        int pad = Math.round(6 * density);

        for (int i = 0; i < fields.size(); i++) {
            final CustomField f = fields.get(i);
            if (!f.isEnabled()) continue;
            if (!CustomField.TYPE_DROPDOWN.equals(f.getFieldType())
                    && !CustomField.TYPE_CHECKBOX.equals(f.getFieldType())) {
                continue;
            }

            final List<String> options = new ArrayList<String>();
            final String allLabel = f.getDisplayLabel(isHindi) + ": " + (isHindi ? "सभी" : "All");
            options.add(allLabel);
            if (CustomField.TYPE_CHECKBOX.equals(f.getFieldType())) {
                options.add("true");
                options.add("false");
            } else {
                options.addAll(f.getParsedDropdownOptions());
            }

            Spinner sp = new Spinner(context);
            sp.setBackgroundResource(R.drawable.bg_input);
            sp.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = marginEnd;
            sp.setLayoutParams(lp);

            ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                    context, android.R.layout.simple_spinner_item, options);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            sp.setAdapter(adapter);

            sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (position == 0) {
                        selectedFilters.remove(f.getFieldId());
                    } else {
                        selectedFilters.put(f.getFieldId(), options.get(position));
                    }
                    if (listener != null) {
                        listener.onFiltersChanged(new HashMap<String, String>(selectedFilters));
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
            container.addView(sp);
        }
    }
}
