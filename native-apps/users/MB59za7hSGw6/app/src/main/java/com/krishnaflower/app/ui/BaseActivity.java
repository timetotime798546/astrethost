package com.krishnaflower.app.ui;

import android.content.Context;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.krishnaflower.app.util.LanguageManager;
import com.krishnaflower.app.util.TrialManager;

public abstract class BaseActivity extends AppCompatActivity {

    private String appliedLang;

    @Override
    protected void attachBaseContext(Context newBase) {
        appliedLang = LanguageManager.getLanguage(newBase);
        super.attachBaseContext(LanguageManager.wrapContext(newBase));
    }

    @Override
    protected void onResume() {
        super.onResume();
        String currentLang = LanguageManager.getLanguage(this);
        if (appliedLang != null && !appliedLang.equals(currentLang)) {
            recreate();
            return;
        }
        if (!(this instanceof ActivationActivity) && !(this instanceof SplashActivity)) {
            if (TrialManager.isTrialExpired(this)) {
                Intent intent = new Intent(this, ActivationActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        }
    }
}
