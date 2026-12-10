package com.dukantawave.app.model;

public class AppSettings {
    public String shopName;
    public String shopPhone;
    public String shopPhone2;
    public String shopAddress;
    public String language;
    public String currencySymbol;
    public String businessType;
    public String shopGstin;
    public String shopState;
    public String gstPricingMode;
    public String gstRates;
    public String billPrefix;
    public String gstBillPrefix;

    public AppSettings() {
        this.shopName = "मेरा स्मार्ट शॉप";
        this.shopPhone = "";
        this.shopPhone2 = "";
        this.shopAddress = "";
        this.language = "hi";
        this.currencySymbol = "₹";
        this.businessType = "General";
        this.shopGstin = "";
        this.shopState = "09 - Uttar Pradesh";
        this.gstPricingMode = "EXCLUSIVE";
        this.gstRates = "0,5,12,18,28";
        this.billPrefix = "INV-";
        this.gstBillPrefix = "GST-";
    }
}
