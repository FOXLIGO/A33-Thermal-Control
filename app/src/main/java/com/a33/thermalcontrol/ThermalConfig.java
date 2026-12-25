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
    private static final String KEY_GOVERNOR = "governor";
    private static final String KEY_BOOST_900 = "boost_900ma";
    private static final String KEY_APPLY_ON_BOOT = "apply_on_boot";
    private static final String KEY_ACTIVE_PROFILE = "active_profile";

    public static final String PROFILE_COOL = "cool";
    public static final String PROFILE_BALANCED = "balanced";
    public static final String PROFILE_GAMING = "gaming";
    public static final String PROFILE_CUSTOM = "custom";

    public static final int CPU_SAFE_MAX_KHZ = 1344000;
    public static final int[] CPU_FALLBACK_KHZ = {
            480000, 600000, 648000, 720000, 816000, 912000, 1008000, 1104000, 1200000, 1344000
    };
    public static final int[] GPU_OPTIONS_MHZ = {144, 240, 312, 384, 408};
    public static final int[] RAM_OPTIONS_KHZ = {168000, 240000, 312000, 384000, 456000};

    public static final int THERMAL_MIN = 50;
    public static final int THERMAL_MAX = 98;

    public int cpuMinKhz;
    public int cpuMaxKhz;
    public int gpuMhz;
    public boolean gpuTempCtrl;
    public int ramMinKhz;
    public int ramMaxKhz;
    public int thermalTrip0;
    public String governor;
    public boolean boostCharge900;
    public boolean applyOnBoot;
    public String activeProfile;

    public ThermalConfig() {
        this.cpuMinKhz = 480000;
        this.cpuMaxKhz = 1200000;
        this.gpuMhz = 384;
        this.gpuTempCtrl = true;
        this.ramMinKhz = 168000;
        this.ramMaxKhz = 456000;
        this.thermalTrip0 = 80;
        this.governor = "interactive";
        this.boostCharge900 = false;
        this.applyOnBoot = false;
        this.activeProfile = PROFILE_BALANCED;
    }

    public void clamp() {
        if (cpuMaxKhz > CPU_SAFE_MAX_KHZ) cpuMaxKhz = CPU_SAFE_MAX_KHZ;
        if (cpuMinKhz > cpuMaxKhz) cpuMinKhz = cpuMaxKhz;
        if (ramMinKhz > ramMaxKhz) ramMinKhz = ramMaxKhz;
        if (thermalTrip0 < THERMAL_MIN) thermalTrip0 = THERMAL_MIN;
        if (thermalTrip0 > THERMAL_MAX) thermalTrip0 = THERMAL_MAX;
    }

    public static ThermalConfig profileCool(boolean keepBoot, boolean keepGpuTempCtrl, boolean keepBoost) {
        ThermalConfig c = new ThermalConfig();
        c.cpuMinKhz = 480000;
        c.cpuMaxKhz = 816000;
        c.gpuMhz = 240;
        c.gpuTempCtrl = keepGpuTempCtrl;
        c.ramMinKhz = 168000;
        c.ramMaxKhz = 456000;
        c.thermalTrip0 = 70;
        c.governor = "interactive";
        c.boostCharge900 = keepBoost;
        c.applyOnBoot = keepBoot;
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
        c.ramMaxKhz = 456000;
        c.thermalTrip0 = 80;
        c.governor = "interactive";
        c.boostCharge900 = keepBoost;
        c.applyOnBoot = keepBoot;
        c.activeProfile = PROFILE_BALANCED;
        return c;
    }

    public static ThermalConfig profileGaming(boolean keepBoot, boolean keepGpuTempCtrl, boolean keepBoost) {
        ThermalConfig c = new ThermalConfig();
        c.cpuMinKhz = 816000;
        c.cpuMaxKhz = 1344000;
        c.gpuMhz = 408;
        c.gpuTempCtrl = keepGpuTempCtrl;
        c.ramMinKhz = 456000;
        c.ramMaxKhz = 456000;
        c.thermalTrip0 = 88;
        c.governor = "interactive";
        c.boostCharge900 = keepBoost;
        c.applyOnBoot = keepBoot;
        c.activeProfile = PROFILE_GAMING;
        return c;
    }

    public static ThermalConfig load(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        ThermalConfig c = new ThermalConfig();
        c.cpuMinKhz = sp.getInt(KEY_CPU_MIN_KHZ, 480000);
        c.cpuMaxKhz = sp.getInt(KEY_CPU_MAX_KHZ, 1200000);
        c.gpuMhz = sp.getInt(KEY_GPU_MHZ, 384);
        c.gpuTempCtrl = sp.getBoolean(KEY_GPU_TEMPCTRL, true);
        c.ramMinKhz = sp.getInt(KEY_RAM_MIN_KHZ, 168000);
        c.ramMaxKhz = sp.getInt(KEY_RAM_MAX_KHZ, 456000);
        c.thermalTrip0 = sp.getInt(KEY_THERMAL_TRIP0, 80);
        c.governor = sp.getString(KEY_GOVERNOR, "interactive");
        c.boostCharge900 = sp.getBoolean(KEY_BOOST_900, false);
        c.applyOnBoot = sp.getBoolean(KEY_APPLY_ON_BOOT, false);
        c.activeProfile = sp.getString(KEY_ACTIVE_PROFILE, PROFILE_CUSTOM);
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

        c.cpuMinKhz = cpuMin > 0 ? cpuMin : saved.cpuMinKhz;
        c.cpuMaxKhz = cpuMax > 0 ? Math.min(cpuMax, CPU_SAFE_MAX_KHZ) : saved.cpuMaxKhz;
        c.gpuMhz = gpuMhz > 0 ? gpuMhz : saved.gpuMhz;
        c.gpuTempCtrl = SysfsHelper.readGpuTempCtrl();
        c.ramMinKhz = ramMin > 0 ? ramMin : saved.ramMinKhz;
        c.ramMaxKhz = ramMax > 0 ? ramMax : saved.ramMaxKhz;
        c.thermalTrip0 = (trip0 >= THERMAL_MIN && trip0 <= THERMAL_MAX) ? trip0 : saved.thermalTrip0;
        c.governor = saved.governor;
        c.boostCharge900 = saved.boostCharge900;
        c.applyOnBoot = saved.applyOnBoot;
        c.clamp();
        c.activeProfile = detectProfile(c);
        return c;
    }

    public static String detectProfile(ThermalConfig c) {
        if (c.cpuMaxKhz == 816000 && c.gpuMhz == 240 && c.ramMinKhz == 168000 && c.ramMaxKhz == 456000 && c.thermalTrip0 == 70) {
            return PROFILE_COOL;
        }
        if (c.cpuMaxKhz == 1200000 && c.gpuMhz == 384 && c.ramMinKhz == 168000 && c.ramMaxKhz == 456000 && c.thermalTrip0 == 80) {
            return PROFILE_BALANCED;
        }
        if (c.cpuMaxKhz == 1344000 && c.gpuMhz == 408 && c.ramMinKhz == 456000 && c.ramMaxKhz == 456000 && c.thermalTrip0 == 88) {
            return PROFILE_GAMING;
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
        ed.putString(KEY_GOVERNOR, governor == null ? "interactive" : governor);
        ed.putBoolean(KEY_BOOST_900, boostCharge900);
        ed.putBoolean(KEY_APPLY_ON_BOOT, applyOnBoot);
        ed.putString(KEY_ACTIVE_PROFILE, activeProfile == null ? PROFILE_CUSTOM : activeProfile);
        ed.apply();
    }
}
