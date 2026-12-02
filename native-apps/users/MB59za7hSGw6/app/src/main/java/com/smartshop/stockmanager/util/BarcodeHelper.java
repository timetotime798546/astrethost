package com.smartshop.stockmanager.util;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

public class BarcodeHelper {

    public static Bitmap generateBarcodeBitmap(String content, int width, int height) {
        if (content == null || content.trim().length() == 0) {
            return null;
        }
        try {
            MultiFormatWriter writer = new MultiFormatWriter();
            BitMatrix matrix = writer.encode(content.trim(), BarcodeFormat.CODE_128, width, height);
            return bitMatrixToBitmap(matrix);
        } catch (Exception e) {
            // Fallback to QR if characters aren't supported in CODE_128
            return generateQrBitmap(content, Math.min(width, height));
        }
    }

    public static Bitmap generateQrBitmap(String content, int size) {
        if (content == null || content.trim().length() == 0) {
            return null;
        }
        try {
            MultiFormatWriter writer = new MultiFormatWriter();
            BitMatrix matrix = writer.encode(content.trim(), BarcodeFormat.QR_CODE, size, size);
            return bitMatrixToBitmap(matrix);
        } catch (Exception e) {
            return null;
        }
    }

    private static Bitmap bitMatrixToBitmap(BitMatrix matrix) {
        int w = matrix.getWidth();
        int h = matrix.getHeight();
        int[] pixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            int offset = y * w;
            for (int x = 0; x < w; x++) {
                pixels[offset + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
            }
        }
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h);
        return bitmap;
    }
}
