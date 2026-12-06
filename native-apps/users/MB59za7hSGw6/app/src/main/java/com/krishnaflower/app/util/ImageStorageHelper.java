package com.krishnaflower.app.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class ImageStorageHelper {

    private static final String IMAGES_DIR = "images";

    private ImageStorageHelper() {
    }

    public static String saveGalleryImageToInternal(Context context, Uri sourceUri, String filePrefix) {
        if (context == null || sourceUri == null) {
            return "";
        }
        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = context.getContentResolver().openInputStream(sourceUri);
            if (in == null) {
                return "";
            }
            Bitmap decoded = BitmapFactory.decodeStream(in);
            if (decoded == null) {
                return "";
            }
            Bitmap scaled = scaleDownIfNeeded(decoded, 900);
            if (scaled != decoded) {
                decoded.recycle();
            }

            File dir = new File(context.getFilesDir(), IMAGES_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            File destFile = new File(dir, filePrefix + "_" + System.currentTimeMillis() + ".png");
            out = new FileOutputStream(destFile);
            scaled.compress(Bitmap.CompressFormat.PNG, 95, out);
            out.flush();
            scaled.recycle();
            return destFile.getAbsolutePath();
        } catch (Exception e) {
            return "";
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
    }

    public static String copyAssetImageToInternal(Context context, String assetFileName, String filePrefix) {
        if (context == null || assetFileName == null || assetFileName.trim().length() == 0) {
            return "";
        }
        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = context.getAssets().open(assetFileName);
            Bitmap decoded = BitmapFactory.decodeStream(in);
            if (decoded == null) {
                return "";
            }
            Bitmap scaled = scaleDownIfNeeded(decoded, 900);
            if (scaled != decoded) {
                decoded.recycle();
            }

            File dir = new File(context.getFilesDir(), IMAGES_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            File destFile = new File(dir, filePrefix + "_default_" + System.currentTimeMillis() + ".png");
            out = new FileOutputStream(destFile);
            scaled.compress(Bitmap.CompressFormat.PNG, 95, out);
            out.flush();
            scaled.recycle();
            return destFile.getAbsolutePath();
        } catch (Exception e) {
            // Safe fallback if asset is missing or unreadable
            return "";
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
    }

    public static Bitmap loadBitmapSafe(String path, int maxDimension) {
        if (path == null || path.trim().length() == 0) {
            return null;
        }
        File file = new File(path);
        if (!file.exists()) {
            return null;
        }
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, opts);

            int sampleSize = 1;
            int width = opts.outWidth;
            int height = opts.outHeight;
            while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
                sampleSize *= 2;
            }

            BitmapFactory.Options loadOpts = new BitmapFactory.Options();
            loadOpts.inSampleSize = sampleSize;
            return BitmapFactory.decodeFile(path, loadOpts);
        } catch (Exception e) {
            return null;
        }
    }

    public static void deleteFileQuietly(String path) {
        if (path != null && path.trim().length() > 0) {
            File f = new File(path);
            if (f.exists()) {
                f.delete();
            }
        }
    }

    private static Bitmap scaleDownIfNeeded(Bitmap src, int maxDim) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= maxDim && h <= maxDim) {
            return src;
        }
        float ratio = Math.min((float) maxDim / (float) w, (float) maxDim / (float) h);
        int newW = Math.max(1, Math.round(w * ratio));
        int newH = Math.max(1, Math.round(h * ratio));
        return Bitmap.createScaledBitmap(src, newW, newH, true);
    }

    private static void closeQuietly(InputStream is) {
        if (is != null) {
            try {
                is.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static void closeQuietly(FileOutputStream fos) {
        if (fos != null) {
            try {
                fos.close();
            } catch (IOException ignored) {
            }
        }
    }
}
