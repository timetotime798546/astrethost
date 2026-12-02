package com.smartshop.stockmanager.model;

import java.util.HashMap;
import java.util.Map;

public class Customer {
    private long id;
    private String name;
    private String mobile;
    private String address;
    private double openingBalance;
    private long createdAt;
    private long updatedAt;

    // Computed summary fields
    private double totalUdhar;
    private double totalJama;
    private double pendingBalance;

    private Map<String, String> customValues;

    public Customer() {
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

    public String getMobile() {
        return mobile != null ? mobile : "";
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getAddress() {
        return address != null ? address : "";
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public double getOpeningBalance() {
        return openingBalance;
    }

    public void setOpeningBalance(double openingBalance) {
        this.openingBalance = openingBalance;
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

    public double getTotalUdhar() {
        return totalUdhar;
    }

    public void setTotalUdhar(double totalUdhar) {
        this.totalUdhar = totalUdhar;
    }

    public double getTotalJama() {
        return totalJama;
    }

    public void setTotalJama(double totalJama) {
        this.totalJama = totalJama;
    }

    public double getPendingBalance() {
        return pendingBalance;
    }

    public void setPendingBalance(double pendingBalance) {
        this.pendingBalance = pendingBalance;
    }

    public Map<String, String> getCustomValues() {
        return customValues;
    }

    public void setCustomValues(Map<String, String> customValues) {
        this.customValues = customValues != null ? customValues : new HashMap<String, String>();
    }
}
