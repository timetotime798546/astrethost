package com.smartshop.stockmanager.util;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import com.smartshop.stockmanager.R;

import java.util.ArrayList;
import java.util.List;

public class LauncherAliasHelper {

    public static final String ALIAS_DEFAULT = ".LauncherDefault";
    public static final String ALIAS_KIRANA = ".LauncherKirana";
    public static final String ALIAS_MOBILE = ".LauncherMobile";
    public static final String ALIAS_MEDICAL = ".LauncherMedical";
    public static final String ALIAS_HARDWARE = ".LauncherHardware";
    public static final String ALIAS_CLOTHING = ".LauncherClothing";

    public static class AliasOption {
        public final String aliasSuffix;
        public final int labelResId;
        public final int iconResId;
        public final String descHi;
        public final String descEn;

        public AliasOption(String aliasSuffix, int labelResId, int iconResId, String descHi, String descEn) {
            this.aliasSuffix = aliasSuffix;
            this.labelResId = labelResId;
            this.iconResId = iconResId;
            this.descHi = descHi;
            this.descEn = descEn;
        }
    }

    public static List<AliasOption> getAvailableAliases() {
        List<AliasOption> list = new ArrayList<AliasOption>();
        list.add(new AliasOption(ALIAS_DEFAULT, R.string.app_name, R.mipmap.ic_launcher,
                "डिफ़ॉल्ट स्मार्ट शॉप", "Default Smart Shop"));
        list.add(new AliasOption(ALIAS_KIRANA, R.string.alias_kirana, R.mipmap.ic_launcher_kirana,
                "किराना स्टोर स्टाइल", "Kirana Store Style"));
        list.add(new AliasOption(ALIAS_MOBILE, R.string.alias_mobile, R.mipmap.ic_launcher_mobile,
                "मोबाइल शॉप स्टाइल", "Mobile Shop Style"));
        list.add(new AliasOption(ALIAS_MEDICAL, R.string.alias_medical, R.mipmap.ic_launcher_medical,
                "मेडिकल स्टोर स्टाइल", "Medical Store Style"));
        list.add(new AliasOption(ALIAS_HARDWARE, R.string.alias_hardware, R.mipmap.ic_launcher_hardware,
                "हार्डवेयर शॉप स्टाइल", "Hardware Shop Style"));
        list.add(new AliasOption(ALIAS_CLOTHING, R.string.alias_clothing, R.mipmap.ic_launcher_clothing,
                "गारमेंट्स शॉप स्टाइल", "Clothing Shop Style"));
        return list;
    }

    public static AliasOption findAlias(String suffix) {
        List<AliasOption> all = getAvailableAliases();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).aliasSuffix.equals(suffix)) {
                return all.get(i);
            }
        }
        return all.get(0);
    }

    public static void applyLauncherAlias(Context context, String targetSuffix) {
        if (context == null) return;
        PackageManager pm = context.getPackageManager();
        String pkg = context.getPackageName();
        List<AliasOption> all = getAvailableAliases();

        AliasOption resolved = findAlias(targetSuffix);
        ComponentName targetComp = new ComponentName(pkg, pkg + resolved.aliasSuffix);

        // Enable target alias first so there is never zero launcher entry
        pm.setComponentEnabledSetting(
                targetComp,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
        );

        // Disable all other aliases so strictly one launcher icon appears
        for (int i = 0; i < all.size(); i++) {
            String suffix = all.get(i).aliasSuffix;
            if (!suffix.equals(resolved.aliasSuffix)) {
                ComponentName otherComp = new ComponentName(pkg, pkg + suffix);
                pm.setComponentEnabledSetting(
                        otherComp,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                );
            }
        }

        BrandingManager.setSavedAlias(context, resolved.aliasSuffix);
    }

    public static void ensureSingleAliasActive(Context context) {
        if (context == null) return;
        PackageManager pm = context.getPackageManager();
        String pkg = context.getPackageName();
        List<AliasOption> all = getAvailableAliases();

        int enabledCount = 0;
        String firstEnabled = null;
        for (int i = 0; i < all.size(); i++) {
            String suffix = all.get(i).aliasSuffix;
            ComponentName cn = new ComponentName(pkg, pkg + suffix);
            int state = pm.getComponentEnabledSetting(cn);
            boolean isEnabled = (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
                    || (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && ALIAS_DEFAULT.equals(suffix));
            if (isEnabled) {
                enabledCount++;
                if (firstEnabled == null) {
                    firstEnabled = suffix;
                }
            }
        }

        if (enabledCount == 0) {
            applyLauncherAlias(context, ALIAS_DEFAULT);
        } else if (enabledCount > 1) {
            String preferred = BrandingManager.getSavedAlias(context);
            applyLauncherAlias(context, preferred != null ? preferred : firstEnabled);
        }
    }
}
