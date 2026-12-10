package com.dukantawave.app.util;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;

import com.dukantawave.app.model.AppSettings;
import com.dukantawave.app.model.CustomField;
import com.dukantawave.app.model.Customer;
import com.dukantawave.app.model.LedgerTransaction;
import com.dukantawave.app.model.Product;

import java.net.URLEncoder;
import java.util.List;

public class WhatsAppHelper {

    public static String buildCustomerStatementMessage(AppSettings shop, Customer customer,
                                                       List<LedgerTransaction> recentTx, boolean isHindi) {
        String sym = shop.currencySymbol;
        StringBuilder sb = new StringBuilder();
        if (isHindi) {
            sb.append("*").append(shop.shopName).append("*\n");
            sb.append("ग्राहक खाता विवरण (Hisab-Kitab)\n");
            sb.append("--------------------------------\n");
            sb.append("ग्राहक: *").append(customer.getName()).append("*\n");
            if (customer.getMobile().length() > 0) {
                sb.append("मोबाइल: ").append(customer.getMobile()).append("\n");
            }
            sb.append("कुल उधार: ").append(FormatUtils.formatCurrency(sym, customer.getTotalUdhar())).append("\n");
            sb.append("कुल जमा: ").append(FormatUtils.formatCurrency(sym, customer.getTotalJama())).append("\n");
            sb.append("*बाकी राशि (Pending): ").append(FormatUtils.formatCurrency(sym, customer.getPendingBalance())).append("*\n");
            if (recentTx != null && !recentTx.isEmpty()) {
                sb.append("\nहाल के लेन-देन:\n");
                int limit = Math.min(8, recentTx.size());
                for (int i = 0; i < limit; i++) {
                    LedgerTransaction tx = recentTx.get(i);
                    sb.append("- ").append(tx.getTxDate()).append(" | ").append(tx.getType())
                            .append(": ").append(FormatUtils.formatCurrency(sym, tx.getAmount()));
                    if (tx.getPaymentMode().length() > 0) sb.append(" [").append(tx.getPaymentMode()).append("]");
                    if (tx.getNote().length() > 0) sb.append(" (").append(tx.getNote()).append(")");
                    sb.append("\n");
                }
            }
            sb.append("--------------------------------\n");
            sb.append("धन्यवाद!");
        } else {
            sb.append("*").append(shop.shopName).append("*\n");
            sb.append("Customer Ledger Statement\n");
            sb.append("--------------------------------\n");
            sb.append("Customer: *").append(customer.getName()).append("*\n");
            if (customer.getMobile().length() > 0) {
                sb.append("Mobile: ").append(customer.getMobile()).append("\n");
            }
            sb.append("Total Udhar: ").append(FormatUtils.formatCurrency(sym, customer.getTotalUdhar())).append("\n");
            sb.append("Total Jama: ").append(FormatUtils.formatCurrency(sym, customer.getTotalJama())).append("\n");
            sb.append("*Pending Balance: ").append(FormatUtils.formatCurrency(sym, customer.getPendingBalance())).append("*\n");
            if (recentTx != null && !recentTx.isEmpty()) {
                sb.append("\nRecent Transactions:\n");
                int limit = Math.min(8, recentTx.size());
                for (int i = 0; i < limit; i++) {
                    LedgerTransaction tx = recentTx.get(i);
                    sb.append("- ").append(tx.getTxDate()).append(" | ").append(tx.getType())
                            .append(": ").append(FormatUtils.formatCurrency(sym, tx.getAmount()));
                    if (tx.getPaymentMode().length() > 0) sb.append(" [").append(tx.getPaymentMode()).append("]");
                    if (tx.getNote().length() > 0) sb.append(" (").append(tx.getNote()).append(")");
                    sb.append("\n");
                }
            }
            sb.append("--------------------------------\n");
            sb.append("Thank you!");
        }
        return sb.toString();
    }

    public static String buildUdharReminderMessage(AppSettings shop, Customer customer, boolean isHindi) {
        String sym = shop.currencySymbol;
        if (isHindi) {
            return "नमस्ते " + customer.getName() + " जी,\n"
                    + "*" + shop.shopName + "* की ओर से याद दिलाना है कि आपका *"
                    + FormatUtils.formatCurrency(sym, customer.getPendingBalance())
                    + "* बकाया (उधार) है।\nकृपया सुविधा अनुसार भुगतान करें। धन्यवाद!";
        }
        return "Hello " + customer.getName() + ",\n"
                + "Friendly reminder from *" + shop.shopName + "*: your pending balance is *"
                + FormatUtils.formatCurrency(sym, customer.getPendingBalance())
                + "*.\nPlease arrange payment at your convenience. Thank you!";
    }

    public static String buildTransactionReceiptMessage(AppSettings shop, LedgerTransaction tx, boolean isHindi) {
        String sym = shop.currencySymbol;
        String prodName = tx.getEffectiveProductName();
        if (isHindi) {
            StringBuilder sb = new StringBuilder();
            sb.append("*").append(shop.shopName).append(" - रसीद*\n");
            sb.append("प्रकार: ").append(tx.getType()).append("\n");
            if (tx.getCustomerName().length() > 0) sb.append("ग्राहक: ").append(tx.getCustomerName()).append("\n");
            if (prodName.length() > 0) {
                sb.append("सामान: ").append(prodName);
                if (tx.getQuantity() > 0) {
                    sb.append(" (Qty: ").append(FormatUtils.formatQty(tx.getQuantity())).append(")");
                }
                sb.append("\n");
            }
            sb.append("राशि: *").append(FormatUtils.formatCurrency(sym, tx.getAmount())).append("*\n");
            if (tx.getPaymentMode().length() > 0) {
                sb.append("भुगतान माध्यम: ").append(tx.getPaymentMode()).append("\n");
            }
            sb.append("तारीख: ").append(tx.getTxDate()).append("\n");
            if (tx.getNote().length() > 0) sb.append("नोट: ").append(tx.getNote()).append("\n");
            sb.append("धन्यवाद!");
            return sb.toString();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("*").append(shop.shopName).append(" - Receipt*\n");
        sb.append("Type: ").append(tx.getType()).append("\n");
        if (tx.getCustomerName().length() > 0) sb.append("Customer: ").append(tx.getCustomerName()).append("\n");
        if (prodName.length() > 0) {
            sb.append("Product: ").append(prodName);
            if (tx.getQuantity() > 0) {
                sb.append(" (Qty: ").append(FormatUtils.formatQty(tx.getQuantity())).append(")");
            }
            sb.append("\n");
        }
        sb.append("Amount: *").append(FormatUtils.formatCurrency(sym, tx.getAmount())).append("*\n");
        if (tx.getPaymentMode().length() > 0) {
            sb.append("Payment Mode: ").append(tx.getPaymentMode()).append("\n");
        }
        sb.append("Date: ").append(tx.getTxDate()).append("\n");
        if (tx.getNote().length() > 0) sb.append("Note: ").append(tx.getNote()).append("\n");
        sb.append("Thank you!");
        return sb.toString();
    }

    public static String buildProductDetailsMessage(AppSettings shop, Product product,
                                                    List<CustomField> fields, boolean isHindi) {
        String sym = shop.currencySymbol;
        StringBuilder sb = new StringBuilder();
        sb.append("*").append(shop.shopName).append("*\n");
        sb.append(isHindi ? "सामान विवरण:\n" : "Product Details:\n");
        sb.append("*").append(product.getName()).append("*\n");
        if (product.getCode().length() > 0) {
            sb.append(isHindi ? "कोड: " : "Code: ").append(product.getCode()).append("\n");
        }
        if (product.getImei1().length() > 0) {
            sb.append("IMEI 1: ").append(product.getImei1()).append("\n");
        }
        if (product.getImei2().length() > 0) {
            sb.append("IMEI 2: ").append(product.getImei2()).append("\n");
        }
        sb.append(isHindi ? "मूल्य: " : "Price: ")
                .append(FormatUtils.formatCurrency(sym, product.getSellingPrice())).append("\n");
        sb.append(isHindi ? "उपलब्ध स्टॉक: " : "Available Stock: ")
                .append(FormatUtils.formatQty(product.getQuantity())).append("\n");
        if (product.getCategory().length() > 0) {
            sb.append(isHindi ? "श्रेणी: " : "Category: ").append(product.getCategory()).append("\n");
        }
        if (fields != null) {
            for (int i = 0; i < fields.size(); i++) {
                CustomField f = fields.get(i);
                if (!f.isEnabled() || f.isCoreField()) continue;
                String val = product.getCustomValues().get(f.getFieldId());
                if (val != null && val.trim().length() > 0) {
                    sb.append(f.getDisplayLabel(isHindi)).append(": ").append(val).append("\n");
                }
            }
        }
        if (product.getDescription().length() > 0) {
            sb.append(product.getDescription()).append("\n");
        }
        return sb.toString();
    }

    public static void shareToWhatsApp(Context context, String phoneNumber, String message) {
        String cleanPhone = phoneNumber != null ? phoneNumber.replaceAll("[^0-9]", "") : "";
        if (cleanPhone.length() == 10) {
            cleanPhone = "91" + cleanPhone;
        }
        try {
            if (cleanPhone.length() >= 10 && (isPackageInstalled(context, "com.whatsapp") || isPackageInstalled(context, "com.whatsapp.w4b"))) {
                String url = "https://api.whatsapp.com/send?phone=" + cleanPhone + "&text=" + URLEncoder.encode(message, "UTF-8");
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                context.startActivity(intent);
                return;
            }
        } catch (Exception ignored) {
        }

        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_TEXT, message);
        if (isPackageInstalled(context, "com.whatsapp")) {
            sendIntent.setPackage("com.whatsapp");
            context.startActivity(sendIntent);
        } else if (isPackageInstalled(context, "com.whatsapp.w4b")) {
            sendIntent.setPackage("com.whatsapp.w4b");
            context.startActivity(sendIntent);
        } else {
            context.startActivity(Intent.createChooser(sendIntent, "Share via WhatsApp"));
        }
    }

    public static boolean openWhatsAppChat(Context context, String phoneNumber) {
        String cleanPhone = phoneNumber != null ? phoneNumber.replaceAll("[^0-9]", "") : "";
        if (cleanPhone.length() == 10) {
            cleanPhone = "91" + cleanPhone;
        }
        if (cleanPhone.length() < 7) {
            return false;
        }
        try {
            String url = "https://api.whatsapp.com/send?phone=" + cleanPhone;
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            if (isPackageInstalled(context, "com.whatsapp")) {
                intent.setPackage("com.whatsapp");
            } else if (isPackageInstalled(context, "com.whatsapp.w4b")) {
                intent.setPackage("com.whatsapp.w4b");
            }
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            try {
                String fallbackUrl = "https://wa.me/" + cleanPhone;
                context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)));
                return true;
            } catch (Exception ignored) {
                return false;
            }
        }
    }

    private static boolean isPackageInstalled(Context context, String pkg) {
        try {
            context.getPackageManager().getPackageInfo(pkg, PackageManager.GET_ACTIVITIES);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
