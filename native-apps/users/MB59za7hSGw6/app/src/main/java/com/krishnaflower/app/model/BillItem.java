package com.krishnaflower.app.model;

public class BillItem {
    private long id;
    private long billId;
    private String itemName;
    private double quantity;
    private String unit;
    private double rate;
    private double lineTotal;

    public BillItem() {
        this.unit = "Kg";
    }

    public BillItem(String itemName, double quantity, String unit, double rate) {
        this.itemName = itemName;
        this.quantity = quantity;
        this.unit = unit != null ? unit : "Kg";
        this.rate = rate;
        this.lineTotal = quantity * rate;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getBillId() {
        return billId;
    }

    public void setBillId(long billId) {
        this.billId = billId;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName != null ? itemName : "";
    }

    public double getQuantity() {
        return quantity;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
        this.lineTotal = this.quantity * this.rate;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit != null ? unit : "Kg";
    }

    public double getRate() {
        return rate;
    }

    public void setRate(double rate) {
        this.rate = rate;
        this.lineTotal = this.quantity * this.rate;
    }

    public double getLineTotal() {
        return lineTotal;
    }

    public void setLineTotal(double lineTotal) {
        this.lineTotal = lineTotal;
    }
}
