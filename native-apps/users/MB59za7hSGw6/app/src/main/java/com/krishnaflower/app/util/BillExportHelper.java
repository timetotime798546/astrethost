package com.krishnaflower.app.util;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import com.krishnaflower.app.model.Bill;
import com.krishnaflower.app.model.BillItem;
import com.krishnaflower.app.model.ShopSettings;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class BillExportHelper {

    private static final String BILLS_DIR = "bills";
    private static final int CANVAS_WIDTH = 1080;

    public static class ExportResult {
        public final File pdfFile;
        public final File imageFile;
        public final String publicSavedMessage;

        public ExportResult(File pdfFile, File imageFile, String publicSavedMessage) {
            this.pdfFile = pdfFile;
            this.imageFile = imageFile;
            this.publicSavedMessage = publicSavedMessage;
        }
    }

    private BillExportHelper() {
    }

    public static ExportResult generateBillFiles(Context context, Bill bill, ShopSettings shop, boolean isHindi) {
        File dir = new File(context.getFilesDir(), BILLS_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        String safeNum = bill.getBillNumber().replaceAll("[^a-zA-Z0-9_-]", "_");
        File imageFile = new File(dir, safeNum + "_bill.png");
        File pdfFile = new File(dir, safeNum + "_bill.pdf");

        Bitmap bitmap = renderBillBitmap(bill, shop, isHindi);
        saveBitmapToFile(bitmap, imageFile);
        saveBitmapAsPdf(bitmap, pdfFile);
        bitmap.recycle();

        String publicNote = copyToPublicStorageIfPossible(context, pdfFile, imageFile, safeNum, isHindi);
        return new ExportResult(pdfFile, imageFile, publicNote);
    }

    public static Bitmap renderBillBitmap(Bill bill, ShopSettings shop, boolean isHindi) {
        List<BillItem> items = bill.getItems();
        int itemCount = Math.max(1, items.size());

        int headerHeight = 250;
        int customerBoxHeight = 140;
        int tableHeaderHeight = 64;
        int rowHeight = 62;
        int summaryRowsHeight = 290;
        int paymentFooterHeight = 320;
        int paddingBottom = 60;

        int totalHeight = headerHeight + customerBoxHeight + tableHeaderHeight
                + (itemCount * rowHeight) + summaryRowsHeight + paymentFooterHeight + paddingBottom;
        if (totalHeight < 1420) {
            totalHeight = 1420;
        }

        Bitmap bmp = Bitmap.createBitmap(CANVAS_WIDTH, totalHeight, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Color.WHITE);

        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setColor(Color.parseColor("#1B5E20"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(4f);
        canvas.drawRect(24, 24, CANVAS_WIDTH - 24, totalHeight - 24, borderPaint);

        Paint headerBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerBg.setColor(Color.parseColor("#1B5E20"));
        canvas.drawRect(24, 24, CANVAS_WIDTH - 24, 240, headerBg);

        // Optional Shop Logo
        int textLeft = 56;
        Bitmap logoBmp = ImageStorageHelper.loadBitmapSafe(shop.getLogoPath(), 160);
        if (logoBmp != null) {
            Rect src = new Rect(0, 0, logoBmp.getWidth(), logoBmp.getHeight());
            RectF dst = new RectF(52, 52, 182, 182);
            Paint whiteBox = new Paint(Paint.ANTI_ALIAS_FLAG);
            whiteBox.setColor(Color.WHITE);
            canvas.drawRoundRect(new RectF(48, 48, 186, 186), 14f, 14f, whiteBox);
            canvas.drawBitmap(logoBmp, src, dst, null);
            logoBmp.recycle();
            textLeft = 212;
        }

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(40f);
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        String shopTitle = shop.getShopName().trim().length() > 0 ? shop.getShopName().trim() : "Krishna Flower";
        canvas.drawText(shopTitle, textLeft, 84, titlePaint);

        Paint subHeaderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subHeaderPaint.setColor(Color.parseColor("#E8F5E9"));
        subHeaderPaint.setTextSize(21f);

        StringBuilder addrLine = new StringBuilder();
        String addr = shop.getAddress().trim();
        String city = shop.getCity().trim();
        String state = shop.getState().trim();
        if (addr.length() > 0) {
            addrLine.append(addr);
        }
        if (city.length() > 0 && !addr.contains(city)) {
            if (addrLine.length() > 0) addrLine.append(", ");
            addrLine.append(city);
        }
        if (state.length() > 0) {
            if (addrLine.length() > 0) addrLine.append(" · ");
            addrLine.append((isHindi ? "राज्य: " : "State: ") + state);
        }
        int lineY = 120;
        if (addrLine.length() > 0) {
            canvas.drawText(truncateText(addrLine.toString(), 52), textLeft, lineY, subHeaderPaint);
            lineY += 32;
        }

        StringBuilder phoneLine = new StringBuilder();
        if (shop.getPhone1().trim().length() > 0) {
            phoneLine.append((isHindi ? "फ़ोन नं.: " : "Phone: ") + shop.getPhone1().trim());
        }
        if (shop.getPhone2().trim().length() > 0) {
            if (phoneLine.length() > 0) phoneLine.append(", ");
            phoneLine.append(shop.getPhone2().trim());
        }
        if (phoneLine.length() > 0) {
            canvas.drawText(phoneLine.toString(), textLeft, lineY, subHeaderPaint);
            lineY += 32;
        }

        if (shop.getEmail().trim().length() > 0) {
            canvas.drawText(truncateText(shop.getEmail().trim(), 48), textLeft, lineY, subHeaderPaint);
            lineY += 32;
        }

        Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        badgePaint.setColor(Color.parseColor("#FBC02D"));
        badgePaint.setTextSize(21f);
        badgePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        String billTag = isHindi ? "नकद / उधार बिल रसीद" : "CASH / CREDIT BILL MEMO";
        canvas.drawText(billTag, textLeft, Math.min(224, lineY + 4), badgePaint);

        // Right side Bill No & Date
        Paint rightMeta = new Paint(Paint.ANTI_ALIAS_FLAG);
        rightMeta.setColor(Color.WHITE);
        rightMeta.setTextSize(24f);
        rightMeta.setTextAlign(Paint.Align.RIGHT);
        rightMeta.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText((isHindi ? "बिल नं: " : "Bill No: ") + bill.getBillNumber(), CANVAS_WIDTH - 52, 84, rightMeta);

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.ENGLISH);
        String dateText = sdf.format(new Date(bill.getBillDateMillis()));
        rightMeta.setTextSize(20f);
        rightMeta.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        canvas.drawText((isHindi ? "दिनांक: " : "Date: ") + dateText, CANVAS_WIDTH - 52, 122, rightMeta);

        // Customer Section
        int y = 258;
        Paint boxFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        boxFill.setColor(Color.parseColor("#F6F8F7"));
        canvas.drawRoundRect(new RectF(44, y, CANVAS_WIDTH - 44, y + 120), 12f, 12f, boxFill);

        Paint lineStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        lineStroke.setColor(Color.parseColor("#D2DCD5"));
        lineStroke.setStyle(Paint.Style.STROKE);
        lineStroke.setStrokeWidth(2f);
        canvas.drawRoundRect(new RectF(44, y, CANVAS_WIDTH - 44, y + 120), 12f, 12f, lineStroke);

        Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(Color.parseColor("#546458"));
        labelPaint.setTextSize(20f);
        canvas.drawText(isHindi ? "ग्राहक विवरण (Billed To):" : "Billed To:", 66, y + 36, labelPaint);

        Paint valueBold = new Paint(Paint.ANTI_ALIAS_FLAG);
        valueBold.setColor(Color.parseColor("#142016"));
        valueBold.setTextSize(28f);
        valueBold.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        String custDisplay = bill.getCustomerName().trim().length() > 0
                ? bill.getCustomerName().trim()
                : (isHindi ? "नकद ग्राहक" : "Walk-in Customer");
        canvas.drawText(custDisplay, 66, y + 76, valueBold);

        Paint valueNormal = new Paint(Paint.ANTI_ALIAS_FLAG);
        valueNormal.setColor(Color.parseColor("#354539"));
        valueNormal.setTextSize(21f);
        StringBuilder custMeta = new StringBuilder();
        if (bill.getCustomerPhone().trim().length() > 0) {
            custMeta.append(bill.getCustomerPhone().trim());
        }
        if (bill.getCustomerCity().trim().length() > 0) {
            if (custMeta.length() > 0) custMeta.append("  ·  ");
            custMeta.append(bill.getCustomerCity().trim());
        }
        if (custMeta.length() > 0) {
            canvas.drawText(custMeta.toString(), 66, y + 106, valueNormal);
        }

        // Items Table Header
        y += 142;
        Paint tblHeaderBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        tblHeaderBg.setColor(Color.parseColor("#E8F5E9"));
        canvas.drawRect(44, y, CANVAS_WIDTH - 44, y + tableHeaderHeight, tblHeaderBg);
        canvas.drawRect(44, y, CANVAS_WIDTH - 44, y + tableHeaderHeight, lineStroke);

        Paint tblHeaderText = new Paint(Paint.ANTI_ALIAS_FLAG);
        tblHeaderText.setColor(Color.parseColor("#1B5E20"));
        tblHeaderText.setTextSize(22f);
        tblHeaderText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        canvas.drawText(isHindi ? "क्र." : "Sr.", 62, y + 40, tblHeaderText);
        canvas.drawText(isHindi ? "फूल / विवरण" : "Item Description", 130, y + 40, tblHeaderText);
        tblHeaderText.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(isHindi ? "मात्रा" : "Qty / Wt", 680, y + 40, tblHeaderText);
        canvas.drawText(isHindi ? "दर (₹)" : "Rate (₹)", 840, y + 40, tblHeaderText);
        canvas.drawText(isHindi ? "राशि (₹)" : "Total (₹)", CANVAS_WIDTH - 64, y + 40, tblHeaderText);

        y += tableHeaderHeight;

        Paint rowText = new Paint(Paint.ANTI_ALIAS_FLAG);
        rowText.setColor(Color.parseColor("#142016"));
        rowText.setTextSize(22f);

        Paint rowTextRight = new Paint(Paint.ANTI_ALIAS_FLAG);
        rowTextRight.setColor(Color.parseColor("#142016"));
        rowTextRight.setTextSize(22f);
        rowTextRight.setTextAlign(Paint.Align.RIGHT);

        Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(Color.parseColor("#E5ECE7"));
        dividerPaint.setStrokeWidth(1.5f);

        double totalQtySum = 0.0;
        for (int i = 0; i < items.size(); i++) {
            BillItem item = items.get(i);
            totalQtySum += item.getQuantity();

            if (i % 2 == 1) {
                Paint altBg = new Paint();
                altBg.setColor(Color.parseColor("#FAFDFB"));
                canvas.drawRect(44, y, CANVAS_WIDTH - 44, y + rowHeight, altBg);
            }

            canvas.drawText(String.valueOf(i + 1), 66, y + 40, rowText);
            canvas.drawText(truncateText(item.getItemName(), 28), 130, y + 40, rowText);

            String qtyText = formatNum(item.getQuantity()) + " " + item.getUnit();
            canvas.drawText(qtyText, 680, y + 40, rowTextRight);
            canvas.drawText(formatMoney(item.getRate()), 840, y + 40, rowTextRight);
            canvas.drawText(formatMoney(item.getLineTotal()), CANVAS_WIDTH - 64, y + 40, rowTextRight);

            y += rowHeight;
            canvas.drawLine(44, y, CANVAS_WIDTH - 44, y, dividerPaint);
        }

        // Quantity Summary Strip
        Paint qtyStrip = new Paint();
        qtyStrip.setColor(Color.parseColor("#F1F8F3"));
        canvas.drawRect(44, y, CANVAS_WIDTH - 44, y + 52, qtyStrip);
        Paint qtySummaryText = new Paint(Paint.ANTI_ALIAS_FLAG);
        qtySummaryText.setColor(Color.parseColor("#1B5E20"));
        qtySummaryText.setTextSize(21f);
        qtySummaryText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        String summaryLeft = (isHindi ? "कुल आइटम: " : "Total Items: ") + items.size()
                + "   |   " + (isHindi ? "कुल मात्रा/वजन: " : "Total Qty/Wt: ") + formatNum(totalQtySum);
        canvas.drawText(summaryLeft, 64, y + 34, qtySummaryText);
        y += 72;

        // Totals Block (Right aligned box) + Amount in words (Left)
        int totalsLeft = 580;
        Paint totalLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        totalLabelPaint.setColor(Color.parseColor("#546458"));
        totalLabelPaint.setTextSize(23f);

        Paint totalValPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        totalValPaint.setColor(Color.parseColor("#142016"));
        totalValPaint.setTextSize(23f);
        totalValPaint.setTextAlign(Paint.Align.RIGHT);
        totalValPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        // Amount in Words on Left
        Paint wordsTitle = new Paint(Paint.ANTI_ALIAS_FLAG);
        wordsTitle.setColor(Color.parseColor("#546458"));
        wordsTitle.setTextSize(20f);
        canvas.drawText(isHindi ? "राशि शब्दों में:" : "Amount in Words:", 56, y + 26, wordsTitle);

        Paint wordsBody = new Paint(Paint.ANTI_ALIAS_FLAG);
        wordsBody.setColor(Color.parseColor("#142016"));
        wordsBody.setTextSize(22f);
        wordsBody.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        String words = NumberToWordsHelper.convertRupees(bill.getGrandTotal(), isHindi);
        drawWrappedText(canvas, words, 56, y + 60, 480, 30, wordsBody);

        // Right Totals Breakdown
        canvas.drawText(isHindi ? "उप-योग (Sub-total):" : "Sub-total:", totalsLeft, y + 26, totalLabelPaint);
        canvas.drawText("₹ " + formatMoney(bill.getSubTotal()), CANVAS_WIDTH - 56, y + 26, totalValPaint);

        int ty = y + 64;
        if (bill.getExtraChargeAmount() > 0) {
            String extraLbl = bill.getExtraChargeLabel().trim().length() > 0
                    ? bill.getExtraChargeLabel().trim()
                    : (isHindi ? "भाड़ा / अतिरिक्त:" : "Luggage / Extra:");
            canvas.drawText(truncateText(extraLbl, 18) + ":", totalsLeft, ty, totalLabelPaint);
            canvas.drawText("₹ " + formatMoney(bill.getExtraChargeAmount()), CANVAS_WIDTH - 56, ty, totalValPaint);
            ty += 40;
        }

        Paint grandBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        grandBg.setColor(Color.parseColor("#1B5E20"));
        canvas.drawRoundRect(new RectF(totalsLeft - 16, ty - 28, CANVAS_WIDTH - 44, ty + 24), 8f, 8f, grandBg);

        Paint grandLbl = new Paint(Paint.ANTI_ALIAS_FLAG);
        grandLbl.setColor(Color.WHITE);
        grandLbl.setTextSize(25f);
        grandLbl.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText(isHindi ? "कुल बिल:" : "Grand Total:", totalsLeft, ty + 8, grandLbl);

        Paint grandVal = new Paint(grandLbl);
        grandVal.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText("₹ " + formatMoney(bill.getGrandTotal()), CANVAS_WIDTH - 56, ty + 8, grandVal);

        ty += 56;
        canvas.drawText(isHindi ? "प्राप्त राशि:" : "Received:", totalsLeft, ty, totalLabelPaint);
        totalValPaint.setColor(Color.parseColor("#2E7D32"));
        canvas.drawText("₹ " + formatMoney(bill.getReceivedAmount()), CANVAS_WIDTH - 56, ty, totalValPaint);

        ty += 42;
        canvas.drawText(isHindi ? "बकाया (Due):" : "Balance Due:", totalsLeft, ty, totalLabelPaint);
        totalValPaint.setColor(bill.getBalanceDue() > 0 ? Color.parseColor("#C62828") : Color.parseColor("#1B5E20"));
        canvas.drawText("₹ " + formatMoney(bill.getBalanceDue()), CANVAS_WIDTH - 56, ty, totalValPaint);

        // Payment QR & Authorized Signature Section
        int footerY = Math.max(ty + 42, y + 240);
        canvas.drawLine(44, footerY, CANVAS_WIDTH - 44, footerY, lineStroke);

        footerY += 28;
        Bitmap qrBmp = ImageStorageHelper.loadBitmapSafe(shop.getQrImagePath(), 220);
        int upiTextLeft = 56;
        if (qrBmp != null) {
            Rect src = new Rect(0, 0, qrBmp.getWidth(), qrBmp.getHeight());
            RectF dst = new RectF(56, footerY, 236, footerY + 180);
            canvas.drawRect(new RectF(52, footerY - 4, 240, footerY + 184), lineStroke);
            canvas.drawBitmap(qrBmp, src, dst, null);
            qrBmp.recycle();
            upiTextLeft = 264;
        }

        if (qrBmp != null || shop.getUpiId().trim().length() > 0) {
            Paint payHead = new Paint(Paint.ANTI_ALIAS_FLAG);
            payHead.setColor(Color.parseColor("#1B5E20"));
            payHead.setTextSize(23f);
            payHead.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            canvas.drawText(isHindi ? "ऑनलाइन भुगतान (UPI / QR)" : "UPI Payment Details", upiTextLeft, footerY + 34, payHead);

            if (shop.getUpiId().trim().length() > 0) {
                Paint upiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                upiPaint.setColor(Color.parseColor("#142016"));
                upiPaint.setTextSize(22f);
                canvas.drawText("UPI ID: " + shop.getUpiId().trim(), upiTextLeft, footerY + 74, upiPaint);
            }
            Paint scanHint = new Paint(Paint.ANTI_ALIAS_FLAG);
            scanHint.setColor(Color.parseColor("#546458"));
            scanHint.setTextSize(19f);
            canvas.drawText(isHindi ? "किसी भी UPI ऐप से स्कैन कर भुगतान करें" : "Scan QR with any UPI app to pay",
                    upiTextLeft, footerY + 112, scanHint);
        }

        // Signature Block on bottom right
        Paint signLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        signLine.setColor(Color.parseColor("#546458"));
        signLine.setStrokeWidth(2f);
        canvas.drawLine(CANVAS_WIDTH - 340, footerY + 130, CANVAS_WIDTH - 64, footerY + 130, signLine);

        Paint signText = new Paint(Paint.ANTI_ALIAS_FLAG);
        signText.setColor(Color.parseColor("#142016"));
        signText.setTextSize(20f);
        signText.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(isHindi ? "हस्ताक्षर / अधिकृत मुहर" : "Authorized Signatory",
                CANVAS_WIDTH - 202, footerY + 162, signText);

        Paint forShop = new Paint(signText);
        forShop.setColor(Color.parseColor("#1B5E20"));
        forShop.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText((isHindi ? "वास्ते: " : "For ") + truncateText(shopTitle, 24),
                CANVAS_WIDTH - 202, footerY + 38, forShop);

        return bmp;
    }

    private static void saveBitmapToFile(Bitmap bitmap, File outFile) {
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(outFile);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
        } catch (IOException ignored) {
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static void saveBitmapAsPdf(Bitmap bitmap, File pdfFile) {
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(bitmap.getWidth(), bitmap.getHeight(), 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        page.getCanvas().drawBitmap(bitmap, 0f, 0f, null);
        document.finishPage(page);

        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(pdfFile);
            document.writeTo(fos);
            fos.flush();
        } catch (IOException ignored) {
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {
                }
            }
            document.close();
        }
    }

    private static String copyToPublicStorageIfPossible(Context context, File pdfFile, File imgFile, String baseName, boolean isHindi) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentResolver resolver = context.getContentResolver();
                ContentValues imgVals = new ContentValues();
                imgVals.put(MediaStore.Images.Media.DISPLAY_NAME, baseName + ".png");
                imgVals.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                imgVals.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/KrishnaFlower");
                Uri imgUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, imgVals);
                if (imgUri != null) {
                    copyFileToUri(imgFile, resolver, imgUri);
                }

                ContentValues pdfVals = new ContentValues();
                pdfVals.put(MediaStore.Downloads.DISPLAY_NAME, baseName + ".pdf");
                pdfVals.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                pdfVals.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/KrishnaFlower");
                Uri pdfUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, pdfVals);
                if (pdfUri != null) {
                    copyFileToUri(pdfFile, resolver, pdfUri);
                }
                return isHindi
                        ? "Pictures/KrishnaFlower व Downloads/KrishnaFlower में सेव हुआ"
                        : "Saved in Pictures/KrishnaFlower & Downloads/KrishnaFlower";
            } else {
                File extDir = context.getExternalFilesDir("Bills");
                if (extDir != null) {
                    if (!extDir.exists()) {
                        extDir.mkdirs();
                    }
                    copyFile(imgFile, new File(extDir, baseName + ".png"));
                    copyFile(pdfFile, new File(extDir, baseName + ".pdf"));
                    return extDir.getAbsolutePath();
                }
            }
        } catch (Exception ignored) {
        }
        return pdfFile.getParent();
    }

    private static void copyFileToUri(File src, ContentResolver resolver, Uri destUri) throws IOException {
        FileInputStream fis = null;
        OutputStream os = null;
        try {
            fis = new FileInputStream(src);
            os = resolver.openOutputStream(destUri);
            if (os != null) {
                byte[] buf = new byte[4096];
                int len;
                while ((len = fis.read(buf)) > 0) {
                    os.write(buf, 0, len);
                }
                os.flush();
            }
        } finally {
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException ignored) {
                }
            }
            if (os != null) {
                try {
                    os.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static void copyFile(File src, File dst) throws IOException {
        FileInputStream fis = null;
        FileOutputStream fos = null;
        try {
            fis = new FileInputStream(src);
            fos = new FileOutputStream(dst);
            byte[] buf = new byte[4096];
            int len;
            while ((len = fis.read(buf)) > 0) {
                fos.write(buf, 0, len);
            }
            fos.flush();
        } finally {
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException ignored) {
                }
            }
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static void drawWrappedText(Canvas canvas, String text, float x, float y, float maxWidth, float lineStep, Paint paint) {
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        float curY = y;
        for (int i = 0; i < words.length; i++) {
            String candidate = line.length() == 0 ? words[i] : line + " " + words[i];
            if (paint.measureText(candidate) > maxWidth && line.length() > 0) {
                canvas.drawText(line.toString(), x, curY, paint);
                line = new StringBuilder(words[i]);
                curY += lineStep;
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            canvas.drawText(line.toString(), x, curY, paint);
        }
    }

    private static String truncateText(String s, int maxLen) {
        if (s == null) return "";
        if (s.length() <= maxLen) return s;
        return s.substring(0, Math.max(0, maxLen - 1)) + "…";
    }

    private static String formatMoney(double val) {
        if (Math.abs(val - Math.round(val)) < 0.005) {
            return String.format(Locale.US, "%d", Math.round(val));
        }
        return String.format(Locale.US, "%.2f", val);
    }

    private static String formatNum(double val) {
        if (Math.abs(val - Math.round(val)) < 0.005) {
            return String.format(Locale.US, "%d", Math.round(val));
        }
        return String.format(Locale.US, "%.2f", val);
    }
}
