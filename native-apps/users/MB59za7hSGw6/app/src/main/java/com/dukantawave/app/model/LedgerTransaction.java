package com.dukantawave.app.model;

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

    public static final String MODE_CASH = "Cash";
    public static final String MODE_ONLINE = "Online";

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
    private boolean manualProduct;
    private String manualProductName;
    private double buyPrice;
    private double sellingPrice;
    private double totalBuyCost;
    private double profit;
    private boolean hasCostSnapshot;
    private String paymentMode;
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

    public boolean isManualProduct() {
        return manualProduct;
    }

    public void setManualProduct(boolean manualProduct) {
        this.manualProduct = manualProduct;
    }

    public String getManualProductName() {
        return manualProductName != null ? manualProductName : "";
    }

    public void setManualProductName(String manualProductName) {
        this.manualProductName = manualProductName;
    }

    public String getEffectiveProductName() {
        if (manualProduct && getManualProductName().trim().length() > 0) {
            return getManualProductName().trim();
        }
        if (getManualProductName().trim().length() > 0) {
            return getManualProductName().trim();
        }
        return getProductName();
    }

    public double getBuyPrice() {
        return buyPrice;
    }

    public void setBuyPrice(double buyPrice) {
        this.buyPrice = buyPrice;
    }

    public double getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(double sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public double getTotalBuyCost() {
        return totalBuyCost;
    }

    public void setTotalBuyCost(double totalBuyCost) {
        this.totalBuyCost = totalBuyCost;
    }

    public double getProfit() {
        return profit;
    }

    public void setProfit(double profit) {
        this.profit = profit;
    }

    public boolean isHasCostSnapshot() {
        return hasCostSnapshot;
    }

    public void setHasCostSnapshot(boolean hasCostSnapshot) {
        this.hasCostSnapshot = hasCostSnapshot;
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

    public String getPaymentMode() {
        if (paymentMode != null && paymentMode.trim().length() > 0) {
            return paymentMode.trim();
        }
        if (customValues == null) return "";
        String mode = customValues.get("cf_sale_payment_mode");
        return mode != null ? mode.trim() : "";
    }

    public void setPaymentMode(String paymentMode) {
        this.paymentMode = paymentMode != null ? paymentMode.trim() : "";
    }
}
