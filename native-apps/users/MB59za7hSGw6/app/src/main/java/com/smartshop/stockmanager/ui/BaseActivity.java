package com.smartshop.stockmanager.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.widget.Toast;

import com.smartshop.stockmanager.db.ShopRepository;
import com.smartshop.stockmanager.model.AppSettings;
import com.smartshop.stockmanager.util.BrandingManager;
import com.smartshop.stockmanager.util.LocaleHelper;

public abstract class BaseActivity extends Activity {

    protected ShopRepository repo;
    protected AppSettings appSettings;
    protected boolean isHindi;

    @Override
    protected void attachBaseContext(Context newBase) {
        String lang = LocaleHelper.getLanguage(newBase);
        super.attachBaseContext(LocaleHelper.applyLocale(newBase, lang));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repo = new ShopRepository(this);
        reloadAppSettings();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadAppSettings();
    }

    protected void reloadAppSettings() {
        appSettings = repo.getAppSettings();
        isHindi = "hi".equals(LocaleHelper.getLanguage(this));
        setTitle(BrandingManager.getAppName(this));
    }

    protected String t(String hindi, String english) {
        return isHindi ? hindi : english;
    }

    protected void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    protected void confirmAction(String title, String message, final Runnable onConfirm) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(t("हाँ", "Yes"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (onConfirm != null) {
                            onConfirm.run();
                        }
                    }
                })
                .setNegativeButton(t("नहीं", "No"), null)
                .show();
    }
}
