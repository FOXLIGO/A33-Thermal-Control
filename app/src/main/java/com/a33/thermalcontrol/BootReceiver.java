package com.a33.thermalcontrol;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "ThermalControlBoot";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }

        ThermalConfig cfg = ThermalConfig.load(context);
        if (!cfg.applyOnBoot) {
            Log.i(TAG, "Apply on boot disabled; skipping.");
            return;
        }

        SysfsHelper.ApplyResult res = SysfsHelper.applyConfig(cfg);
        Log.i(TAG, "Boot apply result: " + res.message);
    }
}
