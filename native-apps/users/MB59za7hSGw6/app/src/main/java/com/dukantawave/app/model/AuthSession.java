package com.dukantawave.app.model;

public class AuthSession {
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_STAFF = "staff";

    private boolean loggedIn;
    private long userId;
    private String role;
    private String name;
    private String phone;
    private String email;
    private String loginId;
    private String status;

    public AuthSession() {
        this.role = ROLE_ADMIN;
        this.status = "active";
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    public void setLoggedIn(boolean loggedIn) {
        this.loggedIn = loggedIn;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getRole() {
        return ROLE_STAFF.equalsIgnoreCase(role) ? ROLE_STAFF : ROLE_ADMIN;
    }

    public void setRole(String role) {
        this.role = ROLE_STAFF.equalsIgnoreCase(role) ? ROLE_STAFF : ROLE_ADMIN;
    }

    public boolean isAdmin() {
        return ROLE_ADMIN.equalsIgnoreCase(getRole());
    }

    public boolean isStaff() {
        return ROLE_STAFF.equalsIgnoreCase(getRole());
    }

    public String getName() {
        return name != null ? name : "";
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone != null ? phone : "";
    }

    public void setPhone(String phone) {
        this.phone = phone;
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

    public String getStatus() {
        return status != null ? status : "active";
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
