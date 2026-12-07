package com.khatabookledger.app;

public class Customer {
    private String id;
    private String name;
    private String phone;
    private String address;
    private double totalGave; // Money you gave to customer (Debit)
    private double totalGot;  // Money you received from customer (Credit)

    public Customer(String id, String name, String phone, String address) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.totalGave = 0.0;
        this.totalGot = 0.0;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }

    public double getTotalGave() { return totalGave; }
    public void setTotalGave(double totalGave) { this.totalGave = totalGave; }

    public double getTotalGot() { return totalGot; }
    public void setTotalGot(double totalGot) { this.totalGot = totalGot; }

    // Net balance calculation: positive means customer owes you money (You'll Get),
    // negative means you owe customer (You'll Give).
    public double getNetBalance() {
        return totalGave - totalGot;
    }
}