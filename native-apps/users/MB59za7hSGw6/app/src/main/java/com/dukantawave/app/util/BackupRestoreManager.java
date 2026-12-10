package com.dukantawave.app.util;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.dukantawave.app.db.DatabaseHelper;
import com.dukantawave.app.db.ShopRepository;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class BackupRestoreManager {

    private static final String[] TABLES = new String[]{
            DatabaseHelper.TBL_APP_SETTINGS,
            DatabaseHelper.TBL_MODULE_SETTINGS,
            DatabaseHelper.TBL_CUSTOM_FIELDS,
            DatabaseHelper.TBL_CUSTOM_FIELD_VALUES,
            DatabaseHelper.TBL_CUSTOMERS,
            DatabaseHelper.TBL_PRODUCTS,
            DatabaseHelper.TBL_TRANSACTIONS,
            DatabaseHelper.TBL_STOCK_MOVEMENTS,
            DatabaseHelper.TBL_EXPENSES,
            DatabaseHelper.TBL_BILLS,
            DatabaseHelper.TBL_BILL_ITEMS,
            DatabaseHelper.TBL_BILL_PAYMENTS,
            DatabaseHelper.TBL_SUPPLIERS,
            DatabaseHelper.TBL_PURCHASES,
            DatabaseHelper.TBL_PURCHASE_ITEMS,
            DatabaseHelper.TBL_SUPPLIER_PAYMENTS,
            DatabaseHelper.TBL_STAFF,
            DatabaseHelper.TBL_STAFF_PAYMENTS
    };

    public static class BackupSummary {
        public boolean valid;
        public String errorMessage;
        public String createdAt;
        public int customerCount;
        public int productCount;
        public int transactionCount;
        public int customFieldCount;
        public int billCount;
        public int supplierCount;
        public int staffCount;
        public int staffPaymentCount;
        public Map<String, JSONArray> tableData = new HashMap<String, JSONArray>();
    }

    public static void createZipBackup(Context context, OutputStream outputStream) throws Exception {
        DatabaseHelper helper = DatabaseHelper.getInstance(context);
        SQLiteDatabase db = helper.getReadableDatabase();
        ZipOutputStream zos = new ZipOutputStream(outputStream);
        Charset utf8 = Charset.forName("UTF-8");

        try {
            JSONObject manifest = new JSONObject();
            manifest.put("app_id", "com.dukantawave.app");
            manifest.put("db_version", DatabaseHelper.DATABASE_VERSION);
            manifest.put("created_at", System.currentTimeMillis());

            JSONObject counts = new JSONObject();
            for (int i = 0; i < TABLES.length; i++) {
                String table = TABLES[i];
                JSONArray rows = exportTableToJson(db, table);
                counts.put(table, rows.length());

                ZipEntry entry = new ZipEntry(table + ".json");
                zos.putNextEntry(entry);
                zos.write(rows.toString().getBytes(utf8));
                zos.closeEntry();
            }
            manifest.put("counts", counts);

            ZipEntry manifestEntry = new ZipEntry("manifest.json");
            zos.putNextEntry(manifestEntry);
            zos.write(manifest.toString().getBytes(utf8));
            zos.closeEntry();
            zos.flush();
        } finally {
            zos.close();
        }
    }

    private static JSONArray exportTableToJson(SQLiteDatabase db, String table) throws Exception {
        JSONArray array = new JSONArray();
        Cursor c = db.rawQuery("SELECT * FROM " + table, null);
        try {
            String[] cols = c.getColumnNames();
            while (c.moveToNext()) {
                JSONObject obj = new JSONObject();
                for (int i = 0; i < cols.length; i++) {
                    int type = c.getType(i);
                    if (type == Cursor.FIELD_TYPE_NULL) {
                        obj.put(cols[i], JSONObject.NULL);
                    } else if (type == Cursor.FIELD_TYPE_INTEGER) {
                        obj.put(cols[i], c.getLong(i));
                    } else if (type == Cursor.FIELD_TYPE_FLOAT) {
                        obj.put(cols[i], c.getDouble(i));
                    } else {
                        obj.put(cols[i], c.getString(i));
                    }
                }
                array.put(obj);
            }
        } finally {
            c.close();
        }
        return array;
    }

    public static BackupSummary validateZipBackup(InputStream inputStream) {
        BackupSummary summary = new BackupSummary();
        ZipInputStream zis = new ZipInputStream(inputStream);
        Charset utf8 = Charset.forName("UTF-8");
        boolean hasManifest = false;

        try {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String name = entry.getName();
                String content = readStream(zis, utf8);
                if ("manifest.json".equals(name)) {
                    JSONObject manifest = new JSONObject(content);
                    if (!"com.dukantawave.app".equals(manifest.optString("app_id"))) {
                        summary.valid = false;
                        summary.errorMessage = "Invalid backup app signature";
                        return summary;
                    }
                    hasManifest = true;
                    summary.createdAt = String.valueOf(manifest.optLong("created_at"));
                } else if (name.endsWith(".json")) {
                    String table = name.substring(0, name.length() - 5);
                    JSONArray arr = new JSONArray(content);
                    summary.tableData.put(table, arr);
                }
                zis.closeEntry();
            }
        } catch (Exception e) {
            summary.valid = false;
            summary.errorMessage = e.getMessage();
            return summary;
        } finally {
            try {
                zis.close();
            } catch (IOException ignored) {
            }
        }

        if (!hasManifest) {
            summary.valid = false;
            summary.errorMessage = "Missing manifest.json in backup ZIP";
            return summary;
        }
        if (!summary.tableData.containsKey(DatabaseHelper.TBL_CUSTOM_FIELDS)
                || !summary.tableData.containsKey(DatabaseHelper.TBL_CUSTOMERS)
                || !summary.tableData.containsKey(DatabaseHelper.TBL_PRODUCTS)) {
            summary.valid = false;
            summary.errorMessage = "Incomplete backup data tables";
            return summary;
        }

        summary.customerCount = summary.tableData.get(DatabaseHelper.TBL_CUSTOMERS).length();
        summary.productCount = summary.tableData.get(DatabaseHelper.TBL_PRODUCTS).length();
        summary.transactionCount = summary.tableData.containsKey(DatabaseHelper.TBL_TRANSACTIONS)
                ? summary.tableData.get(DatabaseHelper.TBL_TRANSACTIONS).length() : 0;
        summary.customFieldCount = summary.tableData.get(DatabaseHelper.TBL_CUSTOM_FIELDS).length();
        summary.billCount = summary.tableData.containsKey(DatabaseHelper.TBL_BILLS)
                ? summary.tableData.get(DatabaseHelper.TBL_BILLS).length() : 0;
        summary.supplierCount = summary.tableData.containsKey(DatabaseHelper.TBL_SUPPLIERS)
                ? summary.tableData.get(DatabaseHelper.TBL_SUPPLIERS).length() : 0;
        summary.staffCount = summary.tableData.containsKey(DatabaseHelper.TBL_STAFF)
                ? summary.tableData.get(DatabaseHelper.TBL_STAFF).length() : 0;
        summary.staffPaymentCount = summary.tableData.containsKey(DatabaseHelper.TBL_STAFF_PAYMENTS)
                ? summary.tableData.get(DatabaseHelper.TBL_STAFF_PAYMENTS).length() : 0;
        summary.valid = true;
        return summary;
    }

    public static void restoreFromSummary(Context context, BackupSummary summary) throws Exception {
        if (summary == null || !summary.valid) {
            throw new IllegalArgumentException("Invalid backup summary");
        }
        DatabaseHelper helper = DatabaseHelper.getInstance(context);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            // Clear existing tables in reverse dependency order
            for (int i = TABLES.length - 1; i >= 0; i--) {
                db.delete(TABLES[i], null, null);
            }

            // Restore all tables
            for (int i = 0; i < TABLES.length; i++) {
                String table = TABLES[i];
                JSONArray arr = summary.tableData.get(table);
                if (arr == null) continue;
                for (int r = 0; r < arr.length(); r++) {
                    JSONObject obj = arr.getJSONObject(r);
                    ContentValues cv = new ContentValues();
                    Iterator<String> keys = obj.keys();
                    while (keys.hasNext()) {
                        String k = keys.next();
                        if (obj.isNull(k)) {
                            cv.putNull(k);
                        } else {
                            Object val = obj.get(k);
                            if (val instanceof Integer) {
                                cv.put(k, (Integer) val);
                            } else if (val instanceof Long) {
                                cv.put(k, (Long) val);
                            } else if (val instanceof Double) {
                                cv.put(k, (Double) val);
                            } else if (val instanceof Boolean) {
                                cv.put(k, ((Boolean) val) ? 1 : 0);
                            } else {
                                cv.put(k, String.valueOf(val));
                            }
                        }
                    }
                    db.insertOrThrow(table, null, cv);
                }
            }
            helper.ensureDefaultsAfterRestore(db);
            ShopRepository.markCustomersNeedDedup();
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private static String readStream(InputStream is, Charset charset) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int len;
        while ((len = is.read(buffer)) != -1) {
            baos.write(buffer, 0, len);
        }
        return new String(baos.toByteArray(), charset);
    }
}
