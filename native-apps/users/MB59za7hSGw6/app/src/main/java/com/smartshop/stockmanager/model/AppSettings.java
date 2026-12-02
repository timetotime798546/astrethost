package com.smartshop.stockmanager.model;

public class AppSettings {
    public String shopName;
    public String shopPhone;
    public String shopAddress;
    public String language;
    public String currencySymbol;
    public String businessType;

    public AppSettings() {
        this.shopName = "मेरा स्मार्ट शॉप";
        this.shopPhone = "";
        this.shopAddress = "";
        this.language = "hi";
        this.currencySymbol = "₹";
        this.businessType = "General";
    }
}
