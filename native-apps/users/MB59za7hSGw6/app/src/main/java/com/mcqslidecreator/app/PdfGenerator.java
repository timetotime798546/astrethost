package com.mcqslidecreator.app;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.List;

public class PdfGenerator {

    public interface PdfCallback {
        void onSuccess(File cacheFile, Uri mediaStoreUri);
        void onError(Exception e);
    }

    public static void generatePdf(final Context context, final List<SlidePage> pages, final PdfCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                PdfDocument document = new PdfDocument();
                try {
                    for (int i = 0; i < pages.size(); i++) {
                        // 16:9 Aspect Ratio Landscape PDF Page (1920 x 1080 points)
                        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(1920, 1080, i + 1).create();
                        PdfDocument.Page pdfPage = document.startPage(pageInfo);
                        Canvas canvas = pdfPage.getCanvas();

                        SlidePage pageData = pages.get(i);
                        SlideTemplate template = SlideTemplate.getTemplateById(pageData.getTemplateId());

                        // Draw vector presentation slide canvas
                        SlidePreviewView.drawSlideToCanvas(canvas, pageData, template, i + 1);

                        document.finishPage(pdfPage);
                    }

                    // Save to Cache Directory for sharing
                    File cacheDir = new File(context.getCacheDir(), "pdfs");
                    if (!cacheDir.exists()) {
                        cacheDir.mkdirs();
                    }
                    String filename = "MCQ_Slides_" + System.currentTimeMillis() + ".pdf";
                    File cacheFile = new File(cacheDir, filename);
                    FileOutputStream fos = new FileOutputStream(cacheFile);
                    document.writeTo(fos);
                    fos.close();

                    // Save to Public Downloads via MediaStore
                    Uri mediaUri = null;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ContentValues values = new ContentValues();
                        values.put(MediaStore.MediaColumns.DISPLAY_NAME, filename);
                        values.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
                        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                        mediaUri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                        if (mediaUri != null) {
                            OutputStream os = context.getContentResolver().openOutputStream(mediaUri);
                            if (os != null) {
                                FileOutputStream fosFile = new FileOutputStream(cacheFile);
                                document.writeTo(os);
                                os.close();
                                fosFile.close();
                            }
                        }
                    } else {
                        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                        File publicFile = new File(downloadsDir, filename);
                        FileOutputStream pubFos = new FileOutputStream(publicFile);
                        document.writeTo(pubFos);
                        pubFos.close();
                        mediaUri = Uri.fromFile(publicFile);
                    }

                    document.close();

                    final File finalCacheFile = cacheFile;
                    final Uri finalMediaUri = mediaUri;
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) {
                                callback.onSuccess(finalCacheFile, finalMediaUri);
                            }
                        }
                    });

                } catch (final Exception e) {
                    document.close();
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) {
                                callback.onError(e);
                            }
                        }
                    });
                }
            }
        }).start();
    }
}