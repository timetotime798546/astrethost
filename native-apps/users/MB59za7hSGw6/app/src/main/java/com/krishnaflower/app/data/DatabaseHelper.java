package com.krishnaflower.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.krishnaflower.app.config.AppDefaults;
import com.krishnaflower.app.model.Bill;
import com.krishnaflower.app.model.BillItem;
import com.krishnaflower.app.model.Customer;
import com.krishnaflower.app.model.PaymentEntry;
import com.krishnaflower.app.model.ShopSettings;
import com.krishnaflower.app.util.ImageStorageHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "krishna_flower.db";
    private static final int DB_VERSION = 1;

    private static final String SETTINGS_PREFS = "krishna_flower_shop_settings";
    private static final String KEY_IS_FIRST_RUN = "is_first_run";

    private static final String TABLE_CUSTOMERS = "customers";
    private static final String TABLE_BILLS = "bills";
    private static final String TABLE_BILL_ITEMS = "bill_items";
    private static final String TABLE_PAYMENTS = "payments";

    private static DatabaseHelper instance;
    private final Context appContext;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_CUSTOMERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "phone TEXT,"
                + "address TEXT,"
                + "balance REAL DEFAULT 0,"
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_BILLS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "bill_number TEXT NOT NULL,"
                + "customer_id INTEGER DEFAULT 0,"
                + "customer_name TEXT NOT NULL,"
                + "customer_phone TEXT,"
                + "customer_city TEXT,"
                + "bill_date_millis INTEGER NOT NULL,"
                + "sub_total REAL DEFAULT 0,"
                + "extra_charge_label TEXT,"
                + "extra_charge_amount REAL DEFAULT 0,"
                + "grand_total REAL DEFAULT 0,"
                + "received_amount REAL DEFAULT 0,"
                + "balance_due REAL DEFAULT 0,"
                + "pdf_path TEXT,"
                + "image_path TEXT)");

        db.execSQL("CREATE TABLE " + TABLE_BILL_ITEMS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "bill_id INTEGER NOT NULL,"
                + "item_name TEXT NOT NULL,"
                + "quantity REAL DEFAULT 0,"
                + "unit TEXT,"
                + "rate REAL DEFAULT 0,"
                + "line_total REAL DEFAULT 0)");

        db.execSQL("CREATE TABLE " + TABLE_PAYMENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "customer_id INTEGER NOT NULL,"
                + "amount REAL NOT NULL,"
                + "note TEXT,"
                + "paid_at_millis INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PAYMENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BILL_ITEMS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BILLS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CUSTOMERS);
        onCreate(db);
    }

    public synchronized void checkpointAndCloseForBackup() {
        try {
            close();
        } catch (Exception ignored) {
        }
    }

    // --- Shop Settings (SharedPreferences + Built-in Asset Seeding) ---

    public synchronized void seedDefaultsIfFirstRun() {
        SharedPreferences prefs = appContext.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_IS_FIRST_RUN, true)) {
            resetShopSettingsToDefaults();
        }
    }

    public synchronized ShopSettings resetShopSettingsToDefaults() {
        ShopSettings existing = readRawShopSettings();
        ImageStorageHelper.deleteFileQuietly(existing.getLogoPath());
        ImageStorageHelper.deleteFileQuietly(existing.getQrImagePath());

        ShopSettings defaults = new ShopSettings();
        defaults.setShopName(AppDefaults.DEFAULT_SHOP_NAME);
        defaults.setPhone1(AppDefaults.DEFAULT_PHONE_1);
        defaults.setPhone2(AppDefaults.DEFAULT_PHONE_2);
        defaults.setEmail(AppDefaults.DEFAULT_EMAIL);
        defaults.setAddress(AppDefaults.DEFAULT_ADDRESS);
        defaults.setCity(AppDefaults.DEFAULT_CITY);
        defaults.setState(AppDefaults.DEFAULT_STATE);
        defaults.setUpiId(AppDefaults.DEFAULT_UPI_ID);
        defaults.setLogoPath(ImageStorageHelper.copyAssetImageToInternal(
                appContext, AppDefaults.DEFAULT_LOGO_ASSET, "shop_logo"));
        defaults.setQrImagePath(ImageStorageHelper.copyAssetImageToInternal(
                appContext, AppDefaults.DEFAULT_QR_ASSET, "upi_qr"));

        saveShopSettings(defaults);
        appContext.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_IS_FIRST_RUN, false)
                .apply();
        return defaults;
    }

    public ShopSettings getShopSettings() {
        seedDefaultsIfFirstRun();
        return readRawShopSettings();
    }

    private ShopSettings readRawShopSettings() {
        SharedPreferences prefs = appContext.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE);
        ShopSettings s = new ShopSettings();
        s.setShopName(prefs.getString("shop_name", AppDefaults.DEFAULT_SHOP_NAME));
        s.setPhone1(prefs.getString("phone_1", AppDefaults.DEFAULT_PHONE_1));
        s.setPhone2(prefs.getString("phone_2", AppDefaults.DEFAULT_PHONE_2));
        s.setEmail(prefs.getString("email", AppDefaults.DEFAULT_EMAIL));
        s.setAddress(prefs.getString("address", AppDefaults.DEFAULT_ADDRESS));
        s.setCity(prefs.getString("city", AppDefaults.DEFAULT_CITY));
        s.setState(prefs.getString("state", AppDefaults.DEFAULT_STATE));
        s.setUpiId(prefs.getString("upi_id", AppDefaults.DEFAULT_UPI_ID));
        s.setLogoPath(prefs.getString("logo_path", ""));
        s.setQrImagePath(prefs.getString("qr_image_path", ""));
        return s;
    }

    public void saveShopSettings(ShopSettings s) {
        SharedPreferences prefs = appContext.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE);
        prefs.edit()
                .putBoolean(KEY_IS_FIRST_RUN, false)
                .putString("shop_name", s.getShopName())
                .putString("phone_1", s.getPhone1())
                .putString("phone_2", s.getPhone2())
                .putString("email", s.getEmail())
                .putString("address", s.getAddress())
                .putString("city", s.getCity())
                .putString("state", s.getState())
                .putString("upi_id", s.getUpiId())
                .putString("logo_path", s.getLogoPath())
                .putString("qr_image_path", s.getQrImagePath())
                .apply();
    }

    // --- Customers ---

    public long insertOrUpdateCustomer(Customer customer) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", customer.getName());
        cv.put("phone", customer.getPhone());
        cv.put("address", customer.getAddress());
        cv.put("balance", customer.getBalance());

        if (customer.getId() > 0) {
            db.update(TABLE_CUSTOMERS, cv, "id=?", new String[]{String.valueOf(customer.getId())});
            return customer.getId();
        } else {
            cv.put("created_at", customer.getCreatedAt() > 0 ? customer.getCreatedAt() : System.currentTimeMillis());
            long newId = db.insert(TABLE_CUSTOMERS, null, cv);
            customer.setId(newId);
            return newId;
        }
    }

    public Customer getCustomerById(long id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_CUSTOMERS + " WHERE id=?", new String[]{String.valueOf(id)});
        try {
            if (c.moveToFirst()) {
                return readCustomer(c);
            }
            return null;
        } finally {
            c.close();
        }
    }

    public List<Customer> getAllCustomers(String searchQuery) {
        List<Customer> list = new ArrayList<Customer>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c;
        if (searchQuery != null && searchQuery.trim().length() > 0) {
            String like = "%" + searchQuery.trim() + "%";
            c = db.rawQuery("SELECT * FROM " + TABLE_CUSTOMERS
                    + " WHERE name LIKE ? OR phone LIKE ? OR address LIKE ? ORDER BY balance DESC, name ASC",
                    new String[]{like, like, like});
        } else {
            c = db.rawQuery("SELECT * FROM " + TABLE_CUSTOMERS + " ORDER BY balance DESC, name ASC", null);
        }
        try {
            while (c.moveToNext()) {
                list.add(readCustomer(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public void deleteCustomer(long customerId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_CUSTOMERS, "id=?", new String[]{String.valueOf(customerId)});
    }

    public void recordCustomerPayment(long customerId, double amount, String note) {
        if (customerId <= 0 || amount <= 0) {
            return;
        }
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("customer_id", customerId);
            cv.put("amount", amount);
            cv.put("note", note != null ? note : "");
            cv.put("paid_at_millis", System.currentTimeMillis());
            db.insert(TABLE_PAYMENTS, null, cv);

            db.execSQL("UPDATE " + TABLE_CUSTOMERS + " SET balance = MAX(0, balance - ?) WHERE id = ?",
                    new Object[]{amount, customerId});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<PaymentEntry> getCustomerPayments(long customerId) {
        List<PaymentEntry> list = new ArrayList<PaymentEntry>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_PAYMENTS + " WHERE customer_id=? ORDER BY paid_at_millis DESC",
                new String[]{String.valueOf(customerId)});
        try {
            while (c.moveToNext()) {
                PaymentEntry p = new PaymentEntry();
                p.setId(c.getLong(c.getColumnIndexOrThrow("id")));
                p.setCustomerId(c.getLong(c.getColumnIndexOrThrow("customer_id")));
                p.setAmount(c.getDouble(c.getColumnIndexOrThrow("amount")));
                p.setNote(c.getString(c.getColumnIndexOrThrow("note")));
                p.setPaidAtMillis(c.getLong(c.getColumnIndexOrThrow("paid_at_millis")));
                list.add(p);
            }
        } finally {
            c.close();
        }
        return list;
    }

    // --- Bills ---

    public String generateNextBillNumber() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_BILLS, null);
        long count = 0;
        try {
            if (c.moveToFirst()) {
                count = c.getLong(0);
            }
        } finally {
            c.close();
        }
        return String.format(Locale.US, "KF-%04d", count + 1);
    }

    public long saveBill(Bill bill) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            // If walk-in customer has pending balance and no customerId yet, create customer record automatically
            if (bill.getCustomerId() <= 0 && bill.getCustomerName().trim().length() > 0 && bill.getBalanceDue() > 0) {
                ContentValues custCv = new ContentValues();
                custCv.put("name", bill.getCustomerName().trim());
                custCv.put("phone", bill.getCustomerPhone());
                custCv.put("address", bill.getCustomerCity());
                custCv.put("balance", 0.0);
                custCv.put("created_at", System.currentTimeMillis());
                long newCustId = db.insert(TABLE_CUSTOMERS, null, custCv);
                bill.setCustomerId(newCustId);
            }

            ContentValues cv = new ContentValues();
            cv.put("bill_number", bill.getBillNumber());
            cv.put("customer_id", bill.getCustomerId());
            cv.put("customer_name", bill.getCustomerName());
            cv.put("customer_phone", bill.getCustomerPhone());
            cv.put("customer_city", bill.getCustomerCity());
            cv.put("bill_date_millis", bill.getBillDateMillis());
            cv.put("sub_total", bill.getSubTotal());
            cv.put("extra_charge_label", bill.getExtraChargeLabel());
            cv.put("extra_charge_amount", bill.getExtraChargeAmount());
            cv.put("grand_total", bill.getGrandTotal());
            cv.put("received_amount", bill.getReceivedAmount());
            cv.put("balance_due", bill.getBalanceDue());
            cv.put("pdf_path", bill.getPdfPath());
            cv.put("image_path", bill.getImagePath());

            long billId = db.insert(TABLE_BILLS, null, cv);
            bill.setId(billId);

            List<BillItem> items = bill.getItems();
            for (int i = 0; i < items.size(); i++) {
                BillItem item = items.get(i);
                ContentValues itemCv = new ContentValues();
                itemCv.put("bill_id", billId);
                itemCv.put("item_name", item.getItemName());
                itemCv.put("quantity", item.getQuantity());
                itemCv.put("unit", item.getUnit());
                itemCv.put("rate", item.getRate());
                itemCv.put("line_total", item.getLineTotal());
                db.insert(TABLE_BILL_ITEMS, null, itemCv);
            }

            if (bill.getCustomerId() > 0 && bill.getBalanceDue() > 0) {
                db.execSQL("UPDATE " + TABLE_CUSTOMERS + " SET balance = balance + ? WHERE id = ?",
                        new Object[]{bill.getBalanceDue(), bill.getCustomerId()});
            }

            db.setTransactionSuccessful();
            return billId;
        } finally {
            db.endTransaction();
        }
    }

    public void updateBillExportPaths(long billId, String pdfPath, String imagePath) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        if (pdfPath != null) {
            cv.put("pdf_path", pdfPath);
        }
        if (imagePath != null) {
            cv.put("image_path", imagePath);
        }
        if (cv.size() > 0) {
            db.update(TABLE_BILLS, cv, "id=?", new String[]{String.valueOf(billId)});
        }
    }

    public Bill getBillById(long billId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_BILLS + " WHERE id=?", new String[]{String.valueOf(billId)});
        Bill bill = null;
        try {
            if (c.moveToFirst()) {
                bill = readBill(c);
            }
        } finally {
            c.close();
        }
        if (bill != null) {
            bill.setItems(getBillItems(billId));
        }
        return bill;
    }

    public List<Bill> getRecentBills(int limit) {
        List<Bill> list = new ArrayList<Bill>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_BILLS + " ORDER BY bill_date_millis DESC, id DESC LIMIT ?",
                new String[]{String.valueOf(limit)});
        try {
            while (c.moveToNext()) {
                Bill bill = readBill(c);
                bill.setItems(getBillItems(bill.getId()));
                list.add(bill);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public List<Bill> getBillsForCustomer(long customerId) {
        List<Bill> list = new ArrayList<Bill>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_BILLS + " WHERE customer_id=? ORDER BY bill_date_millis DESC, id DESC",
                new String[]{String.valueOf(customerId)});
        try {
            while (c.moveToNext()) {
                Bill bill = readBill(c);
                bill.setItems(getBillItems(bill.getId()));
                list.add(bill);
            }
        } finally {
            c.close();
        }
        return list;
    }

    private List<BillItem> getBillItems(long billId) {
        List<BillItem> items = new ArrayList<BillItem>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_BILL_ITEMS + " WHERE bill_id=? ORDER BY id ASC",
                new String[]{String.valueOf(billId)});
        try {
            while (c.moveToNext()) {
                BillItem item = new BillItem();
                item.setId(c.getLong(c.getColumnIndexOrThrow("id")));
                item.setBillId(c.getLong(c.getColumnIndexOrThrow("bill_id")));
                item.setItemName(c.getString(c.getColumnIndexOrThrow("item_name")));
                item.setQuantity(c.getDouble(c.getColumnIndexOrThrow("quantity")));
                item.setUnit(c.getString(c.getColumnIndexOrThrow("unit")));
                item.setRate(c.getDouble(c.getColumnIndexOrThrow("rate")));
                item.setLineTotal(c.getDouble(c.getColumnIndexOrThrow("line_total")));
                items.add(item);
            }
        } finally {
            c.close();
        }
        return items;
    }

    // --- Dashboard Aggregates ---

    public double getTotalSales() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT IFNULL(SUM(grand_total), 0) FROM " + TABLE_BILLS, null);
        try {
            return c.moveToFirst() ? c.getDouble(0) : 0.0;
        } finally {
            c.close();
        }
    }

    public double getTotalPendingBalance() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT IFNULL(SUM(balance), 0) FROM " + TABLE_CUSTOMERS, null);
        try {
            return c.moveToFirst() ? c.getDouble(0) : 0.0;
        } finally {
            c.close();
        }
    }

    public int getTotalCustomerCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_CUSTOMERS, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    private Customer readCustomer(Cursor c) {
        Customer cust = new Customer();
        cust.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        cust.setName(c.getString(c.getColumnIndexOrThrow("name")));
        cust.setPhone(c.getString(c.getColumnIndexOrThrow("phone")));
        cust.setAddress(c.getString(c.getColumnIndexOrThrow("address")));
        cust.setBalance(c.getDouble(c.getColumnIndexOrThrow("balance")));
        cust.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        return cust;
    }

    private Bill readBill(Cursor c) {
        Bill b = new Bill();
        b.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        b.setBillNumber(c.getString(c.getColumnIndexOrThrow("bill_number")));
        b.setCustomerId(c.getLong(c.getColumnIndexOrThrow("customer_id")));
        b.setCustomerName(c.getString(c.getColumnIndexOrThrow("customer_name")));
        b.setCustomerPhone(c.getString(c.getColumnIndexOrThrow("customer_phone")));
        b.setCustomerCity(c.getString(c.getColumnIndexOrThrow("customer_city")));
        b.setBillDateMillis(c.getLong(c.getColumnIndexOrThrow("bill_date_millis")));
        b.setSubTotal(c.getDouble(c.getColumnIndexOrThrow("sub_total")));
        b.setExtraChargeLabel(c.getString(c.getColumnIndexOrThrow("extra_charge_label")));
        b.setExtraChargeAmount(c.getDouble(c.getColumnIndexOrThrow("extra_charge_amount")));
        b.setGrandTotal(c.getDouble(c.getColumnIndexOrThrow("grand_total")));
        b.setReceivedAmount(c.getDouble(c.getColumnIndexOrThrow("received_amount")));
        b.setBalanceDue(c.getDouble(c.getColumnIndexOrThrow("balance_due")));
        b.setPdfPath(c.getString(c.getColumnIndexOrThrow("pdf_path")));
        b.setImagePath(c.getString(c.getColumnIndexOrThrow("image_path")));
        return b;
    }
}
