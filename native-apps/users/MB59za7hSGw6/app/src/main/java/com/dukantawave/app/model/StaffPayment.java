package com.dukantawave.app.model;

public class StaffPayment {
    public static final String MODE_CASH = "Cash";
    public static final String MODE_ONLINE = "Online";

    private long id;
    private long staffId;
    private double amount;
    private String paymentMode;
    private String paymentDate;
    private String note;
    private long createdAt;

    public StaffPayment() {
        this.paymentMode = MODE_CASH;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getStaffId() {
        return staffId;
    }

    public void setStaffId(long staffId) {
        this.staffId = staffId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getPaymentMode() {
        if (MODE_ONLINE.equalsIgnoreCase(paymentMode)) {
            return MODE_ONLINE;
        }
        return MODE_CASH;
    }

    public void setPaymentMode(String paymentMode) {
        if (MODE_ONLINE.equalsIgnoreCase(paymentMode)) {
            this.paymentMode = MODE_ONLINE;
        } else {
            this.paymentMode = MODE_CASH;
        }
    }

    public boolean isOnline() {
        return MODE_ONLINE.equalsIgnoreCase(getPaymentMode());
    }

    public String getPaymentDate() {
        return paymentDate != null ? paymentDate : "";
    }

    public void setPaymentDate(String paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getNote() {
        return note != null ? note : "";
    }

    public void setNote(String note) {
        this.note = note;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
