package com.dukantawave.app.model;

import java.util.ArrayList;
import java.util.List;

public class Purchase {
    public static final String STATUS_PAID = "PAID";
    public static final String STATUS_PARTIAL = "PARTIAL";
    public static final String STATUS_UNPAID = "UNPAID";

    private long id;
    private long supplierId;
    private String supplierName;
    private String supplierGstin;
    private String supplierState;
    private String invoiceNumber;
    private String purchaseDate;
    private String supplyType;
    private String gstPricingMode;
    private double totalDiscount;
    private double totalTaxable;
    private double totalCgst;
    private double totalSgst;
    private double totalIgst;
    private double totalGst;
    private double roundOff;
    private double grandTotal;
    private double amountPaid;
    private double remainingPayable;
    private String paymentMode;
    private String paymentStatus;
    private String paymentDate;
    private String paymentNotes;
    private String notes;
    private long createdAt;
    private long updatedAt;

    private List<PurchaseItem> items = new ArrayList<PurchaseItem>();
    private List<SupplierPayment> payments = new ArrayList<SupplierPayment>();

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getSupplierId() { return supplierId; }
    public void setSupplierId(long supplierId) { this.supplierId = supplierId; }

    public String getSupplierName() { return supplierName != null ? supplierName : ""; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }

    public String getSupplierGstin() { return supplierGstin != null ? supplierGstin : ""; }
    public void setSupplierGstin(String supplierGstin) { this.supplierGstin = supplierGstin; }

    public String getSupplierState() { return supplierState != null ? supplierState : ""; }
    public void setSupplierState(String supplierState) { this.supplierState = supplierState; }

    public String getInvoiceNumber() { return invoiceNumber != null ? invoiceNumber : ""; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public String getPurchaseDate() { return purchaseDate != null ? purchaseDate : ""; }
    public void setPurchaseDate(String purchaseDate) { this.purchaseDate = purchaseDate; }

    public String getSupplyType() { return supplyType != null ? supplyType : "INTRA"; }
    public void setSupplyType(String supplyType) { this.supplyType = supplyType; }

    public String getGstPricingMode() { return gstPricingMode != null ? gstPricingMode : "EXCLUSIVE"; }
    public void setGstPricingMode(String gstPricingMode) { this.gstPricingMode = gstPricingMode; }

    public double getTotalDiscount() { return totalDiscount; }
    public void setTotalDiscount(double totalDiscount) { this.totalDiscount = totalDiscount; }

    public double getTotalTaxable() { return totalTaxable; }
    public void setTotalTaxable(double totalTaxable) { this.totalTaxable = totalTaxable; }

    public double getTotalCgst() { return totalCgst; }
    public void setTotalCgst(double totalCgst) { this.totalCgst = totalCgst; }

    public double getTotalSgst() { return totalSgst; }
    public void setTotalSgst(double totalSgst) { this.totalSgst = totalSgst; }

    public double getTotalIgst() { return totalIgst; }
    public void setTotalIgst(double totalIgst) { this.totalIgst = totalIgst; }

    public double getTotalGst() { return totalGst; }
    public void setTotalGst(double totalGst) { this.totalGst = totalGst; }

    public double getRoundOff() { return roundOff; }
    public void setRoundOff(double roundOff) { this.roundOff = roundOff; }

    public double getGrandTotal() { return grandTotal; }
    public void setGrandTotal(double grandTotal) { this.grandTotal = grandTotal; }

    public double getAmountPaid() { return amountPaid; }
    public void setAmountPaid(double amountPaid) { this.amountPaid = amountPaid; }

    public double getRemainingPayable() { return remainingPayable; }
    public void setRemainingPayable(double remainingPayable) { this.remainingPayable = remainingPayable; }

    public String getPaymentMode() { return paymentMode != null ? paymentMode : "Cash"; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public String getPaymentStatus() { return paymentStatus != null ? paymentStatus : STATUS_PAID; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getPaymentDate() { return paymentDate != null ? paymentDate : ""; }
    public void setPaymentDate(String paymentDate) { this.paymentDate = paymentDate; }

    public String getPaymentNotes() { return paymentNotes != null ? paymentNotes : ""; }
    public void setPaymentNotes(String paymentNotes) { this.paymentNotes = paymentNotes; }

    public String getNotes() { return notes != null ? notes : ""; }
    public void setNotes(String notes) { this.notes = notes; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public List<PurchaseItem> getItems() { return items; }
    public void setItems(List<PurchaseItem> items) { this.items = items != null ? items : new ArrayList<PurchaseItem>(); }

    public List<SupplierPayment> getPayments() { return payments; }
    public void setPayments(List<SupplierPayment> payments) { this.payments = payments != null ? payments : new ArrayList<SupplierPayment>(); }
}
