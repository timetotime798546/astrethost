package com.dukantawave.app.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.dukantawave.app.model.AppSettings;
import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.Customer;
import com.dukantawave.app.model.DashboardStats;
import com.dukantawave.app.model.LedgerTransaction;
import com.dukantawave.app.model.ModuleSetting;
import com.dukantawave.app.model.Product;
import com.dukantawave.app.model.SalesSummary;
import com.dukantawave.app.model.StockMovement;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class ShopRepository {

    private final DatabaseHelper dbHelper;

    public ShopRepository(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    public static String todayIso() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String yesterdayIso() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -1);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
    }

    public static String monthStartIso() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
    }

    public static String monthEndIso() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
    }

    // ==================== APP SETTINGS ====================

    public AppSettings getAppSettings() {
        AppSettings settings = new AppSettings();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT setting_key, setting_value FROM " + DatabaseHelper.TBL_APP_SETTINGS, null);
        try {
            while (c.moveToNext()) {
                String k = c.getString(0);
                String v = c.getString(1);
                if ("shop_name".equals(k)) settings.shopName = v;
                else if ("shop_phone".equals(k)) settings.shopPhone = v;
                else if ("shop_address".equals(k)) settings.shopAddress = v;
                else if ("language".equals(k)) settings.language = v;
                else if ("currency_symbol".equals(k)) settings.currencySymbol = v;
                else if ("business_type".equals(k)) settings.businessType = v;
            }
        } finally {
            c.close();
        }
        return settings;
    }

    public void saveAppSettings(AppSettings settings) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            upsertAppSetting(db, "shop_name", settings.shopName);
            upsertAppSetting(db, "shop_phone", settings.shopPhone);
            upsertAppSetting(db, "shop_address", settings.shopAddress);
            upsertAppSetting(db, "language", settings.language);
            upsertAppSetting(db, "currency_symbol", settings.currencySymbol);
            upsertAppSetting(db, "business_type", settings.businessType);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void setLanguage(String lang) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        upsertAppSetting(db, "language", lang);
    }

    private void upsertAppSetting(SQLiteDatabase db, String key, String value) {
        ContentValues cv = new ContentValues();
        cv.put("setting_key", key);
        cv.put("setting_value", value != null ? value : "");
        db.insertWithOnConflict(DatabaseHelper.TBL_APP_SETTINGS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ==================== MODULES ====================

    public List<ModuleSetting> getAllModules() {
        List<ModuleSetting> list = new ArrayList<ModuleSetting>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT module_key, label_hi, label_en, display_order, is_enabled FROM "
                + DatabaseHelper.TBL_MODULE_SETTINGS + " ORDER BY display_order ASC", null);
        try {
            while (c.moveToNext()) {
                ModuleSetting m = new ModuleSetting();
                m.setModuleKey(c.getString(0));
                m.setLabelHi(c.getString(1));
                m.setLabelEn(c.getString(2));
                m.setDisplayOrder(c.getInt(3));
                m.setEnabled(c.getInt(4) == 1);
                list.add(m);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public List<ModuleSetting> getEnabledModules() {
        List<ModuleSetting> all = getAllModules();
        List<ModuleSetting> enabled = new ArrayList<ModuleSetting>();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).isEnabled()) {
                enabled.add(all.get(i));
            }
        }
        return enabled;
    }

    public ModuleSetting getModule(String moduleKey) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT module_key, label_hi, label_en, display_order, is_enabled FROM "
                + DatabaseHelper.TBL_MODULE_SETTINGS + " WHERE module_key = ?", new String[]{moduleKey});
        try {
            if (c.moveToFirst()) {
                return new ModuleSetting(c.getString(0), c.getString(1), c.getString(2), c.getInt(3), c.getInt(4) == 1);
            }
        } finally {
            c.close();
        }
        return null;
    }

    public void saveModuleSettings(List<ModuleSetting> modules) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            for (int i = 0; i < modules.size(); i++) {
                ModuleSetting m = modules.get(i);
                ContentValues cv = new ContentValues();
                cv.put("module_key", m.getModuleKey());
                cv.put("label_hi", m.getLabelHi());
                cv.put("label_en", m.getLabelEn());
                cv.put("display_order", i + 1);
                cv.put("is_enabled", m.isEnabled() ? 1 : 0);
                db.insertWithOnConflict(DatabaseHelper.TBL_MODULE_SETTINGS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ==================== CUSTOM FIELDS ====================

    public List<CustomField> getFieldsForModule(String moduleKey, boolean onlyEnabled) {
        List<CustomField> list = new ArrayList<CustomField>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT field_id, module_key, field_name, field_label_hi, field_label_en, "
                + "field_type, is_required, default_value, dropdown_options, display_order, is_enabled, is_core_field "
                + "FROM " + DatabaseHelper.TBL_CUSTOM_FIELDS + " WHERE module_key = ? ";
        if (onlyEnabled) {
            sql += "AND is_enabled = 1 ";
        }
        sql += "ORDER BY display_order ASC";
        Cursor c = db.rawQuery(sql, new String[]{moduleKey});
        try {
            while (c.moveToNext()) {
                list.add(cursorToCustomField(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public CustomField getCustomFieldById(String fieldId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT field_id, module_key, field_name, field_label_hi, field_label_en, "
                + "field_type, is_required, default_value, dropdown_options, display_order, is_enabled, is_core_field "
                + "FROM " + DatabaseHelper.TBL_CUSTOM_FIELDS + " WHERE field_id = ?", new String[]{fieldId});
        try {
            if (c.moveToFirst()) {
                return cursorToCustomField(c);
            }
        } finally {
            c.close();
        }
        return null;
    }

    private CustomField cursorToCustomField(Cursor c) {
        CustomField f = new CustomField();
        f.setFieldId(c.getString(0));
        f.setModuleKey(c.getString(1));
        f.setFieldName(c.getString(2));
        f.setFieldLabelHi(c.getString(3));
        f.setFieldLabelEn(c.getString(4));
        f.setFieldType(c.getString(5));
        f.setRequired(c.getInt(6) == 1);
        f.setDefaultValue(c.getString(7));
        f.setDropdownOptions(c.getString(8));
        f.setDisplayOrder(c.getInt(9));
        f.setEnabled(c.getInt(10) == 1);
        f.setCoreField(c.getInt(11) == 1);
        return f;
    }

    public void saveCustomField(CustomField field) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        if (field.getFieldId() == null || field.getFieldId().trim().length() == 0) {
            field.setFieldId("cf_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
            Cursor c = db.rawQuery("SELECT COALESCE(MAX(display_order), 0) + 1 FROM "
                    + DatabaseHelper.TBL_CUSTOM_FIELDS + " WHERE module_key = ?", new String[]{field.getModuleKey()});
            try {
                if (c.moveToFirst()) {
                    field.setDisplayOrder(c.getInt(0));
                }
            } finally {
                c.close();
            }
        }
        ContentValues cv = new ContentValues();
        cv.put("field_id", field.getFieldId());
        cv.put("module_key", field.getModuleKey());
        cv.put("field_name", field.getFieldName());
        cv.put("field_label_hi", field.getFieldLabelHi());
        cv.put("field_label_en", field.getFieldLabelEn());
        cv.put("field_type", field.getFieldType());
        cv.put("is_required", field.isRequired() ? 1 : 0);
        cv.put("default_value", field.getDefaultValue());
        cv.put("dropdown_options", field.getDropdownOptions());
        cv.put("display_order", field.getDisplayOrder());
        cv.put("is_enabled", field.isEnabled() ? 1 : 0);
        cv.put("is_core_field", field.isCoreField() ? 1 : 0);
        db.insertWithOnConflict(DatabaseHelper.TBL_CUSTOM_FIELDS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void updateCustomFieldOrder(List<CustomField> orderedFields) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            for (int i = 0; i < orderedFields.size(); i++) {
                ContentValues cv = new ContentValues();
                cv.put("display_order", i + 1);
                db.update(DatabaseHelper.TBL_CUSTOM_FIELDS, cv, "field_id = ?",
                        new String[]{orderedFields.get(i).getFieldId()});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void deleteCustomFieldAndValues(String fieldId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(DatabaseHelper.TBL_CUSTOM_FIELD_VALUES, "field_id = ?", new String[]{fieldId});
            db.delete(DatabaseHelper.TBL_CUSTOM_FIELDS, "field_id = ? AND is_core_field = 0", new String[]{fieldId});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void applyBusinessPreset(String businessType) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            upsertAppSetting(db, "business_type", businessType);
            if ("Mobile Shop".equals(businessType)) {
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "imei_1", "IMEI नंबर 1", "IMEI Number 1", CustomField.TYPE_TEXT, true, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "imei_2", "IMEI नंबर 2", "IMEI Number 2", CustomField.TYPE_TEXT, false, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "model_no", "मॉडल नंबर", "Model", CustomField.TYPE_TEXT, true, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "ram_storage", "RAM / Storage", "RAM / Storage", CustomField.TYPE_DROPDOWN, false, "8GB/128GB", "4GB/64GB,6GB/128GB,8GB/128GB,8GB/256GB,12GB/256GB");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "warranty_months", "वारंटी (माह)", "Warranty (Months)", CustomField.TYPE_NUMBER, false, "12", "");
            } else if ("Medical Store".equals(businessType)) {
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "batch_no", "बैच नंबर", "Batch Number", CustomField.TYPE_TEXT, true, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "expiry_date", "एक्सपायरी तारीख", "Expiry Date", CustomField.TYPE_DATE, true, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "manufacturer", "कंपनी / निर्माता", "Manufacturer", CustomField.TYPE_TEXT, false, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "rx_required", "डॉक्टर पर्ची जरूरी", "Prescription Required", CustomField.TYPE_CHECKBOX, false, "false", "");
            } else if ("Clothing Store".equals(businessType)) {
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "size", "साइज (Size)", "Size", CustomField.TYPE_DROPDOWN, true, "M", "XS,S,M,L,XL,XXL,Free Size");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "color", "रंग (Color)", "Color", CustomField.TYPE_TEXT, false, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "fabric", "कपड़ा (Fabric)", "Fabric", CustomField.TYPE_TEXT, false, "", "");
            } else if ("Hardware Shop".equals(businessType)) {
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "weight_size", "वजन / साइज", "Weight / Dimension", CustomField.TYPE_TEXT, false, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "material_grade", "ग्रेड / मटेरियल", "Material Grade", CustomField.TYPE_TEXT, false, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "rack_location", "रैक नंबर", "Rack Location", CustomField.TYPE_TEXT, false, "", "");
            } else if ("Kirana Store".equals(businessType)) {
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "weight_pack", "पैकेट वजन", "Pack Weight", CustomField.TYPE_TEXT, false, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "expiry_date", "एक्सपायरी तारीख", "Expiry Date", CustomField.TYPE_DATE, false, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "mrp", "MRP (अधिकतम मूल्य)", "MRP", CustomField.TYPE_CURRENCY, false, "0", "");
            } else if ("Electronics Shop".equals(businessType)) {
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "serial_no", "सीरियल नंबर", "Serial Number", CustomField.TYPE_TEXT, false, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "model_no", "मॉडल नंबर", "Model Number", CustomField.TYPE_TEXT, false, "", "");
                addPresetField(db, ModuleSetting.MOD_PRODUCTS, "warranty_years", "वारंटी (साल)", "Warranty (Years)", CustomField.TYPE_NUMBER, false, "1", "");
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void addPresetField(SQLiteDatabase db, String moduleKey, String fieldName, String hi, String en,
                                String type, boolean required, String defVal, String opts) {
        Cursor check = db.rawQuery("SELECT field_id FROM " + DatabaseHelper.TBL_CUSTOM_FIELDS
                + " WHERE module_key = ? AND field_name = ?", new String[]{moduleKey, fieldName});
        boolean exists = false;
        try {
            exists = check.moveToFirst();
        } finally {
            check.close();
        }
        if (exists) return;

        int nextOrder = 1;
        Cursor ord = db.rawQuery("SELECT COALESCE(MAX(display_order), 0) + 1 FROM "
                + DatabaseHelper.TBL_CUSTOM_FIELDS + " WHERE module_key = ?", new String[]{moduleKey});
        try {
            if (ord.moveToFirst()) nextOrder = ord.getInt(0);
        } finally {
            ord.close();
        }

        ContentValues cv = new ContentValues();
        cv.put("field_id", "cf_" + moduleKey + "_" + fieldName);
        cv.put("module_key", moduleKey);
        cv.put("field_name", fieldName);
        cv.put("field_label_hi", hi);
        cv.put("field_label_en", en);
        cv.put("field_type", type);
        cv.put("is_required", required ? 1 : 0);
        cv.put("default_value", defVal);
        cv.put("dropdown_options", opts);
        cv.put("display_order", nextOrder);
        cv.put("is_enabled", 1);
        cv.put("is_core_field", 0);
        db.insertWithOnConflict(DatabaseHelper.TBL_CUSTOM_FIELDS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    // ==================== CUSTOM FIELD VALUES ====================

    public Map<String, String> getCustomFieldValues(String moduleKey, long recordId) {
        Map<String, String> map = new HashMap<String, String>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT field_id, field_value FROM " + DatabaseHelper.TBL_CUSTOM_FIELD_VALUES
                + " WHERE module_key = ? AND record_id = ?", new String[]{moduleKey, String.valueOf(recordId)});
        try {
            while (c.moveToNext()) {
                map.put(c.getString(0), c.getString(1));
            }
        } finally {
            c.close();
        }
        return map;
    }

    private void saveCustomFieldValues(SQLiteDatabase db, String moduleKey, long recordId, Map<String, String> values) {
        if (values == null) return;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String fieldId = entry.getKey();
            if (fieldId == null || fieldId.startsWith("core_")) {
                continue;
            }
            ContentValues cv = new ContentValues();
            cv.put("module_key", moduleKey);
            cv.put("record_id", recordId);
            cv.put("field_id", fieldId);
            cv.put("field_value", entry.getValue() != null ? entry.getValue() : "");
            db.insertWithOnConflict(DatabaseHelper.TBL_CUSTOM_FIELD_VALUES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    // ==================== CUSTOMERS ====================

    public long saveCustomer(Customer customer) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("name", customer.getName().trim());
            cv.put("mobile", customer.getMobile().trim());
            cv.put("address", customer.getAddress().trim());
            cv.put("opening_balance", customer.getOpeningBalance());
            cv.put("updated_at", now);

            long id = customer.getId();
            if (id <= 0) {
                cv.put("created_at", now);
                id = db.insertOrThrow(DatabaseHelper.TBL_CUSTOMERS, null, cv);
                customer.setId(id);
            } else {
                db.update(DatabaseHelper.TBL_CUSTOMERS, cv, "id = ?", new String[]{String.valueOf(id)});
            }
            saveCustomFieldValues(db, ModuleSetting.MOD_CUSTOMERS, id, customer.getCustomValues());
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public void deleteCustomer(long customerId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(DatabaseHelper.TBL_CUSTOM_FIELD_VALUES, "module_key = ? AND record_id = ?",
                    new String[]{ModuleSetting.MOD_CUSTOMERS, String.valueOf(customerId)});
            db.delete(DatabaseHelper.TBL_TRANSACTIONS, "customer_id = ?",
                    new String[]{String.valueOf(customerId)});
            db.delete(DatabaseHelper.TBL_CUSTOMERS, "id = ?",
                    new String[]{String.valueOf(customerId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public Customer getCustomerById(long customerId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, name, mobile, address, opening_balance, created_at, updated_at FROM "
                + DatabaseHelper.TBL_CUSTOMERS + " WHERE id = ?", new String[]{String.valueOf(customerId)});
        Customer customer = null;
        try {
            if (c.moveToFirst()) {
                customer = cursorToCustomer(c);
            }
        } finally {
            c.close();
        }
        if (customer != null) {
            populateCustomerStats(db, customer);
            customer.setCustomValues(getCustomFieldValues(ModuleSetting.MOD_CUSTOMERS, customer.getId()));
        }
        return customer;
    }

    public List<Customer> getAllCustomers(String query, String filterMode, Map<String, String> customFilters) {
        List<Customer> list = new ArrayList<Customer>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, name, mobile, address, opening_balance, created_at, updated_at FROM "
                + DatabaseHelper.TBL_CUSTOMERS + " ORDER BY name COLLATE NOCASE ASC", null);
        try {
            while (c.moveToNext()) {
                Customer cust = cursorToCustomer(c);
                populateCustomerStats(db, cust);
                cust.setCustomValues(getCustomFieldValues(ModuleSetting.MOD_CUSTOMERS, cust.getId()));
                if (matchesCustomerFilter(cust, query, filterMode, customFilters)) {
                    list.add(cust);
                }
            }
        } finally {
            c.close();
        }
        return list;
    }

    private Customer cursorToCustomer(Cursor c) {
        Customer cust = new Customer();
        cust.setId(c.getLong(0));
        cust.setName(c.getString(1));
        cust.setMobile(c.getString(2));
        cust.setAddress(c.getString(3));
        cust.setOpeningBalance(c.getDouble(4));
        cust.setCreatedAt(c.getLong(5));
        cust.setUpdatedAt(c.getLong(6));
        return cust;
    }

    private void populateCustomerStats(SQLiteDatabase db, Customer customer) {
        // Pending Balance = Total Udhar - Total Jama
        // Opening balance is included in Total Udhar (if positive) or Total Jama (if negative)
        double txUdhar = 0;
        double txJama = 0;
        Cursor c = db.rawQuery("SELECT type, COALESCE(SUM(amount), 0) FROM " + DatabaseHelper.TBL_TRANSACTIONS
                + " WHERE customer_id = ? GROUP BY type", new String[]{String.valueOf(customer.getId())});
        try {
            while (c.moveToNext()) {
                String t = c.getString(0);
                double sum = c.getDouble(1);
                if (LedgerTransaction.TYPE_UDHAR.equals(t)) {
                    txUdhar += sum;
                } else if (LedgerTransaction.TYPE_JAMA.equals(t)) {
                    txJama += sum;
                }
            }
        } finally {
            c.close();
        }
        double opening = customer.getOpeningBalance();
        double totalUdhar = txUdhar + (opening > 0 ? opening : 0);
        double totalJama = txJama + (opening < 0 ? Math.abs(opening) : 0);
        customer.setTotalUdhar(totalUdhar);
        customer.setTotalJama(totalJama);
        customer.setPendingBalance(totalUdhar - totalJama);
    }

    private boolean matchesCustomerFilter(Customer cust, String query, String filterMode, Map<String, String> customFilters) {
        if ("PENDING".equals(filterMode) && cust.getPendingBalance() <= 0.001) {
            return false;
        }
        if ("CLEAR".equals(filterMode) && cust.getPendingBalance() > 0.001) {
            return false;
        }
        if (customFilters != null && !customFilters.isEmpty()) {
            for (Map.Entry<String, String> e : customFilters.entrySet()) {
                String expected = e.getValue();
                if (expected != null && expected.length() > 0) {
                    String actual = cust.getCustomValues().get(e.getKey());
                    if (actual == null || !actual.equalsIgnoreCase(expected)) {
                        return false;
                    }
                }
            }
        }
        if (query != null && query.trim().length() > 0) {
            String q = query.trim().toLowerCase(Locale.US);
            if (cust.getName().toLowerCase(Locale.US).contains(q)) return true;
            if (cust.getMobile().toLowerCase(Locale.US).contains(q)) return true;
            if (cust.getAddress().toLowerCase(Locale.US).contains(q)) return true;
            for (String v : cust.getCustomValues().values()) {
                if (v != null && v.toLowerCase(Locale.US).contains(q)) return true;
            }
            return false;
        }
        return true;
    }

    // ==================== PRODUCTS ====================

    public long saveProduct(Product product) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            boolean isNew = product.getId() <= 0;
            double oldQty = 0;
            if (!isNew) {
                Product existing = getProductById(product.getId());
                if (existing != null) oldQty = existing.getQuantity();
            }

            ContentValues cv = new ContentValues();
            cv.put("name", product.getName().trim());
            cv.put("code", product.getCode().trim());
            cv.put("barcode", product.getBarcode().trim());
            cv.put("purchase_price", product.getPurchasePrice());
            cv.put("selling_price", product.getSellingPrice());
            cv.put("quantity", product.getQuantity());
            cv.put("low_stock_limit", product.getLowStockLimit());
            cv.put("category", product.getCategory().trim());
            cv.put("description", product.getDescription().trim());
            cv.put("updated_at", now);

            long id = product.getId();
            if (isNew) {
                cv.put("created_at", now);
                id = db.insertOrThrow(DatabaseHelper.TBL_PRODUCTS, null, cv);
                product.setId(id);
                if (product.getQuantity() > 0) {
                    recordStockMovementInternal(db, id, StockMovement.MOVE_IN, product.getQuantity(),
                            0, product.getQuantity(), "Opening Stock", todayIso(), now);
                }
            } else {
                db.update(DatabaseHelper.TBL_PRODUCTS, cv, "id = ?", new String[]{String.valueOf(id)});
                double diff = product.getQuantity() - oldQty;
                if (Math.abs(diff) > 0.0001) {
                    recordStockMovementInternal(db, id, StockMovement.MOVE_ADJUST, diff,
                            oldQty, product.getQuantity(), "Product Edit Adjustment", todayIso(), now);
                }
            }
            saveCustomFieldValues(db, ModuleSetting.MOD_PRODUCTS, id, product.getCustomValues());
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public void deleteProduct(long productId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(DatabaseHelper.TBL_CUSTOM_FIELD_VALUES, "module_key = ? AND record_id = ?",
                    new String[]{ModuleSetting.MOD_PRODUCTS, String.valueOf(productId)});
            db.delete(DatabaseHelper.TBL_STOCK_MOVEMENTS, "product_id = ?",
                    new String[]{String.valueOf(productId)});
            db.delete(DatabaseHelper.TBL_PRODUCTS, "id = ?",
                    new String[]{String.valueOf(productId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public Product getProductById(long productId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, name, code, barcode, purchase_price, selling_price, "
                + "quantity, low_stock_limit, category, description, created_at, updated_at FROM "
                + DatabaseHelper.TBL_PRODUCTS + " WHERE id = ?", new String[]{String.valueOf(productId)});
        Product product = null;
        try {
            if (c.moveToFirst()) {
                product = cursorToProduct(c);
            }
        } finally {
            c.close();
        }
        if (product != null) {
            product.setCustomValues(getCustomFieldValues(ModuleSetting.MOD_PRODUCTS, product.getId()));
        }
        return product;
    }

    public List<Product> getAllProducts(String query, boolean lowStockOnly, Map<String, String> customFilters) {
        List<Product> list = new ArrayList<Product>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, name, code, barcode, purchase_price, selling_price, "
                + "quantity, low_stock_limit, category, description, created_at, updated_at FROM "
                + DatabaseHelper.TBL_PRODUCTS + " ORDER BY name COLLATE NOCASE ASC", null);
        try {
            while (c.moveToNext()) {
                Product p = cursorToProduct(c);
                p.setCustomValues(getCustomFieldValues(ModuleSetting.MOD_PRODUCTS, p.getId()));
                if (matchesProductFilter(p, query, lowStockOnly, customFilters)) {
                    list.add(p);
                }
            }
        } finally {
            c.close();
        }
        return list;
    }

    private Product cursorToProduct(Cursor c) {
        Product p = new Product();
        p.setId(c.getLong(0));
        p.setName(c.getString(1));
        p.setCode(c.getString(2));
        p.setBarcode(c.getString(3));
        p.setPurchasePrice(c.getDouble(4));
        p.setSellingPrice(c.getDouble(5));
        p.setQuantity(c.getDouble(6));
        p.setLowStockLimit(c.getDouble(7));
        p.setCategory(c.getString(8));
        p.setDescription(c.getString(9));
        p.setCreatedAt(c.getLong(10));
        p.setUpdatedAt(c.getLong(11));
        return p;
    }

    private boolean matchesProductFilter(Product p, String query, boolean lowStockOnly, Map<String, String> customFilters) {
        if (lowStockOnly && !p.isLowStock()) {
            return false;
        }
        if (customFilters != null && !customFilters.isEmpty()) {
            for (Map.Entry<String, String> e : customFilters.entrySet()) {
                String expected = e.getValue();
                if (expected != null && expected.length() > 0) {
                    String actual = p.getCustomValues().get(e.getKey());
                    if (actual == null || !actual.equalsIgnoreCase(expected)) {
                        return false;
                    }
                }
            }
        }
        if (query != null && query.trim().length() > 0) {
            String q = query.trim().toLowerCase(Locale.US);
            if (p.getName().toLowerCase(Locale.US).contains(q)) return true;
            if (p.getCode().toLowerCase(Locale.US).contains(q)) return true;
            if (p.getBarcode().toLowerCase(Locale.US).contains(q)) return true;
            if (p.getCategory().toLowerCase(Locale.US).contains(q)) return true;
            if (p.getDescription().toLowerCase(Locale.US).contains(q)) return true;
            for (String v : p.getCustomValues().values()) {
                if (v != null && v.toLowerCase(Locale.US).contains(q)) return true;
            }
            return false;
        }
        return true;
    }

    // ==================== STOCK MANAGEMENT ====================

    public void adjustProductStock(long productId, String movementType, double qtyValue, String note, String date) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            Product product = getProductById(productId);
            if (product == null) {
                throw new IllegalArgumentException("Product not found");
            }
            double prevQty = product.getQuantity();
            double newQty = prevQty;
            double change = qtyValue;

            if (StockMovement.MOVE_IN.equals(movementType)) {
                newQty = prevQty + Math.abs(qtyValue);
                change = Math.abs(qtyValue);
            } else if (StockMovement.MOVE_OUT.equals(movementType)) {
                newQty = Math.max(0, prevQty - Math.abs(qtyValue));
                change = -(prevQty - newQty);
            } else {
                // ADJUSTMENT sets exact new stock level
                newQty = Math.max(0, qtyValue);
                change = newQty - prevQty;
            }

            ContentValues cv = new ContentValues();
            cv.put("quantity", newQty);
            cv.put("updated_at", now);
            db.update(DatabaseHelper.TBL_PRODUCTS, cv, "id = ?", new String[]{String.valueOf(productId)});

            recordStockMovementInternal(db, productId, movementType, change, prevQty, newQty,
                    note != null ? note : "", date != null && date.length() > 0 ? date : todayIso(), now);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void recordStockMovementInternal(SQLiteDatabase db, long productId, String movementType,
                                             double qtyChange, double prevQty, double newQty,
                                             String note, String date, long createdAt) {
        ContentValues cv = new ContentValues();
        cv.put("product_id", productId);
        cv.put("movement_type", movementType);
        cv.put("quantity_change", qtyChange);
        cv.put("previous_qty", prevQty);
        cv.put("new_qty", newQty);
        cv.put("note", note != null ? note : "");
        cv.put("movement_date", date);
        cv.put("created_at", createdAt);
        db.insertOrThrow(DatabaseHelper.TBL_STOCK_MOVEMENTS, null, cv);
    }

    public List<StockMovement> getStockMovements(long filterProductId) {
        List<StockMovement> list = new ArrayList<StockMovement>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT sm.id, sm.product_id, COALESCE(p.name, ''), sm.movement_type, "
                + "sm.quantity_change, sm.previous_qty, sm.new_qty, sm.note, sm.movement_date, sm.created_at "
                + "FROM " + DatabaseHelper.TBL_STOCK_MOVEMENTS + " sm "
                + "LEFT JOIN " + DatabaseHelper.TBL_PRODUCTS + " p ON sm.product_id = p.id ";
        String[] args = null;
        if (filterProductId > 0) {
            sql += "WHERE sm.product_id = ? ";
            args = new String[]{String.valueOf(filterProductId)};
        }
        sql += "ORDER BY sm.movement_date DESC, sm.id DESC";
        Cursor c = db.rawQuery(sql, args);
        try {
            while (c.moveToNext()) {
                StockMovement sm = new StockMovement();
                sm.setId(c.getLong(0));
                sm.setProductId(c.getLong(1));
                sm.setProductName(c.getString(2));
                sm.setMovementType(c.getString(3));
                sm.setQuantityChange(c.getDouble(4));
                sm.setPreviousQty(c.getDouble(5));
                sm.setNewQty(c.getDouble(6));
                sm.setNote(c.getString(7));
                sm.setMovementDate(c.getString(8));
                sm.setCreatedAt(c.getLong(9));
                list.add(sm);
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ==================== TRANSACTIONS & LEDGER ====================

    public long saveTransaction(LedgerTransaction tx) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            boolean isNew = tx.getId() <= 0;
            if (!isNew) {
                // Revert previous stock impact if editing a Sale/Purchase
                LedgerTransaction old = getTransactionById(tx.getId());
                if (old != null && old.getProductId() > 0 && old.getQuantity() > 0) {
                    applyTransactionStockDelta(db, old.getProductId(), old.getType(), -old.getQuantity(), "Edit Revert", old.getTxDate(), now);
                }
            }

            if (tx.isManualProduct()) {
                tx.setProductId(0);
            }

            ContentValues cv = new ContentValues();
            cv.put("customer_id", tx.getCustomerId());
            cv.put("product_id", tx.isManualProduct() ? 0 : tx.getProductId());
            cv.put("quantity", tx.getQuantity());
            cv.put("type", tx.getType());
            cv.put("amount", tx.getAmount());
            cv.put("note", tx.getNote().trim());
            cv.put("tx_date", tx.getTxDate().length() > 0 ? tx.getTxDate() : todayIso());
            cv.put("is_manual_product", tx.isManualProduct() ? 1 : 0);
            cv.put("manual_product_name", tx.isManualProduct() ? tx.getManualProductName().trim() : "");
            cv.put("buy_price", tx.getBuyPrice());
            cv.put("selling_price", tx.getSellingPrice());
            cv.put("total_buy_cost", tx.getTotalBuyCost());
            cv.put("profit", tx.getProfit());
            cv.put("has_cost_snapshot", tx.isHasCostSnapshot() ? 1 : 0);

            long id = tx.getId();
            if (isNew) {
                cv.put("created_at", now);
                id = db.insertOrThrow(DatabaseHelper.TBL_TRANSACTIONS, null, cv);
                tx.setId(id);
            } else {
                db.update(DatabaseHelper.TBL_TRANSACTIONS, cv, "id = ?", new String[]{String.valueOf(id)});
            }

            if (!tx.isManualProduct() && tx.getProductId() > 0 && tx.getQuantity() > 0) {
                applyTransactionStockDelta(db, tx.getProductId(), tx.getType(), tx.getQuantity(), tx.getType() + " #" + id, cv.getAsString("tx_date"), now);
            }

            String modKey = mapTxTypeToModuleKey(tx.getType());
            saveCustomFieldValues(db, modKey, id, tx.getCustomValues());

            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    private void applyTransactionStockDelta(SQLiteDatabase db, long productId, String txType, double qty, String note, String date, long now) {
        double delta = 0;
        String moveType = StockMovement.MOVE_ADJUST;
        if (LedgerTransaction.TYPE_SALE.equals(txType)) {
            delta = -qty;
            moveType = qty >= 0 ? StockMovement.MOVE_OUT : StockMovement.MOVE_IN;
        } else if (LedgerTransaction.TYPE_PURCHASE.equals(txType)) {
            delta = qty;
            moveType = qty >= 0 ? StockMovement.MOVE_IN : StockMovement.MOVE_OUT;
        }
        if (Math.abs(delta) < 0.0001) return;

        Cursor c = db.rawQuery("SELECT quantity FROM " + DatabaseHelper.TBL_PRODUCTS + " WHERE id = ?",
                new String[]{String.valueOf(productId)});
        double prevQty = 0;
        boolean found = false;
        try {
            if (c.moveToFirst()) {
                prevQty = c.getDouble(0);
                found = true;
            }
        } finally {
            c.close();
        }
        if (!found) return;

        double newQty = Math.max(0, prevQty + delta);
        ContentValues pcv = new ContentValues();
        pcv.put("quantity", newQty);
        pcv.put("updated_at", now);
        db.update(DatabaseHelper.TBL_PRODUCTS, pcv, "id = ?", new String[]{String.valueOf(productId)});
        recordStockMovementInternal(db, productId, moveType, delta, prevQty, newQty, note, date, now);
    }

    public static String mapTxTypeToModuleKey(String txType) {
        if (LedgerTransaction.TYPE_SALE.equals(txType)) return ModuleSetting.MOD_SALES;
        if (LedgerTransaction.TYPE_PURCHASE.equals(txType)) return ModuleSetting.MOD_PURCHASES;
        if (LedgerTransaction.TYPE_UDHAR.equals(txType)) return ModuleSetting.MOD_UDHAR;
        if (LedgerTransaction.TYPE_JAMA.equals(txType)) return ModuleSetting.MOD_JAMA;
        if (LedgerTransaction.TYPE_EXPENSE.equals(txType)) return ModuleSetting.MOD_EXPENSES;
        return ModuleSetting.MOD_SALES;
    }

    public void deleteTransaction(long txId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            LedgerTransaction old = getTransactionById(txId);
            if (old != null) {
                if (old.getProductId() > 0 && old.getQuantity() > 0) {
                    applyTransactionStockDelta(db, old.getProductId(), old.getType(), -old.getQuantity(), "Tx Deleted Revert", old.getTxDate(), now);
                }
                String modKey = mapTxTypeToModuleKey(old.getType());
                db.delete(DatabaseHelper.TBL_CUSTOM_FIELD_VALUES, "module_key = ? AND record_id = ?",
                        new String[]{modKey, String.valueOf(txId)});
            }
            db.delete(DatabaseHelper.TBL_TRANSACTIONS, "id = ?", new String[]{String.valueOf(txId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private static final String TX_SELECT_COLUMNS =
            "t.id, t.customer_id, COALESCE(c.name, ''), t.product_id, COALESCE(p.name, ''), "
                    + "t.quantity, t.type, t.amount, t.note, t.tx_date, t.created_at, "
                    + "COALESCE(t.is_manual_product, 0), COALESCE(t.manual_product_name, ''), "
                    + "COALESCE(t.buy_price, 0), COALESCE(t.selling_price, 0), "
                    + "COALESCE(t.total_buy_cost, 0), COALESCE(t.profit, 0), COALESCE(t.has_cost_snapshot, 0) ";

    public LedgerTransaction getTransactionById(long txId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT " + TX_SELECT_COLUMNS
                + "FROM " + DatabaseHelper.TBL_TRANSACTIONS + " t "
                + "LEFT JOIN " + DatabaseHelper.TBL_CUSTOMERS + " c ON t.customer_id = c.id "
                + "LEFT JOIN " + DatabaseHelper.TBL_PRODUCTS + " p ON t.product_id = p.id "
                + "WHERE t.id = ?", new String[]{String.valueOf(txId)});
        LedgerTransaction tx = null;
        try {
            if (c.moveToFirst()) {
                tx = cursorToTransaction(c);
            }
        } finally {
            c.close();
        }
        if (tx != null) {
            tx.setCustomValues(getCustomFieldValues(mapTxTypeToModuleKey(tx.getType()), tx.getId()));
        }
        return tx;
    }

    public List<LedgerTransaction> getCustomerLedgerWithRunningBalance(long customerId) {
        Customer customer = getCustomerById(customerId);
        double running = customer != null ? customer.getOpeningBalance() : 0;

        List<LedgerTransaction> chronological = new ArrayList<LedgerTransaction>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT " + TX_SELECT_COLUMNS
                + "FROM " + DatabaseHelper.TBL_TRANSACTIONS + " t "
                + "LEFT JOIN " + DatabaseHelper.TBL_CUSTOMERS + " c ON t.customer_id = c.id "
                + "LEFT JOIN " + DatabaseHelper.TBL_PRODUCTS + " p ON t.product_id = p.id "
                + "WHERE t.customer_id = ? ORDER BY t.tx_date ASC, t.id ASC",
                new String[]{String.valueOf(customerId)});
        try {
            while (c.moveToNext()) {
                LedgerTransaction tx = cursorToTransaction(c);
                tx.setCustomValues(getCustomFieldValues(mapTxTypeToModuleKey(tx.getType()), tx.getId()));
                if (LedgerTransaction.TYPE_UDHAR.equals(tx.getType())) {
                    running += tx.getAmount();
                } else if (LedgerTransaction.TYPE_JAMA.equals(tx.getType())) {
                    running -= tx.getAmount();
                }
                tx.setRunningBalance(running);
                chronological.add(tx);
            }
        } finally {
            c.close();
        }
        Collections.reverse(chronological);
        return chronological;
    }

    public List<LedgerTransaction> getTransactions(String typeFilter, String dateFrom, String dateTo, String searchQuery) {
        List<LedgerTransaction> list = new ArrayList<LedgerTransaction>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(TX_SELECT_COLUMNS);
        sql.append("FROM ").append(DatabaseHelper.TBL_TRANSACTIONS).append(" t ");
        sql.append("LEFT JOIN ").append(DatabaseHelper.TBL_CUSTOMERS).append(" c ON t.customer_id = c.id ");
        sql.append("LEFT JOIN ").append(DatabaseHelper.TBL_PRODUCTS).append(" p ON t.product_id = p.id WHERE 1=1 ");

        List<String> args = new ArrayList<String>();
        if (typeFilter != null && typeFilter.length() > 0 && !"ALL".equals(typeFilter)) {
            sql.append("AND t.type = ? ");
            args.add(typeFilter);
        }
        if (dateFrom != null && dateFrom.length() > 0) {
            sql.append("AND t.tx_date >= ? ");
            args.add(dateFrom);
        }
        if (dateTo != null && dateTo.length() > 0) {
            sql.append("AND t.tx_date <= ? ");
            args.add(dateTo);
        }
        sql.append("ORDER BY t.tx_date DESC, t.id DESC");

        Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[args.size()]));
        try {
            while (c.moveToNext()) {
                LedgerTransaction tx = cursorToTransaction(c);
                tx.setCustomValues(getCustomFieldValues(mapTxTypeToModuleKey(tx.getType()), tx.getId()));
                if (searchQuery != null && searchQuery.trim().length() > 0) {
                    String q = searchQuery.trim().toLowerCase(Locale.US);
                    boolean hit = tx.getCustomerName().toLowerCase(Locale.US).contains(q)
                            || tx.getEffectiveProductName().toLowerCase(Locale.US).contains(q)
                            || tx.getNote().toLowerCase(Locale.US).contains(q)
                            || tx.getType().toLowerCase(Locale.US).contains(q);
                    if (!hit) {
                        for (String v : tx.getCustomValues().values()) {
                            if (v != null && v.toLowerCase(Locale.US).contains(q)) {
                                hit = true;
                                break;
                            }
                        }
                    }
                    if (!hit) continue;
                }
                list.add(tx);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public SalesSummary getSalesSummary(String dateFrom, String dateTo) {
        SalesSummary summary = new SalesSummary();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT COALESCE(SUM(amount), 0), ");
        sql.append("COALESCE(SUM(CASE WHEN COALESCE(has_cost_snapshot, 0) = 1 THEN total_buy_cost ELSE 0 END), 0), ");
        sql.append("COALESCE(SUM(CASE WHEN COALESCE(has_cost_snapshot, 0) = 1 THEN profit ELSE 0 END), 0), ");
        sql.append("COALESCE(SUM(quantity), 0), ");
        sql.append("COUNT(*), ");
        sql.append("COALESCE(SUM(CASE WHEN COALESCE(has_cost_snapshot, 0) = 0 THEN 1 ELSE 0 END), 0) ");
        sql.append("FROM ").append(DatabaseHelper.TBL_TRANSACTIONS).append(" WHERE type = ?");

        List<String> args = new ArrayList<String>();
        args.add(LedgerTransaction.TYPE_SALE);
        if (dateFrom != null && dateFrom.length() > 0) {
            sql.append(" AND tx_date >= ?");
            args.add(dateFrom);
        }
        if (dateTo != null && dateTo.length() > 0) {
            sql.append(" AND tx_date <= ?");
            args.add(dateTo);
        }

        Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[args.size()]));
        try {
            if (c.moveToFirst()) {
                summary.totalSales = c.getDouble(0);
                summary.totalBuyCost = c.getDouble(1);
                summary.totalProfit = c.getDouble(2);
                summary.itemsSold = c.getDouble(3);
                summary.saleCount = c.getInt(4);
                summary.missingCostCount = c.getInt(5);
            }
        } finally {
            c.close();
        }
        return summary;
    }

    public List<LedgerTransaction> getRecentTransactions(int limit) {
        List<LedgerTransaction> list = new ArrayList<LedgerTransaction>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT " + TX_SELECT_COLUMNS
                + "FROM " + DatabaseHelper.TBL_TRANSACTIONS + " t "
                + "LEFT JOIN " + DatabaseHelper.TBL_CUSTOMERS + " c ON t.customer_id = c.id "
                + "LEFT JOIN " + DatabaseHelper.TBL_PRODUCTS + " p ON t.product_id = p.id "
                + "ORDER BY t.tx_date DESC, t.id DESC LIMIT ?", new String[]{String.valueOf(limit)});
        try {
            while (c.moveToNext()) {
                list.add(cursorToTransaction(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    private LedgerTransaction cursorToTransaction(Cursor c) {
        LedgerTransaction tx = new LedgerTransaction();
        tx.setId(c.getLong(0));
        tx.setCustomerId(c.getLong(1));
        tx.setCustomerName(c.getString(2));
        tx.setProductId(c.getLong(3));
        tx.setProductName(c.getString(4));
        tx.setQuantity(c.getDouble(5));
        tx.setType(c.getString(6));
        tx.setAmount(c.getDouble(7));
        tx.setNote(c.getString(8));
        tx.setTxDate(c.getString(9));
        tx.setCreatedAt(c.getLong(10));
        tx.setManualProduct(c.getInt(11) == 1);
        tx.setManualProductName(c.getString(12));
        tx.setBuyPrice(c.getDouble(13));
        tx.setSellingPrice(c.getDouble(14));
        tx.setTotalBuyCost(c.getDouble(15));
        tx.setProfit(c.getDouble(16));
        tx.setHasCostSnapshot(c.getInt(17) == 1);
        return tx;
    }

    // ==================== EXPENSES ====================

    public long saveExpense(String title, String category, double amount, String note, String date, Map<String, String> customVals) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            ContentValues ev = new ContentValues();
            ev.put("title", title.trim());
            ev.put("category", category != null ? category.trim() : "");
            ev.put("amount", amount);
            ev.put("note", note != null ? note.trim() : "");
            ev.put("expense_date", date != null && date.length() > 0 ? date : todayIso());
            ev.put("created_at", now);
            long expId = db.insertOrThrow(DatabaseHelper.TBL_EXPENSES, null, ev);

            // Mirror into transactions ledger as EXPENSE so dashboard & reports stay unified
            ContentValues tv = new ContentValues();
            tv.put("customer_id", 0);
            tv.put("product_id", 0);
            tv.put("quantity", 0);
            tv.put("type", LedgerTransaction.TYPE_EXPENSE);
            tv.put("amount", amount);
            tv.put("note", title.trim() + (note != null && note.trim().length() > 0 ? " - " + note.trim() : ""));
            tv.put("tx_date", ev.getAsString("expense_date"));
            tv.put("created_at", now);
            long txId = db.insertOrThrow(DatabaseHelper.TBL_TRANSACTIONS, null, tv);

            saveCustomFieldValues(db, ModuleSetting.MOD_EXPENSES, txId, customVals);
            db.setTransactionSuccessful();
            return expId;
        } finally {
            db.endTransaction();
        }
    }

    // ==================== DASHBOARD STATS ====================

    public DashboardStats getDashboardStats() {
        DashboardStats stats = new DashboardStats();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor tc = db.rawQuery("SELECT type, COALESCE(SUM(amount), 0) FROM " + DatabaseHelper.TBL_TRANSACTIONS
                + " GROUP BY type", null);
        try {
            while (tc.moveToNext()) {
                String t = tc.getString(0);
                double sum = tc.getDouble(1);
                if (LedgerTransaction.TYPE_SALE.equals(t)) stats.totalSales += sum;
                else if (LedgerTransaction.TYPE_PURCHASE.equals(t)) stats.totalPurchase += sum;
                else if (LedgerTransaction.TYPE_UDHAR.equals(t)) stats.totalUdhar += sum;
                else if (LedgerTransaction.TYPE_JAMA.equals(t)) stats.totalJama += sum;
                else if (LedgerTransaction.TYPE_EXPENSE.equals(t)) stats.totalExpenses += sum;
            }
        } finally {
            tc.close();
        }

        Cursor cc = db.rawQuery("SELECT COUNT(*), COALESCE(SUM(CASE WHEN opening_balance > 0 THEN opening_balance ELSE 0 END), 0), "
                + "COALESCE(SUM(CASE WHEN opening_balance < 0 THEN ABS(opening_balance) ELSE 0 END), 0) FROM "
                + DatabaseHelper.TBL_CUSTOMERS, null);
        try {
            if (cc.moveToFirst()) {
                stats.totalCustomers = cc.getInt(0);
                stats.totalUdhar += cc.getDouble(1);
                stats.totalJama += cc.getDouble(2);
            }
        } finally {
            cc.close();
        }

        // Strict accounting rule: Pending Balance = Total Udhar - Total Jama
        stats.pendingBalance = stats.totalUdhar - stats.totalJama;

        Cursor pc = db.rawQuery("SELECT COUNT(*), COALESCE(SUM(CASE WHEN quantity <= low_stock_limit THEN 1 ELSE 0 END), 0) FROM "
                + DatabaseHelper.TBL_PRODUCTS, null);
        try {
            if (pc.moveToFirst()) {
                stats.totalProducts = pc.getInt(0);
                stats.lowStockCount = pc.getInt(1);
            }
        } finally {
            pc.close();
        }

        return stats;
    }

    public SQLiteDatabase getReadableDb() {
        return dbHelper.getReadableDatabase();
    }

    public SQLiteDatabase getWritableDb() {
        return dbHelper.getWritableDatabase();
    }
}
