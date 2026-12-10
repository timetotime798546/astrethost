package com.dukantawave.app.model;

public class ModuleSetting {
    public static final String MOD_CUSTOMERS = "customers";
    public static final String MOD_STAFF = "staff";
    public static final String MOD_PRODUCTS = "products";
    public static final String MOD_SALES = "sales";
    public static final String MOD_PURCHASES = "purchases";
    public static final String MOD_UDHAR = "udhar";
    public static final String MOD_JAMA = "jama";
    public static final String MOD_STOCK_IN = "stock_in";
    public static final String MOD_STOCK_OUT = "stock_out";
    public static final String MOD_EXPENSES = "expenses";
    public static final String MOD_REPORTS = "reports";
    public static final String MOD_BILL = "bill";
    public static final String MOD_SUPPLIER = "supplier";

    private String moduleKey;
    private String labelHi;
    private String labelEn;
    private int displayOrder;
    private boolean enabled;

    public ModuleSetting() {
    }

    public ModuleSetting(String moduleKey, String labelHi, String labelEn, int displayOrder, boolean enabled) {
        this.moduleKey = moduleKey;
        this.labelHi = labelHi;
        this.labelEn = labelEn;
        this.displayOrder = displayOrder;
        this.enabled = enabled;
    }

    public String getModuleKey() {
        return moduleKey;
    }

    public void setModuleKey(String moduleKey) {
        this.moduleKey = moduleKey;
    }

    public String getLabelHi() {
        return labelHi;
    }

    public void setLabelHi(String labelHi) {
        this.labelHi = labelHi;
    }

    public String getLabelEn() {
        return labelEn;
    }

    public void setLabelEn(String labelEn) {
        this.labelEn = labelEn;
    }

    public String getDisplayLabel(boolean isHindi) {
        if (isHindi) {
            return (labelHi != null && labelHi.trim().length() > 0) ? labelHi : labelEn;
        }
        return (labelEn != null && labelEn.trim().length() > 0) ? labelEn : labelHi;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
