package com.a33.thermalcontrol;

import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SysfsHelper {
    private static final String TAG = "ThermalControl";

    public static final String THERMAL_TEMP = "/sys/class/thermal/thermal_zone0/temp";
    public static final String THERMAL_TRIP_0 = "/sys/class/thermal/thermal_zone0/trip_point_0_temp";
    public static final String THERMAL_TRIP_1 = "/sys/class/thermal/thermal_zone0/trip_point_1_temp";
    public static final String THERMAL_TRIP_2 = "/sys/class/thermal/thermal_zone0/trip_point_2_temp";

    public static final String CPU_CUR_FREQ = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq";
    public static final String CPU_MIN_FREQ = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_min_freq";
    public static final String CPU_MAX_FREQ = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq";
    public static final String CPU_AVAIL_FREQS = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_available_frequencies";
    public static final String CPU_GOVERNOR = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor";
    public static final String SUNXI_ROOMAGE = "/sys/devices/platform/sunxi-budget-cooling/roomage";

    public static final String GPU_MANUAL = "/sys/devices/platform/mali-utgard.0/dvfs/manual";
    public static final String GPU_VOLTAGE = "/sys/devices/platform/mali-utgard.0/dvfs/voltage";
    public static final String GPU_TEMPCTRL = "/sys/devices/platform/mali-utgard.0/dvfs/tempctrl";

    public static final String DDR_CUR_FREQ = "/sys/devices/platform/sunxi-ddrfreq/devfreq/sunxi-ddrfreq/cur_freq";
    public static final String DDR_MIN_FREQ = "/sys/devices/platform/sunxi-ddrfreq/devfreq/sunxi-ddrfreq/scaling_min_freq";
    public static final String DDR_MAX_FREQ = "/sys/devices/platform/sunxi-ddrfreq/devfreq/sunxi-ddrfreq/scaling_max_freq";

    public static final String PROC_MEMINFO = "/proc/meminfo";
    public static final String PROC_SWAPS = "/proc/swaps";

    // AXP223 battery telemetry & charging nodes
    public static final String BAT_CAPACITY = "/sys/class/power_supply/battery/capacity";
    public static final String BAT_VOLTAGE_NOW = "/sys/class/power_supply/battery/voltage_now";
    public static final String BAT_CURRENT_NOW = "/sys/class/power_supply/battery/current_now";
    public static final String BAT_STATUS = "/sys/class/power_supply/battery/status";
    public static final String BAT_TEMP = "/sys/class/power_supply/battery/temp";
    public static final String BAT_CHG_LIMIT = "/sys/class/power_supply/battery/chgintmicrocur";

    // Display backlight & interactive governor nodes (v1.3.0)
    public static final String LCD_BACKLIGHT = "/sys/class/disp/disp/attr/lcdbl";
    public static final String INTERACTIVE_DIR = "/sys/devices/system/cpu/cpufreq/interactive";
    public static final String INT_HISPEED_FREQ = INTERACTIVE_DIR + "/hispeed_freq";
    public static final String INT_GO_HISPEED_LOAD = INTERACTIVE_DIR + "/go_hispeed_load";
    public static final String INT_TIMER_RATE = INTERACTIVE_DIR + "/timer_rate";
    public static final String INT_MIN_SAMPLE_TIME = INTERACTIVE_DIR + "/min_sample_time";

    public static final int RAM_MIN_DYNAMIC_KHZ = 168000;
    public static final int RAM_MAX_KHZ = 456000;

    private static final Pattern FIRST_INT = Pattern.compile("(-?\\d+)");
    private static final Pattern STATUS_PATTERN = Pattern.compile("status\\s*:\\s*(\\d+)");
    private static final Pattern ROOMAGE_MAX_PATTERN = Pattern.compile("roomage\\s*:\\s*\\d+,\\d+,\\d+,\\d+,(\\d+)");

    private SysfsHelper() {}

    public static String readFirstLine(String path) {
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(path), 256);
            String line = reader.readLine();
            return line == null ? "" : line.trim();
        } catch (IOException e) {
            return "";
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {}
            }
        }
    }

    public static String readAll(String path) {
        BufferedReader reader = null;
        StringBuilder sb = new StringBuilder();
        try {
            reader = new BufferedReader(new FileReader(path), 512);
            String line;
            while ((line = reader.readLine()) != null) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(line);
            }
            return sb.toString().trim();
        } catch (IOException e) {
            return "";
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {}
            }
        }
    }

    public static boolean writeNode(String path, String value) {
        FileOutputStream fos = null;
        try {
            File f = new File(path);
            if (!f.exists() || !f.canWrite()) {
                Log.w(TAG, "Node not writable: " + path);
                return false;
            }
            fos = new FileOutputStream(f, false);
            fos.write((value + "\n").getBytes(Charset.forName("US-ASCII")));
            fos.flush();
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Write failed for " + path + " = " + value + ": " + e.getMessage());
            return false;
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {}
            }
        }
    }

    public static int parseFirstInt(String raw, int fallback) {
        if (raw == null || raw.isEmpty()) return fallback;
        Matcher m = FIRST_INT.matcher(raw);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {}
        }
        return fallback;
    }

    public static int readTempC() {
        int val = parseFirstInt(readFirstLine(THERMAL_TEMP), -1);
        // Handle millidegrees if any kernel returns > 200
        if (val > 200) {
            val = val / 1000;
        }
        return val;
    }

    public static int readTrip0C() {
        return parseFirstInt(readFirstLine(THERMAL_TRIP_0), 75);
    }

    public static int readTrip1C() {
        return parseFirstInt(readFirstLine(THERMAL_TRIP_1), 83);
    }

    public static int readTrip2C() {
        return parseFirstInt(readFirstLine(THERMAL_TRIP_2), 110);
    }

    public static int readCpuCurKhz() {
        return parseFirstInt(readFirstLine(CPU_CUR_FREQ), -1);
    }

    public static int readCpuMinKhz() {
        return parseFirstInt(readFirstLine(CPU_MIN_FREQ), -1);
    }

    public static int readCpuMaxKhz() {
        return parseFirstInt(readFirstLine(CPU_MAX_FREQ), -1);
    }

    public static int[] readAvailableCpuFreqsKhz() {
        String raw = readFirstLine(CPU_AVAIL_FREQS);
        if (raw == null || raw.isEmpty()) {
            return ThermalConfig.CPU_FALLBACK_KHZ;
        }
        String[] parts = raw.trim().split("\\s+");
        java.util.ArrayList<Integer> list = new java.util.ArrayList<Integer>(parts.length);
        for (String p : parts) {
            int val = parseFirstInt(p, -1);
            if (val > 0 && val <= ThermalConfig.CPU_SAFE_MAX_KHZ && !list.contains(val)) {
                list.add(val);
            }
        }
        if (list.isEmpty()) {
            return ThermalConfig.CPU_FALLBACK_KHZ;
        }
        java.util.Collections.sort(list);
        int[] out = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            out[i] = list.get(i);
        }
        return out;
    }

    public static int readRoomageMaxKhz() {
        String s = readFirstLine(SUNXI_ROOMAGE);
        Matcher m = ROOMAGE_MAX_PATTERN.matcher(s);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {}
        }
        return -1;
    }

    public static String readCpuGovernor() {
        String g = readFirstLine(CPU_GOVERNOR);
        return g.isEmpty() ? "—" : g;
    }

    public static int readGpuMhz() {
        // On Allwinner Mali Utgard, reads e.g. "504 MHz"
        return parseFirstInt(readFirstLine(GPU_MANUAL), -1);
    }

    public static int readGpuVoltageMv() {
        // Reads e.g. "1260 mV"
        return parseFirstInt(readFirstLine(GPU_VOLTAGE), -1);
    }

    /**
     * Safe GPU voltage + frequency sequencing for FoxyKernel V16 BEAST:
     *   504 -> 1260 mV, 456 -> 1200 mV, <=408 -> 1100 mV
     * Stepping UP: write voltage FIRST, then manual.
     * Stepping DOWN: write manual FIRST, then voltage.
     */
    public static boolean writeGpuFreqSafe(int targetMhz) {
        int curMhz = readGpuMhz();
        int targetMv = ThermalConfig.gpuVoltageForMhz(targetMhz);
        int curMv = readGpuVoltageMv();
        boolean steppingUp = (curMhz <= 0 || targetMhz > curMhz || (curMv > 0 && targetMv > curMv));
        boolean hasVoltNode = new File(GPU_VOLTAGE).exists();

        if (!hasVoltNode) {
            return writeNode(GPU_MANUAL, String.valueOf(targetMhz));
        }
        if (steppingUp) {
            boolean vOk = writeNode(GPU_VOLTAGE, String.valueOf(targetMv));
            boolean fOk = writeNode(GPU_MANUAL, String.valueOf(targetMhz));
            return vOk && fOk;
        } else {
            boolean fOk = writeNode(GPU_MANUAL, String.valueOf(targetMhz));
            boolean vOk = writeNode(GPU_VOLTAGE, String.valueOf(targetMv));
            return fOk && vOk;
        }
    }

    public static boolean writeCpuGovernor(String gov) {
        if (gov == null || gov.isEmpty()) return false;
        File govFile = new File(CPU_GOVERNOR);
        if (govFile.exists() && govFile.canWrite() && writeNode(CPU_GOVERNOR, gov)) {
            return true;
        }
        return runRootCommand("echo " + gov + " > " + CPU_GOVERNOR);
    }

    public static boolean readGpuTempCtrl() {
        String raw = readAll(GPU_TEMPCTRL);
        Matcher m = STATUS_PATTERN.matcher(raw);
        if (m.find()) {
            return "1".equals(m.group(1));
        }
        return parseFirstInt(raw, 1) == 1;
    }

    public static int readDdrCurKhz() {
        return parseFirstInt(readFirstLine(DDR_CUR_FREQ), -1);
    }

    public static int readDdrMinKhz() {
        return parseFirstInt(readFirstLine(DDR_MIN_FREQ), -1);
    }

    public static int readDdrMaxKhz() {
        return parseFirstInt(readFirstLine(DDR_MAX_FREQ), -1);
    }

    /**
     * Reads /proc/meminfo into out[0] = availMb (MemFree+Buffers+Cached), out[1] = totalMb.
     */
    public static void readMemStatsMb(int[] out) {
        out[0] = -1;
        out[1] = -1;
        BufferedReader reader = null;
        long memTotalKb = -1;
        long memFreeKb = 0;
        long buffersKb = 0;
        long cachedKb = 0;
        try {
            reader = new BufferedReader(new FileReader(PROC_MEMINFO), 512);
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("MemTotal:")) {
                    memTotalKb = parseFirstInt(line, -1);
                } else if (line.startsWith("MemFree:")) {
                    memFreeKb = parseFirstInt(line, 0);
                } else if (line.startsWith("Buffers:")) {
                    buffersKb = parseFirstInt(line, 0);
                } else if (line.startsWith("Cached:")) {
                    cachedKb = parseFirstInt(line, 0);
                }
            }
            if (memTotalKb >= 0) {
                out[0] = (int) ((memFreeKb + buffersKb + cachedKb) / 1024L);
                out[1] = (int) (memTotalKb / 1024L);
            }
        } catch (IOException ignored) {
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {}
            }
        }
    }

    /**
     * Reads /proc/swaps zram0 into out[0] = usedMb, out[1] = totalMb.
     */
    public static void readZramStatsMb(int[] out) {
        out[0] = 0;
        out[1] = 0;
        BufferedReader reader = null;
        long usedKb = 0;
        long totalKb = 0;
        try {
            reader = new BufferedReader(new FileReader(PROC_SWAPS), 512);
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("zram")) {
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 4) {
                        totalKb += parseFirstInt(parts[2], 0);
                        usedKb += parseFirstInt(parts[3], 0);
                    }
                }
            }
            out[0] = (int) (usedKb / 1024L);
            out[1] = (int) (totalKb / 1024L);
        } catch (IOException ignored) {
            out[0] = -1;
            out[1] = -1;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {}
            }
        }
    }

    public static int readBatteryCapacity() {
        return parseFirstInt(readFirstLine(BAT_CAPACITY), -1);
    }

    public static int readBatteryVoltageMv() {
        int raw = parseFirstInt(readFirstLine(BAT_VOLTAGE_NOW), -1);
        if (raw <= 0) return -1;
        // Allwinner reports uV (>10000); convert to mV
        return raw > 10000 ? raw / 1000 : raw;
    }

    public static int readBatteryCurrentMa() {
        int raw = parseFirstInt(readFirstLine(BAT_CURRENT_NOW), Integer.MIN_VALUE);
        if (raw == Integer.MIN_VALUE) return Integer.MIN_VALUE;
        // uA -> mA if magnitude > 5000
        return Math.abs(raw) > 5000 ? raw / 1000 : raw;
    }

    public static String readBatteryStatus() {
        String s = readFirstLine(BAT_STATUS);
        return s.isEmpty() ? "—" : s;
    }

    public static int readBatteryTempC() {
        int raw = parseFirstInt(readFirstLine(BAT_TEMP), -1);
        if (raw < 0) return -1;
        // Tenths of °C (e.g. 320 -> 32°C)
        return raw > 150 ? raw / 10 : raw;
    }

    public static int readChgLimitMa() {
        int raw = parseFirstInt(readFirstLine(BAT_CHG_LIMIT), -1);
        if (raw < 0) return -1;
        return raw > 5000 ? raw / 1000 : raw;
    }

    public static boolean boostCharge900mA() {
        return writeNode(BAT_CHG_LIMIT, "900000");
    }

    public static int readLcdBacklight() {
        return parseFirstInt(readFirstLine(LCD_BACKLIGHT), -1);
    }

    /**
     * Runs a shell command via Allwinner's /system/xbin/su using stdin pipe
     * (avoids direct-execvp failures with shell built-ins like echo/redirection).
     */
    public static boolean runRootCommand(String shellCmd) {
        String suBin = new File("/system/xbin/su").exists() ? "/system/xbin/su" : "su";
        Process p = null;
        java.io.DataOutputStream os = null;
        try {
            p = Runtime.getRuntime().exec(suBin);
            os = new java.io.DataOutputStream(p.getOutputStream());
            os.writeBytes(shellCmd + "\nexit\n");
            os.flush();
            // Drain stdout/stderr to avoid blocking
            java.io.InputStream is = p.getInputStream();
            java.io.InputStream es = p.getErrorStream();
            byte[] buf = new byte[256];
            while (is.read(buf) != -1) { /* discard */ }
            while (es.read(buf) != -1) { /* discard */ }
            int rc = p.waitFor();
            return rc == 0;
        } catch (Exception e) {
            Log.e(TAG, "Root cmd failed (" + shellCmd + "): " + e.getMessage());
            return false;
        } finally {
            if (os != null) {
                try { os.close(); } catch (IOException ignored) {}
            }
            if (p != null) {
                p.destroy();
            }
        }
    }

    public static boolean writeLcdBacklight(int value) {
        int clamped = Math.max(5, Math.min(255, value));
        if (writeNode(LCD_BACKLIGHT, String.valueOf(clamped))) {
            return true;
        }
        return runRootCommand("echo " + clamped + " > " + LCD_BACKLIGHT);
    }

    public static boolean applySnappyTouch(boolean enabled) {
        String curGov = readCpuGovernor();
        if (enabled && "performance".equals(curGov)) {
            // Switch to interactive first so interactive/* nodes appear
            writeCpuGovernor("interactive");
        }
        File hiFile = new File(INT_HISPEED_FREQ);
        if (!hiFile.exists()) {
            return false;
        }
        String hispeed = enabled ? "1008000" : "816000";
        String goLoad = enabled ? "70" : "85";
        String timerRate = enabled ? "20000" : "30000";
        String minSample = enabled ? "40000" : "20000";

        // Try direct FileOutputStream writes first (0666 nodes, zero su!)
        boolean ok = writeNode(INT_HISPEED_FREQ, hispeed)
                & writeNode(INT_GO_HISPEED_LOAD, goLoad)
                & writeNode(INT_TIMER_RATE, timerRate)
                & writeNode(INT_MIN_SAMPLE_TIME, minSample);
        if (ok) {
            return true;
        }
        String cmd = "echo " + hispeed + " > " + INT_HISPEED_FREQ
                + " && echo " + goLoad + " > " + INT_GO_HISPEED_LOAD
                + " && echo " + timerRate + " > " + INT_TIMER_RATE
                + " && echo " + minSample + " > " + INT_MIN_SAMPLE_TIME;
        return runRootCommand(cmd);
    }

    /**
     * Applies Android 5.1.1 SurfaceFlinger 1015 Pure-RGB color matrix.
     * Uses /system/xbin/foxy_display directly via ProcessBuilder (zero su!) when installed.
     */
    public static boolean applyDisplayColorMatrix(int rPct, int gPct, int bPct) {
        int r = Math.max(50, Math.min(100, rPct));
        int g = Math.max(50, Math.min(100, gPct));
        int b = Math.max(50, Math.min(100, bPct));
        boolean isStock = (r == 100 && g == 100 && b == 100);

        File helper = new File("/system/xbin/foxy_display");
        if (helper.exists() && helper.canExecute()) {
            Process p = null;
            try {
                ProcessBuilder pb;
                if (isStock) {
                    pb = new ProcessBuilder("/system/xbin/foxy_display", "reset");
                } else {
                    pb = new ProcessBuilder(
                            "/system/xbin/foxy_display",
                            String.format(java.util.Locale.US, "%.2f", r / 100.0f),
                            String.format(java.util.Locale.US, "%.2f", g / 100.0f),
                            String.format(java.util.Locale.US, "%.2f", b / 100.0f)
                    );
                }
                pb.redirectErrorStream(true);
                p = pb.start();
                java.io.InputStream is = p.getInputStream();
                byte[] buf = new byte[256];
                while (is.read(buf) != -1) { /* drain */ }
                return p.waitFor() == 0;
            } catch (Exception e) {
                Log.e(TAG, "foxy_display failed: " + e.getMessage());
                return false;
            } finally {
                if (p != null) {
                    p.destroy();
                }
            }
        }

        // Fallback to root shell only if /system/xbin/foxy_display is absent
        String cmd;
        if (isStock) {
            cmd = "/system/bin/service call SurfaceFlinger 1015 i32 0";
        } else {
            int rBits = Float.floatToRawIntBits(r / 100.0f);
            int gBits = Float.floatToRawIntBits(g / 100.0f);
            int bBits = Float.floatToRawIntBits(b / 100.0f);
            cmd = "/system/bin/service call SurfaceFlinger 1015 i32 1"
                    + " i32 " + rBits + " i32 0 i32 0 i32 0"
                    + " i32 0 i32 " + gBits + " i32 0 i32 0"
                    + " i32 0 i32 0 i32 " + bBits + " i32 0"
                    + " i32 0 i32 0 i32 0 i32 1065353216";
        }
        return runRootCommand(cmd);
    }

    public static ApplyResult applyConfig(ThermalConfig cfg) {
        cfg.clamp();
        StringBuilder details = new StringBuilder();
        boolean allOk = true;

        // CRITICAL WRITE ORDER:
        // 1. Write roomage ceiling FIRST ("0 0 0 0 <max> 4 0 0")
        // 2. Write cpu0 scaling_max_freq SECOND
        // 3. Write cpu0 scaling_min_freq THIRD
        String roomageVal = "0 0 0 0 " + cfg.cpuMaxKhz + " 4 0 0";
        boolean roomageOk = writeNode(SUNXI_ROOMAGE, roomageVal);
        boolean cpuMaxOk = writeNode(CPU_MAX_FREQ, String.valueOf(cfg.cpuMaxKhz));
        boolean cpuMinOk = writeNode(CPU_MIN_FREQ, String.valueOf(cfg.cpuMinKhz));
        if (!roomageOk || !cpuMaxOk || !cpuMinOk) {
            allOk = false;
            details.append("CPU write err; ");
        }

        // Governor write (supports direct 0666 or root fallback)
        if (cfg.governor != null && !cfg.governor.isEmpty()) {
            writeCpuGovernor(cfg.governor);
        }

        // Safe GPU voltage + frequency sequencing + tempctrl
        boolean gpuOk = writeGpuFreqSafe(cfg.gpuMhz);
        boolean gpuTempOk = writeNode(GPU_TEMPCTRL, cfg.gpuTempCtrl ? "1" : "0");
        if (!gpuOk || !gpuTempOk) {
            allOk = false;
            details.append("GPU write err; ");
        }

        // RAM DDR freq: write max first when raising, min first when lowering
        int curRamMax = readDdrMaxKhz();
        boolean ramOk;
        if (cfg.ramMinKhz > curRamMax && curRamMax > 0) {
            ramOk = writeNode(DDR_MAX_FREQ, String.valueOf(cfg.ramMaxKhz))
                    && writeNode(DDR_MIN_FREQ, String.valueOf(cfg.ramMinKhz));
        } else {
            ramOk = writeNode(DDR_MIN_FREQ, String.valueOf(cfg.ramMinKhz))
                    && writeNode(DDR_MAX_FREQ, String.valueOf(cfg.ramMaxKhz));
        }
        if (!ramOk) {
            allOk = false;
            details.append("RAM write err; ");
        }

        // Thermal trip points (Trip1 strictly capped at 94 C, below RO trip_point_2_temp = 95 C)
        int trip0 = Math.max(ThermalConfig.THERMAL_MIN, Math.min(ThermalConfig.THERMAL_MAX, cfg.thermalTrip0));
        int trip1 = Math.max(trip0 + 2, Math.min(ThermalConfig.TRIP1_MAX, cfg.thermalTrip1));
        boolean t0Ok = writeNode(THERMAL_TRIP_0, String.valueOf(trip0));
        boolean t1Ok = writeNode(THERMAL_TRIP_1, String.valueOf(trip1));
        if (!t0Ok || !t1Ok) {
            allOk = false;
            details.append("Thermal write err; ");
        }

        // Read back live values to verify
        int liveCpuMin = readCpuMinKhz();
        int liveCpuKhz = readCpuMaxKhz();
        int liveRoomageKhz = readRoomageMaxKhz();
        int liveGpuMhz = readGpuMhz();
        int liveGpuMv = readGpuVoltageMv();
        int liveRamMin = readDdrMinKhz();
        int liveRamMax = readDdrMaxKhz();
        int liveTrip0 = readTrip0C();
        int liveTrip1 = readTrip1C();

        boolean verified = allOk
                && liveCpuKhz == cfg.cpuMaxKhz
                && (liveCpuMin == -1 || liveCpuMin == cfg.cpuMinKhz)
                && (liveRoomageKhz == -1 || liveRoomageKhz == cfg.cpuMaxKhz)
                && liveGpuMhz == cfg.gpuMhz
                && liveRamMin == cfg.ramMinKhz
                && liveRamMax == cfg.ramMaxKhz
                && liveTrip0 == trip0
                && liveTrip1 == trip1;

        String summary = String.format(
                "CPU %d-%d MHz | GPU %d MHz @ %d mV | RAM %d-%d MHz | Trip %d/%d°C",
                liveCpuMin > 0 ? liveCpuMin / 1000 : -1,
                liveCpuKhz > 0 ? liveCpuKhz / 1000 : -1,
                liveGpuMhz,
                liveGpuMv,
                liveRamMin > 0 ? liveRamMin / 1000 : -1,
                liveRamMax > 0 ? liveRamMax / 1000 : -1,
                liveTrip0,
                liveTrip1
        );

        String msg = verified
                ? "Verified ✓  " + summary
                : "Partial/Mismatch: " + details + summary;

        return new ApplyResult(verified, msg);
    }

    public static final class ApplyResult {
        public final boolean verified;
        public final String message;

        public ApplyResult(boolean verified, String message) {
            this.verified = verified;
            this.message = message;
        }
    }
}
