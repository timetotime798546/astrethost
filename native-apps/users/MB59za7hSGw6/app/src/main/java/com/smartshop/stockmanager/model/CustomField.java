package com.smartshop.stockmanager.model;

import java.util.ArrayList;
import java.util.List;

public class CustomField {
    public static final String TYPE_TEXT = "TEXT";
    public static final String TYPE_NUMBER = "NUMBER";
    public static final String TYPE_DECIMAL = "DECIMAL";
    public static final String TYPE_PHONE = "PHONE";
    public static final String TYPE_DATE = "DATE";
    public static final String TYPE_DROPDOWN = "DROPDOWN";
    public static final String TYPE_MULTILINE = "MULTILINE";
    public static final String TYPE_CHECKBOX = "CHECKBOX";
    public static final String TYPE_CURRENCY = "CURRENCY";

    private String fieldId;
    private String moduleKey;
    private String fieldName;
    private String fieldLabelHi;
    private String fieldLabelEn;
    private String fieldType;
    private boolean required;
    private String defaultValue;
    private String dropdownOptions;
    private int displayOrder;
    private boolean enabled;
    private boolean coreField;

    public CustomField() {
        this.fieldType = TYPE_TEXT;
        this.enabled = true;
        this.required = false;
        this.coreField = false;
        this.defaultValue = "";
        this.dropdownOptions = "";
    }

    public String getFieldId() {
        return fieldId;
    }

    public void setFieldId(String fieldId) {
        this.fieldId = fieldId;
    }

    public String getModuleKey() {
        return moduleKey;
    }

    public void setModuleKey(String moduleKey) {
        this.moduleKey = moduleKey;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getFieldLabelHi() {
        return fieldLabelHi;
    }

    public void setFieldLabelHi(String fieldLabelHi) {
        this.fieldLabelHi = fieldLabelHi;
    }

    public String getFieldLabelEn() {
        return fieldLabelEn;
    }

    public void setFieldLabelEn(String fieldLabelEn) {
        this.fieldLabelEn = fieldLabelEn;
    }

    public String getDisplayLabel(boolean isHindi) {
        if (isHindi) {
            if (fieldLabelHi != null && fieldLabelHi.trim().length() > 0) {
                return fieldLabelHi;
            }
            if (fieldLabelEn != null && fieldLabelEn.trim().length() > 0) {
                return fieldLabelEn;
            }
        } else {
            if (fieldLabelEn != null && fieldLabelEn.trim().length() > 0) {
                return fieldLabelEn;
            }
            if (fieldLabelHi != null && fieldLabelHi.trim().length() > 0) {
                return fieldLabelHi;
            }
        }
        return fieldName != null ? fieldName : "";
    }

    public String getFieldType() {
        return fieldType;
    }

    public void setFieldType(String fieldType) {
        this.fieldType = fieldType;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public String getDefaultValue() {
        return defaultValue != null ? defaultValue : "";
    }

    public void setDefaultValue(String defaultValue) {
        this.defaultValue = defaultValue;
    }

    public String getDropdownOptions() {
        return dropdownOptions != null ? dropdownOptions : "";
    }

    public void setDropdownOptions(String dropdownOptions) {
        this.dropdownOptions = dropdownOptions;
    }

    public List<String> getParsedDropdownOptions() {
        List<String> list = new ArrayList<String>();
        if (dropdownOptions == null || dropdownOptions.trim().length() == 0) {
            return list;
        }
        String[] parts = dropdownOptions.split(",");
        for (int i = 0; i < parts.length; i++) {
            String trimmed = parts[i].trim();
            if (trimmed.length() > 0) {
                list.add(trimmed);
            }
        }
        return list;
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

    public boolean isCoreField() {
        return coreField;
    }

    public void setCoreField(boolean coreField) {
        this.coreField = coreField;
    }

    public static String[] getAllFieldTypes() {
        return new String[]{
                TYPE_TEXT,
                TYPE_NUMBER,
                TYPE_DECIMAL,
                TYPE_PHONE,
                TYPE_DATE,
                TYPE_DROPDOWN,
                TYPE_MULTILINE,
                TYPE_CHECKBOX,
                TYPE_CURRENCY
        };
    }
}
