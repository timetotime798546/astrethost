package com.khatabookledger.app;

public class Transaction {
    private String id;
    private String customerId;
    private String type; // "gave" (debit) or "got" (credit)
    private double amount;
    private String note;
    private String date;

    public Transaction(String id, String customerId, String type, double amount, String note, String date) {
        this.id = id;
        this.customerId = customerId;
        this.type = type;
        this.amount = amount;
        this.note = note;
        this.date = date;
    }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getType() { return type; }
    public double getAmount() { return amount; }
    public String getNote() { return note; }
    public String getDate() { return date; }
}