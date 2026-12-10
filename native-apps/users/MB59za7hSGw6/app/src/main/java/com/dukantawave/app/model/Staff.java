package com.dukantawave.app.model;

public class Staff {
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_INACTIVE = "INACTIVE";

    private long id;
    private long remoteId;
    private String staffCode;
    private String name;
    private String mobile;
    private String email;
    private String loginId;
    private String role;
    private String status;
    private String notes;
    private long createdAt;
    private long updatedAt;

    // Computed payment stats
    private int paymentCount;
    private double totalPaid;

    public Staff() {
        this.role = "staff";
        this.status = STATUS_ACTIVE;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getRemoteId() {
        return remoteId;
    }

    public void setRemoteId(long remoteId) {
        this.remoteId = remoteId;
    }

    public String getStaffCode() {
        return staffCode != null ? staffCode : "";
    }

    public void setStaffCode(String staffCode) {
        this.staffCode = staffCode;
    }

    public String getName() {
        return name != null ? name : "";
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMobile() {
        return mobile != null ? mobile : "";
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getEmail() {
        return email != null ? email : "";
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getLoginId() {
        return loginId != null ? loginId : "";
    }

    public void setLoginId(String loginId) {
        this.loginId = loginId;
    }

    public String getRole() {
        return role != null && role.length() > 0 ? role : "staff";
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return STATUS_INACTIVE.equalsIgnoreCase(status) ? STATUS_INACTIVE : STATUS_ACTIVE;
    }

    public void setStatus(String status) {
        this.status = STATUS_INACTIVE.equalsIgnoreCase(status) ? STATUS_INACTIVE : STATUS_ACTIVE;
    }

    public boolean isActive() {
        return STATUS_ACTIVE.equalsIgnoreCase(getStatus());
    }

    public String getNotes() {
        return notes != null ? notes : "";
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getPaymentCount() {
        return paymentCount;
    }

    public void setPaymentCount(int paymentCount) {
        this.paymentCount = paymentCount;
    }

    public double getTotalPaid() {
        return totalPaid;
    }

    public void setTotalPaid(double totalPaid) {
        this.totalPaid = totalPaid;
    }
}
