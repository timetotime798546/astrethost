package com.krishnaflower.app.model;

public class ShopSettings {
    private String shopName;
    private String phone1;
    private String phone2;
    private String email;
    private String address;
    private String city;
    private String state;
    private String upiId;
    private String logoPath;
    private String qrImagePath;

    public ShopSettings() {
        this.shopName = "";
        this.phone1 = "";
        this.phone2 = "";
        this.email = "";
        this.address = "";
        this.city = "";
        this.state = "";
        this.upiId = "";
        this.logoPath = "";
        this.qrImagePath = "";
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName != null ? shopName : "";
    }

    public String getPhone1() {
        return phone1;
    }

    public void setPhone1(String phone1) {
        this.phone1 = phone1 != null ? phone1 : "";
    }

    public String getPhone2() {
        return phone2;
    }

    public void setPhone2(String phone2) {
        this.phone2 = phone2 != null ? phone2 : "";
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email != null ? email : "";
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address != null ? address : "";
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city != null ? city : "";
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state != null ? state : "";
    }

    public String getUpiId() {
        return upiId;
    }

    public void setUpiId(String upiId) {
        this.upiId = upiId != null ? upiId : "";
    }

    public String getLogoPath() {
        return logoPath;
    }

    public void setLogoPath(String logoPath) {
        this.logoPath = logoPath != null ? logoPath : "";
    }

    public String getQrImagePath() {
        return qrImagePath;
    }

    public void setQrImagePath(String qrImagePath) {
        this.qrImagePath = qrImagePath != null ? qrImagePath : "";
    }
}
