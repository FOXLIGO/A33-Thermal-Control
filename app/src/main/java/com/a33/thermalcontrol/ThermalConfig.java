package com.a33.thermalcontrol;

import android.content.Context;
import android.content.SharedPreferences;

public final class ThermalConfig {
    public static final String PREFS_NAME = "thermal_control_prefs";

    private static final String KEY_CPU_MIN_KHZ = "cpu_min_khz";
    private static final String KEY_CPU_MAX_KHZ = "cpu_max_khz";
    private static final String KEY_GPU_MHZ = "gpu_mhz";
    private static final String KEY_GPU_TEMPCTRL = "gpu_tempctrl";
    private static final String KEY_RAM_MIN_KHZ = "ram_min_khz";
    private static final String KEY_RAM_MAX_KHZ = "ram_max_khz";
    private static final String KEY_THERMAL_TRIP0 = "thermal_trip0";
    private static final String KEY_THERMAL_TRIP1 = "thermal_trip1";
    private static final String KEY_GOVERNOR = "governor";
    private static final String KEY_BOOST_900 = "boost_900ma";
    private static final String KEY_APPLY_ON_BOOT = "apply_on_boot";
    private static final String KEY_USER_SAVED_PROFILE = "user_saved_profile";
    private static final String KEY_ACTIVE_PROFILE = "active_profile";
    private static final String KEY_DISPLAY_R = "display_r_pct";
    private static final String KEY_DISPLAY_G = "display_g_pct";
    private static final String KEY_DISPLAY_B = "display_b_pct";
    private static final String KEY_EYECARE_ENABLED = "display_eyecare_enabled";
    private static final String KEY_SNAPPY_TOUCH = "snappy_touch_boost";

    public static final String PROFILE_COOL = "cool";
    public static final String PROFILE_BALANCED = "balanced";
    public static final String PROFILE_GAMING = "gaming";
    public static final String PROFILE_EXTREME = "extreme";
    public static final String PROFILE_CUSTOM = "custom";

    public static final int CPU_SAFE_MAX_KHZ = 1536000;
    public static final int[] CPU_FALLBACK_KHZ = {
            480000, 600000, 648000, 720000, 816000, 912000,
            1008000, 1104000, 1200000, 1344000, 1440000, 1536000
    };
    public static final int[] GPU_OPTIONS_MHZ = {144, 252, 384, 408, 456, 504};
    public static final int[] RAM_OPTIONS_KHZ = {168000, 240000, 312000, 384000, 456000, 504000, 552000};

    public static final int THERMAL_MIN = 50;
    public static final int THERMAL_MAX = 88;
    public static final int TRIP1_MAX = 94; // strictly below RO trip_point_2_temp = 95 C

    public int cpuMinKhz;
    public int cpuMaxKhz;
    public int gpuMhz;
    public boolean gpuTempCtrl;
    public int ramMinKhz;
    public int ramMaxKhz;
    public int thermalTrip0;
    public int thermalTrip1;
    public String governor;
    public boolean boostCharge900;
    public boolean applyOnBoot;
    public boolean userSavedProfile;
    public String activeProfile;
    public int displayR;
    public int displayG;
    public int displayB;
    public boolean eyeCareEnabled;
    public boolean snappyTouch;

    public ThermalConfig() {
        // Default matches FoxyKernel V16 BEAST boot defaults (Max Gaming)
        this.cpuMinKhz = 480000;
        this.cpuMaxKhz = 1440000;
        this.gpuMhz = 504;
        this.gpuTempCtrl = true;
        this.ramMinKhz = 456000;
        this.ramMaxKhz = 552000;
        this.thermalTrip0 = 88;
        this.thermalTrip1 = 94;
        this.governor = "performance";
        this.boostCharge900 = false;
        this.applyOnBoot = false;
        this.userSavedProfile = false;
        this.activeProfile = PROFILE_GAMING;
        this.displayR = 100;
        this.displayG = 100;
        this.displayB = 100;
        this.eyeCareEnabled = false;
        this.snappyTouch = false;
    }

    public static int computeTrip1(int trip0) {
        int t0 = Math.max(THERMAL_MIN, Math.min(THERMAL_MAX, trip0));
        if (t0 <= 75) return Math.min(t0 + 10, TRIP1_MAX);
        if (t0 <= 82) return Math.min(t0 + 8, TRIP1_MAX);
        return TRIP1_MAX;
    }

    public static int gpuVoltageForMhz(int mhz) {
        if (mhz >= 504) return 1260;
        if (mhz >= 456) return 1200;
        return 1100;
    }

    public void clamp() {
        if (cpuMaxKhz > CPU_SAFE_MAX_KHZ) cpuMaxKhz = CPU_SAFE_MAX_KHZ;
        if (cpuMinKhz > cpuMaxKhz) cpuMinKhz = cpuMaxKhz;
        if (ramMaxKhz > 552000) ramMaxKhz = 552000;
        if (ramMinKhz > ramMaxKhz) ramMinKhz = ramMaxKhz;
        if (thermalTrip0 < THERMAL_MIN) thermalTrip0 = THERMAL_MIN;
        if (thermalTrip0 > THERMAL_MAX) thermalTrip0 = THERMAL_MAX;
        if (thermalTrip1 < thermalTrip0 + 2) thermalTrip1 = computeTrip1(thermalTrip0);
        if (thermalTrip1 > TRIP1_MAX) thermalTrip1 = TRIP1_MAX;
        if (displayR < 50) displayR = 50;
        if (displayR > 100) displayR = 100;
        if (displayG < 50) displayG = 50;
        if (displayG > 100) displayG = 100;
        if (displayB < 50) displayB = 50;
        if (displayB > 100) displayB = 100;
        eyeCareEnabled = (displayR < 100 || displayG < 100 || displayB < 100);
    }

    public static ThermalConfig profileCool(boolean keepBoot, boolean keepGpuTempCtrl, boolean keepBoost) {
        ThermalConfig c = new ThermalConfig();
        c.cpuMinKhz = 480000;
        c.cpuMaxKhz = 1008000;
        c.gpuMhz = 252;
        c.gpuTempCtrl = keepGpuTempCtrl;
        c.ramMinKhz = 168000;
        c.ramMaxKhz = 456000;
        c.thermalTrip0 = 75;
        c.thermalTrip1 = 85;
        c.governor = "interactive";
        c.boostCharge900 = keepBoost;
        c.applyOnBoot = keepBoot;
        c.userSavedProfile = true;
        c.activeProfile = PROFILE_COOL;
        return c;
    }

    public static ThermalConfig profileBalanced(boolean keepBoot, boolean keepGpuTempCtrl, boolean keepBoost) {
        ThermalConfig c = new ThermalConfig();
        c.cpuMinKhz = 480000;
        c.cpuMaxKhz = 1200000;
        c.gpuMhz = 384;
        c.gpuTempCtrl = keepGpuTempCtrl;
        c.ramMinKhz = 168000;
        c.ramMaxKhz = 504000;
        c.thermalTrip0 = 82;
        c.thermalTrip1 = 90;
        c.governor = "interactive";
        c.boostCharge900 = keepBoost;
        c.applyOnBoot = keepBoot;
        c.userSavedProfile = true;
        c.activeProfile = PROFILE_BALANCED;
        return c;
    }

    public static ThermalConfig profileGaming(boolean keepBoot, boolean keepGpuTempCtrl, boolean keepBoost) {
        ThermalConfig c = new ThermalConfig();
        c.cpuMinKhz = 480000;
        c.cpuMaxKhz = 1440000;
        c.gpuMhz = 504;
        c.gpuTempCtrl = keepGpuTempCtrl;
        c.ramMinKhz = 456000;
        c.ramMaxKhz = 552000;
        c.thermalTrip0 = 88;
        c.thermalTrip1 = 94;
        c.governor = "performance";
        c.boostCharge900 = keepBoost;
        c.applyOnBoot = keepBoot;
        c.userSavedProfile = true;
        c.activeProfile = PROFILE_GAMING;
        return c;
    }

    public static ThermalConfig profileExtreme(boolean keepBoot, boolean keepGpuTempCtrl, boolean keepBoost) {
        ThermalConfig c = new ThermalConfig();
        c.cpuMinKhz = 816000;
        c.cpuMaxKhz = 1536000;
        c.gpuMhz = 456;
        c.gpuTempCtrl = keepGpuTempCtrl;
        c.ramMinKhz = 456000;
        c.ramMaxKhz = 552000;
        c.thermalTrip0 = 88;
        c.thermalTrip1 = 94;
        c.governor = "performance";
        c.boostCharge900 = keepBoost;
        c.applyOnBoot = keepBoot;
        c.userSavedProfile = true;
        c.activeProfile = PROFILE_EXTREME;
        return c;
    }

    public static ThermalConfig load(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        ThermalConfig c = new ThermalConfig();
        c.cpuMinKhz = sp.getInt(KEY_CPU_MIN_KHZ, 480000);
        c.cpuMaxKhz = sp.getInt(KEY_CPU_MAX_KHZ, 1440000);
        c.gpuMhz = sp.getInt(KEY_GPU_MHZ, 504);
        c.gpuTempCtrl = sp.getBoolean(KEY_GPU_TEMPCTRL, true);
        c.ramMinKhz = sp.getInt(KEY_RAM_MIN_KHZ, 456000);
        c.ramMaxKhz = sp.getInt(KEY_RAM_MAX_KHZ, 552000);
        c.thermalTrip0 = sp.getInt(KEY_THERMAL_TRIP0, 88);
        c.thermalTrip1 = sp.getInt(KEY_THERMAL_TRIP1, 94);
        c.governor = sp.getString(KEY_GOVERNOR, "performance");
        c.boostCharge900 = sp.getBoolean(KEY_BOOST_900, false);
        c.applyOnBoot = sp.getBoolean(KEY_APPLY_ON_BOOT, false);
        c.userSavedProfile = sp.getBoolean(KEY_USER_SAVED_PROFILE, false);
        c.activeProfile = sp.getString(KEY_ACTIVE_PROFILE, PROFILE_GAMING);
        c.displayR = sp.getInt(KEY_DISPLAY_R, 100);
        c.displayG = sp.getInt(KEY_DISPLAY_G, 100);
        c.displayB = sp.getInt(KEY_DISPLAY_B, 100);
        c.eyeCareEnabled = sp.getBoolean(KEY_EYECARE_ENABLED, false);
        c.snappyTouch = sp.getBoolean(KEY_SNAPPY_TOUCH, false);
        c.clamp();
        return c;
    }

    public static ThermalConfig readFromLiveSysfs(Context ctx) {
        ThermalConfig saved = load(ctx);
        ThermalConfig c = new ThermalConfig();
        int cpuMin = SysfsHelper.readCpuMinKhz();
        int cpuMax = SysfsHelper.readCpuMaxKhz();
        int gpuMhz = SysfsHelper.readGpuMhz();
        int ramMin = SysfsHelper.readDdrMinKhz();
        int ramMax = SysfsHelper.readDdrMaxKhz();
        int trip0 = SysfsHelper.readTrip0C();
        int trip1 = SysfsHelper.readTrip1C();
        String liveGov = SysfsHelper.readCpuGovernor();

        c.cpuMinKhz = cpuMin > 0 ? cpuMin : saved.cpuMinKhz;
        c.cpuMaxKhz = cpuMax > 0 ? Math.min(cpuMax, CPU_SAFE_MAX_KHZ) : saved.cpuMaxKhz;
        c.gpuMhz = gpuMhz > 0 ? gpuMhz : saved.gpuMhz;
        c.gpuTempCtrl = SysfsHelper.readGpuTempCtrl();
        c.ramMinKhz = ramMin > 0 ? ramMin : saved.ramMinKhz;
        c.ramMaxKhz = ramMax > 0 ? Math.min(ramMax, 552000) : saved.ramMaxKhz;
        c.thermalTrip0 = (trip0 >= THERMAL_MIN && trip0 <= THERMAL_MAX) ? trip0 : saved.thermalTrip0;
        c.thermalTrip1 = (trip1 >= c.thermalTrip0 && trip1 <= TRIP1_MAX) ? trip1 : computeTrip1(c.thermalTrip0);
        c.governor = (!liveGov.isEmpty() && !"—".equals(liveGov)) ? liveGov : saved.governor;
        c.boostCharge900 = saved.boostCharge900;
        c.applyOnBoot = saved.applyOnBoot;
        c.userSavedProfile = saved.userSavedProfile;
        c.displayR = saved.displayR;
        c.displayG = saved.displayG;
        c.displayB = saved.displayB;
        c.eyeCareEnabled = saved.eyeCareEnabled;
        c.snappyTouch = saved.snappyTouch;
        c.clamp();
        c.activeProfile = detectProfile(c);
        return c;
    }

    public static String detectProfile(ThermalConfig c) {
        if (c.cpuMaxKhz == 1008000 && c.gpuMhz == 252 && c.ramMaxKhz == 456000 && c.thermalTrip0 == 75) {
            return PROFILE_COOL;
        }
        if (c.cpuMaxKhz == 1200000 && c.gpuMhz == 384 && c.ramMaxKhz == 504000 && c.thermalTrip0 == 82) {
            return PROFILE_BALANCED;
        }
        if (c.cpuMaxKhz == 1440000 && c.gpuMhz == 504 && c.ramMaxKhz == 552000 && c.thermalTrip0 == 88) {
            return PROFILE_GAMING;
        }
        if (c.cpuMaxKhz == 1536000 && c.gpuMhz == 456 && c.ramMaxKhz == 552000 && c.thermalTrip0 == 88) {
            return PROFILE_EXTREME;
        }
        return PROFILE_CUSTOM;
    }

    public void save(Context ctx) {
        clamp();
        SharedPreferences.Editor ed = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
        ed.putInt(KEY_CPU_MIN_KHZ, cpuMinKhz);
        ed.putInt(KEY_CPU_MAX_KHZ, cpuMaxKhz);
        ed.putInt(KEY_GPU_MHZ, gpuMhz);
        ed.putBoolean(KEY_GPU_TEMPCTRL, gpuTempCtrl);
        ed.putInt(KEY_RAM_MIN_KHZ, ramMinKhz);
        ed.putInt(KEY_RAM_MAX_KHZ, ramMaxKhz);
        ed.putInt(KEY_THERMAL_TRIP0, thermalTrip0);
        ed.putInt(KEY_THERMAL_TRIP1, thermalTrip1);
        ed.putString(KEY_GOVERNOR, governor == null ? "performance" : governor);
        ed.putBoolean(KEY_BOOST_900, boostCharge900);
        ed.putBoolean(KEY_APPLY_ON_BOOT, applyOnBoot);
        ed.putBoolean(KEY_USER_SAVED_PROFILE, userSavedProfile);
        ed.putString(KEY_ACTIVE_PROFILE, activeProfile == null ? PROFILE_CUSTOM : activeProfile);
        ed.putInt(KEY_DISPLAY_R, displayR);
        ed.putInt(KEY_DISPLAY_G, displayG);
        ed.putInt(KEY_DISPLAY_B, displayB);
        ed.putBoolean(KEY_EYECARE_ENABLED, eyeCareEnabled);
        ed.putBoolean(KEY_SNAPPY_TOUCH, snappyTouch);
        ed.apply();
    }
}
