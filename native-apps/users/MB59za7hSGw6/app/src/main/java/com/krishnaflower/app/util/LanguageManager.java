package com.krishnaflower.app.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;

import java.util.Locale;

public final class LanguageManager {

    private static final String PREFS_NAME = "krishna_flower_lang_prefs";
    private static final String KEY_LANGUAGE = "app_language";

    public static final String LANG_EN = "en";
    public static final String LANG_HI = "hi";

    private LanguageManager() {
    }

    public static String getLanguage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_LANGUAGE, LANG_EN);
    }

    public static boolean isHindi(Context context) {
        return LANG_HI.equals(getLanguage(context));
    }

    public static void setLanguage(Context context, String langCode) {
        String validCode = LANG_HI.equals(langCode) ? LANG_HI : LANG_EN;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_LANGUAGE, validCode).commit();
    }

    public static String toggleLanguage(Context context) {
        String next = isHindi(context) ? LANG_EN : LANG_HI;
        setLanguage(context, next);
        return next;
    }

    @SuppressWarnings("deprecation")
    public static Context wrapContext(Context context) {
        String lang = getLanguage(context);
        Locale locale = LANG_HI.equals(lang) ? new Locale("hi", "IN") : Locale.ENGLISH;
        Locale.setDefault(locale);

        Resources res = context.getResources();
        Configuration config = new Configuration(res.getConfiguration());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocale(locale);
            return context.createConfigurationContext(config);
        } else {
            config.locale = locale;
            res.updateConfiguration(config, res.getDisplayMetrics());
            return context;
        }
    }
}
