package com.kiranadukanmanager.app;

import org.json.JSONException;
import org.json.JSONObject;

public class BillRecord {
    private String id;
    private String customerName;
    private String customerPhone;
    private double totalAmount;
    private double discountAmount;
    private double netAmount;
    private String paymentMode; // "CASH" or "UDHAR"
    private String date;
    private String itemsSummary;

    public BillRecord(String id, String customerName, String customerPhone, double totalAmount, double discountAmount, double netAmount, String paymentMode, String date, String itemsSummary) {
        this.id = id;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.totalAmount = totalAmount;
        this.discountAmount = discountAmount;
        this.netAmount = netAmount;
        this.paymentMode = paymentMode;
        this.date = date;
        this.itemsSummary = itemsSummary;
    }

    public String getId() { return id; }
    public String getCustomerName() { return customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public double getTotalAmount() { return totalAmount; }
    public double getDiscountAmount() { return discountAmount; }
    public double getNetAmount() { return netAmount; }
    public String getPaymentMode() { return paymentMode; }
    public String getDate() { return date; }
    public String getItemsSummary() { return itemsSummary; }

    public JSONObject toJsonObject() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("customerName", customerName);
        obj.put("customerPhone", customerPhone);
        obj.put("totalAmount", totalAmount);
        obj.put("discountAmount", discountAmount);
        obj.put("netAmount", netAmount);
        obj.put("paymentMode", paymentMode);
        obj.put("date", date);
        obj.put("itemsSummary", itemsSummary);
        return obj;
    }

    public static BillRecord fromJsonObject(JSONObject obj) throws JSONException {
        return new BillRecord(
                obj.getString("id"),
                obj.optString("customerName", "Cash Sale"),
                obj.optString("customerPhone", ""),
                obj.getDouble("totalAmount"),
                obj.optDouble("discountAmount", 0.0),
                obj.getDouble("netAmount"),
                obj.optString("paymentMode", "CASH"),
                obj.getString("date"),
                obj.optString("itemsSummary", "")
        );
    }
}