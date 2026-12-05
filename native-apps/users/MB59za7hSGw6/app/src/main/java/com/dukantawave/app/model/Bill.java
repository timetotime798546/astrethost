package com.dukantawave.app.model;

import java.util.ArrayList;
import java.util.List;

public class Bill {
    public static final String TYPE_SIMPLE = "SIMPLE";
    public static final String TYPE_GST = "GST";

    public static final String STATUS_PAID = "PAID";
    public static final String STATUS_PARTIAL = "PARTIAL";
    public static final String STATUS_UNPAID = "UNPAID";

    private long id;
    private String invoiceNumber;
    private String billType;
    private String billDate;
    private String billTime;
    private long customerId;
    private String customerName;
    private String customerMobile;
    private String customerAddress;
    private String customerGstin;
    private String customerState;
    private String shopName;
    private String shopPhone;
    private String shopPhone2;
    private String shopAddress;
    private String shopGstin;
    private String shopState;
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
    private double remainingBalance;
    private String paymentMode;
    private String paymentStatus;
    private String paymentDate;
    private String paymentNotes;
    private String notes;
    private long createdAt;
    private long updatedAt;

    private List<BillItem> items = new ArrayList<BillItem>();
    private List<BillPayment> payments = new ArrayList<BillPayment>();
    private String imeiHistorySummary;

    public boolean isGstBill() {
        return TYPE_GST.equals(billType);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getInvoiceNumber() { return invoiceNumber != null ? invoiceNumber : ""; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public String getBillType() { return billType != null ? billType : TYPE_SIMPLE; }
    public void setBillType(String billType) { this.billType = billType; }

    public String getBillDate() { return billDate != null ? billDate : ""; }
    public void setBillDate(String billDate) { this.billDate = billDate; }

    public String getBillTime() { return billTime != null ? billTime : ""; }
    public void setBillTime(String billTime) { this.billTime = billTime; }

    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName != null ? customerName : ""; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerMobile() { return customerMobile != null ? customerMobile : ""; }
    public void setCustomerMobile(String customerMobile) { this.customerMobile = customerMobile; }

    public String getCustomerAddress() { return customerAddress != null ? customerAddress : ""; }
    public void setCustomerAddress(String customerAddress) { this.customerAddress = customerAddress; }

    public String getCustomerGstin() { return customerGstin != null ? customerGstin : ""; }
    public void setCustomerGstin(String customerGstin) { this.customerGstin = customerGstin; }

    public String getCustomerState() { return customerState != null ? customerState : ""; }
    public void setCustomerState(String customerState) { this.customerState = customerState; }

    public String getShopName() { return shopName != null ? shopName : ""; }
    public void setShopName(String shopName) { this.shopName = shopName; }

    public String getShopPhone() { return shopPhone != null ? shopPhone : ""; }
    public void setShopPhone(String shopPhone) { this.shopPhone = shopPhone; }

    public String getShopPhone2() { return shopPhone2 != null ? shopPhone2 : ""; }
    public void setShopPhone2(String shopPhone2) { this.shopPhone2 = shopPhone2; }

    public String getShopAddress() { return shopAddress != null ? shopAddress : ""; }
    public void setShopAddress(String shopAddress) { this.shopAddress = shopAddress; }

    public String getShopGstin() { return shopGstin != null ? shopGstin : ""; }
    public void setShopGstin(String shopGstin) { this.shopGstin = shopGstin; }

    public String getShopState() { return shopState != null ? shopState : ""; }
    public void setShopState(String shopState) { this.shopState = shopState; }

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

    public double getRemainingBalance() { return remainingBalance; }
    public void setRemainingBalance(double remainingBalance) { this.remainingBalance = remainingBalance; }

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

    public List<BillItem> getItems() { return items; }
    public void setItems(List<BillItem> items) { this.items = items != null ? items : new ArrayList<BillItem>(); }

    public List<BillPayment> getPayments() { return payments; }
    public void setPayments(List<BillPayment> payments) { this.payments = payments != null ? payments : new ArrayList<BillPayment>(); }

    public String getImeiHistorySummary() { return imeiHistorySummary != null ? imeiHistorySummary : ""; }
    public void setImeiHistorySummary(String imeiHistorySummary) { this.imeiHistorySummary = imeiHistorySummary; }
}
