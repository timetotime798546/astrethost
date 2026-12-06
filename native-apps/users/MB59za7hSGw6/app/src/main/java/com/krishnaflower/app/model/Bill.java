package com.krishnaflower.app.model;

import java.util.ArrayList;
import java.util.List;

public class Bill {
    private long id;
    private String billNumber;
    private long customerId;
    private String customerName;
    private String customerPhone;
    private String customerCity;
    private long billDateMillis;
    private double subTotal;
    private String extraChargeLabel;
    private double extraChargeAmount;
    private double grandTotal;
    private double receivedAmount;
    private double balanceDue;
    private String pdfPath;
    private String imagePath;
    private List<BillItem> items;

    public Bill() {
        this.items = new ArrayList<BillItem>();
        this.extraChargeLabel = "";
        this.pdfPath = "";
        this.imagePath = "";
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getBillNumber() {
        return billNumber;
    }

    public void setBillNumber(String billNumber) {
        this.billNumber = billNumber != null ? billNumber : "";
    }

    public long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(long customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName != null ? customerName : "";
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone != null ? customerPhone : "";
    }

    public String getCustomerCity() {
        return customerCity;
    }

    public void setCustomerCity(String customerCity) {
        this.customerCity = customerCity != null ? customerCity : "";
    }

    public long getBillDateMillis() {
        return billDateMillis;
    }

    public void setBillDateMillis(long billDateMillis) {
        this.billDateMillis = billDateMillis;
    }

    public double getSubTotal() {
        return subTotal;
    }

    public void setSubTotal(double subTotal) {
        this.subTotal = subTotal;
    }

    public String getExtraChargeLabel() {
        return extraChargeLabel;
    }

    public void setExtraChargeLabel(String extraChargeLabel) {
        this.extraChargeLabel = extraChargeLabel != null ? extraChargeLabel : "";
    }

    public double getExtraChargeAmount() {
        return extraChargeAmount;
    }

    public void setExtraChargeAmount(double extraChargeAmount) {
        this.extraChargeAmount = extraChargeAmount;
    }

    public double getGrandTotal() {
        return grandTotal;
    }

    public void setGrandTotal(double grandTotal) {
        this.grandTotal = grandTotal;
    }

    public double getReceivedAmount() {
        return receivedAmount;
    }

    public void setReceivedAmount(double receivedAmount) {
        this.receivedAmount = receivedAmount;
    }

    public double getBalanceDue() {
        return balanceDue;
    }

    public void setBalanceDue(double balanceDue) {
        this.balanceDue = balanceDue;
    }

    public String getPdfPath() {
        return pdfPath;
    }

    public void setPdfPath(String pdfPath) {
        this.pdfPath = pdfPath != null ? pdfPath : "";
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath != null ? imagePath : "";
    }

    public List<BillItem> getItems() {
        return items;
    }

    public void setItems(List<BillItem> items) {
        this.items = items != null ? items : new ArrayList<BillItem>();
    }
}
