package com.krishnaflower.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.krishnaflower.app.R;
import com.krishnaflower.app.util.TrialManager;

public class SplashActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        TrialManager.initTrialIfNeeded(this);

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                Intent next;
                if (TrialManager.isTrialExpired(SplashActivity.this)) {
                    next = new Intent(SplashActivity.this, ActivationActivity.class);
                } else {
                    next = new Intent(SplashActivity.this, MainActivity.class);
                }
                startActivity(next);
                finish();
            }
        }, 1100L);
    }
}
