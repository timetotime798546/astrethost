package com.krishnaflower.app.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.util.Xml;

import com.krishnaflower.app.data.DatabaseHelper;
import com.krishnaflower.app.model.ShopSettings;

import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class BackupRestoreHelper {

    private static final String DB_NAME = "krishna_flower.db";
    private static final String[] PREF_NAMES = {
            "krishna_flower_shop_settings",
            "krishna_flower_lang_prefs",
            "krishna_flower_license_prefs"
    };

    public static class BackupResult {
        public final boolean success;
        public final String storageLabel;
        public final String displayPath;
        public final int fileCount;
        public final String errorMessage;

        public BackupResult(boolean success, String storageLabel, String displayPath, int fileCount, String errorMessage) {
            this.success = success;
            this.storageLabel = storageLabel != null ? storageLabel : "";
            this.displayPath = displayPath != null ? displayPath : "";
            this.fileCount = fileCount;
            this.errorMessage = errorMessage != null ? errorMessage : "";
        }
    }

    private BackupRestoreHelper() {
    }

    public static String defaultBackupFileName() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US);
        return "KrishnaFlower_Backup_" + sdf.format(new Date()) + ".zip";
    }

    public static String normalizeZipFileName(String rawName) {
        String trimmed = rawName != null ? rawName.trim() : "";
        if (trimmed.length() == 0) {
            return defaultBackupFileName();
        }
        trimmed = trimmed.replaceAll("[\\\\/:*?\"<>|]", "_");
        if (!trimmed.toLowerCase(Locale.US).endsWith(".zip")) {
            trimmed = trimmed + ".zip";
        }
        return trimmed;
    }

    public static BackupResult exportBackupToTreeUri(Context context, Uri treeUri, String rawFileName) {
        if (context == null || treeUri == null) {
            return new BackupResult(false, "", "", 0, "Invalid folder");
        }
        try {
            String fileName = normalizeZipFileName(rawFileName);
            String treeDocId = DocumentsContract.getTreeDocumentId(treeUri);
            Uri parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId);
            Uri createdUri = DocumentsContract.createDocument(
                    context.getContentResolver(),
                    parentDocUri,
                    "application/zip",
                    fileName
            );
            if (createdUri == null) {
                return new BackupResult(false, "", "", 0, "Unable to create ZIP file in selected folder");
            }
            return exportBackupToUri(context, createdUri);
        } catch (Exception e) {
            return new BackupResult(false, "", "", 0, e.getMessage());
        }
    }

    public static BackupResult exportBackupToUri(Context context, Uri destUri) {
        if (context == null || destUri == null) {
            return new BackupResult(false, "", "", 0, "Invalid destination");
        }
        OutputStream os = null;
        try {
            os = context.getContentResolver().openOutputStream(destUri);
            if (os == null) {
                return new BackupResult(false, "", "", 0, "Unable to open destination file");
            }
            int count = writeBackupZip(context, os);
            StorageVolumeHelper.ResolvedStoragePath resolved =
                    StorageVolumeHelper.resolveUriDisplay(context, destUri, queryDisplayName(context, destUri));
            return new BackupResult(true, resolved.storageLabel, resolved.cleanPath, count, "");
        } catch (Exception e) {
            return new BackupResult(false, "", "", 0, e.getMessage());
        } finally {
            closeQuietly(os);
        }
    }

    public static BackupResult exportBackupToFile(Context context, File destFile) {
        if (context == null || destFile == null) {
            return new BackupResult(false, "", "", 0, "Invalid file");
        }
        FileOutputStream fos = null;
        try {
            File parent = destFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            fos = new FileOutputStream(destFile);
            int count = writeBackupZip(context, fos);
            StorageVolumeHelper.ResolvedStoragePath resolved = StorageVolumeHelper.resolveFileDisplay(context, destFile);
            return new BackupResult(true, resolved.storageLabel, resolved.cleanPath, count, "");
        } catch (Exception e) {
            return new BackupResult(false, "", "", 0, e.getMessage());
        } finally {
            closeQuietly(fos);
        }
    }

    private static int writeBackupZip(Context context, OutputStream rawOut) throws IOException {
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
        dbHelper.checkpointAndCloseForBackup();

        ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(rawOut));
        int fileCount = 0;
        try {
            // 1. Metadata manifest
            JSONObject meta = new JSONObject();
            try {
                meta.put("app", "Krishna Flower");
                meta.put("package", "com.krishnaflower.app");
                meta.put("exportedAtMillis", System.currentTimeMillis());
                meta.put("sdkInt", Build.VERSION.SDK_INT);
            } catch (Exception ignored) {
            }
            zos.putNextEntry(new ZipEntry("manifest.json"));
            zos.write(meta.toString().getBytes("UTF-8"));
            zos.closeEntry();
            fileCount++;

            // 2. SQLite database
            File dbFile = context.getDatabasePath(DB_NAME);
            if (dbFile != null && dbFile.exists()) {
                addFileToZip(zos, dbFile, "database/" + DB_NAME);
                fileCount++;
            }

            // 3. SharedPreferences XML files
            File prefsDir = new File(context.getApplicationInfo().dataDir, "shared_prefs");
            for (int i = 0; i < PREF_NAMES.length; i++) {
                File prefFile = new File(prefsDir, PREF_NAMES[i] + ".xml");
                if (prefFile.exists()) {
                    addFileToZip(zos, prefFile, "prefs/" + prefFile.getName());
                    fileCount++;
                }
            }

            // 4. Internal images (logo, QR) & saved bill PDFs/images
            File imagesDir = new File(context.getFilesDir(), "images");
            fileCount += addDirectoryToZip(zos, imagesDir, "files/images");

            File billsDir = new File(context.getFilesDir(), "bills");
            fileCount += addDirectoryToZip(zos, billsDir, "files/bills");

            zos.flush();
        } finally {
            closeQuietly(zos);
        }
        return fileCount;
    }

    public static BackupResult restoreBackupFromFile(Context context, File zipFile) {
        if (context == null || zipFile == null || !zipFile.exists()) {
            return new BackupResult(false, "", "", 0, "Selected backup file not found");
        }
        try {
            BackupResult res = restoreBackupFromZipFile(context, zipFile);
            StorageVolumeHelper.ResolvedStoragePath resolved = StorageVolumeHelper.resolveFileDisplay(context, zipFile);
            return new BackupResult(res.success, resolved.storageLabel, resolved.cleanPath, res.fileCount, res.errorMessage);
        } catch (Exception e) {
            return new BackupResult(false, "", "", 0, e.getMessage());
        }
    }

    public static BackupResult restoreBackupFromUri(Context context, Uri sourceUri) {
        if (context == null || sourceUri == null) {
            return new BackupResult(false, "", "", 0, "Invalid backup file");
        }
        InputStream is = null;
        File tempZip = null;
        try {
            is = context.getContentResolver().openInputStream(sourceUri);
            if (is == null) {
                return new BackupResult(false, "", "", 0, "Unable to read backup file");
            }
            tempZip = new File(context.getCacheDir(), "restore_tmp_" + System.currentTimeMillis() + ".zip");
            copyStreamToFile(is, tempZip);
            BackupResult res = restoreBackupFromZipFile(context, tempZip);
            StorageVolumeHelper.ResolvedStoragePath resolved =
                    StorageVolumeHelper.resolveUriDisplay(context, sourceUri, queryDisplayName(context, sourceUri));
            return new BackupResult(res.success, resolved.storageLabel, resolved.cleanPath, res.fileCount, res.errorMessage);
        } catch (Exception e) {
            return new BackupResult(false, "", "", 0, e.getMessage());
        } finally {
            closeQuietly(is);
            if (tempZip != null && tempZip.exists()) {
                tempZip.delete();
            }
        }
    }

    private static BackupResult restoreBackupFromZipFile(Context context, File zipFile) throws IOException {
        // Validate zip has at least one Krishna Flower entry
        boolean hasKnownEntry = false;
        ZipInputStream checkZis = new ZipInputStream(new BufferedInputStream(new FileInputStream(zipFile)));
        try {
            ZipEntry entry;
            while ((entry = checkZis.getNextEntry()) != null) {
                String name = entry.getName();
                if (name.startsWith("database/") || name.startsWith("prefs/") || "manifest.json".equals(name)) {
                    hasKnownEntry = true;
                    break;
                }
            }
        } finally {
            closeQuietly(checkZis);
        }

        if (!hasKnownEntry) {
            return new BackupResult(false, "", "", 0, "Selected file is not a valid Krishna Flower backup ZIP");
        }

        DatabaseHelper.getInstance(context).checkpointAndCloseForBackup();

        File dbDest = context.getDatabasePath(DB_NAME);
        File dbParent = dbDest.getParentFile();
        if (dbParent != null && !dbParent.exists()) {
            dbParent.mkdirs();
        }
        // Remove stale journal/wal/shm files before replacing DB
        deleteIfExists(new File(dbDest.getAbsolutePath() + "-wal"));
        deleteIfExists(new File(dbDest.getAbsolutePath() + "-shm"));
        deleteIfExists(new File(dbDest.getAbsolutePath() + "-journal"));

        File filesRoot = context.getFilesDir();
        int restoredCount = 0;

        ZipInputStream zis = new ZipInputStream(new BufferedInputStream(new FileInputStream(zipFile)));
        try {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                if (name.contains("..")) {
                    continue; // Zip-slip protection
                }

                if (("database/" + DB_NAME).equals(name)) {
                    writeEntryToFile(zis, dbDest);
                    restoredCount++;
                } else if (name.startsWith("prefs/") && name.endsWith(".xml")) {
                    String prefFileName = new File(name).getName();
                    String prefName = prefFileName.substring(0, prefFileName.length() - 4);
                    File tmpPref = new File(context.getCacheDir(), prefFileName);
                    writeEntryToFile(zis, tmpPref);
                    applyXmlToSharedPreferences(context, prefName, tmpPref);
                    tmpPref.delete();
                    restoredCount++;
                } else if (name.startsWith("files/images/") || name.startsWith("files/bills/")) {
                    String rel = name.substring("files/".length());
                    File outFile = new File(filesRoot, rel);
                    File canonicalFiles = filesRoot.getCanonicalPath() != null ? filesRoot : filesRoot;
                    if (outFile.getCanonicalPath().startsWith(canonicalFiles.getCanonicalPath())) {
                        writeEntryToFile(zis, outFile);
                        restoredCount++;
                    }
                }
            }
        } finally {
            closeQuietly(zis);
        }

        // Re-map logo/QR image paths to current app's filesDir/images/<filename> (cross-device restore safe)
        remapRestoredImagePaths(context);

        return new BackupResult(true, "", zipFile.getName(), restoredCount, "");
    }

    private static void remapRestoredImagePaths(Context context) {
        DatabaseHelper db = DatabaseHelper.getInstance(context);
        ShopSettings s = db.getShopSettings();
        boolean changed = false;

        if (s.getLogoPath().length() > 0) {
            File f = new File(s.getLogoPath());
            if (!f.exists()) {
                File remapped = new File(new File(context.getFilesDir(), "images"), f.getName());
                if (remapped.exists()) {
                    s.setLogoPath(remapped.getAbsolutePath());
                    changed = true;
                } else {
                    s.setLogoPath("");
                    changed = true;
                }
            }
        }
        if (s.getQrImagePath().length() > 0) {
            File f = new File(s.getQrImagePath());
            if (!f.exists()) {
                File remapped = new File(new File(context.getFilesDir(), "images"), f.getName());
                if (remapped.exists()) {
                    s.setQrImagePath(remapped.getAbsolutePath());
                    changed = true;
                } else {
                    s.setQrImagePath("");
                    changed = true;
                }
            }
        }
        if (changed) {
            db.saveShopSettings(s);
        }
    }

    private static void applyXmlToSharedPreferences(Context context, String prefName, File xmlFile) {
        SharedPreferences prefs = context.getSharedPreferences(prefName, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();

        FileInputStream fis = null;
        try {
            fis = new FileInputStream(xmlFile);
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(fis, "UTF-8");

            int eventType = parser.getEventType();
            String currentTag = null;
            String currentKey = null;
            boolean stringValueWritten = false;
            Set<String> currentSet = null;

            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG) {
                    currentTag = parser.getName();
                    if ("string".equals(currentTag)) {
                        currentKey = parser.getAttributeValue(null, "name");
                        stringValueWritten = false;
                    } else if ("int".equals(currentTag)) {
                        String key = parser.getAttributeValue(null, "name");
                        String val = parser.getAttributeValue(null, "value");
                        if (key != null && val != null) editor.putInt(key, Integer.parseInt(val));
                    } else if ("long".equals(currentTag)) {
                        String key = parser.getAttributeValue(null, "name");
                        String val = parser.getAttributeValue(null, "value");
                        if (key != null && val != null) editor.putLong(key, Long.parseLong(val));
                    } else if ("float".equals(currentTag)) {
                        String key = parser.getAttributeValue(null, "name");
                        String val = parser.getAttributeValue(null, "value");
                        if (key != null && val != null) editor.putFloat(key, Float.parseFloat(val));
                    } else if ("boolean".equals(currentTag)) {
                        String key = parser.getAttributeValue(null, "name");
                        String val = parser.getAttributeValue(null, "value");
                        if (key != null && val != null) editor.putBoolean(key, Boolean.parseBoolean(val));
                    } else if ("set".equals(currentTag)) {
                        currentKey = parser.getAttributeValue(null, "name");
                        currentSet = new HashSet<String>();
                    }
                } else if (eventType == XmlPullParser.TEXT) {
                    if ("string".equals(currentTag) && currentSet != null) {
                        currentSet.add(parser.getText());
                    } else if ("string".equals(currentTag) && currentKey != null) {
                        editor.putString(currentKey, parser.getText());
                        stringValueWritten = true;
                    }
                } else if (eventType == XmlPullParser.END_TAG) {
                    String endName = parser.getName();
                    if ("string".equals(endName)) {
                        if (currentSet == null) {
                            if (currentKey != null && !stringValueWritten) {
                                // Empty <string name="..."></string>
                                editor.putString(currentKey, "");
                            }
                            currentKey = null;
                            stringValueWritten = false;
                        }
                    } else if ("set".equals(endName) && currentKey != null && currentSet != null) {
                        editor.putStringSet(currentKey, currentSet);
                        currentSet = null;
                        currentKey = null;
                    }
                    currentTag = null;
                }
                eventType = parser.next();
            }
            editor.commit();
        } catch (Exception ignored) {
        } finally {
            closeQuietly(fis);
        }
    }

    public static String queryDisplayName(Context context, Uri uri) {
        if (uri == null) return "";
        String displayName = "";
        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    displayName = cursor.getString(idx);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return displayName != null ? displayName : "";
    }

    public static String resolveDisplayPath(Context context, Uri uri) {
        StorageVolumeHelper.ResolvedStoragePath resolved =
                StorageVolumeHelper.resolveUriDisplay(context, uri, queryDisplayName(context, uri));
        return resolved.storageLabel + ": " + resolved.cleanPath;
    }

    private static int addDirectoryToZip(ZipOutputStream zos, File dir, String zipPrefix) throws IOException {
        if (dir == null || !dir.exists() || !dir.isDirectory()) {
            return 0;
        }
        File[] children = dir.listFiles();
        if (children == null) return 0;
        int count = 0;
        for (int i = 0; i < children.length; i++) {
            File child = children[i];
            if (child.isFile()) {
                addFileToZip(zos, child, zipPrefix + "/" + child.getName());
                count++;
            }
        }
        return count;
    }

    private static void addFileToZip(ZipOutputStream zos, File file, String entryName) throws IOException {
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(file);
            zos.putNextEntry(new ZipEntry(entryName));
            byte[] buf = new byte[4096];
            int len;
            while ((len = fis.read(buf)) > 0) {
                zos.write(buf, 0, len);
            }
            zos.closeEntry();
        } finally {
            closeQuietly(fis);
        }
    }

    private static void writeEntryToFile(ZipInputStream zis, File destFile) throws IOException {
        File parent = destFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(destFile);
            byte[] buf = new byte[4096];
            int len;
            while ((len = zis.read(buf)) > 0) {
                fos.write(buf, 0, len);
            }
            fos.flush();
        } finally {
            closeQuietly(fos);
        }
    }

    private static void copyStreamToFile(InputStream in, File dest) throws IOException {
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(dest);
            byte[] buf = new byte[4096];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            out.flush();
        } finally {
            closeQuietly(out);
        }
    }

    private static void deleteIfExists(File f) {
        if (f != null && f.exists()) {
            f.delete();
        }
    }

    private static void closeQuietly(InputStream is) {
        if (is != null) {
            try {
                is.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static void closeQuietly(OutputStream os) {
        if (os != null) {
            try {
                os.close();
            } catch (IOException ignored) {
            }
        }
    }
}
