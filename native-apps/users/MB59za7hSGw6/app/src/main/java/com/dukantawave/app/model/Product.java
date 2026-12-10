package com.dukantawave.app.model;

import java.util.HashMap;
import java.util.Map;

public class Product {
    private long id;
    private String name;
    private String code;
    private String barcode;
    private double purchasePrice;
    private double sellingPrice;
    private double quantity;
    private double lowStockLimit;
    private String category;
    private String description;
    private String imei1;
    private String imei2;
    private long createdAt;
    private long updatedAt;
    private Map<String, String> customValues;

    public Product() {
        this.lowStockLimit = 5.0;
        this.customValues = new HashMap<String, String>();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name != null ? name : "";
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code != null ? code : "";
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getBarcode() {
        return barcode != null ? barcode : "";
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public double getPurchasePrice() {
        return purchasePrice;
    }

    public void setPurchasePrice(double purchasePrice) {
        this.purchasePrice = purchasePrice;
    }

    public double getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(double sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public double getQuantity() {
        return quantity;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
    }

    public double getLowStockLimit() {
        return lowStockLimit;
    }

    public void setLowStockLimit(double lowStockLimit) {
        this.lowStockLimit = lowStockLimit;
    }

    public boolean isLowStock() {
        return quantity <= lowStockLimit;
    }

    public String getCategory() {
        return category != null ? category : "";
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description != null ? description : "";
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImei1() {
        return imei1 != null ? imei1 : "";
    }

    public void setImei1(String imei1) {
        this.imei1 = imei1;
    }

    public String getImei2() {
        return imei2 != null ? imei2 : "";
    }

    public void setImei2(String imei2) {
        this.imei2 = imei2;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Map<String, String> getCustomValues() {
        return customValues;
    }

    public void setCustomValues(Map<String, String> customValues) {
        this.customValues = customValues != null ? customValues : new HashMap<String, String>();
    }
}
