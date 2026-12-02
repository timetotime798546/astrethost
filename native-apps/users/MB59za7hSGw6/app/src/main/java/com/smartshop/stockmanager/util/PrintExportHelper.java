package com.smartshop.stockmanager.util;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class PrintExportHelper {

    private static final int A4_WIDTH_PT = 595;
    private static final int A4_HEIGHT_PT = 842;
    private static final int MARGIN_X = 36;
    private static final int LINE_HEIGHT = 16;
    private static final int LINES_PER_PAGE = 42;

    public static void printTextDocument(final Context context, final String jobName,
                                         final String title, final List<String> lines) {
        if (!isActivityValid(context)) {
            return;
        }
        final boolean isHindi = LocaleHelper.isHindi(context);
        final String safeTitle = sanitizeText(title, "Document");
        final String safeJobName = sanitizeFileBaseName(jobName, "SmartShop_Document");
        final List<String> safeLines = wrapLines(lines, 78);

        String[] options = new String[]{
                isHindi ? "PDF बनाएं और खोलें (Open PDF)" : "Generate & Open PDF",
                isHindi ? "PDF शेयर करें (Share PDF)" : "Generate & Share PDF",
                isHindi ? "प्रिंट करें / सिस्टम PDF (Print)" : "Print / Save via System Print"
        };

        try {
            new AlertDialog.Builder(context)
                    .setTitle(safeTitle)
                    .setItems(options, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            if (which == 0) {
                                try {
                                    File pdfFile = generatePdfFile(context, safeJobName, safeTitle, safeLines);
                                    openPdfFile(context, pdfFile);
                                } catch (Exception e) {
                                    showError(context, isHindi
                                            ? "PDF बनाने में त्रुटि: " + e.getMessage()
                                            : "Failed to generate PDF: " + e.getMessage());
                                }
                            } else if (which == 1) {
                                try {
                                    File pdfFile = generatePdfFile(context, safeJobName, safeTitle, safeLines);
                                    sharePdfFile(context, pdfFile, safeTitle);
                                } catch (Exception e) {
                                    showError(context, isHindi
                                            ? "PDF शेयर करने में त्रुटि: " + e.getMessage()
                                            : "Failed to share PDF: " + e.getMessage());
                                }
                            } else {
                                startSystemPrint(context, safeJobName, safeTitle, safeLines);
                            }
                        }
                    })
                    .setNegativeButton(isHindi ? "रद्द करें" : "Cancel", null)
                    .show();
        } catch (Exception e) {
            showError(context, isHindi
                    ? "प्रिंट/PDF खोलने में त्रुटि: " + e.getMessage()
                    : "Unable to open Print/PDF options: " + e.getMessage());
        }
    }

    public static File generatePdfFile(Context context, String fileBaseName,
                                       String title, List<String> lines) throws IOException {
        if (context == null) {
            throw new IllegalArgumentException("Context cannot be null");
        }
        String safeBase = sanitizeFileBaseName(fileBaseName, "SmartShop_Document");
        String safeTitle = sanitizeText(title, "Document");
        List<String> wrapped = wrapLines(lines, 78);
        List<List<String>> pages = paginateLines(wrapped);

        File pdfDir = ShopFileProvider.getPdfDirectory(context);
        File outFile = new File(pdfDir, safeBase + ".pdf");

        PdfDocument document = new PdfDocument();
        FileOutputStream fos = null;
        try {
            Paint titlePaint = createTitlePaint();
            Paint bodyPaint = createBodyPaint();
            Paint linePaint = createDividerPaint();

            for (int i = 0; i < pages.size(); i++) {
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(
                        A4_WIDTH_PT, A4_HEIGHT_PT, i + 1).create();
                PdfDocument.Page page = document.startPage(pageInfo);
                drawPageContent(page.getCanvas(), safeTitle, i, pages.size(),
                        pages.get(i), titlePaint, bodyPaint, linePaint);
                document.finishPage(page);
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

    public static void openPdfFile(Context context, File pdfFile) {
        boolean isHindi = LocaleHelper.isHindi(context);
        if (pdfFile == null || !pdfFile.exists()) {
            showError(context, isHindi ? "PDF फ़ाइल नहीं मिली" : "Generated PDF file was not found");
            return;
        }
        try {
            Uri contentUri = ShopFileProvider.getUriForFile(context, pdfFile);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(contentUri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                intent.setClipData(ClipData.newRawUri("PDF", contentUri));
            }
            context.startActivity(Intent.createChooser(intent,
                    isHindi ? "PDF खोलें" : "Open PDF"));
        } catch (ActivityNotFoundException e) {
            showError(context, isHindi
                    ? "PDF देखने वाला ऐप नहीं मिला। कृपया Share या Print का उपयोग करें।"
                    : "No PDF viewer app found. Please use Share or Print.");
        } catch (Exception e) {
            showError(context, isHindi
                    ? "PDF खोलने में त्रुटि: " + e.getMessage()
                    : "Unable to open PDF: " + e.getMessage());
        }
    }

    public static void sharePdfFile(Context context, File pdfFile, String title) {
        boolean isHindi = LocaleHelper.isHindi(context);
        if (pdfFile == null || !pdfFile.exists()) {
            showError(context, isHindi ? "PDF फ़ाइल नहीं मिली" : "Generated PDF file was not found");
            return;
        }
        try {
            Uri contentUri = ShopFileProvider.getUriForFile(context, pdfFile);
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/pdf");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, sanitizeText(title, "Smart Shop PDF"));
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                shareIntent.setClipData(ClipData.newRawUri("PDF", contentUri));
            }
            context.startActivity(Intent.createChooser(shareIntent,
                    isHindi ? "PDF शेयर करें" : "Share PDF"));
        } catch (ActivityNotFoundException e) {
            showError(context, isHindi
                    ? "शेयर करने के लिए कोई ऐप नहीं मिला"
                    : "No app available to share PDF");
        } catch (Exception e) {
            showError(context, isHindi
                    ? "PDF शेयर करने में त्रुटि: " + e.getMessage()
                    : "Unable to share PDF: " + e.getMessage());
        }
    }

    public static void startSystemPrint(final Context context, final String jobName,
                                        final String title, final List<String> lines) {
        if (!isActivityValid(context)) {
            return;
        }
        final boolean isHindi = LocaleHelper.isHindi(context);
        final PrintManager printManager = (PrintManager) context.getSystemService(Context.PRINT_SERVICE);
        if (printManager == null) {
            showError(context, isHindi
                    ? "इस डिवाइस पर प्रिंट सेवा उपलब्ध नहीं है"
                    : "Print service is not available on this device");
            return;
        }

        final String safeJobName = sanitizeFileBaseName(jobName, "SmartShop_Document");
        final String safeTitle = sanitizeText(title, "Document");
        final List<List<String>> pages = paginateLines(wrapLines(lines, 78));

        PrintDocumentAdapter adapter = new PrintDocumentAdapter() {
            private PrintAttributes activeAttributes;

            @Override
            public void onLayout(PrintAttributes oldAttributes, PrintAttributes newAttributes,
                                 CancellationSignal cancellationSignal, LayoutResultCallback callback,
                                 Bundle extras) {
                try {
                    if (cancellationSignal != null && cancellationSignal.isCanceled()) {
                        callback.onLayoutCancelled();
                        return;
                    }
                    activeAttributes = ensureValidAttributes(newAttributes);
                    PrintDocumentInfo info = new PrintDocumentInfo.Builder(safeJobName + ".pdf")
                            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                            .setPageCount(pages.size())
                            .build();
                    callback.onLayoutFinished(info, true);
                } catch (Exception e) {
                    callback.onLayoutFailed(e.getMessage());
                }
            }

            @Override
            public void onWrite(PageRange[] pageRanges, ParcelFileDescriptor destination,
                                CancellationSignal cancellationSignal, WriteResultCallback callback) {
                if (destination == null) {
                    callback.onWriteFailed("Invalid output destination");
                    return;
                }
                PrintedPdfDocument pdfDocument = null;
                FileOutputStream fos = null;
                try {
                    PrintAttributes attrs = ensureValidAttributes(activeAttributes);
                    pdfDocument = new PrintedPdfDocument(context, attrs);
                    Paint titlePaint = createTitlePaint();
                    Paint bodyPaint = createBodyPaint();
                    Paint linePaint = createDividerPaint();

                    List<PageRange> writtenRanges = new ArrayList<PageRange>();
                    for (int i = 0; i < pages.size(); i++) {
                        if (cancellationSignal != null && cancellationSignal.isCanceled()) {
                            callback.onWriteCancelled();
                            return;
                        }
                        if (!isPageInRange(i, pageRanges)) {
                            continue;
                        }
                        PdfDocument.Page page = pdfDocument.startPage(i);
                        drawPageContent(page.getCanvas(), safeTitle, i, pages.size(),
                                pages.get(i), titlePaint, bodyPaint, linePaint);
                        pdfDocument.finishPage(page);
                        writtenRanges.add(new PageRange(i, i));
                    }

                    fos = new FileOutputStream(destination.getFileDescriptor());
                    pdfDocument.writeTo(fos);
                    fos.flush();

                    PageRange[] resultRanges = writtenRanges.isEmpty()
                            ? new PageRange[]{PageRange.ALL_PAGES}
                            : writtenRanges.toArray(new PageRange[writtenRanges.size()]);
                    callback.onWriteFinished(resultRanges);
                } catch (Throwable t) {
                    callback.onWriteFailed(t.getMessage() != null ? t.getMessage() : t.toString());
                } finally {
                    if (fos != null) {
                        try {
                            fos.close();
                        } catch (IOException ignored) {
                        }
                    }
                    if (pdfDocument != null) {
                        try {
                            pdfDocument.close();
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
            printManager.print(safeJobName, adapter, defaultAttrs);
        } catch (Exception e) {
            showError(context, isHindi
                    ? "प्रिंट शुरू करने में त्रुटि: " + e.getMessage()
                    : "Unable to start print job: " + e.getMessage());
        }
    }

    private static PrintAttributes ensureValidAttributes(PrintAttributes attrs) {
        PrintAttributes.MediaSize mediaSize = (attrs != null && attrs.getMediaSize() != null)
                ? attrs.getMediaSize()
                : PrintAttributes.MediaSize.ISO_A4;
        PrintAttributes.Margins margins = (attrs != null && attrs.getMinMargins() != null)
                ? attrs.getMinMargins()
                : PrintAttributes.Margins.NO_MARGINS;
        PrintAttributes.Builder builder = new PrintAttributes.Builder()
                .setMediaSize(mediaSize)
                .setMinMargins(margins);
        if (attrs != null && attrs.getResolution() != null) {
            builder.setResolution(attrs.getResolution());
        }
        if (attrs != null && attrs.getColorMode() != 0) {
            builder.setColorMode(attrs.getColorMode());
        }
        return builder.build();
    }

    private static boolean isPageInRange(int pageIndex, PageRange[] ranges) {
        if (ranges == null || ranges.length == 0) {
            return true;
        }
        for (int i = 0; i < ranges.length; i++) {
            PageRange r = ranges[i];
            if (r == null) continue;
            if (PageRange.ALL_PAGES.equals(r)
                    || (pageIndex >= r.getStart() && pageIndex <= r.getEnd())) {
                return true;
            }
        }
        return false;
    }

    private static void drawPageContent(Canvas canvas, String title, int pageIdx, int totalPages,
                                        List<String> pageLines, Paint titlePaint,
                                        Paint bodyPaint, Paint linePaint) {
        int x = MARGIN_X;
        int y = 48;
        String header = title + " (" + (pageIdx + 1) + "/" + totalPages + ")";
        canvas.drawText(header, x, y, titlePaint);
        y += 10;
        canvas.drawLine(x, y, canvas.getWidth() - MARGIN_X, y, linePaint);
        y += 22;

        if (pageLines != null) {
            for (int j = 0; j < pageLines.size(); j++) {
                String line = pageLines.get(j);
                if (line != null) {
                    canvas.drawText(line, x, y, bodyPaint);
                }
                y += LINE_HEIGHT;
            }
        }
    }

    private static Paint createTitlePaint() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.BLACK);
        p.setTextSize(14f);
        p.setFakeBoldText(true);
        return p;
    }

    private static Paint createBodyPaint() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.DKGRAY);
        p.setTextSize(10.5f);
        return p;
    }

    private static Paint createDividerPaint() {
        Paint p = new Paint();
        p.setColor(Color.LTGRAY);
        p.setStrokeWidth(1f);
        return p;
    }

    private static List<String> wrapLines(List<String> lines, int maxChars) {
        List<String> out = new ArrayList<String>();
        if (lines == null) return out;
        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            if (raw == null) {
                out.add("");
                continue;
            }
            if (raw.length() <= maxChars) {
                out.add(raw);
            } else {
                int start = 0;
                while (start < raw.length()) {
                    int end = Math.min(raw.length(), start + maxChars);
                    out.add(raw.substring(start, end));
                    start = end;
                }
            }
        }
        return out;
    }

    private static List<List<String>> paginateLines(List<String> lines) {
        List<List<String>> pages = new ArrayList<List<String>>();
        List<String> current = new ArrayList<String>();
        for (int i = 0; i < lines.size(); i++) {
            current.add(lines.get(i));
            if (current.size() >= LINES_PER_PAGE) {
                pages.add(current);
                current = new ArrayList<String>();
            }
        }
        if (!current.isEmpty() || pages.isEmpty()) {
            pages.add(current);
        }
        return pages;
    }

    private static String sanitizeText(String raw, String fallback) {
        if (raw == null || raw.trim().length() == 0) return fallback;
        return raw.trim();
    }

    private static String sanitizeFileBaseName(String raw, String fallback) {
        if (raw == null || raw.trim().length() == 0) return fallback;
        String clean = raw.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
        if (clean.length() == 0 || clean.replace("_", "").length() == 0) {
            return fallback;
        }
        if (clean.length() > 64) {
            clean = clean.substring(0, 64);
        }
        return clean;
    }

    private static boolean isActivityValid(Context context) {
        if (!(context instanceof Activity)) {
            return false;
        }
        Activity activity = (Activity) context;
        if (activity.isFinishing()) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && activity.isDestroyed()) {
            return false;
        }
        return true;
    }

    private static void showError(Context context, String msg) {
        if (context != null) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show();
        }
    }
}
