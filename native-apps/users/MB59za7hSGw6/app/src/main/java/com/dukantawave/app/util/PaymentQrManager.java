package com.dukantawave.app.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import com.dukantawave.app.model.AuthSession;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class PaymentQrManager {

    private static final String PREFS_QR = "smart_shop_qr_prefs";
    public static final String KEY_ADMIN_PAYMENT_QR_PATH = "admin_payment_qr_path";
    public static final String QR_FILE_NAME = "payment_qr.png";
    private static final String QR_TEMP_FILE_NAME = "payment_qr.tmp";

    public static String getSavedQrPath(Context context) {
        if (context == null) return "";
        SharedPreferences prefs = context.getSharedPreferences(PREFS_QR, Context.MODE_PRIVATE);
        String path = prefs.getString(KEY_ADMIN_PAYMENT_QR_PATH, "");
        return path != null ? path.trim() : "";
    }

    public static File getQrTargetFile(Context context) {
        return new File(context.getFilesDir(), QR_FILE_NAME);
    }

    public static File getValidSavedQrFile(Context context) {
        if (context == null) return null;
        String path = getSavedQrPath(context);
        if (path.length() == 0) {
            return null;
        }
        try {
            File file = new File(path);
            if (!file.exists() || !file.isFile() || !file.canRead() || file.length() <= 0) {
                return null;
            }
            String filesRoot = context.getFilesDir().getCanonicalPath();
            String canonical = file.getCanonicalPath();
            if (!canonical.startsWith(filesRoot + File.separator) && !canonical.equals(filesRoot)) {
                return null;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(canonical, opts);
            if (opts.outWidth <= 0 || opts.outHeight <= 0) {
                return null;
            }
            return file;
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean hasSavedQr(Context context) {
        return getValidSavedQrFile(context) != null;
    }

    public static Bitmap loadSavedQrBitmap(Context context) {
        File file = getValidSavedQrFile(context);
        if (file == null) {
            return null;
        }
        try {
            return BitmapFactory.decodeFile(file.getAbsolutePath());
        } catch (OutOfMemoryError oom) {
            try {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inSampleSize = 2;
                return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
            } catch (Throwable ignored) {
                return null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static Bitmap decodeSelectedQrFromUri(Context context, Uri uri) throws IOException {
        return BrandingManager.decodeSampledBitmapFromUri(context, uri, 1200);
    }

    public static String saveQrBitmapOffline(Context context, Bitmap bitmap) throws IOException {
        enforceAdminAccess(context);
        if (bitmap == null || bitmap.isRecycled()) {
            throw new IllegalArgumentException("Invalid QR image");
        }
        File dir = context.getFilesDir();
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        File tmpFile = new File(dir, QR_TEMP_FILE_NAME);
        File targetFile = getQrTargetFile(context);
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(tmpFile, false);
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                throw new IOException("Failed to encode QR image");
            }
            fos.flush();
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {
                }
            }
        }

        if (!tmpFile.exists() || tmpFile.length() <= 0) {
            throw new IOException("Empty QR file written");
        }
        if (targetFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            targetFile.delete();
        }
        if (!tmpFile.renameTo(targetFile)) {
            throw new IOException("Unable to finalize QR file");
        }

        String savedPath = targetFile.getAbsolutePath();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_QR, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_ADMIN_PAYMENT_QR_PATH, savedPath).apply();
        return savedPath;
    }

    public static void removeSavedQr(Context context) {
        enforceAdminAccess(context);
        String oldPath = getSavedQrPath(context);
        if (oldPath.length() > 0) {
            try {
                File oldFile = new File(oldPath);
                String filesRoot = context.getFilesDir().getCanonicalPath();
                if (oldFile.exists() && oldFile.getCanonicalPath().startsWith(filesRoot + File.separator)) {
                    //noinspection ResultOfMethodCallIgnored
                    oldFile.delete();
                }
            } catch (Exception ignored) {
            }
        }
        File targetFile = getQrTargetFile(context);
        if (targetFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            targetFile.delete();
        }
        File tmpFile = new File(context.getFilesDir(), QR_TEMP_FILE_NAME);
        if (tmpFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            tmpFile.delete();
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_QR, Context.MODE_PRIVATE);
        prefs.edit().remove(KEY_ADMIN_PAYMENT_QR_PATH).apply();
    }

    private static void enforceAdminAccess(Context context) {
        AuthSession session = AuthSessionManager.getSession(context);
        if (session == null || !session.isLoggedIn() || !session.isAdmin()) {
            throw new SecurityException("Only Admin can manage Payment QR");
        }
    }
}
