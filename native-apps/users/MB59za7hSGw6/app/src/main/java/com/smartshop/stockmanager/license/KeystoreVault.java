package com.smartshop.stockmanager.license;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.KeyPairGeneratorSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.util.Calendar;
import java.util.Date;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.security.auth.x500.X500Principal;

/**
 * Android Keystore-backed encrypted persistence vault for trial & activation records.
 * - API 23+ (Android 6-14): Hardware/Keystore AES-256-GCM.
 * - API 21-22 (Android 5.0-5.1): Keystore RSA-2048 wrapped AES-256-CBC + HMAC-SHA256.
 * Stores mirrored encrypted blobs in internal filesDir (not cacheDir) and dedicated SharedPreferences.
 */
public class KeystoreVault {

    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String ALIAS_AES_M = "SmartShopHisabAesKeyV1";
    private static final String ALIAS_RSA_LEGACY = "SmartShopHisabRsaKeyV1";
    private static final String PREFS_VAULT = "smart_shop_license_vault";
    private static final String PREF_WRAPPED_LEGACY_AES = "wrapped_legacy_aes_v1";
    private static final String DIR_VAULT = ".sys_cfg";
    private static final int GCM_IV_LEN = 12;
    private static final int GCM_TAG_BITS = 128;

    public static synchronized boolean encryptAndStore(
            Context context, String fileName, String prefKey, byte[] plainData) {
        if (context == null || plainData == null) {
            return false;
        }
        try {
            byte[] encrypted = encrypt(context.getApplicationContext(), plainData);
            if (encrypted == null) {
                return false;
            }
            String encoded = Base64.encodeToString(encrypted, Base64.NO_WRAP);

            // Persist to internal files directory (survives ordinary cache clears)
            writeVaultFile(context.getApplicationContext(), fileName, encoded);

            // Mirror in dedicated SharedPreferences
            SharedPreferences prefs = context.getApplicationContext()
                    .getSharedPreferences(PREFS_VAULT, Context.MODE_PRIVATE);
            prefs.edit().putString(prefKey, encoded).commit();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static synchronized byte[] loadAndDecrypt(
            Context context, String fileName, String prefKey) {
        if (context == null) {
            return null;
        }
        Context appCtx = context.getApplicationContext();

        String fromFile = readVaultFile(appCtx, fileName);
        if (fromFile != null && fromFile.length() > 0) {
            byte[] dec = tryDecodeAndDecrypt(appCtx, fromFile);
            if (dec != null) {
                return dec;
            }
        }

        SharedPreferences prefs = appCtx.getSharedPreferences(PREFS_VAULT, Context.MODE_PRIVATE);
        String fromPrefs = prefs.getString(prefKey, null);
        if (fromPrefs != null && fromPrefs.length() > 0) {
            byte[] dec = tryDecodeAndDecrypt(appCtx, fromPrefs);
            if (dec != null) {
                // Repair missing/damaged file mirror silently
                writeVaultFile(appCtx, fileName, fromPrefs);
                return dec;
            }
        }
        return null;
    }

    private static byte[] tryDecodeAndDecrypt(Context appCtx, String base64Blob) {
        try {
            byte[] raw = Base64.decode(base64Blob, Base64.NO_WRAP);
            return decrypt(appCtx, raw);
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] encrypt(Context appCtx, byte[] plain) throws Exception {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            SecretKey key = Api23KeyHelper.getOrCreateAesKey();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] iv = cipher.getIV();
            byte[] ct = cipher.doFinal(plain);
            byte[] out = new byte[1 + iv.length + ct.length];
            out[0] = 2; // Format v2: AES-GCM
            System.arraycopy(iv, 0, out, 1, iv.length);
            System.arraycopy(ct, 0, out, 1 + iv.length, ct.length);
            return out;
        }
        return encryptLegacyApi21(appCtx, plain);
    }

    private static byte[] decrypt(Context appCtx, byte[] blob) throws Exception {
        if (blob == null || blob.length < 2) {
            return null;
        }
        byte format = blob[0];
        if (format == 2 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (blob.length <= 1 + GCM_IV_LEN) return null;
            SecretKey key = Api23KeyHelper.getOrCreateAesKey();
            byte[] iv = new byte[GCM_IV_LEN];
            System.arraycopy(blob, 1, iv, 0, GCM_IV_LEN);
            int ctLen = blob.length - 1 - GCM_IV_LEN;
            byte[] ct = new byte[ctLen];
            System.arraycopy(blob, 1 + GCM_IV_LEN, ct, 0, ctLen);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            return cipher.doFinal(ct);
        } else if (format == 1) {
            return decryptLegacyApi21(appCtx, blob);
        }
        return null;
    }

    private static final class Api23KeyHelper {
        static SecretKey getOrCreateAesKey() throws Exception {
            KeyStore ks = KeyStore.getInstance(KEYSTORE_PROVIDER);
            ks.load(null);
            if (ks.containsAlias(ALIAS_AES_M)) {
                KeyStore.Entry entry = ks.getEntry(ALIAS_AES_M, null);
                if (entry instanceof KeyStore.SecretKeyEntry) {
                    return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
                }
            }
            KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    ALIAS_AES_M,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build();
            kg.init(spec);
            return kg.generateKey();
        }
    }

    // ==================== API 21-22 LEGACY KEYSTORE FALLBACK ====================

    private static byte[] encryptLegacyApi21(Context appCtx, byte[] plain) throws Exception {
        byte[] master = getOrCreateWrappedMasterKeyLegacy(appCtx);
        byte[] encKey = new byte[32];
        byte[] macKey = new byte[32];
        System.arraycopy(master, 0, encKey, 0, 32);
        System.arraycopy(master, 32, macKey, 0, 32);

        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(encKey, "AES"), new IvParameterSpec(iv));
        byte[] ct = c.doFinal(plain);

        Mac hmac = Mac.getInstance("HmacSHA256");
        hmac.init(new SecretKeySpec(macKey, "HmacSHA256"));
        hmac.update(iv);
        hmac.update(ct);
        byte[] tag = hmac.doFinal();

        byte[] out = new byte[1 + 16 + 32 + ct.length];
        out[0] = 1; // Format v1: Legacy RSA-wrapped AES-CBC + HMAC-SHA256
        System.arraycopy(iv, 0, out, 1, 16);
        System.arraycopy(tag, 0, out, 17, 32);
        System.arraycopy(ct, 0, out, 49, ct.length);
        return out;
    }

    private static byte[] decryptLegacyApi21(Context appCtx, byte[] blob) throws Exception {
        if (blob.length <= 49) return null;
        byte[] master = getOrCreateWrappedMasterKeyLegacy(appCtx);
        byte[] encKey = new byte[32];
        byte[] macKey = new byte[32];
        System.arraycopy(master, 0, encKey, 0, 32);
        System.arraycopy(master, 32, macKey, 0, 32);

        byte[] iv = new byte[16];
        byte[] tag = new byte[32];
        int ctLen = blob.length - 49;
        byte[] ct = new byte[ctLen];
        System.arraycopy(blob, 1, iv, 0, 16);
        System.arraycopy(blob, 17, tag, 0, 32);
        System.arraycopy(blob, 49, ct, 0, ctLen);

        Mac hmac = Mac.getInstance("HmacSHA256");
        hmac.init(new SecretKeySpec(macKey, "HmacSHA256"));
        hmac.update(iv);
        hmac.update(ct);
        byte[] expected = hmac.doFinal();
        if (!constantTimeEquals(tag, expected)) {
            return null;
        }

        Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(encKey, "AES"), new IvParameterSpec(iv));
        return c.doFinal(ct);
    }

    @SuppressWarnings("deprecation")
    private static byte[] getOrCreateWrappedMasterKeyLegacy(Context appCtx) throws Exception {
        KeyStore ks = KeyStore.getInstance(KEYSTORE_PROVIDER);
        ks.load(null);
        if (!ks.containsAlias(ALIAS_RSA_LEGACY)) {
            Calendar start = Calendar.getInstance();
            Calendar end = Calendar.getInstance();
            end.add(Calendar.YEAR, 30);
            KeyPairGeneratorSpec spec = new KeyPairGeneratorSpec.Builder(appCtx)
                    .setAlias(ALIAS_RSA_LEGACY)
                    .setSubject(new X500Principal("CN=SmartShopHisabKitab"))
                    .setSerialNumber(BigInteger.ONE)
                    .setStartDate(start.getTime())
                    .setEndDate(end.getTime())
                    .build();
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA", KEYSTORE_PROVIDER);
            kpg.initialize(spec);
            kpg.generateKeyPair();
        }

        SharedPreferences prefs = appCtx.getSharedPreferences(PREFS_VAULT, Context.MODE_PRIVATE);
        String wrappedB64 = prefs.getString(PREF_WRAPPED_LEGACY_AES, null);
        if (wrappedB64 != null && wrappedB64.length() > 0) {
            try {
                byte[] wrapped = Base64.decode(wrappedB64, Base64.NO_WRAP);
                PrivateKey priv = (PrivateKey) ks.getKey(ALIAS_RSA_LEGACY, null);
                Cipher rsa = Cipher.getInstance("RSA/ECB/PKCS1Padding");
                rsa.init(Cipher.DECRYPT_MODE, priv);
                byte[] unwrapped = rsa.doFinal(wrapped);
                if (unwrapped != null && unwrapped.length == 64) {
                    return unwrapped;
                }
            } catch (Exception ignored) {
            }
        }

        byte[] freshMaster = new byte[64];
        new SecureRandom().nextBytes(freshMaster);
        PublicKey pub = ks.getCertificate(ALIAS_RSA_LEGACY).getPublicKey();
        Cipher rsa = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        rsa.init(Cipher.ENCRYPT_MODE, pub);
        byte[] wrapped = rsa.doFinal(freshMaster);
        prefs.edit().putString(PREF_WRAPPED_LEGACY_AES, Base64.encodeToString(wrapped, Base64.NO_WRAP)).commit();
        return freshMaster;
    }

    private static boolean constantTimeEquals(byte[] a, byte[] b) {
        if (a == null || b == null || a.length != b.length) return false;
        int diff = 0;
        for (int i = 0; i < a.length; i++) {
            diff |= (a[i] ^ b[i]);
        }
        return diff == 0;
    }

    private static void writeVaultFile(Context appCtx, String fileName, String content) {
        FileOutputStream fos = null;
        try {
            File dir = new File(appCtx.getFilesDir(), DIR_VAULT);
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            File f = new File(dir, fileName);
            fos = new FileOutputStream(f);
            fos.write(content.getBytes("UTF-8"));
            fos.flush();
        } catch (Exception ignored) {
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static String readVaultFile(Context appCtx, String fileName) {
        File dir = new File(appCtx.getFilesDir(), DIR_VAULT);
        File f = new File(dir, fileName);
        if (!f.exists() || f.length() <= 0 || f.length() > 65536) {
            return null;
        }
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(f);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[1024];
            int n;
            while ((n = fis.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            return new String(baos.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return null;
        } finally {
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException ignored) {
                }
            }
        }
    }
}
