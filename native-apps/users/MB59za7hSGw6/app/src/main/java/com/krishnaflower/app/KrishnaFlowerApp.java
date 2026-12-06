package com.krishnaflower.app;

import android.app.Application;
import android.content.Context;

import com.krishnaflower.app.data.DatabaseHelper;
import com.krishnaflower.app.util.LanguageManager;
import com.krishnaflower.app.util.TrialManager;

public class KrishnaFlowerApp extends Application {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LanguageManager.wrapContext(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        TrialManager.initTrialIfNeeded(this);
        DatabaseHelper.getInstance(this).seedDefaultsIfFirstRun();
    }
}
