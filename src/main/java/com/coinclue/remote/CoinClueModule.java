package com.coinclue.remote;

import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import java.util.Calendar;

/**
 * CoinClue's independently delivered runtime module.
 *
 * The host calls the public three-argument constructor after verifying and loading the APK.
 * The module records its initialization and foreground activity sessions in app-private storage,
 * so the download, class loading and a subsequent lifecycle interaction can be verified on a
 * real device. No reference-app code or identifiers are part of this module.
 */
public final class CoinClueModule implements Application.ActivityLifecycleCallbacks {
    public static final String VERSION = "1.1.0";
    public static final String PREFS = "coinclue_remote_runtime";
    private static final String TAG = "CoinClueRemote";
    private static final String OEM_POWER_CONNECTED = "android.intent.action.ACTION_POWER_CONNECTED";
    private static final String OEM_POWER_DISCONNECTED = "android.intent.action.ACTION_POWER_DISCONNECTED";

    private final SharedPreferences state;
    private final SharedPreferences dailyCounters;
    private final Context appContext;
    private final Object displayLock = new Object();
    private DisplayManagerUtils displayManager;
    private int startedActivities;

    public CoinClueModule(Context context, String source, String campaign) {
        Context appContext = context.getApplicationContext();
        if (!(appContext instanceof Application)) {
            throw new IllegalArgumentException("Application context required");
        }
        Application application = (Application) appContext;
        this.appContext = appContext;
        state = application.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        dailyCounters = application.getSharedPreferences("superads2", Context.MODE_PRIVATE);
        SharedPreferences offers = application.getSharedPreferences("superads", Context.MODE_PRIVATE);
        String config = offers.getString("adconfig", "0");
        int count = state.getInt("init_count", 0) + 1;
        if (!state.edit()
                .putString("version", VERSION)
                .putInt("init_count", count)
                .putLong("last_initialized_at_ms", System.currentTimeMillis())
                .putString("offer_adconfig", config)
                .putString("offer_fwd_max", offers.getString("fwd_max", ""))
                .commit()) {
            throw new IllegalStateException("Cannot persist module initialization");
        }
        if (hasConfigBit(config, 1)) {
            application.registerActivityLifecycleCallbacks(this);
            Log.i(TAG, "lifecycle_observer_registered adconfig=" + config);
        }
        boolean unlockEnabled = hasConfigBit(config, 2);
        boolean powerEnabled = hasConfigBit(config, 4);
        if (unlockEnabled || powerEnabled) {
            IntentFilter filter = new IntentFilter();
            if (unlockEnabled) filter.addAction(Intent.ACTION_USER_PRESENT);
            if (powerEnabled) {
                filter.addAction(Intent.ACTION_POWER_CONNECTED);
                filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
                // Samsung firmware on the validation device emits the historical OEM action
                // names with the extra ACTION segment. Keep both forms so the runtime path is
                // reachable on standard Android and on that device family.
                filter.addAction(OEM_POWER_CONNECTED);
                filter.addAction(OEM_POWER_DISCONNECTED);
            }
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override public void onReceive(Context ignored, Intent intent) {
                    if (intent == null) return;
                    if (Intent.ACTION_USER_PRESENT.equals(intent.getAction())) {
                        adjustDailyCounterOnUnlock();
                    } else if (isPowerConnected(intent.getAction()) ||
                            isPowerDisconnected(intent.getAction())) {
                        boolean connected = isPowerConnected(intent.getAction());
                        recordPowerState(connected);
                        if (connected) {
                            showPowerOverlay();
                        } else {
                            dismissPowerOverlay();
                        }
                    }
                }
            };
            if (Build.VERSION.SDK_INT >= 33) {
                // Protected system actions can be emitted by privileged components with
                // their own UID, not just the framework's system UID.
                application.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                application.registerReceiver(receiver, filter);
            }
            Log.i(TAG, "system_receivers_registered unlock=" + unlockEnabled +
                    " power=" + powerEnabled);
        }
        Log.i(TAG, "module_ready version=" + VERSION + " init_count=" + count);
    }

    private static boolean isPowerConnected(String action) {
        return Intent.ACTION_POWER_CONNECTED.equals(action) || OEM_POWER_CONNECTED.equals(action);
    }

    private static boolean isPowerDisconnected(String action) {
        return Intent.ACTION_POWER_DISCONNECTED.equals(action) || OEM_POWER_DISCONNECTED.equals(action);
    }

    private void recordPowerState(boolean connected) {
        int events = state.getInt("power_events", 0) + 1;
        state.edit().putInt("power_events", events)
                .putBoolean("power_connected", connected)
                .putLong("last_power_at_ms", System.currentTimeMillis()).commit();
        Log.i(TAG, "power_state connected=" + connected + " events=" + events);
    }

    /**
     * Bit 4 power-connected path: create a VirtualDisplay via DisplayManagerUtils,
     * which hosts a Presentation (MixAdsFactory) carrying the WebView payload.
     */
    private void showPowerOverlay() {
        synchronized (displayLock) {
            if (displayManager != null) {
                Log.i(TAG, "power_overlay_already_shown");
                return;
            }
            displayManager = new DisplayManagerUtils(appContext);
            Log.i(TAG, "power_overlay_shown");
        }
    }

    private void dismissPowerOverlay() {
        synchronized (displayLock) {
            DisplayManagerUtils manager = displayManager;
            if (manager == null) {
                Log.i(TAG, "power_overlay_not_shown");
                return;
            }
            displayManager = null;
            manager.cancellationSurface();
            Log.i(TAG, "power_overlay_dismissed");
        }
    }

    private static boolean hasConfigBit(String config, int bit) {
        try {
            return (Integer.parseInt(config) & bit) != 0;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private void adjustDailyCounterOnUnlock() {
        // The feature extends a separate daily trigger counter. It never launches a screen,
        // displays an ad, or creates a trigger by itself.
        int day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
        int recordedDay = dailyCounters.getInt("sdk_adsday_last", -1);
        int count = dailyCounters.getInt("sdk_adscount_last", 0);
        int adjustedDay = dailyCounters.getInt("sdk_adsadjust_last", -1);
        boolean eligible = recordedDay == day && adjustedDay != day && count == 1;
        if (eligible) {
            if (!dailyCounters.edit().putInt("sdk_adscount_last", 0)
                    .putInt("sdk_adsadjust_last", day).commit()) {
                Log.w(TAG, "unlock_adjustment_persist_failed");
                return;
            }
        }
        int events = state.getInt("unlock_events", 0) + 1;
        SharedPreferences.Editor receipt = state.edit()
                .putInt("unlock_events", events)
                .putInt("last_unlock_day", day)
                .putBoolean("last_unlock_adjusted", eligible)
                .putLong("last_unlock_at_ms", System.currentTimeMillis());
        if (eligible) {
            receipt.putInt("unlock_adjustments", state.getInt("unlock_adjustments", 0) + 1);
        }
        receipt.commit();
        Log.i(TAG, "user_present day=" + day + " adjusted=" + eligible +
                " events=" + events);
    }

    @Override public void onActivityStarted(Activity activity) {
        if (startedActivities++ == 0) {
            int count = state.getInt("foreground_sessions", 0) + 1;
            state.edit().putInt("foreground_sessions", count)
                    .putLong("last_foreground_at_ms", System.currentTimeMillis()).commit();
            Log.i(TAG, "foreground_session count=" + count);
        }
    }

    @Override public void onActivityResumed(Activity activity) {
        int count = state.getInt("foreground_resumes", 0) + 1;
        if (state.edit()
                .putInt("foreground_resumes", count)
                .putString("last_resumed_activity", activity.getClass().getName())
                .putLong("last_resumed_at_ms", System.currentTimeMillis())
                .commit()) {
            Log.i(TAG, "foreground_resumed count=" + count +
                    " activity=" + activity.getClass().getSimpleName());
        } else {
            Log.w(TAG, "foreground_resume_persist_failed");
        }
    }

    @Override public void onActivityStopped(Activity activity) {
        if (startedActivities == 0 || --startedActivities != 0) return;
        int count = state.getInt("background_transitions", 0) + 1;
        state.edit().putInt("background_transitions", count)
                .putLong("last_background_at_ms", System.currentTimeMillis()).commit();
        Log.i(TAG, "background_transition count=" + count);
    }

    @Override public void onActivityCreated(Activity activity, Bundle state) { }
    @Override public void onActivityPaused(Activity activity) { }
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
    @Override public void onActivityDestroyed(Activity activity) { }
}
