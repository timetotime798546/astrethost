package com.dukantawave.app.util;

import java.util.ArrayList;
import java.util.List;

public class GstUtils {

    public static final String PRICING_EXCLUSIVE = "EXCLUSIVE";
    public static final String PRICING_INCLUSIVE = "INCLUSIVE";
    public static final String SUPPLY_INTRA = "INTRA";
    public static final String SUPPLY_INTER = "INTER";

    public static final String[] INDIAN_STATES = new String[]{
            "01 - Jammu & Kashmir",
            "02 - Himachal Pradesh",
            "03 - Punjab",
            "04 - Chandigarh",
            "05 - Uttarakhand",
            "06 - Haryana",
            "07 - Delhi",
            "08 - Rajasthan",
            "09 - Uttar Pradesh",
            "10 - Bihar",
            "11 - Sikkim",
            "12 - Arunachal Pradesh",
            "13 - Nagaland",
            "14 - Manipur",
            "15 - Mizoram",
            "16 - Tripura",
            "17 - Meghalaya",
            "18 - Assam",
            "19 - West Bengal",
            "20 - Jharkhand",
            "21 - Odisha",
            "22 - Chhattisgarh",
            "23 - Madhya Pradesh",
            "24 - Gujarat",
            "26 - Dadra & Nagar Haveli and Daman & Diu",
            "27 - Maharashtra",
            "29 - Karnataka",
            "30 - Goa",
            "31 - Lakshadweep",
            "32 - Kerala",
            "33 - Tamil Nadu",
            "34 - Puducherry",
            "35 - Andaman & Nicobar Islands",
            "36 - Telangana",
            "37 - Andhra Pradesh",
            "38 - Ladakh"
    };

    public static class TaxBreakup {
        public double taxableAmount;
        public double cgstAmount;
        public double sgstAmount;
        public double igstAmount;
        public double totalGst;
        public double lineTotal;
    }

    public static double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    public static TaxBreakup calculateLineTax(double qty, double rate, double discount,
                                            double gstRate, boolean isGstEnabled,
                                            String supplyType, String pricingMode) {
        TaxBreakup b = new TaxBreakup();
        if (qty < 0) qty = 0;
        if (rate < 0) rate = 0;
        if (discount < 0) discount = 0;
        if (gstRate < 0) gstRate = 0;

        double gross = round2(qty * rate);
        double effectiveDiscount = Math.min(discount, gross);
        double netAfterDiscount = round2(Math.max(0, gross - effectiveDiscount));

        if (!isGstEnabled || gstRate <= 0.0001) {
            b.taxableAmount = netAfterDiscount;
            b.cgstAmount = 0;
            b.sgstAmount = 0;
            b.igstAmount = 0;
            b.totalGst = 0;
            b.lineTotal = netAfterDiscount;
            return b;
        }

        boolean isInclusive = PRICING_INCLUSIVE.equalsIgnoreCase(pricingMode);
        boolean isInter = SUPPLY_INTER.equalsIgnoreCase(supplyType);

        double rawTaxable;
        double rawTax;
        if (isInclusive) {
            rawTaxable = netAfterDiscount / (1.0 + (gstRate / 100.0));
            rawTax = netAfterDiscount - rawTaxable;
        } else {
            rawTaxable = netAfterDiscount;
            rawTax = rawTaxable * (gstRate / 100.0);
        }

        if (isInter) {
            b.cgstAmount = 0;
            b.sgstAmount = 0;
            b.igstAmount = round2(rawTax);
            b.totalGst = b.igstAmount;
        } else {
            double halfTax = round2(rawTax / 2.0);
            b.cgstAmount = halfTax;
            b.sgstAmount = halfTax;
            b.igstAmount = 0;
            b.totalGst = round2(b.cgstAmount + b.sgstAmount);
        }

        if (isInclusive) {
            b.lineTotal = netAfterDiscount;
            b.taxableAmount = round2(Math.max(0, b.lineTotal - b.totalGst));
        } else {
            b.taxableAmount = round2(rawTaxable);
            b.lineTotal = round2(b.taxableAmount + b.totalGst);
        }
        return b;
    }

    public static String determineSupplyType(String shopState, String partyState, String partyGstin) {
        String shopCode = extractStateCode(shopState);
        String partyCode = extractStateCode(partyState);
        if (partyCode.length() == 0 && partyGstin != null && partyGstin.trim().length() >= 2) {
            String prefix = partyGstin.trim().substring(0, 2);
            if (Character.isDigit(prefix.charAt(0)) && Character.isDigit(prefix.charAt(1))) {
                partyCode = prefix;
            }
        }
        if (shopCode.length() > 0 && partyCode.length() > 0) {
            return shopCode.equals(partyCode) ? SUPPLY_INTRA : SUPPLY_INTER;
        }
        if (shopState != null && partyState != null && partyState.trim().length() > 0) {
            return shopState.trim().equalsIgnoreCase(partyState.trim()) ? SUPPLY_INTRA : SUPPLY_INTER;
        }
        return SUPPLY_INTRA;
    }

    public static String findStateByGstin(String gstin) {
        if (gstin == null || gstin.trim().length() < 2) return "";
        String prefix = gstin.trim().substring(0, 2);
        for (int i = 0; i < INDIAN_STATES.length; i++) {
            if (INDIAN_STATES[i].startsWith(prefix + " ")) {
                return INDIAN_STATES[i];
            }
        }
        return "";
    }

    public static String extractStateCode(String stateStr) {
        if (stateStr == null) return "";
        String s = stateStr.trim();
        if (s.length() >= 2 && Character.isDigit(s.charAt(0)) && Character.isDigit(s.charAt(1))) {
            return s.substring(0, 2);
        }
        return "";
    }

    public static List<Double> parseGstRates(String raw) {
        List<Double> rates = new ArrayList<Double>();
        if (raw != null && raw.trim().length() > 0) {
            String[] parts = raw.split(",");
            for (int i = 0; i < parts.length; i++) {
                try {
                    double v = Double.parseDouble(parts[i].trim());
                    if (v >= 0 && v <= 100 && !rates.contains(v)) {
                        rates.add(v);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (rates.isEmpty()) {
            rates.add(0.0);
            rates.add(5.0);
            rates.add(12.0);
            rates.add(18.0);
            rates.add(28.0);
        }
        return rates;
    }

    private static final String[] ONES = new String[]{
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
            "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
            "Seventeen", "Eighteen", "Nineteen"
    };
    private static final String[] TENS = new String[]{
            "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    };

    public static String amountToWords(double amount) {
        if (amount <= 0) return "Rupees Zero Only";
        long rupees = (long) Math.floor(amount);
        long paise = Math.round((amount - rupees) * 100.0);
        if (paise == 100) {
            rupees += 1;
            paise = 0;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Rupees ").append(rupees > 0 ? convertNumber(rupees) : "Zero");
        if (paise > 0) {
            sb.append(" and ").append(convertNumber(paise)).append(" Paise");
        }
        sb.append(" Only");
        return sb.toString().replaceAll("\\s+", " ").trim();
    }

    private static String convertNumber(long n) {
        if (n == 0) return "";
        StringBuilder sb = new StringBuilder();
        if (n >= 10000000L) {
            sb.append(convertNumber(n / 10000000L)).append(" Crore ");
            n %= 10000000L;
        }
        if (n >= 100000L) {
            sb.append(convertTwoDigits((int) (n / 100000L))).append(" Lakh ");
            n %= 100000L;
        }
        if (n >= 1000L) {
            sb.append(convertTwoDigits((int) (n / 1000L))).append(" Thousand ");
            n %= 1000L;
        }
        if (n >= 100L) {
            sb.append(ONES[(int) (n / 100L)]).append(" Hundred ");
            n %= 100L;
        }
        if (n > 0) {
            sb.append(convertTwoDigits((int) n));
        }
        return sb.toString().trim();
    }

    private static String convertTwoDigits(int n) {
        if (n <= 0) return "";
        if (n < 20) return ONES[n];
        return TENS[n / 10] + (n % 10 != 0 ? " " + ONES[n % 10] : "");
    }
}
