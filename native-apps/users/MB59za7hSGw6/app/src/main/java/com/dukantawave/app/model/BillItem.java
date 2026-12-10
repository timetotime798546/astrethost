package com.dukantawave.app.model;

public class BillItem {
    private long id;
    private long billId;
    private long productId;
    private boolean manual;
    private String productName;
    private String imei1;
    private String imei2;
    private String hsnSac;
    private String unit;
    private double quantity;
    private double rate;
    private double discount;
    private double taxableAmount;
    private double gstRate;
    private double cgstAmount;
    private double sgstAmount;
    private double igstAmount;
    private double totalGst;
    private double lineTotal;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getBillId() { return billId; }
    public void setBillId(long billId) { this.billId = billId; }

    public long getProductId() { return productId; }
    public void setProductId(long productId) { this.productId = productId; }

    public boolean isManual() { return manual; }
    public void setManual(boolean manual) { this.manual = manual; }

    public String getProductName() { return productName != null ? productName : ""; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getImei1() { return imei1 != null ? imei1 : ""; }
    public void setImei1(String imei1) { this.imei1 = imei1; }

    public String getImei2() { return imei2 != null ? imei2 : ""; }
    public void setImei2(String imei2) { this.imei2 = imei2; }

    public String getHsnSac() { return hsnSac != null ? hsnSac : ""; }
    public void setHsnSac(String hsnSac) { this.hsnSac = hsnSac; }

    public String getUnit() { return unit != null ? unit : ""; }
    public void setUnit(String unit) { this.unit = unit; }

    public double getQuantity() { return quantity; }
    public void setQuantity(double quantity) { this.quantity = quantity; }

    public double getRate() { return rate; }
    public void setRate(double rate) { this.rate = rate; }

    public double getDiscount() { return discount; }
    public void setDiscount(double discount) { this.discount = discount; }

    public double getTaxableAmount() { return taxableAmount; }
    public void setTaxableAmount(double taxableAmount) { this.taxableAmount = taxableAmount; }

    public double getGstRate() { return gstRate; }
    public void setGstRate(double gstRate) { this.gstRate = gstRate; }

    public double getCgstAmount() { return cgstAmount; }
    public void setCgstAmount(double cgstAmount) { this.cgstAmount = cgstAmount; }

    public double getSgstAmount() { return sgstAmount; }
    public void setSgstAmount(double sgstAmount) { this.sgstAmount = sgstAmount; }

    public double getIgstAmount() { return igstAmount; }
    public void setIgstAmount(double igstAmount) { this.igstAmount = igstAmount; }

    public double getTotalGst() { return totalGst; }
    public void setTotalGst(double totalGst) { this.totalGst = totalGst; }

    public double getLineTotal() { return lineTotal; }
    public void setLineTotal(double lineTotal) { this.lineTotal = lineTotal; }
}
