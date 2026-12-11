package com.kiranadukanmanager.app;

import org.json.JSONException;
import org.json.JSONObject;

public class KhataEntry {
    private String id;
    private String customerId;
    private String customerName;
    private double amount;
    private String type; // "UDHAR" or "JAMA"
    private String note;
    private String date;

    public KhataEntry(String id, String customerId, String customerName, double amount, String type, String note, String date) {
        this.id = id;
        this.customerId = customerId;
        this.customerName = customerName;
        this.amount = amount;
        this.type = type;
        this.note = note;
        this.date = date;
    }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public double getAmount() { return amount; }
    public String getType() { return type; }
    public String getNote() { return note; }
    public String getDate() { return date; }

    public JSONObject toJsonObject() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("customerId", customerId);
        obj.put("customerName", customerName);
        obj.put("amount", amount);
        obj.put("type", type);
        obj.put("note", note);
        obj.put("date", date);
        return obj;
    }

    public static KhataEntry fromJsonObject(JSONObject obj) throws JSONException {
        return new KhataEntry(
                obj.getString("id"),
                obj.getString("customerId"),
                obj.optString("customerName", ""),
                obj.getDouble("amount"),
                obj.getString("type"),
                obj.optString("note", ""),
                obj.getString("date")
        );
    }
}