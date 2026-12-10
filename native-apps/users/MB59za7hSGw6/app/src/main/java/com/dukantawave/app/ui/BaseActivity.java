package com.dukantawave.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.dukantawave.app.db.ShopRepository;
import com.dukantawave.app.license.TrialActivationManager;
import com.dukantawave.app.model.AppSettings;
import com.dukantawave.app.model.AuthSession;
import com.dukantawave.app.util.AuthSessionManager;
import com.dukantawave.app.util.BrandingManager;
import com.dukantawave.app.util.LocaleHelper;

public abstract class BaseActivity extends Activity {

    protected ShopRepository repo;
    protected AppSettings appSettings;
    protected AuthSession currentSession;
    protected boolean isHindi;

    private final Handler trialTickHandler = new Handler(Looper.getMainLooper());
    private boolean trialTickerRunning = false;

    private final Runnable trialTickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!trialTickerRunning || isFinishing()) {
                return;
            }
            if (!checkLicenseOrLock()) {
                return;
            }
            boolean activated = TrialActivationManager.isLifetimeActivated(BaseActivity.this);
            if (activated) {
                onTrialStateUpdated(true, 0L);
                trialTickerRunning = false;
                return;
            }
            long remaining = TrialActivationManager.getRemainingTrialMs(BaseActivity.this);
            onTrialStateUpdated(false, remaining);
            if (remaining <= 0L) {
                openActivationLockScreen();
                return;
            }
            trialTickHandler.postDelayed(this, 1000L);
        }
    };

    protected boolean requiresLicenseCheck() {
        return true;
    }

    protected boolean requiresAuth() {
        return true;
    }

    protected boolean isAdminSession() {
        return currentSession != null && currentSession.isLoggedIn() && currentSession.isAdmin();
    }

    protected boolean isStaffSession() {
        return currentSession != null && currentSession.isLoggedIn() && currentSession.isStaff();
    }

    protected void onTrialStateUpdated(boolean lifetimeActivated, long remainingMs) {
        // Subclasses (e.g., MainActivity, SettingsActivity) can override to update countdown UI
    }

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
        currentSession = AuthSessionManager.getSession(this);

        if (requiresAuth() && !AuthSessionManager.isLoggedIn(this)) {
            openLoginScreen();
            return;
        }

        if (requiresLicenseCheck()) {
            TrialActivationManager.ensureTrialInitialized(this);
            checkLicenseOrLock();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadAppSettings();
        currentSession = AuthSessionManager.getSession(this);

        if (requiresAuth() && !AuthSessionManager.isLoggedIn(this)) {
            openLoginScreen();
            return;
        }

        if (requiresLicenseCheck()) {
            if (!checkLicenseOrLock()) {
                return;
            }
            boolean activated = TrialActivationManager.isLifetimeActivated(this);
            if (activated) {
                onTrialStateUpdated(true, 0L);
            } else {
                long remaining = TrialActivationManager.getRemainingTrialMs(this);
                onTrialStateUpdated(false, remaining);
                if (remaining <= 0L) {
                    openActivationLockScreen();
                    return;
                }
                startTrialTicker();
            }
        }
    }

    private void openLoginScreen() {
        stopTrialTicker();
        Intent loginIntent = new Intent(this, LoginActivity.class);
        loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(loginIntent);
        finish();
    }

    @Override
    protected void onPause() {
        stopTrialTicker();
        if (requiresLicenseCheck()) {
            TrialActivationManager.persistTrialSnapshot(this);
        }
        super.onPause();
    }

    private void startTrialTicker() {
        stopTrialTicker();
        trialTickerRunning = true;
        trialTickHandler.postDelayed(trialTickRunnable, 1000L);
    }

    private void stopTrialTicker() {
        trialTickerRunning = false;
        trialTickHandler.removeCallbacks(trialTickRunnable);
    }

    private boolean checkLicenseOrLock() {
        if (!TrialActivationManager.isAccessAllowed(this)) {
            openActivationLockScreen();
            return false;
        }
        return true;
    }

    private void openActivationLockScreen() {
        stopTrialTicker();
        Intent lockIntent = new Intent(this, ActivationActivity.class);
        lockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(lockIntent);
        finish();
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
