package com.smartshop.stockmanager.util;

import java.text.DecimalFormat;

public class FormatUtils {

    private static final DecimalFormat MONEY_FMT = new DecimalFormat("#,##0.##");
    private static final DecimalFormat QTY_FMT = new DecimalFormat("0.##");

    public static String formatCurrency(String symbol, double amount) {
        String sym = (symbol != null && symbol.length() > 0) ? symbol : "₹";
        if (amount < 0) {
            return "-" + sym + " " + MONEY_FMT.format(Math.abs(amount));
        }
        return sym + " " + MONEY_FMT.format(amount);
    }

    public static String formatQty(double qty) {
        return QTY_FMT.format(qty);
    }

    public static double parseDouble(String raw, double fallback) {
        if (raw == null || raw.trim().length() == 0) return fallback;
        try {
            return Double.parseDouble(raw.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
