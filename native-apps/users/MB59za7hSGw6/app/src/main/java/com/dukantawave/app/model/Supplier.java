package com.dukantawave.app.model;

public class Supplier {
    private long id;
    private String name;
    private String mobile;
    private String address;
    private String gstin;
    private String state;
    private double openingBalance;
    private String notes;
    private long createdAt;
    private long updatedAt;

    // Computed stats
    private double totalPurchases;
    private double totalPayments;
    private double outstandingBalance;
    private int purchaseCount;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name != null ? name : ""; }
    public void setName(String name) { this.name = name; }

    public String getMobile() { return mobile != null ? mobile : ""; }
    public void setMobile(String mobile) { this.mobile = mobile; }

    public String getAddress() { return address != null ? address : ""; }
    public void setAddress(String address) { this.address = address; }

    public String getGstin() { return gstin != null ? gstin : ""; }
    public void setGstin(String gstin) { this.gstin = gstin; }

    public String getState() { return state != null ? state : ""; }
    public void setState(String state) { this.state = state; }

    public double getOpeningBalance() { return openingBalance; }
    public void setOpeningBalance(double openingBalance) { this.openingBalance = openingBalance; }

    public String getNotes() { return notes != null ? notes : ""; }
    public void setNotes(String notes) { this.notes = notes; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public double getTotalPurchases() { return totalPurchases; }
    public void setTotalPurchases(double totalPurchases) { this.totalPurchases = totalPurchases; }

    public double getTotalPayments() { return totalPayments; }
    public void setTotalPayments(double totalPayments) { this.totalPayments = totalPayments; }

    public double getOutstandingBalance() { return outstandingBalance; }
    public void setOutstandingBalance(double outstandingBalance) { this.outstandingBalance = outstandingBalance; }

    public int getPurchaseCount() { return purchaseCount; }
    public void setPurchaseCount(int purchaseCount) { this.purchaseCount = purchaseCount; }
}
