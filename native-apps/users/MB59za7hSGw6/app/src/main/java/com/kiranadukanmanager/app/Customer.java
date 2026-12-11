package com.kiranadukanmanager.app;

import org.json.JSONException;
import org.json.JSONObject;

public class Customer {
    private String id;
    private String name;
    private String phone;
    private double totalUdhar;

    public Customer(String id, String name, String phone, double totalUdhar) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.totalUdhar = totalUdhar;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public double getTotalUdhar() { return totalUdhar; }

    public void setTotalUdhar(double totalUdhar) { this.totalUdhar = totalUdhar; }

    public JSONObject toJsonObject() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("name", name);
        obj.put("phone", phone);
        obj.put("totalUdhar", totalUdhar);
        return obj;
    }

    public static Customer fromJsonObject(JSONObject obj) throws JSONException {
        return new Customer(
                obj.getString("id"),
                obj.getString("name"),
                obj.optString("phone", ""),
                obj.optDouble("totalUdhar", 0.0)
        );
    }
}