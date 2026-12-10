package com.dukantawave.app.util;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

public class ShopFileProvider extends ContentProvider {

    private static final String PATH_PDFS = "pdfs";
    private static final String PATH_FILES = "files";

    public static String getAuthority(Context context) {
        return context.getPackageName() + ".fileprovider";
    }

    public static File getPdfDirectory(Context context) {
        File dir = new File(context.getFilesDir(), PATH_PDFS);
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    public static Uri getUriForFile(Context context, File file) {
        if (context == null || file == null) {
            throw new IllegalArgumentException("Context and file must not be null");
        }
        String segment = PATH_PDFS;
        try {
            File pdfRoot = getPdfDirectory(context);
            File filesRoot = context.getFilesDir();
            String canonicalFile = file.getCanonicalPath();
            String canonicalPdfRoot = pdfRoot.getCanonicalPath();
            String canonicalFilesRoot = filesRoot.getCanonicalPath();
            if (canonicalFile.startsWith(canonicalPdfRoot + File.separator)) {
                segment = PATH_PDFS;
            } else if (canonicalFile.startsWith(canonicalFilesRoot + File.separator)) {
                segment = PATH_FILES;
            }
        } catch (IOException ignored) {
        }
        return new Uri.Builder()
                .scheme("content")
                .authority(getAuthority(context))
                .appendPath(segment)
                .appendPath(file.getName())
                .build();
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        File file = resolveFile(uri);
        if (projection == null) {
            projection = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        }
        String[] cols = new String[projection.length];
        Object[] values = new Object[projection.length];
        int i = 0;
        for (int p = 0; p < projection.length; p++) {
            String col = projection[p];
            if (OpenableColumns.DISPLAY_NAME.equals(col)) {
                cols[i] = OpenableColumns.DISPLAY_NAME;
                values[i++] = file != null ? file.getName() : "document.pdf";
            } else if (OpenableColumns.SIZE.equals(col)) {
                cols[i] = OpenableColumns.SIZE;
                values[i++] = (file != null && file.exists()) ? file.length() : 0L;
            }
        }
        String[] finalCols = new String[i];
        Object[] finalVals = new Object[i];
        System.arraycopy(cols, 0, finalCols, 0, i);
        System.arraycopy(values, 0, finalVals, 0, i);

        MatrixCursor cursor = new MatrixCursor(finalCols, 1);
        cursor.addRow(finalVals);
        return cursor;
    }

    @Override
    public String getType(Uri uri) {
        File file = resolveFile(uri);
        if (file != null) {
            String lower = file.getName().toLowerCase(java.util.Locale.US);
            if (lower.endsWith(".pdf")) {
                return "application/pdf";
            }
            if (lower.endsWith(".png")) {
                return "image/png";
            }
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                return "image/jpeg";
            }
            if (lower.endsWith(".webp")) {
                return "image/webp";
            }
        }
        return "application/octet-stream";
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = resolveFile(uri);
        if (file == null || !file.exists()) {
            throw new FileNotFoundException("File not found for URI: " + uri);
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Insert not supported");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        File file = resolveFile(uri);
        if (file != null && file.exists() && file.delete()) {
            return 1;
        }
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Update not supported");
    }

    private File resolveFile(Uri uri) {
        Context ctx = getContext();
        if (ctx == null || uri == null) return null;
        java.util.List<String> segments = uri.getPathSegments();
        if (segments == null || segments.size() != 2) {
            return null;
        }
        String bucket = segments.get(0);
        String fileName = segments.get(1);
        if (fileName == null || fileName.contains("..") || fileName.contains("/")) {
            return null;
        }
        File root;
        if (PATH_PDFS.equals(bucket)) {
            root = getPdfDirectory(ctx);
        } else if (PATH_FILES.equals(bucket)) {
            root = ctx.getFilesDir();
        } else {
            return null;
        }
        File target = new File(root, fileName);
        try {
            if (!target.getCanonicalPath().startsWith(root.getCanonicalPath() + File.separator)) {
                return null;
            }
        } catch (IOException e) {
            return null;
        }
        return target;
    }
}
