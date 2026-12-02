package com.smartshop.stockmanager.engine;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.smartshop.stockmanager.R;
import com.smartshop.stockmanager.model.CustomField;

import java.util.List;
import java.util.Map;

public class DynamicListGenerator {

    public static void renderDetailRows(Context context, LinearLayout container,
                                        List<CustomField> fields, Map<String, String> values,
                                        boolean isHindi, String currencySymbol) {
        container.removeAllViews();
        if (fields == null || values == null) return;

        float density = context.getResources().getDisplayMetrics().density;
        int padV = Math.round(8 * density);

        boolean hasAny = false;
        for (int i = 0; i < fields.size(); i++) {
            CustomField field = fields.get(i);
            if (!field.isEnabled()) continue;

            String rawVal = values.get(field.getFieldId());
            if (rawVal == null || rawVal.trim().length() == 0) continue;

            hasAny = true;
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, padV, 0, padV);

            TextView lbl = new TextView(context);
            lbl.setText(field.getDisplayLabel(isHindi));
            lbl.setTextSize(13);
            lbl.setTextColor(context.getResources().getColor(R.color.text_secondary));
            LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.45f);
            lbl.setLayoutParams(lblLp);

            TextView val = new TextView(context);
            val.setText(formatValue(field, rawVal, isHindi, currencySymbol));
            val.setTextSize(14);
            val.setTypeface(null, Typeface.BOLD);
            val.setTextColor(context.getResources().getColor(R.color.text_primary));
            LinearLayout.LayoutParams valLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.55f);
            val.setLayoutParams(valLp);

            row.addView(lbl);
            row.addView(val);
            container.addView(row);

            View divider = new View(context);
            divider.setBackgroundColor(context.getResources().getColor(R.color.divider));
            divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
            container.addView(divider);
        }

        if (!hasAny) {
            TextView empty = new TextView(context);
            empty.setText(isHindi ? "कोई अतिरिक्त विवरण नहीं" : "No additional details");
            empty.setTextSize(13);
            empty.setTextColor(context.getResources().getColor(R.color.text_muted));
            container.addView(empty);
        }
    }

    public static String buildCompactSummary(List<CustomField> fields, Map<String, String> values,
                                             boolean isHindi, String currencySymbol, int maxItems) {
        if (fields == null || values == null) return "";
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (int i = 0; i < fields.size(); i++) {
            CustomField f = fields.get(i);
            if (!f.isEnabled() || f.isCoreField()) continue;
            String raw = values.get(f.getFieldId());
            if (raw == null || raw.trim().length() == 0) continue;
            if (count > 0) sb.append(" · ");
            sb.append(f.getDisplayLabel(isHindi)).append(": ").append(formatValue(f, raw, isHindi, currencySymbol));
            count++;
            if (count >= maxItems) break;
        }
        return sb.toString();
    }

    public static String formatValue(CustomField field, String rawVal, boolean isHindi, String currencySymbol) {
        if (rawVal == null) return "";
        if (CustomField.TYPE_CHECKBOX.equals(field.getFieldType())) {
            boolean checked = "true".equalsIgnoreCase(rawVal) || "1".equals(rawVal);
            if (isHindi) return checked ? "हाँ" : "नहीं";
            return checked ? "Yes" : "No";
        }
        if (CustomField.TYPE_CURRENCY.equals(field.getFieldType())) {
            String sym = (currencySymbol != null && currencySymbol.length() > 0) ? currencySymbol : "₹";
            return sym + " " + rawVal;
        }
        return rawVal;
    }
}
