package com.a33.thermalcontrol;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "ThermalControlBoot";
    private static final long BOOT_DELAY_MS = 30000L;

    @Override
    public void onReceive(final Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }

        final ThermalConfig cfg = ThermalConfig.load(context);
        if (!cfg.applyOnBoot || !cfg.userSavedProfile) {
            Log.i(TAG, "Apply on boot skipped (applyOnBoot=" + cfg.applyOnBoot
                    + ", userSaved=" + cfg.userSavedProfile + "); preserving FoxyKernel V16 defaults.");
            return;
        }

        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // Wait 30s so Android's 18s GPU reset and /sbin/a33_roomage.sh finish cleanly
                    Thread.sleep(BOOT_DELAY_MS);
                    SysfsHelper.ApplyResult res = SysfsHelper.applyConfig(cfg);
                    if (cfg.boostCharge900) {
                        SysfsHelper.boostCharge900mA();
                    }
                    if (cfg.snappyTouch) {
                        SysfsHelper.applySnappyTouch(true);
                    }
                    if (cfg.eyeCareEnabled) {
                        SysfsHelper.applyDisplayColorMatrix(cfg.displayR, cfg.displayG, cfg.displayB);
                    }
                    Log.i(TAG, "Boot apply complete: " + res.message);
                } catch (InterruptedException ignored) {
                } finally {
                    pending.finish();
                }
            }
        }, "foxy-boot-apply").start();
    }
}
