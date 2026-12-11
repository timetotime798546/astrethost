package com.kiranadukanmanager.app;

import org.json.JSONException;
import org.json.JSONObject;

public class KiranaItem {
    private String id;
    private String name;
    private String category;
    private double price;
    private double stockQty;
    private String unit;

    public KiranaItem(String id, String name, String category, double price, double stockQty, String unit) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.stockQty = stockQty;
        this.unit = unit;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public double getPrice() { return price; }
    public double getStockQty() { return stockQty; }
    public String getUnit() { return unit; }

    public void setStockQty(double stockQty) { this.stockQty = stockQty; }
    public void setPrice(double price) { this.price = price; }
    public void setName(String name) { this.name = name; }
    public void setCategory(String category) { this.category = category; }
    public void setUnit(String unit) { this.unit = unit; }

    public JSONObject toJsonObject() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("name", name);
        obj.put("category", category);
        obj.put("price", price);
        obj.put("stockQty", stockQty);
        obj.put("unit", unit);
        return obj;
    }

    public static KiranaItem fromJsonObject(JSONObject obj) throws JSONException {
        return new KiranaItem(
                obj.getString("id"),
                obj.getString("name"),
                obj.optString("category", "General"),
                obj.getDouble("price"),
                obj.getDouble("stockQty"),
                obj.optString("unit", "kg")
        );
    }
}