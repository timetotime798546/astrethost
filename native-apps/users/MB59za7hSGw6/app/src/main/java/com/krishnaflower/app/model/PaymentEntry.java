package com.krishnaflower.app.model;

public class PaymentEntry {
    private long id;
    private long customerId;
    private double amount;
    private String note;
    private long paidAtMillis;

    public PaymentEntry() {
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

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note != null ? note : "";
    }

    public long getPaidAtMillis() {
        return paidAtMillis;
    }

    public void setPaidAtMillis(long paidAtMillis) {
        this.paidAtMillis = paidAtMillis;
    }
}
