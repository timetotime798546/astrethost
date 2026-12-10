package com.dukantawave.app.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.dukantawave.app.model.AppSettings;
import com.dukantawave.app.model.AuthSession;
import com.dukantawave.app.model.Bill;
import com.dukantawave.app.model.BillItem;
import com.dukantawave.app.model.BillPayment;
import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.Customer;
import com.dukantawave.app.model.DashboardStats;
import com.dukantawave.app.model.LedgerTransaction;
import com.dukantawave.app.model.ModuleSetting;
import com.dukantawave.app.model.Product;
import com.dukantawave.app.model.Purchase;
import com.dukantawave.app.model.PurchaseItem;
import com.dukantawave.app.model.SalesSummary;
import com.dukantawave.app.model.Staff;
import com.dukantawave.app.model.StaffPayment;
import com.dukantawave.app.model.StockMovement;
import com.dukantawave.app.model.Supplier;
import com.dukantawave.app.model.SupplierPayment;
import com.dukantawave.app.util.GstUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ShopRepository {

    private static volatile boolean localCustomersDeduped = false;
    private final DatabaseHelper dbHelper;

    public static void markCustomersNeedDedup() {
        localCustomersDeduped = false;
    }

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

    public static String nowTimeStr() {
        return new SimpleDateFormat("hh:mm a", Locale.US).format(new Date());
    }

    // ==================== APP SETTINGS ====================

    public AppSettings getAppSettings() {
        return getAppSettingsInternal(dbHelper.getReadableDatabase());
    }

    private AppSettings getAppSettingsInternal(SQLiteDatabase db) {
        AppSettings settings = new AppSettings();
        Cursor c = db.rawQuery("SELECT setting_key, setting_value FROM " + DatabaseHelper.TBL_APP_SETTINGS, null);
        try {
            while (c.moveToNext()) {
                String k = c.getString(0);
                String v = c.getString(1);
                if ("shop_name".equals(k)) settings.shopName = v;
                else if ("shop_phone".equals(k)) settings.shopPhone = v;
                else if ("shop_phone_2".equals(k)) settings.shopPhone2 = v;
                else if ("shop_address".equals(k)) settings.shopAddress = v;
                else if ("language".equals(k)) settings.language = v;
                else if ("currency_symbol".equals(k)) settings.currencySymbol = v;
                else if ("business_type".equals(k)) settings.businessType = v;
                else if ("shop_gstin".equals(k)) settings.shopGstin = v;
                else if ("shop_state".equals(k)) settings.shopState = v;
                else if ("gst_pricing_mode".equals(k)) settings.gstPricingMode = v;
                else if ("gst_rates".equals(k)) settings.gstRates = v;
                else if ("bill_prefix".equals(k)) settings.billPrefix = v;
                else if ("gst_bill_prefix".equals(k)) settings.gstBillPrefix = v;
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
            upsertAppSetting(db, "shop_phone_2", settings.shopPhone2);
            upsertAppSetting(db, "shop_address", settings.shopAddress);
            upsertAppSetting(db, "language", settings.language);
            upsertAppSetting(db, "currency_symbol", settings.currencySymbol);
            upsertAppSetting(db, "business_type", settings.businessType);
            upsertAppSetting(db, "shop_gstin", settings.shopGstin);
            upsertAppSetting(db, "shop_state", settings.shopState);
            upsertAppSetting(db, "gst_pricing_mode", settings.gstPricingMode);
            upsertAppSetting(db, "gst_rates", settings.gstRates);
            upsertAppSetting(db, "bill_prefix", settings.billPrefix);
            upsertAppSetting(db, "gst_bill_prefix", settings.gstBillPrefix);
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

    private static final String CUSTOMER_SELECT_COLUMNS =
            "id, name, mobile, address, opening_balance, created_at, updated_at, "
            + "remote_id, email, payment_mode, added_by_member_id, added_by_name, sync_key";

    private void ensureLocalCustomersDeduplicatedOnce() {
        if (localCustomersDeduped) return;
        synchronized (ShopRepository.class) {
            if (localCustomersDeduped) return;
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.beginTransaction();
            try {
                deduplicateLocalCustomersInternal(db);
                db.setTransactionSuccessful();
                localCustomersDeduped = true;
            } finally {
                db.endTransaction();
            }
        }
    }

    public Customer findMatchingCustomer(String name, String mobile, AuthSession scopeSession) {
        ensureLocalCustomersDeduplicatedOnce();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Customer probe = new Customer();
        probe.setName(name);
        probe.setMobile(mobile);
        if (scopeSession != null && scopeSession.getUserId() > 0) {
            probe.setAddedByMemberId(scopeSession.getUserId());
        }
        Customer match = findMatchingCustomerInternal(db, probe, scopeSession, false);
        if (match != null) {
            populateCustomerStats(db, match);
            match.setCustomValues(getCustomFieldValues(ModuleSetting.MOD_CUSTOMERS, match.getId()));
        }
        return match;
    }

    public long saveCustomer(Customer customer) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        String computedSyncKey = Customer.buildSyncKey(customer.getName(), customer.getMobile());
        customer.setSyncKey(computedSyncKey);
        db.beginTransaction();
        try {
            long id = customer.getId();
            if (id <= 0) {
                Customer existing = findMatchingCustomerInternal(db, customer, null, true);
                if (existing != null && existing.getId() > 0) {
                    id = existing.getId();
                    customer.setId(id);
                    if (customer.getRemoteId() <= 0 && existing.getRemoteId() > 0) {
                        customer.setRemoteId(existing.getRemoteId());
                    }
                    if (customer.getAddress().trim().length() == 0 && existing.getAddress().length() > 0) {
                        customer.setAddress(existing.getAddress());
                    }
                    if (customer.getEmail().trim().length() == 0 && existing.getEmail().length() > 0) {
                        customer.setEmail(existing.getEmail());
                    }
                    if (customer.getOpeningBalance() == 0 && existing.getOpeningBalance() != 0) {
                        customer.setOpeningBalance(existing.getOpeningBalance());
                    }
                    if (customer.getAddedByMemberId() <= 0 && existing.getAddedByMemberId() > 0) {
                        customer.setAddedByMemberId(existing.getAddedByMemberId());
                    }
                    if (customer.getAddedByName().trim().length() == 0 && existing.getAddedByName().length() > 0) {
                        customer.setAddedByName(existing.getAddedByName());
                    }
                }
            }

            ContentValues cv = new ContentValues();
            cv.put("name", customer.getName().trim());
            cv.put("mobile", customer.getMobile().trim());
            cv.put("address", customer.getAddress().trim());
            cv.put("opening_balance", customer.getOpeningBalance());
            cv.put("remote_id", customer.getRemoteId());
            cv.put("email", customer.getEmail().trim());
            cv.put("payment_mode", customer.getPaymentMode());
            cv.put("added_by_member_id", customer.getAddedByMemberId());
            cv.put("added_by_name", customer.getAddedByName().trim());
            cv.put("sync_key", computedSyncKey);
            cv.put("updated_at", now);

            if (id <= 0) {
                cv.put("created_at", now);
                id = db.insertOrThrow(DatabaseHelper.TBL_CUSTOMERS, null, cv);
                customer.setId(id);
            } else {
                db.update(DatabaseHelper.TBL_CUSTOMERS, cv, "id = ?", new String[]{String.valueOf(id)});
            }
            saveCustomFieldValues(db, ModuleSetting.MOD_CUSTOMERS, id, customer.getCustomValues());
            deduplicateLocalCustomersInternal(db);
            Customer survived = findCustomerAfterDedupInternal(db, customer, id);
            if (survived != null) {
                id = survived.getId();
                customer.setId(id);
            }
            localCustomersDeduped = true;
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
        ensureLocalCustomersDeduplicatedOnce();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT " + CUSTOMER_SELECT_COLUMNS + " FROM "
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
        return getCustomersForSession(null, query, filterMode, customFilters);
    }

    public List<Customer> getCustomersForSession(AuthSession session, String query, String filterMode, Map<String, String> customFilters) {
        ensureLocalCustomersDeduplicatedOnce();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Customer> uniqueRows = loadDeduplicatedCustomerRowsInternal(db, session);
        List<Customer> list = new ArrayList<Customer>();
        for (int i = 0; i < uniqueRows.size(); i++) {
            Customer cust = uniqueRows.get(i);
            populateCustomerStats(db, cust);
            cust.setCustomValues(getCustomFieldValues(ModuleSetting.MOD_CUSTOMERS, cust.getId()));
            if (matchesCustomerFilter(cust, query, filterMode, customFilters)) {
                list.add(cust);
            }
        }
        Collections.sort(list, new Comparator<Customer>() {
            @Override
            public int compare(Customer a, Customer b) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        return list;
    }

    public int[] getCustomerCashOnlineCounts(AuthSession session) {
        ensureLocalCustomersDeduplicatedOnce();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Customer> uniqueRows = loadDeduplicatedCustomerRowsInternal(db, session);
        int total = uniqueRows.size();
        int cash = 0;
        int online = 0;
        for (int i = 0; i < uniqueRows.size(); i++) {
            if (uniqueRows.get(i).isOnlineMode()) {
                online++;
            } else {
                cash++;
            }
        }
        return new int[]{total, cash, online};
    }

    private List<Customer> loadDeduplicatedCustomerRowsInternal(SQLiteDatabase db, AuthSession session) {
        String sql = "SELECT " + CUSTOMER_SELECT_COLUMNS + " FROM " + DatabaseHelper.TBL_CUSTOMERS;
        String[] args = null;
        if (session != null && session.isStaff()) {
            sql += " WHERE added_by_member_id = ?";
            args = new String[]{String.valueOf(session.getUserId())};
        }
        sql += " ORDER BY CASE WHEN remote_id > 0 THEN 0 ELSE 1 END ASC, remote_id DESC, updated_at DESC, id ASC";

        Map<String, Customer> byKey = new LinkedHashMap<String, Customer>();
        Map<Long, Customer> byRemoteId = new HashMap<Long, Customer>();
        Cursor c = db.rawQuery(sql, args);
        try {
            while (c.moveToNext()) {
                Customer cust = cursorToCustomer(c);
                if (cust.getRemoteId() > 0 && byRemoteId.containsKey(cust.getRemoteId())) {
                    continue;
                }
                String groupKey = Customer.buildDedupGroupKey(cust);
                Customer existing = byKey.get(groupKey);
                if (existing != null) {
                    if (existing.getRemoteId() <= 0 && cust.getRemoteId() > 0) {
                        existing.setRemoteId(cust.getRemoteId());
                    }
                    if (existing.getOpeningBalance() == 0 && cust.getOpeningBalance() != 0) {
                        existing.setOpeningBalance(cust.getOpeningBalance());
                    }
                    if (existing.getAddress().length() == 0 && cust.getAddress().length() > 0) {
                        existing.setAddress(cust.getAddress());
                    }
                    if (existing.getEmail().length() == 0 && cust.getEmail().length() > 0) {
                        existing.setEmail(cust.getEmail());
                    }
                    continue;
                }
                byKey.put(groupKey, cust);
                if (cust.getRemoteId() > 0) {
                    byRemoteId.put(cust.getRemoteId(), cust);
                }
            }
        } finally {
            c.close();
        }
        return new ArrayList<Customer>(byKey.values());
    }

    public void upsertSyncedCustomers(List<Customer> remoteList, AuthSession scopeSession) {
        if (remoteList == null) return;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            // Consolidate any pre-existing local duplicates before applying server sync
            deduplicateLocalCustomersInternal(db);

            // Deduplicate incoming cloud list as well (higher remote_id wins if duplicates exist in D1)
            List<Customer> dedupedRemote = deduplicateRemoteCustomerList(remoteList);

            Set<Long> activeRemoteIds = new HashSet<Long>();
            for (int i = 0; i < dedupedRemote.size(); i++) {
                Customer r = dedupedRemote.get(i);
                if (r.getRemoteId() <= 0) continue;
                activeRemoteIds.add(r.getRemoteId());

                Customer existingLocal = findMatchingCustomerInternal(db, r, null, false);
                long localId = existingLocal != null ? existingLocal.getId() : 0;

                String syncKey = Customer.buildSyncKey(r.getName(), r.getMobile());
                ContentValues cv = new ContentValues();
                cv.put("remote_id", r.getRemoteId());
                cv.put("name", r.getName().trim());
                cv.put("mobile", r.getMobile().trim());
                cv.put("email", r.getEmail().trim());
                cv.put("payment_mode", r.getPaymentMode());
                cv.put("added_by_member_id", r.getAddedByMemberId());
                cv.put("added_by_name", r.getAddedByName().trim());
                cv.put("sync_key", syncKey);
                cv.put("updated_at", now);

                if (localId > 0) {
                    if (r.getEmail().trim().length() == 0 && existingLocal.getEmail().length() > 0) {
                        cv.put("email", existingLocal.getEmail());
                    }
                    if (r.getAddedByMemberId() <= 0 && existingLocal.getAddedByMemberId() > 0) {
                        cv.put("added_by_member_id", existingLocal.getAddedByMemberId());
                    }
                    if (r.getAddedByName().trim().length() == 0 && existingLocal.getAddedByName().length() > 0) {
                        cv.put("added_by_name", existingLocal.getAddedByName());
                    }
                    db.update(DatabaseHelper.TBL_CUSTOMERS, cv, "id = ?", new String[]{String.valueOf(localId)});
                } else {
                    cv.put("address", r.getAddress().trim());
                    cv.put("opening_balance", 0);
                    cv.put("created_at", now);
                    db.insertOrThrow(DatabaseHelper.TBL_CUSTOMERS, null, cv);
                }
            }

            // Prune previously synced records removed on server within the same role scope
            String existingSql = "SELECT id, remote_id FROM " + DatabaseHelper.TBL_CUSTOMERS + " WHERE remote_id > 0";
            String[] args = null;
            if (scopeSession != null && scopeSession.isStaff()) {
                existingSql += " AND added_by_member_id = ?";
                args = new String[]{String.valueOf(scopeSession.getUserId())};
            }
            Cursor ec = db.rawQuery(existingSql, args);
            List<Long> toRemove = new ArrayList<Long>();
            try {
                while (ec.moveToNext()) {
                    long lid = ec.getLong(0);
                    long rid = ec.getLong(1);
                    if (!activeRemoteIds.contains(rid)) {
                        toRemove.add(lid);
                    }
                }
            } finally {
                ec.close();
            }
            for (int i = 0; i < toRemove.size(); i++) {
                String idStr = String.valueOf(toRemove.get(i));
                db.delete(DatabaseHelper.TBL_CUSTOM_FIELD_VALUES, "module_key = ? AND record_id = ?",
                        new String[]{ModuleSetting.MOD_CUSTOMERS, idStr});
                db.delete(DatabaseHelper.TBL_TRANSACTIONS, "customer_id = ?", new String[]{idStr});
                db.delete(DatabaseHelper.TBL_CUSTOMERS, "id = ?", new String[]{idStr});
            }

            deduplicateLocalCustomersInternal(db);
            localCustomersDeduped = true;
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private List<Customer> deduplicateRemoteCustomerList(List<Customer> remoteList) {
        Map<String, Customer> grouped = new LinkedHashMap<String, Customer>();
        Map<Long, String> remoteIdToKey = new HashMap<Long, String>();
        for (int i = 0; i < remoteList.size(); i++) {
            Customer r = remoteList.get(i);
            if (r == null) continue;
            if (r.getRemoteId() > 0 && remoteIdToKey.containsKey(r.getRemoteId())) {
                String k = remoteIdToKey.get(r.getRemoteId());
                Customer cur = grouped.get(k);
                grouped.put(k, pickPreferredRemoteCustomer(cur, r));
                continue;
            }
            String key = Customer.buildDedupGroupKey(r);
            Customer existing = grouped.get(key);
            if (existing != null) {
                Customer preferred = pickPreferredRemoteCustomer(existing, r);
                grouped.put(key, preferred);
                if (preferred.getRemoteId() > 0) {
                    remoteIdToKey.put(preferred.getRemoteId(), key);
                }
            } else {
                grouped.put(key, r);
                if (r.getRemoteId() > 0) {
                    remoteIdToKey.put(r.getRemoteId(), key);
                }
            }
        }
        return new ArrayList<Customer>(grouped.values());
    }

    private Customer pickPreferredRemoteCustomer(Customer a, Customer b) {
        if (a == null) return b;
        if (b == null) return a;
        Customer winner = b.getRemoteId() >= a.getRemoteId() ? b : a;
        Customer other = winner == b ? a : b;
        if (winner.getEmail().length() == 0 && other.getEmail().length() > 0) {
            winner.setEmail(other.getEmail());
        }
        if (winner.getAddress().length() == 0 && other.getAddress().length() > 0) {
            winner.setAddress(other.getAddress());
        }
        if (winner.getAddedByMemberId() <= 0 && other.getAddedByMemberId() > 0) {
            winner.setAddedByMemberId(other.getAddedByMemberId());
        }
        if (winner.getAddedByName().length() == 0 && other.getAddedByName().length() > 0) {
            winner.setAddedByName(other.getAddedByName());
        }
        return winner;
    }

    private Customer findMatchingCustomerInternal(SQLiteDatabase db, Customer probe, AuthSession scopeSession, boolean respectScopeOnEmptyPhone) {
        if (probe == null) return null;
        if (probe.getRemoteId() > 0) {
            Cursor c = db.rawQuery("SELECT " + CUSTOMER_SELECT_COLUMNS + " FROM "
                    + DatabaseHelper.TBL_CUSTOMERS + " WHERE remote_id = ? LIMIT 1",
                    new String[]{String.valueOf(probe.getRemoteId())});
            try {
                if (c.moveToFirst()) {
                    return cursorToCustomer(c);
                }
            } finally {
                c.close();
            }
        }

        String normName = Customer.normalizeName(probe.getName());
        String normPhone = Customer.normalizePhone(probe.getMobile());
        if (normName.length() == 0 && normPhone.length() == 0) {
            return null;
        }

        String sql = "SELECT " + CUSTOMER_SELECT_COLUMNS + " FROM " + DatabaseHelper.TBL_CUSTOMERS;
        String[] args = null;
        if (scopeSession != null && scopeSession.isStaff()) {
            sql += " WHERE (added_by_member_id = ? OR added_by_member_id = 0)";
            args = new String[]{String.valueOf(scopeSession.getUserId())};
        }
        sql += " ORDER BY CASE WHEN remote_id > 0 THEN 0 ELSE 1 END ASC, remote_id DESC, updated_at DESC, id ASC";

        Cursor c = db.rawQuery(sql, args);
        try {
            while (c.moveToNext()) {
                Customer cand = cursorToCustomer(c);
                String candName = Customer.normalizeName(cand.getName());
                String candPhone = Customer.normalizePhone(cand.getMobile());
                if (normPhone.length() > 0 && normName.length() > 0) {
                    if (normPhone.equals(candPhone) && normName.equals(candName)) {
                        return cand;
                    }
                } else if (normPhone.length() > 0) {
                    if (normPhone.equals(candPhone)) {
                        return cand;
                    }
                } else {
                    if (candPhone.length() == 0 && normName.equals(candName)) {
                        boolean memberCompatible = !respectScopeOnEmptyPhone
                                || cand.getAddedByMemberId() == 0
                                || probe.getAddedByMemberId() == 0
                                || cand.getAddedByMemberId() == probe.getAddedByMemberId();
                        if (memberCompatible) {
                            return cand;
                        }
                    }
                }
            }
        } finally {
            c.close();
        }
        return null;
    }

    private Customer findCustomerAfterDedupInternal(SQLiteDatabase db, Customer target, long fallbackId) {
        Customer match = findMatchingCustomerInternal(db, target, null, true);
        if (match != null) return match;
        Cursor c = db.rawQuery("SELECT " + CUSTOMER_SELECT_COLUMNS + " FROM "
                + DatabaseHelper.TBL_CUSTOMERS + " WHERE id = ?", new String[]{String.valueOf(fallbackId)});
        try {
            if (c.moveToFirst()) {
                return cursorToCustomer(c);
            }
        } finally {
            c.close();
        }
        return null;
    }

    private void deduplicateLocalCustomersInternal(SQLiteDatabase db) {
        List<Customer> all = new ArrayList<Customer>();
        Cursor c = db.rawQuery("SELECT " + CUSTOMER_SELECT_COLUMNS + " FROM " + DatabaseHelper.TBL_CUSTOMERS
                + " ORDER BY CASE WHEN remote_id > 0 THEN 0 ELSE 1 END ASC, remote_id DESC, updated_at DESC, id ASC",
                null);
        try {
            while (c.moveToNext()) {
                all.add(cursorToCustomer(c));
            }
        } finally {
            c.close();
        }
        if (all.isEmpty()) return;

        Map<Long, Customer> keeperByRemoteId = new HashMap<Long, Customer>();
        Map<String, Customer> keeperByGroupKey = new LinkedHashMap<String, Customer>();
        Set<Long> deletedIds = new HashSet<Long>();

        for (int i = 0; i < all.size(); i++) {
            Customer cur = all.get(i);
            if (deletedIds.contains(cur.getId())) continue;

            Customer keeper = null;
            if (cur.getRemoteId() > 0 && keeperByRemoteId.containsKey(cur.getRemoteId())) {
                keeper = keeperByRemoteId.get(cur.getRemoteId());
            } else {
                String groupKey = Customer.buildDedupGroupKey(cur);
                if (keeperByGroupKey.containsKey(groupKey)) {
                    keeper = keeperByGroupKey.get(groupKey);
                } else {
                    keeperByGroupKey.put(groupKey, cur);
                    if (cur.getRemoteId() > 0) {
                        keeperByRemoteId.put(cur.getRemoteId(), cur);
                    }
                    String expectedSyncKey = Customer.buildSyncKey(cur.getName(), cur.getMobile());
                    if (!expectedSyncKey.equals(cur.getSyncKey())) {
                        ContentValues sk = new ContentValues();
                        sk.put("sync_key", expectedSyncKey);
                        db.update(DatabaseHelper.TBL_CUSTOMERS, sk, "id = ?",
                                new String[]{String.valueOf(cur.getId())});
                        cur.setSyncKey(expectedSyncKey);
                    }
                }
            }

            if (keeper != null && keeper.getId() != cur.getId()) {
                mergeCustomerRowsInternal(db, keeper, cur);
                deletedIds.add(cur.getId());
            }
        }
    }

    private void mergeCustomerRowsInternal(SQLiteDatabase db, Customer keep, Customer dup) {
        String keepIdStr = String.valueOf(keep.getId());
        String dupIdStr = String.valueOf(dup.getId());

        // Preserve all linked transactions, bills, bill payments, and custom field values
        ContentValues txCv = new ContentValues();
        txCv.put("customer_id", keep.getId());
        db.update(DatabaseHelper.TBL_TRANSACTIONS, txCv, "customer_id = ?", new String[]{dupIdStr});

        ContentValues billCv = new ContentValues();
        billCv.put("customer_id", keep.getId());
        db.update(DatabaseHelper.TBL_BILLS, billCv, "customer_id = ?", new String[]{dupIdStr});

        ContentValues bpCv = new ContentValues();
        bpCv.put("customer_id", keep.getId());
        db.update(DatabaseHelper.TBL_BILL_PAYMENTS, bpCv, "customer_id = ?", new String[]{dupIdStr});

        db.execSQL("INSERT OR IGNORE INTO " + DatabaseHelper.TBL_CUSTOM_FIELD_VALUES
                + " (module_key, record_id, field_id, field_value) "
                + "SELECT module_key, ?, field_id, field_value FROM " + DatabaseHelper.TBL_CUSTOM_FIELD_VALUES
                + " WHERE module_key = ? AND record_id = ?",
                new Object[]{keep.getId(), ModuleSetting.MOD_CUSTOMERS, dup.getId()});
        db.delete(DatabaseHelper.TBL_CUSTOM_FIELD_VALUES, "module_key = ? AND record_id = ?",
                new String[]{ModuleSetting.MOD_CUSTOMERS, dupIdStr});

        boolean changed = false;
        ContentValues merged = new ContentValues();
        if (keep.getRemoteId() <= 0 && dup.getRemoteId() > 0) {
            keep.setRemoteId(dup.getRemoteId());
            merged.put("remote_id", dup.getRemoteId());
            changed = true;
        }
        if (keep.getMobile().trim().length() == 0 && dup.getMobile().trim().length() > 0) {
            keep.setMobile(dup.getMobile().trim());
            merged.put("mobile", keep.getMobile());
            changed = true;
        }
        if (keep.getAddress().trim().length() == 0 && dup.getAddress().trim().length() > 0) {
            keep.setAddress(dup.getAddress().trim());
            merged.put("address", keep.getAddress());
            changed = true;
        }
        if (keep.getEmail().trim().length() == 0 && dup.getEmail().trim().length() > 0) {
            keep.setEmail(dup.getEmail().trim());
            merged.put("email", keep.getEmail());
            changed = true;
        }
        if (keep.getOpeningBalance() == 0 && dup.getOpeningBalance() != 0) {
            keep.setOpeningBalance(dup.getOpeningBalance());
            merged.put("opening_balance", keep.getOpeningBalance());
            changed = true;
        }
        if (keep.getAddedByMemberId() <= 0 && dup.getAddedByMemberId() > 0) {
            keep.setAddedByMemberId(dup.getAddedByMemberId());
            merged.put("added_by_member_id", keep.getAddedByMemberId());
            changed = true;
        }
        if (keep.getAddedByName().trim().length() == 0 && dup.getAddedByName().trim().length() > 0) {
            keep.setAddedByName(dup.getAddedByName().trim());
            merged.put("added_by_name", keep.getAddedByName());
            changed = true;
        }
        if (dup.getUpdatedAt() > keep.getUpdatedAt()) {
            keep.setPaymentMode(dup.getPaymentMode());
            keep.setUpdatedAt(dup.getUpdatedAt());
            merged.put("payment_mode", keep.getPaymentMode());
            merged.put("updated_at", keep.getUpdatedAt());
            changed = true;
        }
        String expectedSyncKey = Customer.buildSyncKey(keep.getName(), keep.getMobile());
        if (!expectedSyncKey.equals(keep.getSyncKey())) {
            keep.setSyncKey(expectedSyncKey);
            merged.put("sync_key", expectedSyncKey);
            changed = true;
        }
        if (changed) {
            db.update(DatabaseHelper.TBL_CUSTOMERS, merged, "id = ?", new String[]{keepIdStr});
        }
        db.delete(DatabaseHelper.TBL_CUSTOMERS, "id = ?", new String[]{dupIdStr});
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
        cust.setRemoteId(c.getLong(7));
        cust.setEmail(c.getString(8));
        cust.setPaymentMode(c.getString(9));
        cust.setAddedByMemberId(c.getLong(10));
        cust.setAddedByName(c.getString(11));
        cust.setSyncKey(c.getColumnCount() > 12 ? c.getString(12) : "");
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
        double billRemainingDue = 0;
        Cursor bc = db.rawQuery("SELECT COALESCE(SUM(CASE WHEN remaining_balance > 0 THEN remaining_balance ELSE 0 END), 0) FROM "
                + DatabaseHelper.TBL_BILLS + " WHERE customer_id = ?", new String[]{String.valueOf(customer.getId())});
        try {
            if (bc.moveToFirst()) {
                billRemainingDue = bc.getDouble(0);
            }
        } finally {
            bc.close();
        }

        double opening = customer.getOpeningBalance();
        double totalUdhar = txUdhar + billRemainingDue + (opening > 0 ? opening : 0);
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
            if (cust.getEmail().toLowerCase(Locale.US).contains(q)) return true;
            if (cust.getAddress().toLowerCase(Locale.US).contains(q)) return true;
            if (cust.getAddedByName().toLowerCase(Locale.US).contains(q)) return true;
            if (cust.getPaymentMode().toLowerCase(Locale.US).contains(q)) return true;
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
            cv.put("imei1", product.getImei1().trim());
            cv.put("imei2", product.getImei2().trim());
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
        Cursor c = db.rawQuery("SELECT id, name, code, barcode, imei1, imei2, purchase_price, selling_price, "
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
        Cursor c = db.rawQuery("SELECT id, name, code, barcode, imei1, imei2, purchase_price, selling_price, "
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
        p.setImei1(c.getString(4));
        p.setImei2(c.getString(5));
        p.setPurchasePrice(c.getDouble(6));
        p.setSellingPrice(c.getDouble(7));
        p.setQuantity(c.getDouble(8));
        p.setLowStockLimit(c.getDouble(9));
        p.setCategory(c.getString(10));
        p.setDescription(c.getString(11));
        p.setCreatedAt(c.getLong(12));
        p.setUpdatedAt(c.getLong(13));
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
            if (p.getImei1().toLowerCase(Locale.US).contains(q)) return true;
            if (p.getImei2().toLowerCase(Locale.US).contains(q)) return true;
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
            cv.put("payment_mode", tx.getPaymentMode());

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
                    + "COALESCE(t.total_buy_cost, 0), COALESCE(t.profit, 0), COALESCE(t.has_cost_snapshot, 0), "
                    + "COALESCE(t.payment_mode, '') ";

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
                            || tx.getPaymentMode().toLowerCase(Locale.US).contains(q)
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
        tx.setPaymentMode(c.getString(18));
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
        ensureLocalCustomersDeduplicatedOnce();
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

        List<Customer> uniqueCustomers = loadDeduplicatedCustomerRowsInternal(db, null);
        stats.totalCustomers = uniqueCustomers.size();
        for (int i = 0; i < uniqueCustomers.size(); i++) {
            double opening = uniqueCustomers.get(i).getOpeningBalance();
            if (opening > 0) {
                stats.totalUdhar += opening;
            } else if (opening < 0) {
                stats.totalJama += Math.abs(opening);
            }
        }

        Cursor bc = db.rawQuery("SELECT COALESCE(SUM(CASE WHEN remaining_balance > 0 THEN remaining_balance ELSE 0 END), 0) FROM "
                + DatabaseHelper.TBL_BILLS + " WHERE customer_id > 0", null);
        try {
            if (bc.moveToFirst()) {
                stats.totalUdhar += bc.getDouble(0);
            }
        } finally {
            bc.close();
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

    // ==================== STOCK HELPER FOR BILLS & PURCHASES ====================

    private void adjustProductStockSignedInternal(SQLiteDatabase db, long productId, double delta,
                                                  String note, String date, long now, boolean blockNegative) {
        if (productId <= 0 || Math.abs(delta) < 0.0001) return;
        Cursor c = db.rawQuery("SELECT name, quantity FROM " + DatabaseHelper.TBL_PRODUCTS + " WHERE id = ?",
                new String[]{String.valueOf(productId)});
        String prodName = "";
        double prevQty = 0;
        boolean found = false;
        try {
            if (c.moveToFirst()) {
                prodName = c.getString(0);
                prevQty = c.getDouble(1);
                found = true;
            }
        } finally {
            c.close();
        }
        if (!found) {
            if (blockNegative) {
                throw new IllegalStateException("Selected product no longer exists in inventory");
            }
            return;
        }
        double newQty = prevQty + delta;
        if (newQty < -0.0001) {
            if (blockNegative) {
                throw new IllegalStateException("Insufficient stock for " + prodName
                        + " (Available: " + prevQty + ", Required: " + Math.abs(delta) + ")");
            }
            newQty = 0;
            delta = -prevQty;
        } else if (newQty < 0) {
            newQty = 0;
        }
        ContentValues pcv = new ContentValues();
        pcv.put("quantity", newQty);
        pcv.put("updated_at", now);
        db.update(DatabaseHelper.TBL_PRODUCTS, pcv, "id = ?", new String[]{String.valueOf(productId)});
        String moveType = delta >= 0 ? StockMovement.MOVE_IN : StockMovement.MOVE_OUT;
        recordStockMovementInternal(db, productId, moveType, delta, prevQty, newQty, note, date, now);
    }

    // ==================== BILLING SECTION ====================

    public String generateNextInvoiceNumber(String billType, String configuredPrefix) {
        String prefix = configuredPrefix != null && configuredPrefix.trim().length() > 0
                ? configuredPrefix.trim()
                : (Bill.TYPE_GST.equals(billType) ? "GST-" : "INV-");
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int maxNum = 0;
        Cursor c = db.rawQuery("SELECT invoice_number FROM " + DatabaseHelper.TBL_BILLS
                + " WHERE bill_type = ?", new String[]{billType});
        try {
            while (c.moveToNext()) {
                String inv = c.getString(0);
                if (inv == null) continue;
                StringBuilder digits = new StringBuilder();
                for (int i = inv.length() - 1; i >= 0; i--) {
                    char ch = inv.charAt(i);
                    if (Character.isDigit(ch)) {
                        digits.insert(0, ch);
                    } else if (digits.length() > 0) {
                        break;
                    }
                }
                if (digits.length() > 0) {
                    try {
                        int val = Integer.parseInt(digits.toString());
                        if (val > maxNum) maxNum = val;
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } finally {
            c.close();
        }
        int next = maxNum + 1;
        while (true) {
            String candidate = prefix + String.format(Locale.US, "%04d", next);
            Cursor check = db.rawQuery("SELECT 1 FROM " + DatabaseHelper.TBL_BILLS
                    + " WHERE invoice_number = ? LIMIT 1", new String[]{candidate});
            boolean exists = false;
            try {
                exists = check.moveToFirst();
            } finally {
                check.close();
            }
            if (!exists) return candidate;
            next++;
        }
    }

    public long saveBill(Bill bill) {
        if (bill == null || bill.getItems().isEmpty()) {
            throw new IllegalArgumentException("Bill must contain at least one item");
        }
        if (bill.getInvoiceNumber().trim().length() == 0) {
            throw new IllegalArgumentException("Invoice number is required");
        }
        if (bill.getCustomerName().trim().length() == 0) {
            throw new IllegalArgumentException("Customer name is required");
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        String billDate = bill.getBillDate().length() > 0 ? bill.getBillDate() : todayIso();
        String billTime = bill.getBillTime().length() > 0 ? bill.getBillTime() : nowTimeStr();

        db.beginTransaction();
        try {
            boolean isNew = bill.getId() <= 0;

            // Check duplicate invoice number
            Cursor invCheck = db.rawQuery("SELECT id FROM " + DatabaseHelper.TBL_BILLS
                    + " WHERE invoice_number = ? AND id != ? LIMIT 1",
                    new String[]{bill.getInvoiceNumber().trim(), String.valueOf(bill.getId())});
            try {
                if (invCheck.moveToFirst()) {
                    throw new IllegalStateException("Invoice number already exists: " + bill.getInvoiceNumber().trim());
                }
            } finally {
                invCheck.close();
            }

            double existingPaidSum = 0;
            Bill oldBill = null;
            if (!isNew) {
                oldBill = getBillByIdInternal(db, bill.getId());
                if (oldBill != null) {
                    for (int i = 0; i < oldBill.getItems().size(); i++) {
                        BillItem oldItem = oldBill.getItems().get(i);
                        if (!oldItem.isManual() && oldItem.getProductId() > 0 && oldItem.getQuantity() > 0) {
                            adjustProductStockSignedInternal(db, oldItem.getProductId(),
                                    oldItem.getQuantity(),
                                    "Bill Edit Revert #" + oldBill.getInvoiceNumber(),
                                    billDate, now, false);
                        }
                    }
                    for (int i = 0; i < oldBill.getPayments().size(); i++) {
                        existingPaidSum += oldBill.getPayments().get(i).getAmount();
                    }
                    existingPaidSum = GstUtils.round2(existingPaidSum);
                }
            }

            if (isNew) {
                if (bill.getShopName().trim().length() == 0) {
                    AppSettings snap = getAppSettingsInternal(db);
                    bill.setShopName(snap.shopName);
                    bill.setShopPhone(snap.shopPhone);
                    bill.setShopPhone2(snap.shopPhone2);
                    bill.setShopAddress(snap.shopAddress);
                    bill.setShopGstin(snap.shopGstin);
                    if (bill.getShopState().trim().length() == 0) {
                        bill.setShopState(snap.shopState);
                    }
                }
            } else if (oldBill != null && oldBill.getShopName().trim().length() > 0) {
                // Preserve the original bill's shop details snapshot when editing
                bill.setShopName(oldBill.getShopName());
                bill.setShopPhone(oldBill.getShopPhone());
                bill.setShopPhone2(oldBill.getShopPhone2());
                bill.setShopAddress(oldBill.getShopAddress());
                bill.setShopGstin(oldBill.getShopGstin());
                if (bill.getShopState().trim().length() == 0) {
                    bill.setShopState(oldBill.getShopState());
                }
            } else if (bill.getShopName().trim().length() == 0) {
                AppSettings snap = getAppSettingsInternal(db);
                bill.setShopName(snap.shopName);
                bill.setShopPhone(snap.shopPhone);
                bill.setShopPhone2(snap.shopPhone2);
                bill.setShopAddress(snap.shopAddress);
                bill.setShopGstin(snap.shopGstin);
            }

            double paid = GstUtils.round2(Math.max(0, bill.getAmountPaid()));
            double grandTotal = GstUtils.round2(Math.max(0, bill.getGrandTotal()));
            double remaining = GstUtils.round2(Math.max(0, grandTotal - paid));
            String status;
            if (remaining <= 0.009) {
                status = Bill.STATUS_PAID;
                remaining = 0;
            } else if (paid > 0.009) {
                status = Bill.STATUS_PARTIAL;
            } else {
                status = Bill.STATUS_UNPAID;
            }

            bill.setAmountPaid(paid);
            bill.setRemainingBalance(remaining);
            bill.setPaymentStatus(status);
            bill.setBillDate(billDate);
            bill.setBillTime(billTime);

            ContentValues cv = new ContentValues();
            cv.put("invoice_number", bill.getInvoiceNumber().trim());
            cv.put("bill_type", bill.getBillType());
            cv.put("bill_date", billDate);
            cv.put("bill_time", billTime);
            cv.put("customer_id", bill.getCustomerId());
            cv.put("customer_name", bill.getCustomerName().trim());
            cv.put("customer_mobile", bill.getCustomerMobile().trim());
            cv.put("customer_address", bill.getCustomerAddress().trim());
            cv.put("customer_gstin", bill.getCustomerGstin().trim().toUpperCase(Locale.US));
            cv.put("customer_state", bill.getCustomerState().trim());
            cv.put("shop_name", bill.getShopName().trim());
            cv.put("shop_phone", bill.getShopPhone().trim());
            cv.put("shop_phone_2", bill.getShopPhone2().trim());
            cv.put("shop_address", bill.getShopAddress().trim());
            cv.put("shop_gstin", bill.getShopGstin().trim().toUpperCase(Locale.US));
            cv.put("shop_state", bill.getShopState().trim());
            cv.put("supply_type", bill.getSupplyType());
            cv.put("gst_pricing_mode", bill.getGstPricingMode());
            cv.put("total_discount", GstUtils.round2(bill.getTotalDiscount()));
            cv.put("total_taxable", GstUtils.round2(bill.getTotalTaxable()));
            cv.put("total_cgst", GstUtils.round2(bill.getTotalCgst()));
            cv.put("total_sgst", GstUtils.round2(bill.getTotalSgst()));
            cv.put("total_igst", GstUtils.round2(bill.getTotalIgst()));
            cv.put("total_gst", GstUtils.round2(bill.getTotalGst()));
            cv.put("round_off", GstUtils.round2(bill.getRoundOff()));
            cv.put("grand_total", grandTotal);
            cv.put("amount_paid", paid);
            cv.put("remaining_balance", remaining);
            cv.put("payment_mode", bill.getPaymentMode());
            cv.put("payment_status", status);
            cv.put("payment_date", bill.getPaymentDate().length() > 0 ? bill.getPaymentDate() : billDate);
            cv.put("payment_notes", bill.getPaymentNotes().trim());
            cv.put("notes", bill.getNotes().trim());
            cv.put("updated_at", now);

            long billId = bill.getId();
            if (isNew) {
                cv.put("created_at", now);
                billId = db.insertOrThrow(DatabaseHelper.TBL_BILLS, null, cv);
                bill.setId(billId);
            } else {
                db.update(DatabaseHelper.TBL_BILLS, cv, "id = ?", new String[]{String.valueOf(billId)});
                db.delete(DatabaseHelper.TBL_BILL_ITEMS, "bill_id = ?", new String[]{String.valueOf(billId)});
            }

            for (int i = 0; i < bill.getItems().size(); i++) {
                BillItem item = bill.getItems().get(i);
                long prodId = item.isManual() ? 0 : item.getProductId();
                if (!item.isManual() && prodId > 0 && item.getQuantity() > 0) {
                    adjustProductStockSignedInternal(db, prodId,
                            -item.getQuantity(),
                            "Bill #" + bill.getInvoiceNumber().trim(),
                            billDate, now, true);
                }

                ContentValues iv = new ContentValues();
                iv.put("bill_id", billId);
                iv.put("product_id", prodId);
                iv.put("is_manual", item.isManual() ? 1 : 0);
                iv.put("product_name", item.getProductName().trim());
                iv.put("imei1", item.getImei1().trim());
                iv.put("imei2", item.getImei2().trim());
                iv.put("hsn_sac", item.getHsnSac().trim());
                iv.put("unit", item.getUnit().trim());
                iv.put("quantity", item.getQuantity());
                iv.put("rate", item.getRate());
                iv.put("discount", item.getDiscount());
                iv.put("taxable_amount", item.getTaxableAmount());
                iv.put("gst_rate", item.getGstRate());
                iv.put("cgst_amount", item.getCgstAmount());
                iv.put("sgst_amount", item.getSgstAmount());
                iv.put("igst_amount", item.getIgstAmount());
                iv.put("total_gst", item.getTotalGst());
                iv.put("line_total", item.getLineTotal());
                db.insertOrThrow(DatabaseHelper.TBL_BILL_ITEMS, null, iv);
            }

            if (isNew) {
                if (paid > 0.009) {
                    insertBillPaymentInternal(db, billId, bill.getCustomerId(), paid,
                            bill.getPaymentMode(), cv.getAsString("payment_date"),
                            bill.getPaymentNotes().trim(), now);
                }
            } else {
                if (Math.abs(paid - existingPaidSum) > 0.009) {
                    if (paid > existingPaidSum) {
                        insertBillPaymentInternal(db, billId, bill.getCustomerId(),
                                GstUtils.round2(paid - existingPaidSum),
                                bill.getPaymentMode(), cv.getAsString("payment_date"),
                                bill.getPaymentNotes().trim(), now);
                    } else {
                        db.delete(DatabaseHelper.TBL_BILL_PAYMENTS, "bill_id = ?", new String[]{String.valueOf(billId)});
                        if (paid > 0.009) {
                            insertBillPaymentInternal(db, billId, bill.getCustomerId(), paid,
                                    bill.getPaymentMode(), cv.getAsString("payment_date"),
                                    bill.getPaymentNotes().trim(), now);
                        }
                    }
                } else {
                    ContentValues pcv = new ContentValues();
                    pcv.put("customer_id", bill.getCustomerId());
                    db.update(DatabaseHelper.TBL_BILL_PAYMENTS, pcv, "bill_id = ?", new String[]{String.valueOf(billId)});
                }
            }

            db.setTransactionSuccessful();
            return billId;
        } finally {
            db.endTransaction();
        }
    }

    private void insertBillPaymentInternal(SQLiteDatabase db, long billId, long customerId,
                                           double amount, String mode, String date, String notes, long now) {
        ContentValues pv = new ContentValues();
        pv.put("bill_id", billId);
        pv.put("customer_id", customerId);
        pv.put("amount", GstUtils.round2(amount));
        pv.put("payment_mode", mode != null && mode.length() > 0 ? mode : "Cash");
        pv.put("payment_date", date != null && date.length() > 0 ? date : todayIso());
        pv.put("notes", notes != null ? notes : "");
        pv.put("created_at", now);
        db.insertOrThrow(DatabaseHelper.TBL_BILL_PAYMENTS, null, pv);
    }

    public void addBillPayment(long billId, double amount, String mode, String date, String notes) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero");
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        String payDate = date != null && date.length() > 0 ? date : todayIso();
        db.beginTransaction();
        try {
            Cursor bc = db.rawQuery("SELECT customer_id, grand_total FROM " + DatabaseHelper.TBL_BILLS
                    + " WHERE id = ?", new String[]{String.valueOf(billId)});
            long customerId = 0;
            double grandTotal = 0;
            boolean found = false;
            try {
                if (bc.moveToFirst()) {
                    customerId = bc.getLong(0);
                    grandTotal = bc.getDouble(1);
                    found = true;
                }
            } finally {
                bc.close();
            }
            if (!found) {
                throw new IllegalArgumentException("Bill not found");
            }

            insertBillPaymentInternal(db, billId, customerId, amount, mode, payDate, notes, now);

            double totalPaid = 0;
            Cursor pc = db.rawQuery("SELECT COALESCE(SUM(amount), 0) FROM " + DatabaseHelper.TBL_BILL_PAYMENTS
                    + " WHERE bill_id = ?", new String[]{String.valueOf(billId)});
            try {
                if (pc.moveToFirst()) {
                    totalPaid = GstUtils.round2(pc.getDouble(0));
                }
            } finally {
                pc.close();
            }

            double remaining = GstUtils.round2(Math.max(0, grandTotal - totalPaid));
            String status = remaining <= 0.009 ? Bill.STATUS_PAID
                    : (totalPaid > 0.009 ? Bill.STATUS_PARTIAL : Bill.STATUS_UNPAID);

            ContentValues cv = new ContentValues();
            cv.put("amount_paid", totalPaid);
            cv.put("remaining_balance", remaining);
            cv.put("payment_status", status);
            cv.put("payment_mode", mode != null && mode.length() > 0 ? mode : "Cash");
            cv.put("payment_date", payDate);
            if (notes != null && notes.trim().length() > 0) {
                cv.put("payment_notes", notes.trim());
            }
            cv.put("updated_at", now);
            db.update(DatabaseHelper.TBL_BILLS, cv, "id = ?", new String[]{String.valueOf(billId)});

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void deleteBill(long billId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            Bill old = getBillByIdInternal(db, billId);
            if (old != null) {
                for (int i = 0; i < old.getItems().size(); i++) {
                    BillItem item = old.getItems().get(i);
                    if (!item.isManual() && item.getProductId() > 0 && item.getQuantity() > 0) {
                        adjustProductStockSignedInternal(db, item.getProductId(),
                                item.getQuantity(),
                                "Bill Deleted Revert #" + old.getInvoiceNumber(),
                                todayIso(), now, false);
                    }
                }
            }
            db.delete(DatabaseHelper.TBL_BILL_PAYMENTS, "bill_id = ?", new String[]{String.valueOf(billId)});
            db.delete(DatabaseHelper.TBL_BILL_ITEMS, "bill_id = ?", new String[]{String.valueOf(billId)});
            db.delete(DatabaseHelper.TBL_BILLS, "id = ?", new String[]{String.valueOf(billId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public Bill getBillById(long billId) {
        return getBillByIdInternal(dbHelper.getReadableDatabase(), billId);
    }

    private Bill getBillByIdInternal(SQLiteDatabase db, long billId) {
        Cursor c = db.rawQuery("SELECT id, invoice_number, bill_type, bill_date, bill_time, "
                + "customer_id, customer_name, customer_mobile, customer_address, customer_gstin, customer_state, "
                + "shop_name, shop_phone, shop_phone_2, shop_address, shop_gstin, "
                + "shop_state, supply_type, gst_pricing_mode, total_discount, total_taxable, total_cgst, "
                + "total_sgst, total_igst, total_gst, round_off, grand_total, amount_paid, remaining_balance, "
                + "payment_mode, payment_status, payment_date, payment_notes, notes, created_at, updated_at "
                + "FROM " + DatabaseHelper.TBL_BILLS + " WHERE id = ?", new String[]{String.valueOf(billId)});
        Bill bill = null;
        try {
            if (c.moveToFirst()) {
                bill = cursorToBill(c);
            }
        } finally {
            c.close();
        }
        if (bill != null) {
            bill.setItems(getBillItemsInternal(db, billId));
            bill.setPayments(getBillPaymentsInternal(db, billId));
        }
        return bill;
    }

    private List<BillItem> getBillItemsInternal(SQLiteDatabase db, long billId) {
        List<BillItem> items = new ArrayList<BillItem>();
        Cursor c = db.rawQuery("SELECT id, bill_id, product_id, is_manual, product_name, imei1, imei2, hsn_sac, unit, "
                + "quantity, rate, discount, taxable_amount, gst_rate, cgst_amount, sgst_amount, igst_amount, "
                + "total_gst, line_total FROM " + DatabaseHelper.TBL_BILL_ITEMS
                + " WHERE bill_id = ? ORDER BY id ASC", new String[]{String.valueOf(billId)});
        try {
            while (c.moveToNext()) {
                BillItem item = new BillItem();
                item.setId(c.getLong(0));
                item.setBillId(c.getLong(1));
                item.setProductId(c.getLong(2));
                item.setManual(c.getInt(3) == 1);
                item.setProductName(c.getString(4));
                item.setImei1(c.getString(5));
                item.setImei2(c.getString(6));
                item.setHsnSac(c.getString(7));
                item.setUnit(c.getString(8));
                item.setQuantity(c.getDouble(9));
                item.setRate(c.getDouble(10));
                item.setDiscount(c.getDouble(11));
                item.setTaxableAmount(c.getDouble(12));
                item.setGstRate(c.getDouble(13));
                item.setCgstAmount(c.getDouble(14));
                item.setSgstAmount(c.getDouble(15));
                item.setIgstAmount(c.getDouble(16));
                item.setTotalGst(c.getDouble(17));
                item.setLineTotal(c.getDouble(18));
                items.add(item);
            }
        } finally {
            c.close();
        }
        return items;
    }

    private List<BillPayment> getBillPaymentsInternal(SQLiteDatabase db, long billId) {
        List<BillPayment> list = new ArrayList<BillPayment>();
        Cursor c = db.rawQuery("SELECT id, bill_id, customer_id, amount, payment_mode, payment_date, notes, created_at "
                + "FROM " + DatabaseHelper.TBL_BILL_PAYMENTS + " WHERE bill_id = ? ORDER BY payment_date DESC, id DESC",
                new String[]{String.valueOf(billId)});
        try {
            while (c.moveToNext()) {
                BillPayment bp = new BillPayment();
                bp.setId(c.getLong(0));
                bp.setBillId(c.getLong(1));
                bp.setCustomerId(c.getLong(2));
                bp.setAmount(c.getDouble(3));
                bp.setPaymentMode(c.getString(4));
                bp.setPaymentDate(c.getString(5));
                bp.setNotes(c.getString(6));
                bp.setCreatedAt(c.getLong(7));
                list.add(bp);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public List<Bill> getAllBills(String query, String billTypeFilter, String dateFrom, String dateTo) {
        List<Bill> list = new ArrayList<Bill>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Map<Long, String> imeiSummaryByBill = getBillImeiSummaries(db);

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT id, invoice_number, bill_type, bill_date, bill_time, ");
        sql.append("customer_id, customer_name, customer_mobile, customer_address, customer_gstin, customer_state, ");
        sql.append("shop_name, shop_phone, shop_phone_2, shop_address, shop_gstin, ");
        sql.append("shop_state, supply_type, gst_pricing_mode, total_discount, total_taxable, total_cgst, ");
        sql.append("total_sgst, total_igst, total_gst, round_off, grand_total, amount_paid, remaining_balance, ");
        sql.append("payment_mode, payment_status, payment_date, payment_notes, notes, created_at, updated_at ");
        sql.append("FROM ").append(DatabaseHelper.TBL_BILLS).append(" WHERE 1=1 ");

        List<String> args = new ArrayList<String>();
        if (billTypeFilter != null && billTypeFilter.length() > 0 && !"ALL".equals(billTypeFilter)) {
            sql.append("AND bill_type = ? ");
            args.add(billTypeFilter);
        }
        if (dateFrom != null && dateFrom.length() > 0) {
            sql.append("AND bill_date >= ? ");
            args.add(dateFrom);
        }
        if (dateTo != null && dateTo.length() > 0) {
            sql.append("AND bill_date <= ? ");
            args.add(dateTo);
        }
        sql.append("ORDER BY bill_date DESC, id DESC");

        Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[args.size()]));
        try {
            String q = query != null ? query.trim().toLowerCase(Locale.US) : "";
            while (c.moveToNext()) {
                Bill b = cursorToBill(c);
                String imeiSummary = imeiSummaryByBill.get(b.getId());
                if (imeiSummary != null) {
                    b.setImeiHistorySummary(imeiSummary);
                }
                if (q.length() > 0) {
                    boolean hit = b.getInvoiceNumber().toLowerCase(Locale.US).contains(q)
                            || b.getCustomerName().toLowerCase(Locale.US).contains(q)
                            || b.getCustomerMobile().toLowerCase(Locale.US).contains(q)
                            || b.getCustomerGstin().toLowerCase(Locale.US).contains(q)
                            || b.getImeiHistorySummary().toLowerCase(Locale.US).contains(q);
                    if (!hit) continue;
                }
                list.add(b);
            }
        } finally {
            c.close();
        }
        return list;
    }

    private Map<Long, String> getBillImeiSummaries(SQLiteDatabase db) {
        Map<Long, StringBuilder> builders = new HashMap<Long, StringBuilder>();
        Cursor c = db.rawQuery("SELECT bill_id, product_name, imei1, imei2 FROM " + DatabaseHelper.TBL_BILL_ITEMS
                + " WHERE (imei1 IS NOT NULL AND imei1 != '') OR (imei2 IS NOT NULL AND imei2 != '') ORDER BY id ASC", null);
        try {
            while (c.moveToNext()) {
                long bId = c.getLong(0);
                String prodName = c.getString(1) != null ? c.getString(1).trim() : "";
                String i1 = c.getString(2) != null ? c.getString(2).trim() : "";
                String i2 = c.getString(3) != null ? c.getString(3).trim() : "";
                if (i1.length() == 0 && i2.length() == 0) continue;
                StringBuilder sb = builders.get(bId);
                if (sb == null) {
                    sb = new StringBuilder();
                    builders.put(bId, sb);
                } else {
                    sb.append("\n");
                }
                if (prodName.length() > 0) {
                    sb.append(prodName).append(" — ");
                }
                if (i1.length() > 0) {
                    sb.append("IMEI 1: ").append(i1);
                }
                if (i2.length() > 0) {
                    if (i1.length() > 0) sb.append(" | ");
                    sb.append("IMEI 2: ").append(i2);
                }
            }
        } finally {
            c.close();
        }
        Map<Long, String> result = new HashMap<Long, String>();
        for (Map.Entry<Long, StringBuilder> e : builders.entrySet()) {
            result.put(e.getKey(), e.getValue().toString());
        }
        return result;
    }

    private Bill cursorToBill(Cursor c) {
        Bill b = new Bill();
        b.setId(c.getLong(0));
        b.setInvoiceNumber(c.getString(1));
        b.setBillType(c.getString(2));
        b.setBillDate(c.getString(3));
        b.setBillTime(c.getString(4));
        b.setCustomerId(c.getLong(5));
        b.setCustomerName(c.getString(6));
        b.setCustomerMobile(c.getString(7));
        b.setCustomerAddress(c.getString(8));
        b.setCustomerGstin(c.getString(9));
        b.setCustomerState(c.getString(10));
        b.setShopName(c.getString(11));
        b.setShopPhone(c.getString(12));
        b.setShopPhone2(c.getString(13));
        b.setShopAddress(c.getString(14));
        b.setShopGstin(c.getString(15));
        b.setShopState(c.getString(16));
        b.setSupplyType(c.getString(17));
        b.setGstPricingMode(c.getString(18));
        b.setTotalDiscount(c.getDouble(19));
        b.setTotalTaxable(c.getDouble(20));
        b.setTotalCgst(c.getDouble(21));
        b.setTotalSgst(c.getDouble(22));
        b.setTotalIgst(c.getDouble(23));
        b.setTotalGst(c.getDouble(24));
        b.setRoundOff(c.getDouble(25));
        b.setGrandTotal(c.getDouble(26));
        b.setAmountPaid(c.getDouble(27));
        b.setRemainingBalance(c.getDouble(28));
        b.setPaymentMode(c.getString(29));
        b.setPaymentStatus(c.getString(30));
        b.setPaymentDate(c.getString(31));
        b.setPaymentNotes(c.getString(32));
        b.setNotes(c.getString(33));
        b.setCreatedAt(c.getLong(34));
        b.setUpdatedAt(c.getLong(35));
        return b;
    }

    // ==================== SUPPLIER & PURCHASE SECTION ====================

    public long saveSupplier(Supplier supplier) {
        if (supplier == null || supplier.getName().trim().length() == 0) {
            throw new IllegalArgumentException("Supplier name is required");
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        ContentValues cv = new ContentValues();
        cv.put("name", supplier.getName().trim());
        cv.put("mobile", supplier.getMobile().trim());
        cv.put("address", supplier.getAddress().trim());
        cv.put("gstin", supplier.getGstin().trim().toUpperCase(Locale.US));
        cv.put("state", supplier.getState().trim());
        cv.put("opening_balance", supplier.getOpeningBalance());
        cv.put("notes", supplier.getNotes().trim());
        cv.put("updated_at", now);

        if (supplier.getId() <= 0) {
            cv.put("created_at", now);
            long id = db.insertOrThrow(DatabaseHelper.TBL_SUPPLIERS, null, cv);
            supplier.setId(id);
            return id;
        } else {
            db.update(DatabaseHelper.TBL_SUPPLIERS, cv, "id = ?", new String[]{String.valueOf(supplier.getId())});
            return supplier.getId();
        }
    }

    public void deleteSupplier(long supplierId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            int pCount = 0;
            Cursor pc = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TBL_PURCHASES
                    + " WHERE supplier_id = ?", new String[]{String.valueOf(supplierId)});
            try {
                if (pc.moveToFirst()) pCount = pc.getInt(0);
            } finally {
                pc.close();
            }
            int payCount = 0;
            Cursor payC = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TBL_SUPPLIER_PAYMENTS
                    + " WHERE supplier_id = ?", new String[]{String.valueOf(supplierId)});
            try {
                if (payC.moveToFirst()) payCount = payC.getInt(0);
            } finally {
                payC.close();
            }
            if (pCount > 0 || payCount > 0) {
                throw new IllegalStateException("SUPPLIER_HAS_RECORDS");
            }
            db.delete(DatabaseHelper.TBL_SUPPLIERS, "id = ?", new String[]{String.valueOf(supplierId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public Supplier getSupplierById(long supplierId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, name, mobile, address, gstin, state, opening_balance, notes, created_at, updated_at "
                + "FROM " + DatabaseHelper.TBL_SUPPLIERS + " WHERE id = ?", new String[]{String.valueOf(supplierId)});
        Supplier s = null;
        try {
            if (c.moveToFirst()) {
                s = cursorToSupplier(c);
            }
        } finally {
            c.close();
        }
        if (s != null) {
            populateSupplierStats(db, s);
        }
        return s;
    }

    public List<Supplier> getAllSuppliers(String query) {
        List<Supplier> list = new ArrayList<Supplier>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, name, mobile, address, gstin, state, opening_balance, notes, created_at, updated_at "
                + "FROM " + DatabaseHelper.TBL_SUPPLIERS + " ORDER BY name COLLATE NOCASE ASC", null);
        try {
            String q = query != null ? query.trim().toLowerCase(Locale.US) : "";
            while (c.moveToNext()) {
                Supplier s = cursorToSupplier(c);
                populateSupplierStats(db, s);
                if (q.length() > 0) {
                    boolean hit = s.getName().toLowerCase(Locale.US).contains(q)
                            || s.getMobile().toLowerCase(Locale.US).contains(q)
                            || s.getGstin().toLowerCase(Locale.US).contains(q)
                            || s.getAddress().toLowerCase(Locale.US).contains(q);
                    if (!hit) continue;
                }
                list.add(s);
            }
        } finally {
            c.close();
        }
        return list;
    }

    private Supplier cursorToSupplier(Cursor c) {
        Supplier s = new Supplier();
        s.setId(c.getLong(0));
        s.setName(c.getString(1));
        s.setMobile(c.getString(2));
        s.setAddress(c.getString(3));
        s.setGstin(c.getString(4));
        s.setState(c.getString(5));
        s.setOpeningBalance(c.getDouble(6));
        s.setNotes(c.getString(7));
        s.setCreatedAt(c.getLong(8));
        s.setUpdatedAt(c.getLong(9));
        return s;
    }

    private void populateSupplierStats(SQLiteDatabase db, Supplier supplier) {
        int count = 0;
        double purchases = 0;
        Cursor pc = db.rawQuery("SELECT COUNT(*), COALESCE(SUM(grand_total), 0) FROM " + DatabaseHelper.TBL_PURCHASES
                + " WHERE supplier_id = ?", new String[]{String.valueOf(supplier.getId())});
        try {
            if (pc.moveToFirst()) {
                count = pc.getInt(0);
                purchases = pc.getDouble(1);
            }
        } finally {
            pc.close();
        }
        double payments = 0;
        Cursor payC = db.rawQuery("SELECT COALESCE(SUM(amount), 0) FROM " + DatabaseHelper.TBL_SUPPLIER_PAYMENTS
                + " WHERE supplier_id = ?", new String[]{String.valueOf(supplier.getId())});
        try {
            if (payC.moveToFirst()) {
                payments = payC.getDouble(0);
            }
        } finally {
            payC.close();
        }
        supplier.setPurchaseCount(count);
        supplier.setTotalPurchases(GstUtils.round2(purchases));
        supplier.setTotalPayments(GstUtils.round2(payments));
        supplier.setOutstandingBalance(GstUtils.round2(supplier.getOpeningBalance() + purchases - payments));
    }

    public long savePurchase(Purchase purchase) {
        if (purchase == null || purchase.getSupplierId() <= 0) {
            throw new IllegalArgumentException("Valid supplier is required");
        }
        if (purchase.getItems().isEmpty()) {
            throw new IllegalArgumentException("Purchase must contain at least one item");
        }
        if (purchase.getInvoiceNumber().trim().length() == 0) {
            throw new IllegalArgumentException("Purchase invoice number is required");
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        String pDate = purchase.getPurchaseDate().length() > 0 ? purchase.getPurchaseDate() : todayIso();

        db.beginTransaction();
        try {
            boolean isNew = purchase.getId() <= 0;
            double existingPaidSum = 0;
            if (!isNew) {
                Purchase old = getPurchaseByIdInternal(db, purchase.getId());
                if (old != null) {
                    for (int i = 0; i < old.getItems().size(); i++) {
                        PurchaseItem oldItem = old.getItems().get(i);
                        if (!oldItem.isManual() && oldItem.getProductId() > 0 && oldItem.getQuantity() > 0) {
                            adjustProductStockSignedInternal(db, oldItem.getProductId(),
                                    -oldItem.getQuantity(),
                                    "Purchase Edit Revert #" + old.getInvoiceNumber(),
                                    pDate, now, false);
                        }
                    }
                    Cursor pc = db.rawQuery("SELECT COALESCE(SUM(amount), 0) FROM " + DatabaseHelper.TBL_SUPPLIER_PAYMENTS
                            + " WHERE purchase_id = ?", new String[]{String.valueOf(purchase.getId())});
                    try {
                        if (pc.moveToFirst()) existingPaidSum = GstUtils.round2(pc.getDouble(0));
                    } finally {
                        pc.close();
                    }
                }
            }

            double paid = GstUtils.round2(Math.max(0, purchase.getAmountPaid()));
            double grandTotal = GstUtils.round2(Math.max(0, purchase.getGrandTotal()));
            double remaining = GstUtils.round2(Math.max(0, grandTotal - paid));
            String status;
            if (remaining <= 0.009) {
                status = Purchase.STATUS_PAID;
                remaining = 0;
            } else if (paid > 0.009) {
                status = Purchase.STATUS_PARTIAL;
            } else {
                status = Purchase.STATUS_UNPAID;
            }

            purchase.setAmountPaid(paid);
            purchase.setRemainingPayable(remaining);
            purchase.setPaymentStatus(status);
            purchase.setPurchaseDate(pDate);

            ContentValues cv = new ContentValues();
            cv.put("supplier_id", purchase.getSupplierId());
            cv.put("supplier_name", purchase.getSupplierName().trim());
            cv.put("supplier_gstin", purchase.getSupplierGstin().trim().toUpperCase(Locale.US));
            cv.put("supplier_state", purchase.getSupplierState().trim());
            cv.put("invoice_number", purchase.getInvoiceNumber().trim());
            cv.put("purchase_date", pDate);
            cv.put("supply_type", purchase.getSupplyType());
            cv.put("gst_pricing_mode", purchase.getGstPricingMode());
            cv.put("total_discount", GstUtils.round2(purchase.getTotalDiscount()));
            cv.put("total_taxable", GstUtils.round2(purchase.getTotalTaxable()));
            cv.put("total_cgst", GstUtils.round2(purchase.getTotalCgst()));
            cv.put("total_sgst", GstUtils.round2(purchase.getTotalSgst()));
            cv.put("total_igst", GstUtils.round2(purchase.getTotalIgst()));
            cv.put("total_gst", GstUtils.round2(purchase.getTotalGst()));
            cv.put("round_off", GstUtils.round2(purchase.getRoundOff()));
            cv.put("grand_total", grandTotal);
            cv.put("amount_paid", paid);
            cv.put("remaining_payable", remaining);
            cv.put("payment_mode", purchase.getPaymentMode());
            cv.put("payment_status", status);
            cv.put("payment_date", purchase.getPaymentDate().length() > 0 ? purchase.getPaymentDate() : pDate);
            cv.put("payment_notes", purchase.getPaymentNotes().trim());
            cv.put("notes", purchase.getNotes().trim());
            cv.put("updated_at", now);

            long purchaseId = purchase.getId();
            if (isNew) {
                cv.put("created_at", now);
                purchaseId = db.insertOrThrow(DatabaseHelper.TBL_PURCHASES, null, cv);
                purchase.setId(purchaseId);
            } else {
                db.update(DatabaseHelper.TBL_PURCHASES, cv, "id = ?", new String[]{String.valueOf(purchaseId)});
                db.delete(DatabaseHelper.TBL_PURCHASE_ITEMS, "purchase_id = ?", new String[]{String.valueOf(purchaseId)});
            }

            for (int i = 0; i < purchase.getItems().size(); i++) {
                PurchaseItem item = purchase.getItems().get(i);
                long prodId = item.isManual() ? 0 : item.getProductId();
                if (!item.isManual() && prodId > 0 && item.getQuantity() > 0) {
                    adjustProductStockSignedInternal(db, prodId,
                            item.getQuantity(),
                            "Purchase #" + purchase.getInvoiceNumber().trim(),
                            pDate, now, false);
                }

                ContentValues iv = new ContentValues();
                iv.put("purchase_id", purchaseId);
                iv.put("product_id", prodId);
                iv.put("is_manual", item.isManual() ? 1 : 0);
                iv.put("product_name", item.getProductName().trim());
                iv.put("hsn_code", item.getHsnCode().trim());
                iv.put("quantity", item.getQuantity());
                iv.put("purchase_rate", item.getPurchaseRate());
                iv.put("discount", item.getDiscount());
                iv.put("taxable_amount", item.getTaxableAmount());
                iv.put("gst_rate", item.getGstRate());
                iv.put("cgst_amount", item.getCgstAmount());
                iv.put("sgst_amount", item.getSgstAmount());
                iv.put("igst_amount", item.getIgstAmount());
                iv.put("total_gst", item.getTotalGst());
                iv.put("line_total", item.getLineTotal());
                db.insertOrThrow(DatabaseHelper.TBL_PURCHASE_ITEMS, null, iv);
            }

            if (isNew) {
                if (paid > 0.009) {
                    insertSupplierPaymentInternal(db, purchase.getSupplierId(), purchaseId, paid,
                            purchase.getPaymentMode(), cv.getAsString("payment_date"),
                            purchase.getPaymentNotes().trim(), now);
                }
            } else {
                if (Math.abs(paid - existingPaidSum) > 0.009) {
                    if (paid > existingPaidSum) {
                        insertSupplierPaymentInternal(db, purchase.getSupplierId(), purchaseId,
                                GstUtils.round2(paid - existingPaidSum),
                                purchase.getPaymentMode(), cv.getAsString("payment_date"),
                                purchase.getPaymentNotes().trim(), now);
                    } else {
                        db.delete(DatabaseHelper.TBL_SUPPLIER_PAYMENTS, "purchase_id = ?", new String[]{String.valueOf(purchaseId)});
                        if (paid > 0.009) {
                            insertSupplierPaymentInternal(db, purchase.getSupplierId(), purchaseId, paid,
                                    purchase.getPaymentMode(), cv.getAsString("payment_date"),
                                    purchase.getPaymentNotes().trim(), now);
                        }
                    }
                }
            }

            db.setTransactionSuccessful();
            return purchaseId;
        } finally {
            db.endTransaction();
        }
    }

    private void insertSupplierPaymentInternal(SQLiteDatabase db, long supplierId, long purchaseId,
                                               double amount, String mode, String date, String notes, long now) {
        ContentValues pv = new ContentValues();
        pv.put("supplier_id", supplierId);
        pv.put("purchase_id", purchaseId);
        pv.put("amount", GstUtils.round2(amount));
        pv.put("payment_mode", mode != null && mode.length() > 0 ? mode : "Cash");
        pv.put("payment_date", date != null && date.length() > 0 ? date : todayIso());
        pv.put("notes", notes != null ? notes : "");
        pv.put("created_at", now);
        db.insertOrThrow(DatabaseHelper.TBL_SUPPLIER_PAYMENTS, null, pv);
    }

    public void addSupplierPayment(long supplierId, long purchaseId, double amount, String mode, String date, String notes) {
        if (supplierId <= 0 || amount <= 0) {
            throw new IllegalArgumentException("Valid supplier and positive payment amount required");
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        String payDate = date != null && date.length() > 0 ? date : todayIso();
        db.beginTransaction();
        try {
            insertSupplierPaymentInternal(db, supplierId, purchaseId, amount, mode, payDate, notes, now);

            if (purchaseId > 0) {
                double grandTotal = 0;
                Cursor pc = db.rawQuery("SELECT grand_total FROM " + DatabaseHelper.TBL_PURCHASES
                        + " WHERE id = ?", new String[]{String.valueOf(purchaseId)});
                boolean found = false;
                try {
                    if (pc.moveToFirst()) {
                        grandTotal = pc.getDouble(0);
                        found = true;
                    }
                } finally {
                    pc.close();
                }
                if (found) {
                    double totalPaid = 0;
                    Cursor sumC = db.rawQuery("SELECT COALESCE(SUM(amount), 0) FROM " + DatabaseHelper.TBL_SUPPLIER_PAYMENTS
                            + " WHERE purchase_id = ?", new String[]{String.valueOf(purchaseId)});
                    try {
                        if (sumC.moveToFirst()) totalPaid = GstUtils.round2(sumC.getDouble(0));
                    } finally {
                        sumC.close();
                    }
                    double remaining = GstUtils.round2(Math.max(0, grandTotal - totalPaid));
                    String status = remaining <= 0.009 ? Purchase.STATUS_PAID
                            : (totalPaid > 0.009 ? Purchase.STATUS_PARTIAL : Purchase.STATUS_UNPAID);

                    ContentValues cv = new ContentValues();
                    cv.put("amount_paid", totalPaid);
                    cv.put("remaining_payable", remaining);
                    cv.put("payment_status", status);
                    cv.put("payment_mode", mode != null && mode.length() > 0 ? mode : "Cash");
                    cv.put("payment_date", payDate);
                    if (notes != null && notes.trim().length() > 0) {
                        cv.put("payment_notes", notes.trim());
                    }
                    cv.put("updated_at", now);
                    db.update(DatabaseHelper.TBL_PURCHASES, cv, "id = ?", new String[]{String.valueOf(purchaseId)});
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void deletePurchase(long purchaseId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            Purchase old = getPurchaseByIdInternal(db, purchaseId);
            if (old != null) {
                for (int i = 0; i < old.getItems().size(); i++) {
                    PurchaseItem item = old.getItems().get(i);
                    if (!item.isManual() && item.getProductId() > 0 && item.getQuantity() > 0) {
                        adjustProductStockSignedInternal(db, item.getProductId(),
                                -item.getQuantity(),
                                "Purchase Deleted Revert #" + old.getInvoiceNumber(),
                                todayIso(), now, false);
                    }
                }
            }
            db.delete(DatabaseHelper.TBL_SUPPLIER_PAYMENTS, "purchase_id = ?", new String[]{String.valueOf(purchaseId)});
            db.delete(DatabaseHelper.TBL_PURCHASE_ITEMS, "purchase_id = ?", new String[]{String.valueOf(purchaseId)});
            db.delete(DatabaseHelper.TBL_PURCHASES, "id = ?", new String[]{String.valueOf(purchaseId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public Purchase getPurchaseById(long purchaseId) {
        return getPurchaseByIdInternal(dbHelper.getReadableDatabase(), purchaseId);
    }

    private Purchase getPurchaseByIdInternal(SQLiteDatabase db, long purchaseId) {
        Cursor c = db.rawQuery("SELECT id, supplier_id, supplier_name, supplier_gstin, supplier_state, "
                + "invoice_number, purchase_date, supply_type, gst_pricing_mode, total_discount, total_taxable, "
                + "total_cgst, total_sgst, total_igst, total_gst, round_off, grand_total, amount_paid, remaining_payable, "
                + "payment_mode, payment_status, payment_date, payment_notes, notes, created_at, updated_at "
                + "FROM " + DatabaseHelper.TBL_PURCHASES + " WHERE id = ?", new String[]{String.valueOf(purchaseId)});
        Purchase p = null;
        try {
            if (c.moveToFirst()) {
                p = cursorToPurchase(c);
            }
        } finally {
            c.close();
        }
        if (p != null) {
            p.setItems(getPurchaseItemsInternal(db, purchaseId));
            p.setPayments(getSupplierPaymentsByPurchaseInternal(db, purchaseId));
        }
        return p;
    }

    private List<PurchaseItem> getPurchaseItemsInternal(SQLiteDatabase db, long purchaseId) {
        List<PurchaseItem> items = new ArrayList<PurchaseItem>();
        Cursor c = db.rawQuery("SELECT id, purchase_id, product_id, is_manual, product_name, hsn_code, "
                + "quantity, purchase_rate, discount, taxable_amount, gst_rate, cgst_amount, sgst_amount, igst_amount, "
                + "total_gst, line_total FROM " + DatabaseHelper.TBL_PURCHASE_ITEMS
                + " WHERE purchase_id = ? ORDER BY id ASC", new String[]{String.valueOf(purchaseId)});
        try {
            while (c.moveToNext()) {
                PurchaseItem item = new PurchaseItem();
                item.setId(c.getLong(0));
                item.setPurchaseId(c.getLong(1));
                item.setProductId(c.getLong(2));
                item.setManual(c.getInt(3) == 1);
                item.setProductName(c.getString(4));
                item.setHsnCode(c.getString(5));
                item.setQuantity(c.getDouble(6));
                item.setPurchaseRate(c.getDouble(7));
                item.setDiscount(c.getDouble(8));
                item.setTaxableAmount(c.getDouble(9));
                item.setGstRate(c.getDouble(10));
                item.setCgstAmount(c.getDouble(11));
                item.setSgstAmount(c.getDouble(12));
                item.setIgstAmount(c.getDouble(13));
                item.setTotalGst(c.getDouble(14));
                item.setLineTotal(c.getDouble(15));
                items.add(item);
            }
        } finally {
            c.close();
        }
        return items;
    }

    private List<SupplierPayment> getSupplierPaymentsByPurchaseInternal(SQLiteDatabase db, long purchaseId) {
        List<SupplierPayment> list = new ArrayList<SupplierPayment>();
        Cursor c = db.rawQuery("SELECT id, supplier_id, purchase_id, amount, payment_mode, payment_date, notes, created_at "
                + "FROM " + DatabaseHelper.TBL_SUPPLIER_PAYMENTS + " WHERE purchase_id = ? ORDER BY payment_date DESC, id DESC",
                new String[]{String.valueOf(purchaseId)});
        try {
            while (c.moveToNext()) {
                list.add(cursorToSupplierPayment(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public List<Purchase> getPurchasesForSupplier(long supplierId, String query, String dateFrom, String dateTo) {
        List<Purchase> list = new ArrayList<Purchase>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT id, supplier_id, supplier_name, supplier_gstin, supplier_state, ");
        sql.append("invoice_number, purchase_date, supply_type, gst_pricing_mode, total_discount, total_taxable, ");
        sql.append("total_cgst, total_sgst, total_igst, total_gst, round_off, grand_total, amount_paid, remaining_payable, ");
        sql.append("payment_mode, payment_status, payment_date, payment_notes, notes, created_at, updated_at ");
        sql.append("FROM ").append(DatabaseHelper.TBL_PURCHASES).append(" WHERE 1=1 ");

        List<String> args = new ArrayList<String>();
        if (supplierId > 0) {
            sql.append("AND supplier_id = ? ");
            args.add(String.valueOf(supplierId));
        }
        if (dateFrom != null && dateFrom.length() > 0) {
            sql.append("AND purchase_date >= ? ");
            args.add(dateFrom);
        }
        if (dateTo != null && dateTo.length() > 0) {
            sql.append("AND purchase_date <= ? ");
            args.add(dateTo);
        }
        sql.append("ORDER BY purchase_date DESC, id DESC");

        Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[args.size()]));
        try {
            String q = query != null ? query.trim().toLowerCase(Locale.US) : "";
            while (c.moveToNext()) {
                Purchase p = cursorToPurchase(c);
                if (q.length() > 0) {
                    boolean hit = p.getInvoiceNumber().toLowerCase(Locale.US).contains(q)
                            || p.getSupplierName().toLowerCase(Locale.US).contains(q)
                            || p.getNotes().toLowerCase(Locale.US).contains(q);
                    if (!hit) continue;
                }
                list.add(p);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public List<SupplierPayment> getSupplierPayments(long supplierId) {
        List<SupplierPayment> list = new ArrayList<SupplierPayment>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, supplier_id, purchase_id, amount, payment_mode, payment_date, notes, created_at "
                + "FROM " + DatabaseHelper.TBL_SUPPLIER_PAYMENTS + " WHERE supplier_id = ? ORDER BY payment_date DESC, id DESC",
                new String[]{String.valueOf(supplierId)});
        try {
            while (c.moveToNext()) {
                list.add(cursorToSupplierPayment(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    private Purchase cursorToPurchase(Cursor c) {
        Purchase p = new Purchase();
        p.setId(c.getLong(0));
        p.setSupplierId(c.getLong(1));
        p.setSupplierName(c.getString(2));
        p.setSupplierGstin(c.getString(3));
        p.setSupplierState(c.getString(4));
        p.setInvoiceNumber(c.getString(5));
        p.setPurchaseDate(c.getString(6));
        p.setSupplyType(c.getString(7));
        p.setGstPricingMode(c.getString(8));
        p.setTotalDiscount(c.getDouble(9));
        p.setTotalTaxable(c.getDouble(10));
        p.setTotalCgst(c.getDouble(11));
        p.setTotalSgst(c.getDouble(12));
        p.setTotalIgst(c.getDouble(13));
        p.setTotalGst(c.getDouble(14));
        p.setRoundOff(c.getDouble(15));
        p.setGrandTotal(c.getDouble(16));
        p.setAmountPaid(c.getDouble(17));
        p.setRemainingPayable(c.getDouble(18));
        p.setPaymentMode(c.getString(19));
        p.setPaymentStatus(c.getString(20));
        p.setPaymentDate(c.getString(21));
        p.setPaymentNotes(c.getString(22));
        p.setNotes(c.getString(23));
        p.setCreatedAt(c.getLong(24));
        p.setUpdatedAt(c.getLong(25));
        return p;
    }

    private SupplierPayment cursorToSupplierPayment(Cursor c) {
        SupplierPayment sp = new SupplierPayment();
        sp.setId(c.getLong(0));
        sp.setSupplierId(c.getLong(1));
        sp.setPurchaseId(c.getLong(2));
        sp.setAmount(c.getDouble(3));
        sp.setPaymentMode(c.getString(4));
        sp.setPaymentDate(c.getString(5));
        sp.setNotes(c.getString(6));
        sp.setCreatedAt(c.getLong(7));
        return sp;
    }

    // ==================== STAFF MANAGEMENT ====================

    private String generateNextStaffCodeInternal(SQLiteDatabase db) {
        int maxNum = 0;
        Cursor c = db.rawQuery("SELECT staff_code FROM " + DatabaseHelper.TBL_STAFF, null);
        try {
            while (c.moveToNext()) {
                String code = c.getString(0);
                if (code == null) continue;
                StringBuilder digits = new StringBuilder();
                for (int i = code.length() - 1; i >= 0; i--) {
                    char ch = code.charAt(i);
                    if (Character.isDigit(ch)) {
                        digits.insert(0, ch);
                    } else if (digits.length() > 0) {
                        break;
                    }
                }
                if (digits.length() > 0) {
                    try {
                        int val = Integer.parseInt(digits.toString());
                        if (val > maxNum) maxNum = val;
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } finally {
            c.close();
        }
        int next = maxNum + 1;
        while (true) {
            String candidate = "STF-" + String.format(Locale.US, "%04d", next);
            Cursor chk = db.rawQuery("SELECT 1 FROM " + DatabaseHelper.TBL_STAFF
                    + " WHERE staff_code = ? LIMIT 1", new String[]{candidate});
            boolean exists = false;
            try {
                exists = chk.moveToFirst();
            } finally {
                chk.close();
            }
            if (!exists) return candidate;
            next++;
        }
    }

    private static final String STAFF_SELECT_COLUMNS =
            "id, staff_code, name, mobile, email, status, notes, created_at, updated_at, remote_id, login_id, role";

    public long saveStaff(Staff staff) {
        if (staff == null || staff.getName().trim().length() == 0) {
            throw new IllegalArgumentException("Staff name is required");
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            boolean isNew = staff.getId() <= 0;
            String code = staff.getStaffCode().trim();
            if (isNew && code.length() == 0) {
                code = generateNextStaffCodeInternal(db);
                staff.setStaffCode(code);
            } else if (!isNew && code.length() == 0) {
                Staff existing = getStaffByIdInternal(db, staff.getId());
                if (existing != null && existing.getStaffCode().length() > 0) {
                    code = existing.getStaffCode();
                } else {
                    code = generateNextStaffCodeInternal(db);
                }
                staff.setStaffCode(code);
            }

            ContentValues cv = new ContentValues();
            cv.put("staff_code", code);
            cv.put("name", staff.getName().trim());
            cv.put("mobile", staff.getMobile().trim());
            cv.put("email", staff.getEmail().trim());
            cv.put("login_id", staff.getLoginId().trim());
            cv.put("role", staff.getRole());
            cv.put("remote_id", staff.getRemoteId());
            cv.put("status", staff.getStatus());
            cv.put("notes", staff.getNotes().trim());
            cv.put("updated_at", now);

            long id = staff.getId();
            if (isNew) {
                cv.put("created_at", now);
                id = db.insertOrThrow(DatabaseHelper.TBL_STAFF, null, cv);
                staff.setId(id);
            } else {
                db.update(DatabaseHelper.TBL_STAFF, cv, "id = ?", new String[]{String.valueOf(id)});
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public void updateStaffStatus(long staffId, String status) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", Staff.STATUS_INACTIVE.equalsIgnoreCase(status) ? Staff.STATUS_INACTIVE : Staff.STATUS_ACTIVE);
        cv.put("updated_at", System.currentTimeMillis());
        db.update(DatabaseHelper.TBL_STAFF, cv, "id = ?", new String[]{String.valueOf(staffId)});
    }

    public void deleteStaff(long staffId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(DatabaseHelper.TBL_STAFF_PAYMENTS, "staff_id = ?", new String[]{String.valueOf(staffId)});
            db.delete(DatabaseHelper.TBL_STAFF, "id = ?", new String[]{String.valueOf(staffId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public int getStaffCount() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TBL_STAFF, null);
        try {
            if (c.moveToFirst()) return c.getInt(0);
            return 0;
        } finally {
            c.close();
        }
    }

    public void upsertSyncedStaff(List<Staff> remoteList) {
        if (remoteList == null) return;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            Set<Long> activeRemoteIds = new HashSet<Long>();
            for (int i = 0; i < remoteList.size(); i++) {
                Staff r = remoteList.get(i);
                if (r.getRemoteId() <= 0) continue;
                activeRemoteIds.add(r.getRemoteId());

                long localId = 0;
                Cursor find = db.rawQuery("SELECT id FROM " + DatabaseHelper.TBL_STAFF
                        + " WHERE remote_id = ? LIMIT 1", new String[]{String.valueOf(r.getRemoteId())});
                try {
                    if (find.moveToFirst()) {
                        localId = find.getLong(0);
                    }
                } finally {
                    find.close();
                }

                ContentValues cv = new ContentValues();
                cv.put("remote_id", r.getRemoteId());
                cv.put("name", r.getName().trim());
                cv.put("mobile", r.getMobile().trim());
                cv.put("email", r.getEmail().trim());
                cv.put("login_id", r.getLoginId().trim());
                cv.put("role", r.getRole());
                cv.put("status", r.getStatus());
                cv.put("updated_at", now);

                if (localId > 0) {
                    db.update(DatabaseHelper.TBL_STAFF, cv, "id = ?", new String[]{String.valueOf(localId)});
                } else {
                    cv.put("staff_code", generateNextStaffCodeInternal(db));
                    cv.put("notes", "");
                    cv.put("created_at", now);
                    db.insertOrThrow(DatabaseHelper.TBL_STAFF, null, cv);
                }
            }

            Cursor ec = db.rawQuery("SELECT id, remote_id FROM " + DatabaseHelper.TBL_STAFF + " WHERE remote_id > 0", null);
            List<Long> toRemove = new ArrayList<Long>();
            try {
                while (ec.moveToNext()) {
                    long lid = ec.getLong(0);
                    long rid = ec.getLong(1);
                    if (!activeRemoteIds.contains(rid)) {
                        toRemove.add(lid);
                    }
                }
            } finally {
                ec.close();
            }
            for (int i = 0; i < toRemove.size(); i++) {
                String idStr = String.valueOf(toRemove.get(i));
                db.delete(DatabaseHelper.TBL_STAFF_PAYMENTS, "staff_id = ?", new String[]{idStr});
                db.delete(DatabaseHelper.TBL_STAFF, "id = ?", new String[]{idStr});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public Staff getStaffById(long staffId) {
        return getStaffByIdInternal(dbHelper.getReadableDatabase(), staffId);
    }

    private Staff getStaffByIdInternal(SQLiteDatabase db, long staffId) {
        Cursor c = db.rawQuery("SELECT " + STAFF_SELECT_COLUMNS
                + " FROM " + DatabaseHelper.TBL_STAFF + " WHERE id = ?", new String[]{String.valueOf(staffId)});
        Staff s = null;
        try {
            if (c.moveToFirst()) {
                s = cursorToStaff(c);
            }
        } finally {
            c.close();
        }
        if (s != null) {
            populateStaffStats(db, s);
        }
        return s;
    }

    public List<Staff> getAllStaff(String query, String statusFilter) {
        List<Staff> list = new ArrayList<Staff>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT " + STAFF_SELECT_COLUMNS
                + " FROM " + DatabaseHelper.TBL_STAFF + " ORDER BY name COLLATE NOCASE ASC", null);
        try {
            String q = query != null ? query.trim().toLowerCase(Locale.US) : "";
            while (c.moveToNext()) {
                Staff s = cursorToStaff(c);
                populateStaffStats(db, s);
                if (Staff.STATUS_ACTIVE.equalsIgnoreCase(statusFilter) && !s.isActive()) {
                    continue;
                }
                if (Staff.STATUS_INACTIVE.equalsIgnoreCase(statusFilter) && s.isActive()) {
                    continue;
                }
                if (q.length() > 0) {
                    boolean hit = s.getName().toLowerCase(Locale.US).contains(q)
                            || s.getStaffCode().toLowerCase(Locale.US).contains(q)
                            || s.getMobile().toLowerCase(Locale.US).contains(q)
                            || s.getEmail().toLowerCase(Locale.US).contains(q)
                            || s.getLoginId().toLowerCase(Locale.US).contains(q)
                            || s.getStatus().toLowerCase(Locale.US).contains(q);
                    if (!hit) continue;
                }
                list.add(s);
            }
        } finally {
            c.close();
        }
        return list;
    }

    private Staff cursorToStaff(Cursor c) {
        Staff s = new Staff();
        s.setId(c.getLong(0));
        s.setStaffCode(c.getString(1));
        s.setName(c.getString(2));
        s.setMobile(c.getString(3));
        s.setEmail(c.getString(4));
        s.setStatus(c.getString(5));
        s.setNotes(c.getString(6));
        s.setCreatedAt(c.getLong(7));
        s.setUpdatedAt(c.getLong(8));
        s.setRemoteId(c.getLong(9));
        s.setLoginId(c.getString(10));
        s.setRole(c.getString(11));
        return s;
    }

    private void populateStaffStats(SQLiteDatabase db, Staff staff) {
        Cursor c = db.rawQuery("SELECT COUNT(*), COALESCE(SUM(amount), 0) FROM "
                + DatabaseHelper.TBL_STAFF_PAYMENTS + " WHERE staff_id = ?",
                new String[]{String.valueOf(staff.getId())});
        try {
            if (c.moveToFirst()) {
                staff.setPaymentCount(c.getInt(0));
                staff.setTotalPaid(GstUtils.round2(c.getDouble(1)));
            }
        } finally {
            c.close();
        }
    }

    public long addStaffPayment(long staffId, double amount, String paymentMode, String date, String note) {
        if (staffId <= 0 || amount <= 0) {
            throw new IllegalArgumentException("Valid staff member and positive payment amount required");
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        String payDate = date != null && date.trim().length() > 0 ? date.trim() : todayIso();
        String mode = StaffPayment.MODE_ONLINE.equalsIgnoreCase(paymentMode)
                ? StaffPayment.MODE_ONLINE
                : StaffPayment.MODE_CASH;

        ContentValues cv = new ContentValues();
        cv.put("staff_id", staffId);
        cv.put("amount", GstUtils.round2(amount));
        cv.put("payment_mode", mode);
        cv.put("payment_date", payDate);
        cv.put("note", note != null ? note.trim() : "");
        cv.put("created_at", now);
        return db.insertOrThrow(DatabaseHelper.TBL_STAFF_PAYMENTS, null, cv);
    }

    public void deleteStaffPayment(long paymentId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DatabaseHelper.TBL_STAFF_PAYMENTS, "id = ?", new String[]{String.valueOf(paymentId)});
    }

    public List<StaffPayment> getStaffPayments(long staffId) {
        List<StaffPayment> list = new ArrayList<StaffPayment>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, staff_id, amount, payment_mode, payment_date, note, created_at "
                + "FROM " + DatabaseHelper.TBL_STAFF_PAYMENTS
                + " WHERE staff_id = ? ORDER BY payment_date DESC, id DESC",
                new String[]{String.valueOf(staffId)});
        try {
            while (c.moveToNext()) {
                StaffPayment sp = new StaffPayment();
                sp.setId(c.getLong(0));
                sp.setStaffId(c.getLong(1));
                sp.setAmount(c.getDouble(2));
                sp.setPaymentMode(c.getString(3));
                sp.setPaymentDate(c.getString(4));
                sp.setNote(c.getString(5));
                sp.setCreatedAt(c.getLong(6));
                list.add(sp);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public SQLiteDatabase getReadableDb() {
        return dbHelper.getReadableDatabase();
    }

    public SQLiteDatabase getWritableDb() {
        return dbHelper.getWritableDatabase();
    }
}
