package com.a33.thermalcontrol;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "ThermalControlBoot";
    private static final long BOOT_DELAY_MS = 5000L;

    @Override
    public void onReceive(final Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }

        final ThermalConfig cfg = ThermalConfig.load(context);
        if (!cfg.applyOnBoot) {
            Log.i(TAG, "Apply on boot disabled; skipping.");
            return;
        }

        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // Wait 5s so /sbin/a33_roomage.sh finishes and sysfs 0666 permissions are ready
                    Thread.sleep(BOOT_DELAY_MS);
                    SysfsHelper.ApplyResult res = SysfsHelper.applyConfig(cfg);
                    if (cfg.boostCharge900) {
                        SysfsHelper.boostCharge900mA();
                    }
                    SysfsHelper.applySnappyTouch(cfg.snappyTouch);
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
