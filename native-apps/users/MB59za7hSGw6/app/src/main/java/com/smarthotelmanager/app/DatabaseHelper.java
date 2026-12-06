package com.smarthotelmanager.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "smarthotel.db";
    private static final int DATABASE_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Settings Table
        db.execSQL("CREATE TABLE settings (setting_key TEXT PRIMARY KEY, setting_val TEXT)");

        // Insert Default Settings
        db.execSQL("INSERT INTO settings VALUES ('hotel_name', 'Grand Palace Hotel')");
        db.execSQL("INSERT INTO settings VALUES ('hotel_address', '101 Highway Road, City Center')");
        db.execSQL("INSERT INTO settings VALUES ('hotel_phone', '+91 9876543210')");
        db.execSQL("INSERT INTO settings VALUES ('hotel_gst', '22AAAAA0000A1Z5')");
        db.execSQL("INSERT INTO settings VALUES ('currency', '₹')");

        // Rooms Table
        db.execSQL("CREATE TABLE rooms (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "room_number TEXT UNIQUE, " +
                "room_type TEXT, " +
                "price_per_day REAL, " +
                "status TEXT)"); // Available, Occupied, Maintenance

        // Customers Table
        db.execSQL("CREATE TABLE customers (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, " +
                "phone TEXT, " +
                "address TEXT, " +
                "id_proof TEXT, " +
                "created_at TEXT)");

        // Bookings Table
        db.execSQL("CREATE TABLE bookings (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "room_id INTEGER, " +
                "room_number TEXT, " +
                "customer_name TEXT, " +
                "customer_phone TEXT, " +
                "customer_id_proof TEXT, " +
                "customer_address TEXT, " +
                "checkin_date TEXT, " +
                "checkout_date TEXT, " +
                "price_per_day REAL, " +
                "days INTEGER, " +
                "total_room_charge REAL, " +
                "extra_charges REAL, " +
                "advance_payment REAL, " +
                "final_total REAL, " +
                "remaining_balance REAL, " +
                "payment_status TEXT, " +
                "payment_method TEXT, " +
                "booking_status TEXT)"); // CheckedIn, CheckedOut

        // Staff Table
        db.execSQL("CREATE TABLE staff (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, " +
                "phone TEXT, " +
                "role TEXT, " +
                "monthly_salary REAL, " +
                "salary_paid REAL, " +
                "pending_salary REAL, " +
                "last_paid_date TEXT)");

        // Insert Default Sample Rooms
        db.execSQL("INSERT INTO rooms (room_number, room_type, price_per_day, status) VALUES ('101', 'Single Deluxe', 1200.0, 'Available')");
        db.execSQL("INSERT INTO rooms (room_number, room_type, price_per_day, status) VALUES ('102', 'Double Deluxe', 1800.0, 'Available')");
        db.execSQL("INSERT INTO rooms (room_number, room_type, price_per_day, status) VALUES ('201', 'Executive Suite', 3500.0, 'Available')");
        db.execSQL("INSERT INTO rooms (room_number, room_type, price_per_day, status) VALUES ('202', 'Presidential Suite', 5000.0, 'Available')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS settings");
        db.execSQL("DROP TABLE IF EXISTS rooms");
        db.execSQL("DROP TABLE IF EXISTS customers");
        db.execSQL("DROP TABLE IF EXISTS bookings");
        db.execSQL("DROP TABLE IF EXISTS staff");
        onCreate(db);
    }

    // --- SETTINGS METHODS ---
    public String getSetting(String key, String defaultVal) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT setting_val FROM settings WHERE setting_key = ?", new String[]{key});
        String val = defaultVal;
        if (cursor != null && cursor.moveToFirst()) {
            val = cursor.getString(0);
            cursor.close();
        }
        return val;
    }

    public void setSetting(String key, String value) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("setting_key", key);
        cv.put("setting_val", value);
        db.insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // --- ROOM METHODS ---
    public boolean addRoom(String roomNum, String type, double price) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("room_number", roomNum);
        cv.put("room_type", type);
        cv.put("price_per_day", price);
        cv.put("status", "Available");
        long res = db.insert("rooms", null, cv);
        return res != -1;
    }

    public boolean updateRoom(int id, String roomNum, String type, double price, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("room_number", roomNum);
        cv.put("room_type", type);
        cv.put("price_per_day", price);
        cv.put("status", status);
        int rows = db.update("rooms", cv, "id=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public boolean deleteRoom(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete("rooms", "id=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public Cursor getAllRooms() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM rooms ORDER BY room_number ASC", null);
    }

    public Cursor getAvailableRooms() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM rooms WHERE status = 'Available' ORDER BY room_number ASC", null);
    }

    public Cursor getOccupiedRooms() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM rooms WHERE status = 'Occupied' ORDER BY room_number ASC", null);
    }

    public void updateRoomStatus(String roomNum, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", status);
        db.update("rooms", cv, "room_number=?", new String[]{roomNum});
    }

    // --- CUSTOMER METHODS ---
    public long addCustomer(String name, String phone, String address, String idProof) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("phone", phone);
        cv.put("address", address);
        cv.put("id_proof", idProof);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        cv.put("created_at", today);
        return db.insert("customers", null, cv);
    }

    public Cursor getAllCustomers() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM customers ORDER BY id DESC", null);
    }

    // --- BOOKING METHODS ---
    public long checkInCustomer(String roomNum, String name, String phone, String idProof, String address, String checkInDate, double pricePerDay, double advance) {
        SQLiteDatabase db = this.getWritableDatabase();

        // 1. Add/Ensure Customer Record
        addCustomer(name, phone, address, idProof);

        // 2. Create Booking Record
        ContentValues cv = new ContentValues();
        cv.put("room_id", 0);
        cv.put("room_number", roomNum);
        cv.put("customer_name", name);
        cv.put("customer_phone", phone);
        cv.put("customer_id_proof", idProof);
        cv.put("customer_address", address);
        cv.put("checkin_date", checkInDate);
        cv.put("checkout_date", "");
        cv.put("price_per_day", pricePerDay);
        cv.put("days", 1);
        cv.put("total_room_charge", pricePerDay);
        cv.put("extra_charges", 0.0);
        cv.put("advance_payment", advance);
        cv.put("final_total", pricePerDay);
        cv.put("remaining_balance", pricePerDay - advance);
        cv.put("payment_status", "Pending");
        cv.put("payment_method", "Cash");
        cv.put("booking_status", "CheckedIn");

        long bookingId = db.insert("bookings", null, cv);

        // 3. Mark Room Occupied
        updateRoomStatus(roomNum, "Occupied");

        return bookingId;
    }

    public boolean checkOutCustomer(int bookingId, String roomNum, String checkOutDate, int days, double extraCharges, double finalTotal, double remainingBalance, String paymentMethod) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues cv = new ContentValues();
        cv.put("checkout_date", checkOutDate);
        cv.put("days", days);
        cv.put("extra_charges", extraCharges);
        cv.put("final_total", finalTotal);
        cv.put("remaining_balance", remainingBalance);
        cv.put("payment_status", remainingBalance <= 0 ? "Paid" : "Partial");
        cv.put("payment_method", paymentMethod);
        cv.put("booking_status", "CheckedOut");

        int rows = db.update("bookings", cv, "id=?", new String[]{String.valueOf(bookingId)});

        if (rows > 0) {
            // Free up room
            updateRoomStatus(roomNum, "Available");
            return true;
        }
        return false;
    }

    public Cursor getActiveBookingForRoom(String roomNum) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM bookings WHERE room_number = ? AND booking_status = 'CheckedIn' ORDER BY id DESC LIMIT 1", new String[]{roomNum});
    }

    public Cursor getAllBookings() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM bookings ORDER BY id DESC", null);
    }

    public Cursor getCustomerBookings(String phone) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM bookings WHERE customer_phone = ? ORDER BY id DESC", new String[]{phone});
    }

    // --- STAFF METHODS ---
    public boolean addStaff(String name, String phone, String role, double salary) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("phone", phone);
        cv.put("role", role);
        cv.put("monthly_salary", salary);
        cv.put("salary_paid", 0.0);
        cv.put("pending_salary", salary);
        cv.put("last_paid_date", "Never");
        long res = db.insert("staff", null, cv);
        return res != -1;
    }

    public boolean recordSalaryPayment(int staffId, double amountPaid) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor c = db.rawQuery("SELECT salary_paid, monthly_salary FROM staff WHERE id=?", new String[]{String.valueOf(staffId)});
        if (c != null && c.moveToFirst()) {
            double currentPaid = c.getDouble(0);
            double monthly = c.getDouble(1);
            c.close();

            double newPaid = currentPaid + amountPaid;
            double pending = monthly - newPaid;
            if (pending < 0) pending = 0;

            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

            ContentValues cv = new ContentValues();
            cv.put("salary_paid", newPaid);
            cv.put("pending_salary", pending);
            cv.put("last_paid_date", today);

            int rows = db.update("staff", cv, "id=?", new String[]{String.valueOf(staffId)});
            return rows > 0;
        }
        return false;
    }

    public Cursor getAllStaff() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM staff ORDER BY id DESC", null);
    }

    // --- DASHBOARD METRICS ---
    public int getCount(String table, String where) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT COUNT(*) FROM " + table;
        if (where != null && !where.isEmpty()) {
            query += " WHERE " + where;
        }
        Cursor c = db.rawQuery(query, null);
        int count = 0;
        if (c != null && c.moveToFirst()) {
            count = c.getInt(0);
            c.close();
        }
        return count;
    }

    public double getTodayRevenue() {
        SQLiteDatabase db = this.getReadableDatabase();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        Cursor c = db.rawQuery("SELECT SUM(final_total - remaining_balance) FROM bookings WHERE checkin_date LIKE ? OR checkout_date LIKE ?", new String[]{"%" + today + "%", "%" + today + "%"});
        double rev = 0;
        if (c != null && c.moveToFirst()) {
            rev = c.getDouble(0);
            c.close();
        }
        return rev;
    }

    public double getMonthlyRevenue() {
        SQLiteDatabase db = this.getReadableDatabase();
        String month = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(new Date());
        Cursor c = db.rawQuery("SELECT SUM(final_total - remaining_balance) FROM bookings WHERE checkin_date LIKE ? OR checkout_date LIKE ?", new String[]{"%" + month + "%", "%" + month + "%"});
        double rev = 0;
        if (c != null && c.moveToFirst()) {
            rev = c.getDouble(0);
            c.close();
        }
        return rev;
    }

    public int getTodayCheckInsCount() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        return getCount("bookings", "checkin_date LIKE '%" + today + "%'");
    }

    public int getTodayCheckOutsCount() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        return getCount("bookings", "checkout_date LIKE '%" + today + "%'");
    }

    // --- BACKUP AND RESTORE ---
    public String exportJSON() {
        try {
            JSONObject root = new JSONObject();
            SQLiteDatabase db = this.getReadableDatabase();

            // Settings
            JSONArray settingsArr = new JSONArray();
            Cursor c1 = db.rawQuery("SELECT * FROM settings", null);
            while (c1.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("key", c1.getString(0));
                o.put("val", c1.getString(1));
                settingsArr.put(o);
            }
            c1.close();
            root.put("settings", settingsArr);

            // Rooms
            JSONArray roomsArr = new JSONArray();
            Cursor c2 = db.rawQuery("SELECT * FROM rooms", null);
            while (c2.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("room_number", c2.getString(1));
                o.put("room_type", c2.getString(2));
                o.put("price_per_day", c2.getDouble(3));
                o.put("status", c2.getString(4));
                roomsArr.put(o);
            }
            c2.close();
            root.put("rooms", roomsArr);

            // Bookings
            JSONArray bookingsArr = new JSONArray();
            Cursor c3 = db.rawQuery("SELECT * FROM bookings", null);
            while (c3.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("room_number", c3.getString(2));
                o.put("customer_name", c3.getString(3));
                o.put("customer_phone", c3.getString(4));
                o.put("customer_id_proof", c3.getString(5));
                o.put("customer_address", c3.getString(6));
                o.put("checkin_date", c3.getString(7));
                o.put("checkout_date", c3.getString(8));
                o.put("price_per_day", c3.getDouble(9));
                o.put("days", c3.getInt(10));
                o.put("total_room_charge", c3.getDouble(11));
                o.put("extra_charges", c3.getDouble(12));
                o.put("advance_payment", c3.getDouble(13));
                o.put("final_total", c3.getDouble(14));
                o.put("remaining_balance", c3.getDouble(15));
                o.put("payment_status", c3.getString(16));
                o.put("payment_method", c3.getString(17));
                o.put("booking_status", c3.getString(18));
                bookingsArr.put(o);
            }
            c3.close();
            root.put("bookings", bookingsArr);

            return root.toString(2);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public boolean restoreJSON(String jsonStr) {
        try {
            JSONObject root = new JSONObject(jsonStr);
            SQLiteDatabase db = this.getWritableDatabase();

            if (root.has("settings")) {
                JSONArray arr = root.getJSONArray("settings");
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    setSetting(o.getString("key"), o.getString("val"));
                }
            }

            if (root.has("rooms")) {
                db.execSQL("DELETE FROM rooms");
                JSONArray arr = root.getJSONArray("rooms");
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    ContentValues cv = new ContentValues();
                    cv.put("room_number", o.getString("room_number"));
                    cv.put("room_type", o.getString("room_type"));
                    cv.put("price_per_day", o.getDouble("price_per_day"));
                    cv.put("status", o.getString("status"));
                    db.insert("rooms", null, cv);
                }
            }

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}