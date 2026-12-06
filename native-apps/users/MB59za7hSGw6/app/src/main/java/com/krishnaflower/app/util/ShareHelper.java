package com.krishnaflower.app.util;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.krishnaflower.app.R;

import java.io.File;

public final class ShareHelper {

    public static final String FILE_PROVIDER_AUTHORITY = "com.krishnaflower.app.fileprovider";

    private ShareHelper() {
    }

    public static void shareFileOnWhatsApp(Context context, File file, String mimeType, String customerPhone, String captionText) {
        if (file == null || !file.exists()) {
            Toast.makeText(context, R.string.err_file_not_found, Toast.LENGTH_SHORT).show();
            return;
        }
        Uri contentUri = FileProvider.getUriForFile(context, FILE_PROVIDER_AUTHORITY, file);

        String targetPkg = findInstalledWhatsAppPackage(context);
        if (targetPkg != null) {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(mimeType);
            intent.putExtra(Intent.EXTRA_STREAM, contentUri);
            intent.putExtra(Intent.EXTRA_TEXT, captionText);
            intent.setPackage(targetPkg);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            String normalizedJid = formatWhatsAppJid(customerPhone);
            if (normalizedJid != null) {
                intent.putExtra("jid", normalizedJid);
            }

            try {
                context.startActivity(intent);
                return;
            } catch (Exception ignored) {
                // Fallback to general share sheet if direct WhatsApp launch fails
            }
        }
        shareGeneral(context, file, mimeType, captionText);
    }

    public static void shareGeneral(Context context, File file, String mimeType, String captionText) {
        if (file == null || !file.exists()) {
            Toast.makeText(context, R.string.err_file_not_found, Toast.LENGTH_SHORT).show();
            return;
        }
        Uri contentUri = FileProvider.getUriForFile(context, FILE_PROVIDER_AUTHORITY, file);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType(mimeType);
        intent.putExtra(Intent.EXTRA_STREAM, contentUri);
        intent.putExtra(Intent.EXTRA_TEXT, captionText);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        Intent chooser = Intent.createChooser(intent, context.getString(R.string.share_bill_chooser));
        context.startActivity(chooser);
    }

    public static void openWhatsAppSupportChat(Context context, String message) {
        openWhatsAppSupportChat(context, com.krishnaflower.app.config.AppDefaults.SUPPORT_WHATSAPP_NUMBER, message);
    }

    public static void openWhatsAppSupportChat(Context context, String phoneNumber, String message) {
        String normalizedNumber = normalizeWhatsAppPhone(phoneNumber);
        String encodedMessage = Uri.encode(message != null ? message : "");
        String targetPkg = findInstalledWhatsAppPackage(context);

        if (normalizedNumber != null) {
            Uri waUri = Uri.parse("https://wa.me/" + normalizedNumber + "?text=" + encodedMessage);
            if (targetPkg != null) {
                try {
                    Intent waIntent = new Intent(Intent.ACTION_VIEW, waUri);
                    waIntent.setPackage(targetPkg);
                    context.startActivity(waIntent);
                    return;
                } catch (Exception ignored) {
                    // Fallback to general ACTION_VIEW below
                }
            }
            try {
                Intent browserOrWaIntent = new Intent(Intent.ACTION_VIEW, waUri);
                context.startActivity(browserOrWaIntent);
                return;
            } catch (Exception ignored) {
                // Fallback to ACTION_SEND below
            }
        }

        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, message);
            if (targetPkg != null) {
                intent.setPackage(targetPkg);
                String jid = formatWhatsAppJid(phoneNumber);
                if (jid != null) {
                    intent.putExtra("jid", jid);
                }
            }
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, R.string.whatsapp_not_installed, Toast.LENGTH_SHORT).show();
        }
    }

    private static String findInstalledWhatsAppPackage(Context context) {
        PackageManager pm = context.getPackageManager();
        if (isPackageInstalled(pm, "com.whatsapp")) {
            return "com.whatsapp";
        }
        if (isPackageInstalled(pm, "com.whatsapp.w4b")) {
            return "com.whatsapp.w4b";
        }
        return null;
    }

    private static boolean isPackageInstalled(PackageManager pm, String packageName) {
        try {
            pm.getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static String normalizeWhatsAppPhone(String rawPhone) {
        if (rawPhone == null) {
            return null;
        }
        String digits = rawPhone.replaceAll("[^0-9]", "");
        if (digits.length() == 10) {
            return "91" + digits;
        }
        if (digits.length() >= 11 && digits.length() <= 13) {
            return digits;
        }
        return null;
    }

    private static String formatWhatsAppJid(String rawPhone) {
        String normalized = normalizeWhatsAppPhone(rawPhone);
        return normalized != null ? normalized + "@s.whatsapp.net" : null;
    }
}
