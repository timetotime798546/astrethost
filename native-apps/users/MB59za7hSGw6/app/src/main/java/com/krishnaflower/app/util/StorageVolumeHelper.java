package com.krishnaflower.app.util;

import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.provider.DocumentsContract;

import androidx.core.content.ContextCompat;

import com.krishnaflower.app.R;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class StorageVolumeHelper {

    public static class StorageOption {
        public final String volumeId; // "primary" or SD UUID like "9016-4EF8"
        public final boolean isSdCard;
        public final String displayName;
        public final File rootDir;
        public final File appBackupDir;

        public StorageOption(String volumeId, boolean isSdCard, String displayName, File rootDir, File appBackupDir) {
            this.volumeId = volumeId;
            this.isSdCard = isSdCard;
            this.displayName = displayName;
            this.rootDir = rootDir;
            this.appBackupDir = appBackupDir;
        }
    }

    public static class ResolvedStoragePath {
        public final String storageLabel;
        public final String cleanPath;
        public final boolean isSdCard;

        public ResolvedStoragePath(String storageLabel, String cleanPath, boolean isSdCard) {
            this.storageLabel = storageLabel;
            this.cleanPath = cleanPath;
            this.isSdCard = isSdCard;
        }
    }

    private StorageVolumeHelper() {
    }

    public static List<StorageOption> detectStorageVolumes(Context context) {
        Map<String, StorageOption> map = new LinkedHashMap<String, StorageOption>();

        File internalRoot = Environment.getExternalStorageDirectory();
        if (internalRoot == null) {
            internalRoot = new File("/storage/emulated/0");
        }
        File internalAppBackup = context.getExternalFilesDir("Backups");
        if (internalAppBackup == null) {
            internalAppBackup = new File(context.getFilesDir(), "backups");
        }
        map.put("primary", new StorageOption(
                "primary",
                false,
                context.getString(R.string.storage_internal_label),
                internalRoot,
                internalAppBackup
        ));

        // 1. Inspect ContextCompat.getExternalFilesDirs (works reliably API 21-34 for SD cards)
        File[] extDirs = ContextCompat.getExternalFilesDirs(context, null);
        if (extDirs != null) {
            for (int i = 0; i < extDirs.length; i++) {
                File appDir = extDirs[i];
                if (appDir == null) continue;
                String abs = appDir.getAbsolutePath();
                int androidIdx = abs.indexOf("/Android/");
                if (androidIdx <= 0) continue;
                String rootPath = abs.substring(0, androidIdx);
                File root = new File(rootPath);
                if (!root.exists()) continue;

                if (rootPath.equals(internalRoot.getAbsolutePath()) || rootPath.contains("/emulated/")) {
                    continue;
                }
                String volId = root.getName();
                if (!map.containsKey(volId)) {
                    File sdAppBackup = new File(appDir, "Backups");
                    map.put(volId, new StorageOption(
                            volId,
                            true,
                            context.getString(R.string.storage_sd_card_label) + " (" + volId + ")",
                            root,
                            sdAppBackup
                    ));
                }
            }
        }

        // 2. Inspect StorageManager volumes (API 24+) as additional SD Card detector
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                StorageManager sm = (StorageManager) context.getSystemService(Context.STORAGE_SERVICE);
                if (sm != null) {
                    List<StorageVolume> volumes = sm.getStorageVolumes();
                    for (int i = 0; i < volumes.size(); i++) {
                        StorageVolume vol = volumes.get(i);
                        if (vol == null || !vol.isRemovable()) continue;
                        if (!Environment.MEDIA_MOUNTED.equals(vol.getState())
                                && !Environment.MEDIA_MOUNTED_READ_ONLY.equals(vol.getState())) {
                            continue;
                        }
                        File dir = extractVolumeDirectory(vol);
                        String uuid = vol.getUuid();
                        if (dir == null && uuid != null && uuid.length() > 0) {
                            File candidate = new File("/storage/" + uuid);
                            if (candidate.exists()) {
                                dir = candidate;
                            }
                        }
                        if (dir != null) {
                            String volId = (uuid != null && uuid.length() > 0) ? uuid : dir.getName();
                            if (!map.containsKey(volId)) {
                                File sdBackup = new File(dir, "Android/data/" + context.getPackageName() + "/files/Backups");
                                map.put(volId, new StorageOption(
                                        volId,
                                        true,
                                        context.getString(R.string.storage_sd_card_label) + " (" + volId + ")",
                                        dir,
                                        sdBackup
                                ));
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }

        return new ArrayList<StorageOption>(map.values());
    }

    private static File extractVolumeDirectory(StorageVolume vol) {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                return vol.getDirectory();
            } catch (Exception ignored) {
            }
        }
        try {
            Method m = vol.getClass().getMethod("getPathFile");
            Object res = m.invoke(vol);
            if (res instanceof File) {
                return (File) res;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static List<File> listDirectoryEntries(File dir, final boolean includeZipFiles) {
        List<File> dirs = new ArrayList<File>();
        List<File> zips = new ArrayList<File>();
        if (dir == null || !dir.exists() || !dir.isDirectory()) {
            return dirs;
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return dirs;
        }
        for (int i = 0; i < children.length; i++) {
            File f = children[i];
            if (f == null || f.getName().startsWith(".")) {
                continue;
            }
            if (f.isDirectory()) {
                dirs.add(f);
            } else if (includeZipFiles && f.isFile() && f.getName().toLowerCase(Locale.US).endsWith(".zip")) {
                zips.add(f);
            }
        }
        Comparator<File> byName = new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        };
        Collections.sort(dirs, byName);
        Collections.sort(zips, byName);

        List<File> combined = new ArrayList<File>(dirs.size() + zips.size());
        combined.addAll(dirs);
        combined.addAll(zips);
        return combined;
    }

    public static boolean isDirectoryDirectlyWritable(File dir) {
        if (dir == null) return false;
        try {
            if (!dir.exists()) {
                if (!dir.mkdirs()) {
                    return false;
                }
            }
            if (!dir.isDirectory() || !dir.canWrite()) {
                return false;
            }
            File probe = new File(dir, ".kf_probe_" + System.currentTimeMillis());
            if (probe.createNewFile()) {
                probe.delete();
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public static Uri buildInitialDocumentUri(Context context, File targetDir) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || targetDir == null) {
            return null;
        }
        try {
            String abs = targetDir.getAbsolutePath();
            List<StorageOption> vols = detectStorageVolumes(context);
            for (int i = 0; i < vols.size(); i++) {
                StorageOption opt = vols.get(i);
                String rootAbs = opt.rootDir.getAbsolutePath();
                if (abs.equals(rootAbs) || abs.startsWith(rootAbs + "/")) {
                    String rel = abs.length() > rootAbs.length() ? abs.substring(rootAbs.length() + 1) : "";
                    String docId = opt.volumeId + ":" + rel;
                    return DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", docId);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static ResolvedStoragePath resolveFileDisplay(Context context, File file) {
        if (file == null) {
            return new ResolvedStoragePath(context.getString(R.string.storage_internal_label), "", false);
        }
        String abs = file.getAbsolutePath();
        List<StorageOption> vols = detectStorageVolumes(context);
        for (int i = 0; i < vols.size(); i++) {
            StorageOption opt = vols.get(i);
            String rootAbs = opt.rootDir.getAbsolutePath();
            if (opt.isSdCard && (abs.equals(rootAbs) || abs.startsWith(rootAbs + "/"))) {
                return new ResolvedStoragePath(context.getString(R.string.storage_sd_card_label), abs, true);
            }
        }
        return new ResolvedStoragePath(context.getString(R.string.storage_internal_label), abs, false);
    }

    public static ResolvedStoragePath resolveUriDisplay(Context context, Uri uri, String fallbackName) {
        if (uri == null) {
            return new ResolvedStoragePath(context.getString(R.string.storage_internal_label), fallbackName != null ? fallbackName : "", false);
        }
        String authority = uri.getAuthority();
        String lastSeg = uri.getLastPathSegment();
        if ("com.android.externalstorage.documents".equals(authority) && lastSeg != null && lastSeg.contains(":")) {
            int colon = lastSeg.indexOf(':');
            String volId = lastSeg.substring(0, colon);
            String rel = lastSeg.substring(colon + 1);
            if ("primary".equalsIgnoreCase(volId) || "home".equalsIgnoreCase(volId)) {
                String prefix = "home".equalsIgnoreCase(volId) ? "/storage/emulated/0/Documents/" : "/storage/emulated/0/";
                String full = rel.length() > 0 ? prefix + rel : "/storage/emulated/0";
                return new ResolvedStoragePath(context.getString(R.string.storage_internal_label), full, false);
            } else {
                String full = rel.length() > 0 ? "/storage/" + volId + "/" + rel : "/storage/" + volId;
                return new ResolvedStoragePath(context.getString(R.string.storage_sd_card_label), full, true);
            }
        }
        if (fallbackName != null && fallbackName.length() > 0) {
            return new ResolvedStoragePath(context.getString(R.string.storage_internal_label), fallbackName, false);
        }
        return new ResolvedStoragePath(context.getString(R.string.storage_internal_label), uri.toString(), false);
    }
}
