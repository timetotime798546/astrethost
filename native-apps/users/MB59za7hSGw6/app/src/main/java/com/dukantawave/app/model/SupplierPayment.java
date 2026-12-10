package com.dukantawave.app.model;

public class SupplierPayment {
    private long id;
    private long supplierId;
    private long purchaseId;
    private double amount;
    private String paymentMode;
    private String paymentDate;
    private String notes;
    private long createdAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getSupplierId() { return supplierId; }
    public void setSupplierId(long supplierId) { this.supplierId = supplierId; }

    public long getPurchaseId() { return purchaseId; }
    public void setPurchaseId(long purchaseId) { this.purchaseId = purchaseId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getPaymentMode() { return paymentMode != null ? paymentMode : "Cash"; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public String getPaymentDate() { return paymentDate != null ? paymentDate : ""; }
    public void setPaymentDate(String paymentDate) { this.paymentDate = paymentDate; }

    public String getNotes() { return notes != null ? notes : ""; }
    public void setNotes(String notes) { this.notes = notes; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
