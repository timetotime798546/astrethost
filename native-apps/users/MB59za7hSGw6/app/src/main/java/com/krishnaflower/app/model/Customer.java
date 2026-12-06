package com.krishnaflower.app.model;

public class Customer {
    private long id;
    private String name;
    private String phone;
    private String address;
    private double balance;
    private long createdAt;

    public Customer() {
    }

    public Customer(long id, String name, String phone, String address, double balance, long createdAt) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.balance = balance;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name : "";
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone != null ? phone : "";
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address != null ? address : "";
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
