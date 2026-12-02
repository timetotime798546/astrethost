package com.smartshop.stockmanager.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;

import com.smartshop.stockmanager.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class BrandingManager {

    private static final String PREFS_BRANDING = "smart_shop_branding_prefs";
    private static final String KEY_APP_NAME = "custom_app_name";
    private static final String KEY_ACTIVE_ALIAS = "active_launcher_alias";
    private static final String DIR_BRANDING = "branding";
    private static final String FILE_LOGO_SQUARE = "shop_logo.png";
    private static final String FILE_LOGO_ADAPTIVE = "shop_logo_adaptive.png";
    private static final String FILE_LOGO_LEGACY = "shop_logo_legacy.png";

    public static String getAppName(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_BRANDING, Context.MODE_PRIVATE);
        String custom = prefs.getString(KEY_APP_NAME, "");
        if (custom != null && custom.trim().length() > 0) {
            return custom.trim();
        }
        return context.getString(R.string.app_name);
    }

    public static boolean hasCustomAppName(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_BRANDING, Context.MODE_PRIVATE);
        String custom = prefs.getString(KEY_APP_NAME, "");
        return custom != null && custom.trim().length() > 0;
    }

    public static void saveAppName(Context context, String appName) {
        if (appName == null || appName.trim().length() == 0) {
            throw new IllegalArgumentException("App name cannot be empty");
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_BRANDING, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_APP_NAME, appName.trim()).apply();
    }

    public static String getSavedAlias(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_BRANDING, Context.MODE_PRIVATE);
        return prefs.getString(KEY_ACTIVE_ALIAS, LauncherAliasHelper.ALIAS_DEFAULT);
    }

    public static void setSavedAlias(Context context, String aliasName) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_BRANDING, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_ACTIVE_ALIAS, aliasName).apply();
    }

    public static File getBrandingDir(Context context) {
        File dir = new File(context.getFilesDir(), DIR_BRANDING);
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    public static File getLogoFile(Context context) {
        return new File(getBrandingDir(context), FILE_LOGO_SQUARE);
    }

    public static boolean hasCustomLogo(Context context) {
        File f = getLogoFile(context);
        return f.exists() && f.length() > 0;
    }

    public static Bitmap loadLogoBitmap(Context context) {
        File f = getLogoFile(context);
        if (!f.exists() || f.length() == 0) {
            return null;
        }
        try {
            return BitmapFactory.decodeFile(f.getAbsolutePath());
        } catch (OutOfMemoryError e) {
            return null;
        }
    }

    public static void saveLogoBitmap(Context context, Bitmap squareBitmap) throws IOException {
        if (squareBitmap == null) {
            throw new IllegalArgumentException("Logo bitmap cannot be null");
        }
        Bitmap scaled512 = Bitmap.createScaledBitmap(squareBitmap, 512, 512, true);
        Bitmap scaledAdaptive = Bitmap.createScaledBitmap(squareBitmap, 192, 192, true);
        Bitmap scaledLegacy = Bitmap.createScaledBitmap(squareBitmap, 72, 72, true);

        writePng(new File(getBrandingDir(context), FILE_LOGO_SQUARE), scaled512);
        writePng(new File(getBrandingDir(context), FILE_LOGO_ADAPTIVE), scaledAdaptive);
        writePng(new File(getBrandingDir(context), FILE_LOGO_LEGACY), scaledLegacy);
    }

    private static void writePng(File outFile, Bitmap bmp) throws IOException {
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(outFile);
            if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                throw new IOException("Failed to encode PNG");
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
    }

    public static Bitmap decodeSampledBitmapFromUri(Context context, Uri uri, int maxDim) throws IOException {
        if (uri == null) {
            throw new IllegalArgumentException("Image URI is null");
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;

        InputStream isBounds = null;
        try {
            isBounds = context.getContentResolver().openInputStream(uri);
            if (isBounds == null) {
                throw new IOException("Unable to open image stream");
            }
            BitmapFactory.decodeStream(isBounds, null, bounds);
        } finally {
            if (isBounds != null) {
                try {
                    isBounds.close();
                } catch (IOException ignored) {
                }
            }
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Selected file is not a valid image");
        }

        int sample = 1;
        int longest = Math.max(bounds.outWidth, bounds.outHeight);
        while (longest / sample > maxDim * 2) {
            sample *= 2;
        }

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;

        Bitmap decoded;
        InputStream isDecode = null;
        try {
            isDecode = context.getContentResolver().openInputStream(uri);
            if (isDecode == null) {
                throw new IOException("Unable to decode image stream");
            }
            decoded = BitmapFactory.decodeStream(isDecode, null, opts);
        } finally {
            if (isDecode != null) {
                try {
                    isDecode.close();
                } catch (IOException ignored) {
                }
            }
        }

        if (decoded == null) {
            throw new IOException("Unable to decode selected image");
        }

        return applyExifOrientation(context, uri, decoded);
    }

    private static Bitmap applyExifOrientation(Context context, Uri uri, Bitmap bitmap) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return bitmap;
        }
        InputStream is = null;
        try {
            is = context.getContentResolver().openInputStream(uri);
            if (is == null) return bitmap;
            ExifInterface exif = new ExifInterface(is);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            int degrees = 0;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) degrees = 90;
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_180) degrees = 180;
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_270) degrees = 270;

            if (degrees == 0) return bitmap;

            Matrix matrix = new Matrix();
            matrix.postRotate(degrees);
            Bitmap rotated = Bitmap.createBitmap(
                    bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            if (rotated != bitmap) {
                bitmap.recycle();
            }
            return rotated;
        } catch (Exception ignored) {
            return bitmap;
        } finally {
            if (is != null) {
                try {
                    is.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    public static void clearLogo(Context context) {
        File dir = getBrandingDir(context);
        File[] files = dir.listFiles();
        if (files != null) {
            for (int i = 0; i < files.length; i++) {
                //noinspection ResultOfMethodCallIgnored
                files[i].delete();
            }
        }
    }

    public static void resetBranding(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_BRANDING, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
        clearLogo(context);
        LauncherAliasHelper.applyLauncherAlias(context, LauncherAliasHelper.ALIAS_DEFAULT);
    }
}
