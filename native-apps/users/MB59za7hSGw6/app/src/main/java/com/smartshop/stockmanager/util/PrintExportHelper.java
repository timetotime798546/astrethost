package com.smartshop.stockmanager.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.print.pdf.PrintedPdfDocument;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class PrintExportHelper {

    public static void printTextDocument(final Context context, final String jobName,
                                         final String title, final List<String> lines) {
        PrintManager printManager = (PrintManager) context.getSystemService(Context.PRINT_SERVICE);
        if (printManager == null) return;

        PrintDocumentAdapter adapter = new PrintDocumentAdapter() {
            private PrintedPdfDocument pdfDocument;
            private final List<List<String>> pages = new ArrayList<List<String>>();
            private static final int LINES_PER_PAGE = 42;

            @Override
            public void onLayout(PrintAttributes oldAttributes, PrintAttributes newAttributes,
                                 CancellationSignal cancellationSignal, LayoutResultCallback callback,
                                 Bundle extras) {
                pdfDocument = new PrintedPdfDocument(context, newAttributes);
                if (cancellationSignal.isCanceled()) {
                    callback.onLayoutCancelled();
                    return;
                }
                pages.clear();
                List<String> current = new ArrayList<String>();
                if (lines != null) {
                    for (int i = 0; i < lines.size(); i++) {
                        current.add(lines.get(i));
                        if (current.size() >= LINES_PER_PAGE) {
                            pages.add(current);
                            current = new ArrayList<String>();
                        }
                    }
                }
                if (!current.isEmpty() || pages.isEmpty()) {
                    pages.add(current);
                }

                PrintDocumentInfo info = new PrintDocumentInfo.Builder(jobName + ".pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(pages.size())
                        .build();
                callback.onLayoutFinished(info, true);
            }

            @Override
            public void onWrite(PageRange[] pageRanges, ParcelFileDescriptor destination,
                                CancellationSignal cancellationSignal, WriteResultCallback callback) {
                Paint titlePaint = new Paint();
                titlePaint.setColor(Color.BLACK);
                titlePaint.setTextSize(15f);
                titlePaint.setFakeBoldText(true);

                Paint bodyPaint = new Paint();
                bodyPaint.setColor(Color.DKGRAY);
                bodyPaint.setTextSize(10.5f);

                Paint linePaint = new Paint();
                linePaint.setColor(Color.LTGRAY);
                linePaint.setStrokeWidth(1f);

                for (int i = 0; i < pages.size(); i++) {
                    if (cancellationSignal.isCanceled()) {
                        callback.onWriteCancelled();
                        pdfDocument.close();
                        pdfDocument = null;
                        return;
                    }
                    PdfDocument.Page page = pdfDocument.startPage(i);
                    Canvas canvas = page.getCanvas();
                    int x = 36;
                    int y = 48;

                    canvas.drawText(title + " (Page " + (i + 1) + "/" + pages.size() + ")", x, y, titlePaint);
                    y += 10;
                    canvas.drawLine(x, y, canvas.getWidth() - 36, y, linePaint);
                    y += 22;

                    List<String> pageLines = pages.get(i);
                    for (int j = 0; j < pageLines.size(); j++) {
                        canvas.drawText(pageLines.get(j), x, y, bodyPaint);
                        y += 16;
                    }
                    pdfDocument.finishPage(page);
                }

                try {
                    pdfDocument.writeTo(new FileOutputStream(destination.getFileDescriptor()));
                } catch (IOException e) {
                    callback.onWriteFailed(e.toString());
                    return;
                } finally {
                    pdfDocument.close();
                    pdfDocument = null;
                }
                callback.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});
            }
        };

        printManager.print(jobName, adapter, new PrintAttributes.Builder().build());
    }
}
