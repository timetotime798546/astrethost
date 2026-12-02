package com.smartshop.stockmanager.model;

import java.util.HashMap;
import java.util.Map;

public class LedgerTransaction {
    public static final String TYPE_UDHAR = "UDHAR";
    public static final String TYPE_JAMA = "JAMA";
    public static final String TYPE_CASH_PAYMENT = "CASH_PAYMENT";
    public static final String TYPE_CASH_RECEIVED = "CASH_RECEIVED";
    public static final String TYPE_SALE = "SALE";
    public static final String TYPE_PURCHASE = "PURCHASE";
    public static final String TYPE_EXPENSE = "EXPENSE";

    private long id;
    private long customerId;
    private String customerName;
    private long productId;
    private String productName;
    private double quantity;
    private String type;
    private double amount;
    private String note;
    private String txDate;
    private long createdAt;
    private double runningBalance;
    private Map<String, String> customValues;

    public LedgerTransaction() {
        this.customValues = new HashMap<String, String>();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(long customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName != null ? customerName : "";
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public long getProductId() {
        return productId;
    }

    public void setProductId(long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName != null ? productName : "";
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public double getQuantity() {
        return quantity;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
    }

    public String getType() {
        return type != null ? type : TYPE_UDHAR;
    }

    public void setType(String type) {
        this.type = type;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getNote() {
        return note != null ? note : "";
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getTxDate() {
        return txDate != null ? txDate : "";
    }

    public void setTxDate(String txDate) {
        this.txDate = txDate;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public double getRunningBalance() {
        return runningBalance;
    }

    public void setRunningBalance(double runningBalance) {
        this.runningBalance = runningBalance;
    }

    public Map<String, String> getCustomValues() {
        return customValues;
    }

    public void setCustomValues(Map<String, String> customValues) {
        this.customValues = customValues != null ? customValues : new HashMap<String, String>();
    }
}
