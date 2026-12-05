package com.dukantawave.app.util;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.print.pdf.PrintedPdfDocument;
import android.widget.Toast;

import com.dukantawave.app.model.AppSettings;
import com.dukantawave.app.model.Bill;
import com.dukantawave.app.model.BillItem;
import com.dukantawave.app.model.Purchase;
import com.dukantawave.app.model.PurchaseItem;
import com.dukantawave.app.model.Supplier;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public class BillPdfHelper {

    private static final int A4_WIDTH = 595;
    private static final int A4_HEIGHT = 842;
    private static final int MARGIN = 28;
    private static final DecimalFormat DEC2 = new DecimalFormat("0.00");

    public static File generateBillPdf(Context context, Bill bill, AppSettings shop) throws IOException {
        if (context == null || bill == null) {
            throw new IllegalArgumentException("Bill cannot be null");
        }
        String safeName = sanitizeFileName((bill.isGstBill() ? "GST_Invoice_" : "Bill_")
                + bill.getInvoiceNumber(), "Bill_Invoice");
        File pdfDir = ShopFileProvider.getPdfDirectory(context);
        File outFile = new File(pdfDir, safeName + ".pdf");

        PdfDocument document = new PdfDocument();
        FileOutputStream fos = null;
        try {
            List<List<BillItem>> chunks = paginateBillItems(bill.getItems());
            int totalPages = chunks.size();
            int startIndex = 0;
            for (int p = 0; p < totalPages; p++) {
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(
                        A4_WIDTH, A4_HEIGHT, p + 1).create();
                PdfDocument.Page page = document.startPage(pageInfo);
                drawBillPage(page.getCanvas(), bill, shop, chunks.get(p), startIndex, p, totalPages);
                document.finishPage(page);
                startIndex += chunks.get(p).size();
            }
            fos = new FileOutputStream(outFile);
            document.writeTo(fos);
            fos.flush();
            return outFile;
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

    public static void openBillPdf(Context context, Bill bill, AppSettings shop) {
        try {
            File file = generateBillPdf(context, bill, shop);
            PrintExportHelper.openPdfFile(context, file);
        } catch (Exception e) {
            showToast(context, "PDF error: " + e.getMessage());
        }
    }

    public static void shareBillPdf(Context context, Bill bill, AppSettings shop) {
        try {
            File file = generateBillPdf(context, bill, shop);
            String title = (bill.isGstBill() ? "GST Invoice " : "Bill ") + bill.getInvoiceNumber();
            PrintExportHelper.sharePdfFile(context, file, title);
        } catch (Exception e) {
            showToast(context, "Share error: " + e.getMessage());
        }
    }

    public static class ShopSnapshot {
        public String shopName = "";
        public String shopPhone = "";
        public String shopPhone2 = "";
        public String shopAddress = "";
        public String shopGstin = "";
    }

    public static ShopSnapshot resolveShopSnapshot(Bill bill, AppSettings fallback) {
        ShopSnapshot s = new ShopSnapshot();
        if (bill != null && bill.getShopName().trim().length() > 0) {
            s.shopName = bill.getShopName().trim();
            s.shopPhone = bill.getShopPhone().trim();
            s.shopPhone2 = bill.getShopPhone2().trim();
            s.shopAddress = bill.getShopAddress().trim();
            s.shopGstin = bill.getShopGstin().trim();
            if (bill.isGstBill() && s.shopGstin.length() == 0 && fallback != null
                    && fallback.shopGstin != null && fallback.shopGstin.trim().length() > 0) {
                s.shopGstin = fallback.shopGstin.trim();
            }
        } else if (fallback != null) {
            s.shopName = fallback.shopName != null && fallback.shopName.trim().length() > 0
                    ? fallback.shopName.trim() : "DukantaWave Shop";
            s.shopPhone = fallback.shopPhone != null ? fallback.shopPhone.trim() : "";
            s.shopPhone2 = fallback.shopPhone2 != null ? fallback.shopPhone2.trim() : "";
            s.shopAddress = fallback.shopAddress != null ? fallback.shopAddress.trim() : "";
            s.shopGstin = fallback.shopGstin != null ? fallback.shopGstin.trim() : "";
        } else {
            s.shopName = "DukantaWave Shop";
        }
        return s;
    }

    public static String formatMobiles(ShopSnapshot snap) {
        if (snap == null) return "";
        String p1 = snap.shopPhone != null ? snap.shopPhone.trim() : "";
        String p2 = snap.shopPhone2 != null ? snap.shopPhone2.trim() : "";
        if (p1.length() > 0 && p2.length() > 0) {
            return p1 + ", " + p2;
        }
        return p1.length() > 0 ? p1 : p2;
    }

    public static String formatShopDetailsBlock(ShopSnapshot snap, boolean isHindi) {
        if (snap == null) return "";
        StringBuilder sb = new StringBuilder();
        String mobiles = formatMobiles(snap);
        if (mobiles.length() > 0) {
            sb.append(isHindi ? "मोबाइल: " : "Mob: ").append(mobiles);
        }
        if (snap.shopAddress != null && snap.shopAddress.trim().length() > 0) {
            if (sb.length() > 0) sb.append("\n");
            sb.append(isHindi ? "पता: " : "Address: ").append(snap.shopAddress.trim());
        }
        return sb.toString();
    }

    public static void shareBillPdfToWhatsApp(Context context, Bill bill, AppSettings shop) {
        boolean isHindi = LocaleHelper.isHindi(context);
        try {
            File pdfFile = generateBillPdf(context, bill, shop);
            Uri uri = ShopFileProvider.getUriForFile(context, pdfFile);
            String sym = shop != null ? shop.currencySymbol : "₹";
            ShopSnapshot snap = resolveShopSnapshot(bill, shop);

            StringBuilder caption = new StringBuilder();
            caption.append("*").append(snap.shopName).append("*\n");
            if (snap.shopGstin != null && snap.shopGstin.trim().length() > 0) {
                caption.append("GSTIN: ").append(snap.shopGstin.trim()).append("\n");
            }
            caption.append(bill.isGstBill() ? "Tax Invoice: " : "Bill / Invoice: ")
                    .append(bill.getInvoiceNumber()).append("\n");
            caption.append("Customer: ").append(bill.getCustomerName()).append("\n");
            caption.append("Date: ").append(bill.getBillDate()).append("\n");
            caption.append("Total: *").append(FormatUtils.formatCurrency(sym, bill.getGrandTotal())).append("*\n");
            caption.append("Paid: ").append(FormatUtils.formatCurrency(sym, bill.getAmountPaid())).append("\n");
            if (bill.getRemainingBalance() > 0.009) {
                caption.append("Remaining Due: *")
                        .append(FormatUtils.formatCurrency(sym, bill.getRemainingBalance())).append("*\n");
            }
            caption.append("Thank you!");

            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("application/pdf");
            sendIntent.putExtra(Intent.EXTRA_STREAM, uri);
            sendIntent.putExtra(Intent.EXTRA_TEXT, caption.toString());
            sendIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                sendIntent.setClipData(ClipData.newRawUri("Invoice PDF", uri));
            }

            if (isPackageInstalled(context, "com.whatsapp")) {
                sendIntent.setPackage("com.whatsapp");
                context.startActivity(sendIntent);
            } else if (isPackageInstalled(context, "com.whatsapp.w4b")) {
                sendIntent.setPackage("com.whatsapp.w4b");
                context.startActivity(sendIntent);
            } else {
                context.startActivity(Intent.createChooser(sendIntent,
                        isHindi ? "WhatsApp / ऐप द्वारा शेयर करें" : "Share Invoice PDF"));
            }
        } catch (ActivityNotFoundException e) {
            showToast(context, isHindi ? "शेयर करने के लिए ऐप नहीं मिला" : "No app found to share invoice");
        } catch (Exception e) {
            showToast(context, "WhatsApp share error: " + e.getMessage());
        }
    }

    public static void printBillPdf(final Context context, final Bill bill, final AppSettings shop) {
        if (!(context instanceof Activity)) return;
        final boolean isHindi = LocaleHelper.isHindi(context);
        final PrintManager printManager = (PrintManager) context.getSystemService(Context.PRINT_SERVICE);
        if (printManager == null) {
            showToast(context, isHindi ? "प्रिंट सेवा उपलब्ध नहीं है" : "Print service not available");
            return;
        }
        final String jobName = sanitizeFileName((bill.isGstBill() ? "TaxInvoice_" : "Bill_")
                + bill.getInvoiceNumber(), "Bill_Invoice");
        final List<List<BillItem>> chunks = paginateBillItems(bill.getItems());

        PrintDocumentAdapter adapter = new PrintDocumentAdapter() {
            private PrintAttributes activeAttrs;

            @Override
            public void onLayout(PrintAttributes oldAttributes, PrintAttributes newAttributes,
                                 CancellationSignal cancellationSignal, LayoutResultCallback callback,
                                 Bundle extras) {
                if (cancellationSignal != null && cancellationSignal.isCanceled()) {
                    callback.onLayoutCancelled();
                    return;
                }
                activeAttrs = newAttributes;
                PrintDocumentInfo info = new PrintDocumentInfo.Builder(jobName + ".pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(chunks.size())
                        .build();
                callback.onLayoutFinished(info, true);
            }

            @Override
            public void onWrite(PageRange[] pageRanges, ParcelFileDescriptor destination,
                                CancellationSignal cancellationSignal, WriteResultCallback callback) {
                if (destination == null) {
                    callback.onWriteFailed("Invalid output");
                    return;
                }
                PrintedPdfDocument pdfDoc = null;
                FileOutputStream fos = null;
                try {
                    PrintAttributes attrs = activeAttrs != null ? activeAttrs
                            : new PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                            .build();
                    pdfDoc = new PrintedPdfDocument(context, attrs);
                    List<PageRange> written = new ArrayList<PageRange>();
                    int startIndex = 0;
                    for (int i = 0; i < chunks.size(); i++) {
                        int count = chunks.get(i).size();
                        if (cancellationSignal != null && cancellationSignal.isCanceled()) {
                            callback.onWriteCancelled();
                            return;
                        }
                        if (!isPageInRange(i, pageRanges)) {
                            startIndex += count;
                            continue;
                        }
                        PdfDocument.Page page = pdfDoc.startPage(i);
                        drawBillPage(page.getCanvas(), bill, shop, chunks.get(i), startIndex, i, chunks.size());
                        pdfDoc.finishPage(page);
                        written.add(new PageRange(i, i));
                        startIndex += count;
                    }
                    fos = new FileOutputStream(destination.getFileDescriptor());
                    pdfDoc.writeTo(fos);
                    fos.flush();
                    callback.onWriteFinished(written.isEmpty()
                            ? new PageRange[]{PageRange.ALL_PAGES}
                            : written.toArray(new PageRange[written.size()]));
                } catch (Throwable t) {
                    callback.onWriteFailed(t.getMessage() != null ? t.getMessage() : t.toString());
                } finally {
                    if (fos != null) {
                        try {
                            fos.close();
                        } catch (IOException ignored) {
                        }
                    }
                    if (pdfDoc != null) {
                        try {
                            pdfDoc.close();
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
        };

        try {
            PrintAttributes defaultAttrs = new PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build();
            printManager.print(jobName, adapter, defaultAttrs);
        } catch (Exception e) {
            showToast(context, "Print error: " + e.getMessage());
        }
    }

    public static void printPurchaseDocument(Context context, Purchase purchase, Supplier supplier, AppSettings shop) {
        if (context == null || purchase == null) return;
        String sym = shop != null ? shop.currencySymbol : "₹";
        List<String> lines = new ArrayList<String>();
        lines.add("==================================================================");
        lines.add((shop != null ? shop.shopName : "Shop") + " - SUPPLIER PURCHASE INVOICE");
        if (shop != null && shop.shopAddress != null && shop.shopAddress.trim().length() > 0) {
            lines.add("Address   : " + shop.shopAddress.trim());
        }
        if (shop != null) {
            String p1 = shop.shopPhone != null ? shop.shopPhone.trim() : "";
            String p2 = shop.shopPhone2 != null ? shop.shopPhone2.trim() : "";
            String mobs = (p1.length() > 0 && p2.length() > 0) ? (p1 + ", " + p2) : (p1.length() > 0 ? p1 : p2);
            if (mobs.length() > 0) lines.add("Mobile    : " + mobs);
        }
        if (shop != null && shop.shopGstin != null && shop.shopGstin.trim().length() > 0) {
            lines.add("Shop GSTIN: " + shop.shopGstin.trim());
        }
        lines.add("==================================================================");
        lines.add("Supplier : " + purchase.getSupplierName());
        if (supplier != null && supplier.getMobile().length() > 0) {
            lines.add("Mobile   : " + supplier.getMobile());
        }
        if (purchase.getSupplierGstin().length() > 0) {
            lines.add("GSTIN    : " + purchase.getSupplierGstin());
        }
        if (purchase.getSupplierState().length() > 0) {
            lines.add("State    : " + purchase.getSupplierState());
        }
        lines.add("Bill No  : " + purchase.getInvoiceNumber() + "    Date: " + purchase.getPurchaseDate());
        lines.add("Supply   : " + (GstUtils.SUPPLY_INTER.equals(purchase.getSupplyType()) ? "Inter-State (IGST)" : "Intra-State (CGST+SGST)")
                + " | Mode: " + purchase.getGstPricingMode());
        lines.add("------------------------------------------------------------------");
        for (int i = 0; i < purchase.getItems().size(); i++) {
            PurchaseItem it = purchase.getItems().get(i);
            lines.add((i + 1) + ". " + it.getProductName()
                    + (it.isManual() ? " [Manual]" : " [Stock]")
                    + (it.getHsnCode().length() > 0 ? " HSN:" + it.getHsnCode() : ""));
            lines.add("   Qty: " + FormatUtils.formatQty(it.getQuantity())
                    + " x " + DEC2.format(it.getPurchaseRate())
                    + "  Disc: " + DEC2.format(it.getDiscount())
                    + "  Taxable: " + DEC2.format(it.getTaxableAmount())
                    + "  GST(" + FormatUtils.formatQty(it.getGstRate()) + "%): " + DEC2.format(it.getTotalGst())
                    + "  Total: " + sym + " " + DEC2.format(it.getLineTotal()));
        }
        lines.add("------------------------------------------------------------------");
        if (purchase.getTotalDiscount() > 0.009) {
            lines.add("Total Discount : " + FormatUtils.formatCurrency(sym, purchase.getTotalDiscount()));
        }
        lines.add("Taxable Amount : " + FormatUtils.formatCurrency(sym, purchase.getTotalTaxable()));
        if (GstUtils.SUPPLY_INTER.equals(purchase.getSupplyType())) {
            lines.add("IGST Total     : " + FormatUtils.formatCurrency(sym, purchase.getTotalIgst()));
        } else {
            lines.add("CGST Total     : " + FormatUtils.formatCurrency(sym, purchase.getTotalCgst()));
            lines.add("SGST Total     : " + FormatUtils.formatCurrency(sym, purchase.getTotalSgst()));
        }
        lines.add("Total GST      : " + FormatUtils.formatCurrency(sym, purchase.getTotalGst()));
        if (Math.abs(purchase.getRoundOff()) > 0.001) {
            lines.add("Round Off      : " + DEC2.format(purchase.getRoundOff()));
        }
        lines.add("GRAND TOTAL    : " + FormatUtils.formatCurrency(sym, purchase.getGrandTotal()));
        lines.add("Amount Paid    : " + FormatUtils.formatCurrency(sym, purchase.getAmountPaid()));
        lines.add("Payable Balance: " + FormatUtils.formatCurrency(sym, purchase.getRemainingPayable())
                + " (" + purchase.getPaymentStatus() + ")");
        if (purchase.getNotes().length() > 0) {
            lines.add("Notes: " + purchase.getNotes());
        }
        PrintExportHelper.printTextDocument(context,
                "Purchase_" + purchase.getInvoiceNumber(),
                "Purchase Invoice " + purchase.getInvoiceNumber(),
                lines);
    }

    private static void drawBillPage(Canvas canvas, Bill bill, AppSettings shop,
                                     List<BillItem> items, int startIndex, int pageIdx, int totalPages) {
        boolean isGst = bill.isGstBill();
        boolean isInter = GstUtils.SUPPLY_INTER.equalsIgnoreCase(bill.getSupplyType());
        String sym = (shop != null && shop.currencySymbol.length() > 0) ? shop.currencySymbol : "₹";
        int width = canvas.getWidth() > 0 ? canvas.getWidth() : A4_WIDTH;
        int rightX = width - MARGIN;

        Paint bgHeader = new Paint();
        bgHeader.setColor(Color.parseColor("#0F6B52"));

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(16f);
        titlePaint.setFakeBoldText(true);

        Paint gstHeaderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gstHeaderPaint.setColor(Color.WHITE);
        gstHeaderPaint.setTextSize(10.5f);
        gstHeaderPaint.setFakeBoldText(true);

        Paint subWhite = new Paint(Paint.ANTI_ALIAS_FLAG);
        subWhite.setColor(Color.parseColor("#D1FAE5"));
        subWhite.setTextSize(9.5f);

        Paint heading = new Paint(Paint.ANTI_ALIAS_FLAG);
        heading.setColor(Color.parseColor("#0F172A"));
        heading.setTextSize(11f);
        heading.setFakeBoldText(true);

        Paint boldText = new Paint(Paint.ANTI_ALIAS_FLAG);
        boldText.setColor(Color.parseColor("#0F172A"));
        boldText.setTextSize(9.5f);
        boldText.setFakeBoldText(true);

        Paint bodyText = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyText.setColor(Color.parseColor("#334155"));
        bodyText.setTextSize(9f);

        Paint imeiText = new Paint(Paint.ANTI_ALIAS_FLAG);
        imeiText.setColor(Color.parseColor("#0F6B52"));
        imeiText.setTextSize(8f);
        imeiText.setFakeBoldText(true);

        Paint smallMuted = new Paint(Paint.ANTI_ALIAS_FLAG);
        smallMuted.setColor(Color.parseColor("#64748B"));
        smallMuted.setTextSize(8f);

        Paint borderPaint = new Paint();
        borderPaint.setColor(Color.parseColor("#CBD5E1"));
        borderPaint.setStrokeWidth(1f);

        Paint tableHeaderBg = new Paint();
        tableHeaderBg.setColor(Color.parseColor("#E8F5F0"));

        Paint boxBg = new Paint();
        boxBg.setColor(Color.parseColor("#F8FAFC"));

        // Header banner
        ShopSnapshot snap = resolveShopSnapshot(bill, shop);
        canvas.drawRect(MARGIN, 24, rightX, 112, bgHeader);
        canvas.drawText(fitText(snap.shopName, titlePaint, 330), MARGIN + 12, 44, titlePaint);

        String invoiceBadge = isGst ? "TAX INVOICE (GST)" : "BILL / INVOICE";
        titlePaint.setTextSize(12f);
        float badgeW = titlePaint.measureText(invoiceBadge);
        canvas.drawText(invoiceBadge, rightX - 12 - badgeW, 43, titlePaint);
        titlePaint.setTextSize(16f);

        int hy = 59;
        String shopStateStr = bill.getShopState().trim();
        if (shopStateStr.length() == 0 && shop != null && shop.shopState != null) {
            shopStateStr = shop.shopState.trim();
        }
        StringBuilder taxMeta = new StringBuilder();
        if (snap.shopGstin.length() > 0) {
            taxMeta.append("GSTIN: ").append(snap.shopGstin);
        }
        if (isGst && shopStateStr.length() > 0) {
            if (taxMeta.length() > 0) taxMeta.append("  |  ");
            taxMeta.append("State: ").append(shopStateStr);
        }
        if (taxMeta.length() > 0) {
            canvas.drawText(fitText(taxMeta.toString(), gstHeaderPaint, 370), MARGIN + 12, hy, gstHeaderPaint);
            hy += 14;
        }
        if (snap.shopAddress.length() > 0) {
            canvas.drawText(fitText(snap.shopAddress, subWhite, 370), MARGIN + 12, hy, subWhite);
            hy += 13;
        }
        String mobiles = formatMobiles(snap);
        if (mobiles.length() > 0) {
            canvas.drawText(fitText("Mob: " + mobiles, subWhite, 370), MARGIN + 12, hy, subWhite);
        }

        // Page number bottom right in header
        String pgText = "Page " + (pageIdx + 1) + "/" + totalPages;
        canvas.drawText(pgText, rightX - 12 - subWhite.measureText(pgText), 102, subWhite);

        // Customer & Invoice metadata box
        int y = 118;
        canvas.drawRect(MARGIN, y, rightX, y + 74, boxBg);
        canvas.drawLine(MARGIN, y, rightX, y, borderPaint);
        canvas.drawLine(MARGIN, y + 74, rightX, y + 74, borderPaint);
        canvas.drawLine(MARGIN, y, MARGIN, y + 74, borderPaint);
        canvas.drawLine(rightX, y, rightX, y + 74, borderPaint);
        int midX = MARGIN + 305;
        canvas.drawLine(midX, y, midX, y + 74, borderPaint);

        int cy = y + 16;
        canvas.drawText("BILL TO:", MARGIN + 10, cy, smallMuted);
        cy += 13;
        canvas.drawText(fitText(bill.getCustomerName(), boldText, 285), MARGIN + 10, cy, boldText);
        cy += 12;
        if (bill.getCustomerMobile().length() > 0) {
            canvas.drawText("Mob: " + bill.getCustomerMobile(), MARGIN + 10, cy, bodyText);
            cy += 12;
        }
        if (bill.getCustomerAddress().length() > 0) {
            canvas.drawText(fitText(bill.getCustomerAddress(), bodyText, 285), MARGIN + 10, cy, bodyText);
            cy += 12;
        }
        if (isGst && (bill.getCustomerGstin().length() > 0 || bill.getCustomerState().length() > 0)) {
            String custTax = (bill.getCustomerGstin().length() > 0 ? "GSTIN: " + bill.getCustomerGstin() + "  " : "")
                    + (bill.getCustomerState().length() > 0 ? "POS: " + bill.getCustomerState() : "");
            canvas.drawText(fitText(custTax, bodyText, 285), MARGIN + 10, cy, bodyText);
        }

        int iy = y + 16;
        canvas.drawText("Invoice No: " + bill.getInvoiceNumber(), midX + 10, iy, boldText);
        iy += 14;
        canvas.drawText("Date: " + bill.getBillDate() + "  " + bill.getBillTime(), midX + 10, iy, bodyText);
        iy += 14;
        canvas.drawText("Pay Status: " + bill.getPaymentStatus() + " (" + bill.getPaymentMode() + ")", midX + 10, iy, bodyText);
        iy += 14;
        if (isGst) {
            canvas.drawText("Supply: " + (isInter ? "Inter-State (IGST)" : "Intra-State (CGST+SGST)"), midX + 10, iy, bodyText);
        }

        // Items Table Header
        y += 86;
        int rowH = 22;
        canvas.drawRect(MARGIN, y, rightX, y + rowH, tableHeaderBg);
        canvas.drawLine(MARGIN, y, rightX, y, borderPaint);
        canvas.drawLine(MARGIN, y + rowH, rightX, y + rowH, borderPaint);

        if (isGst) {
            // Columns inside 539pt width:
            // # (28..50), Item (50..185), HSN (185..235), Qty (235..272), Rate (272..322), Disc (322..365), Taxable (365..420), GST% (420..456), Tax (456..502), Total (502..rightX)
            canvas.drawText("#", MARGIN + 4, y + 15, boldText);
            canvas.drawText("Item", MARGIN + 22, y + 15, boldText);
            canvas.drawText("HSN", MARGIN + 158, y + 15, boldText);
            drawRight(canvas, "Qty", MARGIN + 242, y + 15, boldText);
            drawRight(canvas, "Rate", MARGIN + 292, y + 15, boldText);
            drawRight(canvas, "Disc", MARGIN + 335, y + 15, boldText);
            drawRight(canvas, "Taxable", MARGIN + 392, y + 15, boldText);
            drawRight(canvas, "GST%", MARGIN + 430, y + 15, boldText);
            drawRight(canvas, "Tax", MARGIN + 476, y + 15, boldText);
            drawRight(canvas, "Total", rightX - 4, y + 15, boldText);
        } else {
            // Simple Bill (NON-GST): NO GST columns!
            canvas.drawText("#", MARGIN + 6, y + 15, boldText);
            canvas.drawText("Item Description", MARGIN + 28, y + 15, boldText);
            drawRight(canvas, "Qty", MARGIN + 300, y + 15, boldText);
            drawRight(canvas, "Rate", MARGIN + 375, y + 15, boldText);
            drawRight(canvas, "Discount", MARGIN + 445, y + 15, boldText);
            drawRight(canvas, "Total", rightX - 6, y + 15, boldText);
        }

        y += rowH;
        for (int i = 0; i < items.size(); i++) {
            BillItem item = items.get(i);
            int lineY = y + 15;
            if (isGst) {
                canvas.drawText(String.valueOf(startIndex + i + 1), MARGIN + 4, lineY, bodyText);
                canvas.drawText(fitText(item.getProductName(), bodyText, 130), MARGIN + 22, lineY, bodyText);
                canvas.drawText(fitText(item.getHsnSac(), bodyText, 46), MARGIN + 158, lineY, bodyText);
                drawRight(canvas, FormatUtils.formatQty(item.getQuantity()), MARGIN + 242, lineY, bodyText);
                drawRight(canvas, DEC2.format(item.getRate()), MARGIN + 292, lineY, bodyText);
                drawRight(canvas, DEC2.format(item.getDiscount()), MARGIN + 335, lineY, bodyText);
                drawRight(canvas, DEC2.format(item.getTaxableAmount()), MARGIN + 392, lineY, bodyText);
                drawRight(canvas, FormatUtils.formatQty(item.getGstRate()) + "%", MARGIN + 430, lineY, bodyText);
                drawRight(canvas, DEC2.format(item.getTotalGst()), MARGIN + 476, lineY, bodyText);
                drawRight(canvas, DEC2.format(item.getLineTotal()), rightX - 4, lineY, boldText);
            } else {
                canvas.drawText(String.valueOf(startIndex + i + 1), MARGIN + 6, lineY, bodyText);
                canvas.drawText(fitText(item.getProductName(), bodyText, 240), MARGIN + 28, lineY, bodyText);
                drawRight(canvas, FormatUtils.formatQty(item.getQuantity()), MARGIN + 300, lineY, bodyText);
                drawRight(canvas, DEC2.format(item.getRate()), MARGIN + 375, lineY, bodyText);
                drawRight(canvas, DEC2.format(item.getDiscount()), MARGIN + 445, lineY, bodyText);
                drawRight(canvas, DEC2.format(item.getLineTotal()), rightX - 6, lineY, boldText);
            }
            int imeiY = y + 26;
            int nameX = isGst ? (MARGIN + 22) : (MARGIN + 28);
            float maxImeiW = isGst ? 200f : 260f;
            if (item.getImei1().length() > 0) {
                canvas.drawText(fitText("IMEI 1: " + item.getImei1(), imeiText, maxImeiW), nameX, imeiY, imeiText);
                imeiY += 11;
            }
            if (item.getImei2().length() > 0) {
                canvas.drawText(fitText("IMEI 2: " + item.getImei2(), imeiText, maxImeiW), nameX, imeiY, imeiText);
            }
            y += getItemRowHeight(item);
            canvas.drawLine(MARGIN, y, rightX, y, borderPaint);
        }

        // Totals section on last page
        if (pageIdx == totalPages - 1) {
            y += 14;
            int leftBoxRight = MARGIN + 285;
            int rightBoxLeft = MARGIN + 300;
            int sumY = y;

            // Left: Payment Summary & Amount in Words (GST only)
            canvas.drawText("PAYMENT DETAILS", MARGIN, sumY + 12, boldText);
            int ly = sumY + 28;
            canvas.drawText("Amount Paid: " + FormatUtils.formatCurrency(sym, bill.getAmountPaid()), MARGIN, ly, bodyText);
            ly += 14;
            canvas.drawText("Remaining Balance: " + FormatUtils.formatCurrency(sym, bill.getRemainingBalance()), MARGIN, ly, boldText);
            ly += 14;
            canvas.drawText("Payment Mode: " + bill.getPaymentMode() + "  |  Status: " + bill.getPaymentStatus(), MARGIN, ly, bodyText);
            ly += 14;
            if (bill.getNotes().length() > 0) {
                canvas.drawText("Notes: " + fitText(bill.getNotes(), bodyText, 240), MARGIN, ly, bodyText);
                ly += 14;
            }
            if (isGst) {
                ly += 4;
                canvas.drawText("Amount in Words:", MARGIN, ly, boldText);
                ly += 13;
                List<String> wordLines = wrapByWidth(GstUtils.amountToWords(bill.getGrandTotal()), bodyText, 275);
                for (int w = 0; w < wordLines.size(); w++) {
                    canvas.drawText(wordLines.get(w), MARGIN, ly, bodyText);
                    ly += 12;
                }
            }

            // Right: Totals Breakup
            int ry = sumY + 12;
            if (bill.getTotalDiscount() > 0.009) {
                ry = drawSummaryRow(canvas, "Total Discount:", "- " + FormatUtils.formatCurrency(sym, bill.getTotalDiscount()), rightBoxLeft, rightX, ry, bodyText);
            }
            if (isGst) {
                ry = drawSummaryRow(canvas, "Taxable Amount:", FormatUtils.formatCurrency(sym, bill.getTotalTaxable()), rightBoxLeft, rightX, ry, bodyText);
                if (isInter) {
                    ry = drawSummaryRow(canvas, "IGST Total:", FormatUtils.formatCurrency(sym, bill.getTotalIgst()), rightBoxLeft, rightX, ry, bodyText);
                } else {
                    ry = drawSummaryRow(canvas, "CGST Total:", FormatUtils.formatCurrency(sym, bill.getTotalCgst()), rightBoxLeft, rightX, ry, bodyText);
                    ry = drawSummaryRow(canvas, "SGST Total:", FormatUtils.formatCurrency(sym, bill.getTotalSgst()), rightBoxLeft, rightX, ry, bodyText);
                }
                ry = drawSummaryRow(canvas, "Total GST:", FormatUtils.formatCurrency(sym, bill.getTotalGst()), rightBoxLeft, rightX, ry, boldText);
            }
            if (Math.abs(bill.getRoundOff()) > 0.001) {
                ry = drawSummaryRow(canvas, "Round Off:", DEC2.format(bill.getRoundOff()), rightBoxLeft, rightX, ry, bodyText);
            }
            canvas.drawLine(rightBoxLeft, ry - 4, rightX, ry - 4, borderPaint);
            ry += 10;
            canvas.drawText("Grand Total:", rightBoxLeft, ry, heading);
            String gt = FormatUtils.formatCurrency(sym, bill.getGrandTotal());
            drawRight(canvas, gt, rightX, ry, heading);

            // Footer
            int footerY = A4_HEIGHT - 36;
            canvas.drawLine(MARGIN, footerY - 12, rightX, footerY - 12, borderPaint);
            canvas.drawText("Thank you for your business!", MARGIN, footerY + 2, smallMuted);
            drawRight(canvas, "Authorized Signatory", rightX, footerY + 2, boldText);
        }
    }

    private static int drawSummaryRow(Canvas canvas, String label, String val, int leftX, int rightX, int y, Paint paint) {
        canvas.drawText(label, leftX, y, paint);
        drawRight(canvas, val, rightX, y, paint);
        return y + 15;
    }

    private static void drawRight(Canvas canvas, String text, int rightX, int y, Paint paint) {
        String s = text != null ? text : "";
        canvas.drawText(s, rightX - paint.measureText(s), y, paint);
    }

    private static String fitText(String text, Paint paint, float maxWidth) {
        if (text == null) return "";
        String t = text.trim();
        if (paint.measureText(t) <= maxWidth) return t;
        while (t.length() > 3 && paint.measureText(t + "...") > maxWidth) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "...";
    }

    private static List<String> wrapByWidth(String text, Paint paint, float maxWidth) {
        List<String> lines = new ArrayList<String>();
        if (text == null || text.trim().length() == 0) return lines;
        String[] words = text.trim().split("\\s+");
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String candidate = cur.length() == 0 ? words[i] : cur.toString() + " " + words[i];
            if (paint.measureText(candidate) <= maxWidth) {
                cur.setLength(0);
                cur.append(candidate);
            } else {
                if (cur.length() > 0) lines.add(cur.toString());
                cur.setLength(0);
                cur.append(words[i]);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }

    private static int getItemRowHeight(BillItem item) {
        int h = 22;
        if (item == null) return h;
        if (item.getImei1().length() > 0) h += 11;
        if (item.getImei2().length() > 0) h += 11;
        return h;
    }

    private static List<List<BillItem>> paginateBillItems(List<BillItem> items) {
        List<List<BillItem>> pages = new ArrayList<List<BillItem>>();
        if (items == null || items.isEmpty()) {
            pages.add(new ArrayList<BillItem>());
            return pages;
        }
        int maxMidPageHeight = 520;
        int maxLastPageHeight = 360;
        List<BillItem> current = new ArrayList<BillItem>();
        int currentHeight = 0;
        for (int i = 0; i < items.size(); i++) {
            BillItem item = items.get(i);
            int rowH = getItemRowHeight(item);
            if (!current.isEmpty() && currentHeight + rowH > maxMidPageHeight) {
                pages.add(current);
                current = new ArrayList<BillItem>();
                currentHeight = 0;
            }
            current.add(item);
            currentHeight += rowH;
        }
        if (!current.isEmpty()) {
            pages.add(current);
        }

        // Ensure the last page leaves enough vertical room for Payment Details, Totals, and Footer
        List<BillItem> last = pages.get(pages.size() - 1);
        int lastHeight = 0;
        for (int i = 0; i < last.size(); i++) {
            lastHeight += getItemRowHeight(last.get(i));
        }
        if (lastHeight > maxLastPageHeight && last.size() > 1) {
            List<BillItem> overflow = new ArrayList<BillItem>();
            while (lastHeight > maxLastPageHeight && last.size() > 1) {
                BillItem moved = last.remove(last.size() - 1);
                overflow.add(0, moved);
                lastHeight -= getItemRowHeight(moved);
            }
            pages.add(overflow);
        }
        return pages;
    }

    private static boolean isPageInRange(int pageIndex, PageRange[] ranges) {
        if (ranges == null || ranges.length == 0) return true;
        for (int i = 0; i < ranges.length; i++) {
            PageRange r = ranges[i];
            if (r == null) continue;
            if (PageRange.ALL_PAGES.equals(r) || (pageIndex >= r.getStart() && pageIndex <= r.getEnd())) {
                return true;
            }
        }
        return false;
    }

    private static String sanitizeFileName(String raw, String fallback) {
        if (raw == null || raw.trim().length() == 0) return fallback;
        String clean = raw.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
        if (clean.length() == 0 || clean.replace("_", "").length() == 0) return fallback;
        return clean.length() > 64 ? clean.substring(0, 64) : clean;
    }

    private static boolean isPackageInstalled(Context context, String pkg) {
        try {
            context.getPackageManager().getPackageInfo(pkg, PackageManager.GET_ACTIVITIES);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static void showToast(Context context, String msg) {
        if (context != null) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show();
        }
    }
}
