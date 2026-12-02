package com.smartshop.stockmanager.model;

public class StockMovement {
    public static final String MOVE_IN = "STOCK_IN";
    public static final String MOVE_OUT = "STOCK_OUT";
    public static final String MOVE_ADJUST = "ADJUSTMENT";

    private long id;
    private long productId;
    private String productName;
    private String movementType;
    private double quantityChange;
    private double previousQty;
    private double newQty;
    private String note;
    private String movementDate;
    private long createdAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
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

    public String getMovementType() {
        return movementType != null ? movementType : MOVE_IN;
    }

    public void setMovementType(String movementType) {
        this.movementType = movementType;
    }

    public double getQuantityChange() {
        return quantityChange;
    }

    public void setQuantityChange(double quantityChange) {
        this.quantityChange = quantityChange;
    }

    public double getPreviousQty() {
        return previousQty;
    }

    public void setPreviousQty(double previousQty) {
        this.previousQty = previousQty;
    }

    public double getNewQty() {
        return newQty;
    }

    public void setNewQty(double newQty) {
        this.newQty = newQty;
    }

    public String getNote() {
        return note != null ? note : "";
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getMovementDate() {
        return movementDate != null ? movementDate : "";
    }

    public void setMovementDate(String movementDate) {
        this.movementDate = movementDate;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
