package com.dukantawave.app.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.ModuleSetting;

import java.util.HashSet;
import java.util.Set;

public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "smart_shop_hisab_kitab.db";
    public static final int DATABASE_VERSION = 8;

    public static final String TBL_CUSTOMERS = "customers";
    public static final String TBL_PRODUCTS = "products";
    public static final String TBL_TRANSACTIONS = "transactions";
    public static final String TBL_STOCK_MOVEMENTS = "stock_movements";
    public static final String TBL_EXPENSES = "expenses";
    public static final String TBL_CUSTOM_FIELDS = "custom_fields";
    public static final String TBL_CUSTOM_FIELD_VALUES = "custom_field_values";
    public static final String TBL_MODULE_SETTINGS = "module_settings";
    public static final String TBL_APP_SETTINGS = "app_settings";

    public static final String TBL_BILLS = "bills";
    public static final String TBL_BILL_ITEMS = "bill_items";
    public static final String TBL_BILL_PAYMENTS = "bill_payments";
    public static final String TBL_SUPPLIERS = "suppliers";
    public static final String TBL_PURCHASES = "purchases";
    public static final String TBL_PURCHASE_ITEMS = "purchase_items";
    public static final String TBL_SUPPLIER_PAYMENTS = "supplier_payments";
    public static final String TBL_STAFF = "staff";
    public static final String TBL_STAFF_PAYMENTS = "staff_payments";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createTables(db);
        seedDefaultModules(db);
        seedDefaultFields(db);
        seedDefaultAppSettings(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Never overwrite existing user data during upgrades.
        // Only apply additive schema migrations using IF NOT EXISTS / column checks.
        createTables(db);
        ensureTransactionCostColumns(db);
        ensureBillShopSnapshotColumns(db);
        ensureImeiColumns(db);
        ensureSyncColumns(db);
        ensureV3Seeded(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) {
            createTables(db);
            ensureTransactionCostColumns(db);
            ensureBillShopSnapshotColumns(db);
            ensureImeiColumns(db);
            ensureSyncColumns(db);
            ensureV3Seeded(db);
        }
    }

    public void ensureDefaultsAfterRestore(SQLiteDatabase db) {
        ensureBillShopSnapshotColumns(db);
        ensureImeiColumns(db);
        ensureSyncColumns(db);
        ensureV3Seeded(db);
    }

    private void ensureV3Seeded(SQLiteDatabase db) {
        seedDefaultAppSettings(db);
        insertModule(db, ModuleSetting.MOD_BILL, "बिल / इनवॉइस (Bill)", "Bill", 12, true);
        insertModule(db, ModuleSetting.MOD_SUPPLIER, "सप्लायर / खरीद (Supplier)", "Supplier", 13, true);
        ensureStaffModuleSeeded(db);
    }

    private void ensureStaffModuleSeeded(SQLiteDatabase db) {
        boolean hasStaff = false;
        Cursor check = db.rawQuery("SELECT 1 FROM " + TBL_MODULE_SETTINGS
                + " WHERE module_key = ? LIMIT 1", new String[]{ModuleSetting.MOD_STAFF});
        try {
            hasStaff = check.moveToFirst();
        } finally {
            check.close();
        }
        if (hasStaff) {
            return;
        }
        int custOrder = 1;
        Cursor cc = db.rawQuery("SELECT display_order FROM " + TBL_MODULE_SETTINGS
                + " WHERE module_key = ? LIMIT 1", new String[]{ModuleSetting.MOD_CUSTOMERS});
        try {
            if (cc.moveToFirst()) {
                custOrder = cc.getInt(0);
            }
        } finally {
            cc.close();
        }
        db.execSQL("UPDATE " + TBL_MODULE_SETTINGS + " SET display_order = display_order + 1 WHERE display_order > ?",
                new Object[]{custOrder});
        insertModule(db, ModuleSetting.MOD_STAFF, "स्टाफ (Staff)", "Staff", custOrder + 1, true);
    }

    private void ensureImeiColumns(SQLiteDatabase db) {
        Set<String> prodCols = getTableColumns(db, TBL_PRODUCTS);
        addColumnToTableIfMissing(db, TBL_PRODUCTS, prodCols, "imei1", "TEXT DEFAULT ''");
        addColumnToTableIfMissing(db, TBL_PRODUCTS, prodCols, "imei2", "TEXT DEFAULT ''");

        Set<String> itemCols = getTableColumns(db, TBL_BILL_ITEMS);
        addColumnToTableIfMissing(db, TBL_BILL_ITEMS, itemCols, "imei1", "TEXT DEFAULT ''");
        addColumnToTableIfMissing(db, TBL_BILL_ITEMS, itemCols, "imei2", "TEXT DEFAULT ''");
    }

    private void ensureSyncColumns(SQLiteDatabase db) {
        Set<String> custCols = getTableColumns(db, TBL_CUSTOMERS);
        addColumnToTableIfMissing(db, TBL_CUSTOMERS, custCols, "remote_id", "INTEGER DEFAULT 0");
        addColumnToTableIfMissing(db, TBL_CUSTOMERS, custCols, "email", "TEXT DEFAULT ''");
        addColumnToTableIfMissing(db, TBL_CUSTOMERS, custCols, "payment_mode", "TEXT DEFAULT 'Cash'");
        addColumnToTableIfMissing(db, TBL_CUSTOMERS, custCols, "added_by_member_id", "INTEGER DEFAULT 0");
        addColumnToTableIfMissing(db, TBL_CUSTOMERS, custCols, "added_by_name", "TEXT DEFAULT ''");
        addColumnToTableIfMissing(db, TBL_CUSTOMERS, custCols, "sync_key", "TEXT DEFAULT ''");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_customers_remote_id ON " + TBL_CUSTOMERS + " (remote_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_customers_sync_key ON " + TBL_CUSTOMERS + " (sync_key)");

        Set<String> staffCols = getTableColumns(db, TBL_STAFF);
        addColumnToTableIfMissing(db, TBL_STAFF, staffCols, "remote_id", "INTEGER DEFAULT 0");
        addColumnToTableIfMissing(db, TBL_STAFF, staffCols, "login_id", "TEXT DEFAULT ''");
        addColumnToTableIfMissing(db, TBL_STAFF, staffCols, "role", "TEXT DEFAULT 'staff'");
    }

    private Set<String> getTableColumns(SQLiteDatabase db, String table) {
        Set<String> cols = new HashSet<String>();
        Cursor c = db.rawQuery("PRAGMA table_info(" + table + ")", null);
        try {
            int nameIdx = c.getColumnIndex("name");
            while (c.moveToNext()) {
                if (nameIdx >= 0) {
                    cols.add(c.getString(nameIdx));
                }
            }
        } finally {
            c.close();
        }
        return cols;
    }

    private void ensureBillShopSnapshotColumns(SQLiteDatabase db) {
        Set<String> cols = getTableColumns(db, TBL_BILLS);
        addColumnToTableIfMissing(db, TBL_BILLS, cols, "shop_name", "TEXT DEFAULT ''");
        addColumnToTableIfMissing(db, TBL_BILLS, cols, "shop_phone", "TEXT DEFAULT ''");
        addColumnToTableIfMissing(db, TBL_BILLS, cols, "shop_phone_2", "TEXT DEFAULT ''");
        addColumnToTableIfMissing(db, TBL_BILLS, cols, "shop_address", "TEXT DEFAULT ''");
        addColumnToTableIfMissing(db, TBL_BILLS, cols, "shop_gstin", "TEXT DEFAULT ''");
    }

    private void addColumnToTableIfMissing(SQLiteDatabase db, String table, Set<String> existingCols, String colName, String colDef) {
        if (!existingCols.contains(colName)) {
            db.execSQL("ALTER TABLE " + table + " ADD COLUMN " + colName + " " + colDef);
        }
    }

    private void ensureTransactionCostColumns(SQLiteDatabase db) {
        Set<String> cols = new HashSet<String>();
        Cursor c = db.rawQuery("PRAGMA table_info(" + TBL_TRANSACTIONS + ")", null);
        try {
            int nameIdx = c.getColumnIndex("name");
            while (c.moveToNext()) {
                if (nameIdx >= 0) {
                    cols.add(c.getString(nameIdx));
                }
            }
        } finally {
            c.close();
        }
        addColumnIfMissing(db, cols, "is_manual_product", "INTEGER DEFAULT 0");
        addColumnIfMissing(db, cols, "manual_product_name", "TEXT DEFAULT ''");
        addColumnIfMissing(db, cols, "buy_price", "REAL DEFAULT 0");
        addColumnIfMissing(db, cols, "selling_price", "REAL DEFAULT 0");
        addColumnIfMissing(db, cols, "total_buy_cost", "REAL DEFAULT 0");
        addColumnIfMissing(db, cols, "profit", "REAL DEFAULT 0");
        addColumnIfMissing(db, cols, "has_cost_snapshot", "INTEGER DEFAULT 0");
        addColumnIfMissing(db, cols, "payment_mode", "TEXT DEFAULT ''");
    }

    private void addColumnIfMissing(SQLiteDatabase db, Set<String> existingCols, String colName, String colDef) {
        if (!existingCols.contains(colName)) {
            db.execSQL("ALTER TABLE " + TBL_TRANSACTIONS + " ADD COLUMN " + colName + " " + colDef);
        }
    }

    private void createTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_CUSTOMERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "mobile TEXT DEFAULT '',"
                + "address TEXT DEFAULT '',"
                + "opening_balance REAL DEFAULT 0,"
                + "remote_id INTEGER DEFAULT 0,"
                + "email TEXT DEFAULT '',"
                + "payment_mode TEXT DEFAULT 'Cash',"
                + "added_by_member_id INTEGER DEFAULT 0,"
                + "added_by_name TEXT DEFAULT '',"
                + "sync_key TEXT DEFAULT '',"
                + "created_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_PRODUCTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "code TEXT DEFAULT '',"
                + "barcode TEXT DEFAULT '',"
                + "purchase_price REAL DEFAULT 0,"
                + "selling_price REAL DEFAULT 0,"
                + "quantity REAL DEFAULT 0,"
                + "low_stock_limit REAL DEFAULT 5,"
                + "category TEXT DEFAULT '',"
                + "description TEXT DEFAULT '',"
                + "imei1 TEXT DEFAULT '',"
                + "imei2 TEXT DEFAULT '',"
                + "created_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_TRANSACTIONS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "customer_id INTEGER DEFAULT 0,"
                + "product_id INTEGER DEFAULT 0,"
                + "quantity REAL DEFAULT 0,"
                + "type TEXT NOT NULL,"
                + "amount REAL NOT NULL,"
                + "note TEXT DEFAULT '',"
                + "tx_date TEXT NOT NULL,"
                + "created_at INTEGER NOT NULL,"
                + "is_manual_product INTEGER DEFAULT 0,"
                + "manual_product_name TEXT DEFAULT '',"
                + "buy_price REAL DEFAULT 0,"
                + "selling_price REAL DEFAULT 0,"
                + "total_buy_cost REAL DEFAULT 0,"
                + "profit REAL DEFAULT 0,"
                + "has_cost_snapshot INTEGER DEFAULT 0,"
                + "payment_mode TEXT DEFAULT ''"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_STOCK_MOVEMENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "product_id INTEGER NOT NULL,"
                + "movement_type TEXT NOT NULL,"
                + "quantity_change REAL NOT NULL,"
                + "previous_qty REAL NOT NULL,"
                + "new_qty REAL NOT NULL,"
                + "note TEXT DEFAULT '',"
                + "movement_date TEXT NOT NULL,"
                + "created_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_EXPENSES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "title TEXT NOT NULL,"
                + "category TEXT DEFAULT '',"
                + "amount REAL NOT NULL,"
                + "note TEXT DEFAULT '',"
                + "expense_date TEXT NOT NULL,"
                + "created_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_CUSTOM_FIELDS + " ("
                + "field_id TEXT PRIMARY KEY,"
                + "module_key TEXT NOT NULL,"
                + "field_name TEXT NOT NULL,"
                + "field_label_hi TEXT NOT NULL,"
                + "field_label_en TEXT NOT NULL,"
                + "field_type TEXT NOT NULL,"
                + "is_required INTEGER DEFAULT 0,"
                + "default_value TEXT DEFAULT '',"
                + "dropdown_options TEXT DEFAULT '',"
                + "display_order INTEGER DEFAULT 0,"
                + "is_enabled INTEGER DEFAULT 1,"
                + "is_core_field INTEGER DEFAULT 0"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_CUSTOM_FIELD_VALUES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "module_key TEXT NOT NULL,"
                + "record_id INTEGER NOT NULL,"
                + "field_id TEXT NOT NULL,"
                + "field_value TEXT DEFAULT '',"
                + "UNIQUE(module_key, record_id, field_id)"
                + ")");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cfv_record ON " + TBL_CUSTOM_FIELD_VALUES
                + " (module_key, record_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cfv_field ON " + TBL_CUSTOM_FIELD_VALUES
                + " (field_id)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_MODULE_SETTINGS + " ("
                + "module_key TEXT PRIMARY KEY,"
                + "label_hi TEXT NOT NULL,"
                + "label_en TEXT NOT NULL,"
                + "display_order INTEGER DEFAULT 0,"
                + "is_enabled INTEGER DEFAULT 1"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_APP_SETTINGS + " ("
                + "setting_key TEXT PRIMARY KEY,"
                + "setting_value TEXT DEFAULT ''"
                + ")");

        // Billing Section Tables
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_BILLS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "invoice_number TEXT NOT NULL UNIQUE,"
                + "bill_type TEXT NOT NULL,"
                + "bill_date TEXT NOT NULL,"
                + "bill_time TEXT DEFAULT '',"
                + "customer_id INTEGER DEFAULT 0,"
                + "customer_name TEXT NOT NULL,"
                + "customer_mobile TEXT DEFAULT '',"
                + "customer_address TEXT DEFAULT '',"
                + "customer_gstin TEXT DEFAULT '',"
                + "customer_state TEXT DEFAULT '',"
                + "shop_name TEXT DEFAULT '',"
                + "shop_phone TEXT DEFAULT '',"
                + "shop_phone_2 TEXT DEFAULT '',"
                + "shop_address TEXT DEFAULT '',"
                + "shop_gstin TEXT DEFAULT '',"
                + "shop_state TEXT DEFAULT '',"
                + "supply_type TEXT DEFAULT 'INTRA',"
                + "gst_pricing_mode TEXT DEFAULT 'EXCLUSIVE',"
                + "total_discount REAL DEFAULT 0,"
                + "total_taxable REAL DEFAULT 0,"
                + "total_cgst REAL DEFAULT 0,"
                + "total_sgst REAL DEFAULT 0,"
                + "total_igst REAL DEFAULT 0,"
                + "total_gst REAL DEFAULT 0,"
                + "round_off REAL DEFAULT 0,"
                + "grand_total REAL DEFAULT 0,"
                + "amount_paid REAL DEFAULT 0,"
                + "remaining_balance REAL DEFAULT 0,"
                + "payment_mode TEXT DEFAULT 'Cash',"
                + "payment_status TEXT DEFAULT 'PAID',"
                + "payment_date TEXT DEFAULT '',"
                + "payment_notes TEXT DEFAULT '',"
                + "notes TEXT DEFAULT '',"
                + "created_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_BILL_ITEMS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "bill_id INTEGER NOT NULL,"
                + "product_id INTEGER DEFAULT 0,"
                + "is_manual INTEGER DEFAULT 0,"
                + "product_name TEXT NOT NULL,"
                + "imei1 TEXT DEFAULT '',"
                + "imei2 TEXT DEFAULT '',"
                + "hsn_sac TEXT DEFAULT '',"
                + "unit TEXT DEFAULT '',"
                + "quantity REAL NOT NULL,"
                + "rate REAL NOT NULL,"
                + "discount REAL DEFAULT 0,"
                + "taxable_amount REAL DEFAULT 0,"
                + "gst_rate REAL DEFAULT 0,"
                + "cgst_amount REAL DEFAULT 0,"
                + "sgst_amount REAL DEFAULT 0,"
                + "igst_amount REAL DEFAULT 0,"
                + "total_gst REAL DEFAULT 0,"
                + "line_total REAL NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_BILL_PAYMENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "bill_id INTEGER NOT NULL,"
                + "customer_id INTEGER DEFAULT 0,"
                + "amount REAL NOT NULL,"
                + "payment_mode TEXT DEFAULT 'Cash',"
                + "payment_date TEXT NOT NULL,"
                + "notes TEXT DEFAULT '',"
                + "created_at INTEGER NOT NULL"
                + ")");

        // Supplier & Purchase Section Tables
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_SUPPLIERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "mobile TEXT DEFAULT '',"
                + "address TEXT DEFAULT '',"
                + "gstin TEXT DEFAULT '',"
                + "state TEXT DEFAULT '',"
                + "opening_balance REAL DEFAULT 0,"
                + "notes TEXT DEFAULT '',"
                + "created_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_PURCHASES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "supplier_id INTEGER NOT NULL,"
                + "supplier_name TEXT NOT NULL,"
                + "supplier_gstin TEXT DEFAULT '',"
                + "supplier_state TEXT DEFAULT '',"
                + "invoice_number TEXT NOT NULL,"
                + "purchase_date TEXT NOT NULL,"
                + "supply_type TEXT DEFAULT 'INTRA',"
                + "gst_pricing_mode TEXT DEFAULT 'EXCLUSIVE',"
                + "total_discount REAL DEFAULT 0,"
                + "total_taxable REAL DEFAULT 0,"
                + "total_cgst REAL DEFAULT 0,"
                + "total_sgst REAL DEFAULT 0,"
                + "total_igst REAL DEFAULT 0,"
                + "total_gst REAL DEFAULT 0,"
                + "round_off REAL DEFAULT 0,"
                + "grand_total REAL DEFAULT 0,"
                + "amount_paid REAL DEFAULT 0,"
                + "remaining_payable REAL DEFAULT 0,"
                + "payment_mode TEXT DEFAULT 'Cash',"
                + "payment_status TEXT DEFAULT 'PAID',"
                + "payment_date TEXT DEFAULT '',"
                + "payment_notes TEXT DEFAULT '',"
                + "notes TEXT DEFAULT '',"
                + "created_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_PURCHASE_ITEMS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "purchase_id INTEGER NOT NULL,"
                + "product_id INTEGER DEFAULT 0,"
                + "is_manual INTEGER DEFAULT 0,"
                + "product_name TEXT NOT NULL,"
                + "hsn_code TEXT DEFAULT '',"
                + "quantity REAL NOT NULL,"
                + "purchase_rate REAL NOT NULL,"
                + "discount REAL DEFAULT 0,"
                + "taxable_amount REAL DEFAULT 0,"
                + "gst_rate REAL DEFAULT 0,"
                + "cgst_amount REAL DEFAULT 0,"
                + "sgst_amount REAL DEFAULT 0,"
                + "igst_amount REAL DEFAULT 0,"
                + "total_gst REAL DEFAULT 0,"
                + "line_total REAL NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_SUPPLIER_PAYMENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "supplier_id INTEGER NOT NULL,"
                + "purchase_id INTEGER DEFAULT 0,"
                + "amount REAL NOT NULL,"
                + "payment_mode TEXT DEFAULT 'Cash',"
                + "payment_date TEXT NOT NULL,"
                + "notes TEXT DEFAULT '',"
                + "created_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_STAFF + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "staff_code TEXT DEFAULT '',"
                + "name TEXT NOT NULL,"
                + "mobile TEXT DEFAULT '',"
                + "email TEXT DEFAULT '',"
                + "login_id TEXT DEFAULT '',"
                + "role TEXT DEFAULT 'staff',"
                + "remote_id INTEGER DEFAULT 0,"
                + "status TEXT DEFAULT 'ACTIVE',"
                + "notes TEXT DEFAULT '',"
                + "created_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TBL_STAFF_PAYMENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "staff_id INTEGER NOT NULL,"
                + "amount REAL NOT NULL,"
                + "payment_mode TEXT DEFAULT 'Cash',"
                + "payment_date TEXT NOT NULL,"
                + "note TEXT DEFAULT '',"
                + "created_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_bill_items_bill ON " + TBL_BILL_ITEMS + " (bill_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_bill_payments_bill ON " + TBL_BILL_PAYMENTS + " (bill_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_bills_customer ON " + TBL_BILLS + " (customer_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_bills_date ON " + TBL_BILLS + " (bill_date)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_purchases_supplier ON " + TBL_PURCHASES + " (supplier_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_purchase_items_purchase ON " + TBL_PURCHASE_ITEMS + " (purchase_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_supplier_payments_supplier ON " + TBL_SUPPLIER_PAYMENTS + " (supplier_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_staff_payments_staff ON " + TBL_STAFF_PAYMENTS + " (staff_id)");
    }

    private void seedDefaultModules(SQLiteDatabase db) {
        insertModule(db, ModuleSetting.MOD_CUSTOMERS, "ग्राहक", "Customers", 1, true);
        insertModule(db, ModuleSetting.MOD_STAFF, "स्टाफ (Staff)", "Staff", 2, true);
        insertModule(db, ModuleSetting.MOD_PRODUCTS, "सामान / स्टॉक", "Products", 3, true);
        insertModule(db, ModuleSetting.MOD_SALES, "बिक्री (Sales)", "Sales", 4, true);
        insertModule(db, ModuleSetting.MOD_PURCHASES, "खरीद (Purchase)", "Purchases", 5, true);
        insertModule(db, ModuleSetting.MOD_UDHAR, "उधार खाता", "Udhar", 6, true);
        insertModule(db, ModuleSetting.MOD_JAMA, "जमा खाता", "Jama", 7, true);
        insertModule(db, ModuleSetting.MOD_STOCK_IN, "स्टॉक इन", "Stock In", 8, true);
        insertModule(db, ModuleSetting.MOD_STOCK_OUT, "स्टॉक आउट", "Stock Out", 9, true);
        insertModule(db, ModuleSetting.MOD_EXPENSES, "खर्च (Expenses)", "Expenses", 10, true);
        insertModule(db, ModuleSetting.MOD_REPORTS, "रिपोर्ट्स", "Reports", 11, true);
        insertModule(db, ModuleSetting.MOD_BILL, "बिल / इनवॉइस (Bill)", "Bill", 12, true);
        insertModule(db, ModuleSetting.MOD_SUPPLIER, "सप्लायर / खरीद (Supplier)", "Supplier", 13, true);
    }

    private void insertModule(SQLiteDatabase db, String key, String hi, String en, int order, boolean enabled) {
        ContentValues cv = new ContentValues();
        cv.put("module_key", key);
        cv.put("label_hi", hi);
        cv.put("label_en", en);
        cv.put("display_order", order);
        cv.put("is_enabled", enabled ? 1 : 0);
        db.insertWithOnConflict(TBL_MODULE_SETTINGS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private void seedDefaultFields(SQLiteDatabase db) {
        // Core configurable Customer fields
        insertField(db, "core_cust_name", ModuleSetting.MOD_CUSTOMERS, "customer_name",
                "ग्राहक का नाम", "Customer Name", CustomField.TYPE_TEXT, true, "", "", 1, true, true);
        insertField(db, "core_cust_mobile", ModuleSetting.MOD_CUSTOMERS, "mobile_number",
                "मोबाइल नंबर", "Mobile Number", CustomField.TYPE_PHONE, false, "", "", 2, true, true);
        insertField(db, "core_cust_address", ModuleSetting.MOD_CUSTOMERS, "address",
                "पता / गाँव", "Address", CustomField.TYPE_MULTILINE, false, "", "", 3, true, true);
        insertField(db, "core_cust_opening", ModuleSetting.MOD_CUSTOMERS, "opening_balance",
                "शुरुआती बाकी (उधार)", "Opening Balance", CustomField.TYPE_CURRENCY, false, "0", "", 4, true, true);

        // Core configurable Product fields
        insertField(db, "core_prod_name", ModuleSetting.MOD_PRODUCTS, "product_name",
                "सामान का नाम", "Product Name", CustomField.TYPE_TEXT, true, "", "", 1, true, true);
        insertField(db, "core_prod_code", ModuleSetting.MOD_PRODUCTS, "product_code",
                "प्रोडक्ट कोड", "Product Code", CustomField.TYPE_TEXT, false, "", "", 2, true, true);
        insertField(db, "core_prod_barcode", ModuleSetting.MOD_PRODUCTS, "barcode",
                "बारकोड नंबर", "Barcode", CustomField.TYPE_TEXT, false, "", "", 3, true, true);
        insertField(db, "core_prod_purchase", ModuleSetting.MOD_PRODUCTS, "purchase_price",
                "खरीद मूल्य (Purchase)", "Purchase Price", CustomField.TYPE_CURRENCY, false, "0", "", 4, true, true);
        insertField(db, "core_prod_selling", ModuleSetting.MOD_PRODUCTS, "selling_price",
                "बिक्री मूल्य (Selling)", "Selling Price", CustomField.TYPE_CURRENCY, true, "0", "", 5, true, true);
        insertField(db, "core_prod_qty", ModuleSetting.MOD_PRODUCTS, "quantity",
                "वर्तमान मात्रा (Stock)", "Quantity", CustomField.TYPE_DECIMAL, false, "0", "", 6, true, true);
        insertField(db, "core_prod_low_limit", ModuleSetting.MOD_PRODUCTS, "low_stock_limit",
                "लो स्टॉक अलर्ट सीमा", "Low Stock Alert Limit", CustomField.TYPE_DECIMAL, false, "5", "", 7, true, true);
        insertField(db, "core_prod_category", ModuleSetting.MOD_PRODUCTS, "category",
                "श्रेणी (Category)", "Category", CustomField.TYPE_TEXT, false, "", "", 8, true, true);
        insertField(db, "core_prod_desc", ModuleSetting.MOD_PRODUCTS, "description",
                "विवरण (Description)", "Description", CustomField.TYPE_MULTILINE, false, "", "", 9, true, true);

        // Sample optional custom fields (user can edit, rename, reorder, enable/disable, or delete)
        insertField(db, "cf_prod_brand", ModuleSetting.MOD_PRODUCTS, "brand",
                "ब्रांड (Brand)", "Brand", CustomField.TYPE_TEXT, false, "", "", 10, true, false);
        insertField(db, "cf_prod_unit", ModuleSetting.MOD_PRODUCTS, "unit",
                "इकाई (Unit)", "Unit", CustomField.TYPE_DROPDOWN, false, "Pcs", "Pcs,Kg,Gram,Litre,Box,Packet,Dozen,Meter", 11, true, false);

        // Useful custom fields for Sales / Udhar / Jama / Expenses
        insertField(db, "cf_sale_bill_no", ModuleSetting.MOD_SALES, "bill_no",
                "बिल नंबर", "Bill Number", CustomField.TYPE_TEXT, false, "", "", 1, true, false);
        insertField(db, "cf_sale_payment_mode", ModuleSetting.MOD_SALES, "payment_mode",
                "भुगतान माध्यम", "Payment Mode", CustomField.TYPE_DROPDOWN, false, "Cash", "Cash,UPI,Udhar,Bank Transfer", 2, true, false);
        insertField(db, "cf_exp_paid_to", ModuleSetting.MOD_EXPENSES, "paid_to",
                "किसको दिया", "Paid To", CustomField.TYPE_TEXT, false, "", "", 1, true, false);
    }

    private void insertField(SQLiteDatabase db, String fieldId, String moduleKey, String fieldName,
                             String labelHi, String labelEn, String type, boolean required,
                             String defaultVal, String options, int order, boolean enabled, boolean isCore) {
        ContentValues cv = new ContentValues();
        cv.put("field_id", fieldId);
        cv.put("module_key", moduleKey);
        cv.put("field_name", fieldName);
        cv.put("field_label_hi", labelHi);
        cv.put("field_label_en", labelEn);
        cv.put("field_type", type);
        cv.put("is_required", required ? 1 : 0);
        cv.put("default_value", defaultVal);
        cv.put("dropdown_options", options);
        cv.put("display_order", order);
        cv.put("is_enabled", enabled ? 1 : 0);
        cv.put("is_core_field", isCore ? 1 : 0);
        db.insertWithOnConflict(TBL_CUSTOM_FIELDS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private void seedDefaultAppSettings(SQLiteDatabase db) {
        setAppSettingRaw(db, "shop_name", "मेरा स्मार्ट शॉप");
        setAppSettingRaw(db, "shop_phone", "");
        setAppSettingRaw(db, "shop_phone_2", "");
        setAppSettingRaw(db, "shop_address", "");
        setAppSettingRaw(db, "language", "hi");
        setAppSettingRaw(db, "currency_symbol", "₹");
        setAppSettingRaw(db, "business_type", "General");
        setAppSettingRaw(db, "shop_gstin", "");
        setAppSettingRaw(db, "shop_state", "09 - Uttar Pradesh");
        setAppSettingRaw(db, "gst_pricing_mode", "EXCLUSIVE");
        setAppSettingRaw(db, "gst_rates", "0,5,12,18,28");
        setAppSettingRaw(db, "bill_prefix", "INV-");
        setAppSettingRaw(db, "gst_bill_prefix", "GST-");
    }

    private void setAppSettingRaw(SQLiteDatabase db, String key, String value) {
        ContentValues cv = new ContentValues();
        cv.put("setting_key", key);
        cv.put("setting_value", value);
        db.insertWithOnConflict(TBL_APP_SETTINGS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }
}
