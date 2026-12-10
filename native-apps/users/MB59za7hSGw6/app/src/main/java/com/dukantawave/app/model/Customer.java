package com.dukantawave.app.model;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class Customer {
    public static final String MODE_CASH = "Cash";
    public static final String MODE_ONLINE = "Online";

    private long id;
    private long remoteId;
    private String name;
    private String mobile;
    private String email;
    private String address;
    private String paymentMode;
    private long addedByMemberId;
    private String addedByName;
    private String syncKey;
    private double openingBalance;
    private long createdAt;
    private long updatedAt;

    // Computed summary fields
    private double totalUdhar;
    private double totalJama;
    private double pendingBalance;

    private Map<String, String> customValues;

    public Customer() {
        this.paymentMode = MODE_CASH;
        this.syncKey = "";
        this.customValues = new HashMap<String, String>();
    }

    public static String normalizeName(String rawName) {
        if (rawName == null) return "";
        return rawName.trim().replaceAll("\\s+", " ").toLowerCase(Locale.US);
    }

    public static String normalizePhone(String rawPhone) {
        if (rawPhone == null) return "";
        String digits = rawPhone.replaceAll("[^0-9]", "");
        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        } else if (digits.length() == 11 && digits.startsWith("0")) {
            digits = digits.substring(1);
        } else if (digits.length() > 10) {
            digits = digits.substring(digits.length() - 10);
        }
        return digits;
    }

    public static String buildSyncKey(String name, String mobile) {
        String nn = normalizeName(name);
        String np = normalizePhone(mobile);
        if (np.length() > 0 && nn.length() > 0) {
            return "np:" + np + "|" + nn;
        }
        if (np.length() > 0) {
            return "p:" + np;
        }
        if (nn.length() > 0) {
            return "n:" + nn;
        }
        return "";
    }

    public static String buildDedupGroupKey(Customer c) {
        if (c == null) return "";
        String nn = normalizeName(c.getName());
        String np = normalizePhone(c.getMobile());
        if (np.length() > 0 && nn.length() > 0) {
            return "np:" + np + "|" + nn;
        }
        if (np.length() > 0) {
            return "p:" + np;
        }
        if (nn.length() > 0) {
            return "n:" + nn + "|m:" + c.getAddedByMemberId();
        }
        if (c.getRemoteId() > 0) {
            return "rid:" + c.getRemoteId();
        }
        return "lid:" + c.getId();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getRemoteId() {
        return remoteId;
    }

    public void setRemoteId(long remoteId) {
        this.remoteId = remoteId;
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

    public String getEmail() {
        return email != null ? email : "";
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address != null ? address : "";
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPaymentMode() {
        return MODE_ONLINE.equalsIgnoreCase(paymentMode) ? MODE_ONLINE : MODE_CASH;
    }

    public void setPaymentMode(String paymentMode) {
        this.paymentMode = MODE_ONLINE.equalsIgnoreCase(paymentMode) ? MODE_ONLINE : MODE_CASH;
    }

    public boolean isOnlineMode() {
        return MODE_ONLINE.equalsIgnoreCase(getPaymentMode());
    }

    public long getAddedByMemberId() {
        return addedByMemberId;
    }

    public void setAddedByMemberId(long addedByMemberId) {
        this.addedByMemberId = addedByMemberId;
    }

    public String getAddedByName() {
        return addedByName != null ? addedByName : "";
    }

    public void setAddedByName(String addedByName) {
        this.addedByName = addedByName;
    }

    public String getSyncKey() {
        if (syncKey != null && syncKey.length() > 0) {
            return syncKey;
        }
        return buildSyncKey(getName(), getMobile());
    }

    public void setSyncKey(String syncKey) {
        this.syncKey = syncKey != null ? syncKey : "";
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
