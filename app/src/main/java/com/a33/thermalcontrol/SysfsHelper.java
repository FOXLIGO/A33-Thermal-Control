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
    public static final String CPU_MAX_FREQ = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq";
    public static final String CPU_GOVERNOR = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor";
    public static final String SUNXI_ROOMAGE = "/sys/devices/platform/sunxi-budget-cooling/roomage";

    public static final String GPU_MANUAL = "/sys/devices/platform/mali-utgard.0/dvfs/manual";
    public static final String GPU_TEMPCTRL = "/sys/devices/platform/mali-utgard.0/dvfs/tempctrl";

    public static final String DDR_CUR_FREQ = "/sys/devices/platform/sunxi-ddrfreq/devfreq/sunxi-ddrfreq/cur_freq";
    public static final String DDR_MIN_FREQ = "/sys/devices/platform/sunxi-ddrfreq/devfreq/sunxi-ddrfreq/scaling_min_freq";
    public static final String DDR_MAX_FREQ = "/sys/devices/platform/sunxi-ddrfreq/devfreq/sunxi-ddrfreq/scaling_max_freq";

    public static final String PROC_MEMINFO = "/proc/meminfo";
    public static final String PROC_SWAPS = "/proc/swaps";

    public static final int RAM_MIN_DYNAMIC_KHZ = 168000;
    public static final int RAM_MAX_KHZ = 456000;

    private static final Pattern FIRST_INT = Pattern.compile("(\\d+)");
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

    public static int readCpuMaxKhz() {
        return parseFirstInt(readFirstLine(CPU_MAX_FREQ), -1);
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
        // On Allwinner Mali Utgard, reads e.g. "408 MHz"
        return parseFirstInt(readFirstLine(GPU_MANUAL), -1);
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

    public static int readFreeRamMb() {
        BufferedReader reader = null;
        long memFreeKb = 0;
        long buffersKb = 0;
        long cachedKb = 0;
        long memAvailableKb = -1;
        try {
            reader = new BufferedReader(new FileReader(PROC_MEMINFO), 512);
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("MemAvailable:")) {
                    memAvailableKb = parseFirstInt(line, -1);
                } else if (line.startsWith("MemFree:")) {
                    memFreeKb = parseFirstInt(line, 0);
                } else if (line.startsWith("Buffers:")) {
                    buffersKb = parseFirstInt(line, 0);
                } else if (line.startsWith("Cached:")) {
                    cachedKb = parseFirstInt(line, 0);
                }
            }
            long availKb = memAvailableKb >= 0 ? memAvailableKb : (memFreeKb + buffersKb + cachedKb);
            return (int) (availKb / 1024L);
        } catch (IOException e) {
            return -1;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {}
            }
        }
    }

    public static int readZramUsedMb() {
        BufferedReader reader = null;
        long usedKb = 0;
        boolean found = false;
        try {
            reader = new BufferedReader(new FileReader(PROC_SWAPS), 512);
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("zram")) {
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 4) {
                        usedKb += parseFirstInt(parts[3], 0);
                        found = true;
                    }
                }
            }
            return found ? (int) (usedKb / 1024L) : 0;
        } catch (IOException e) {
            return -1;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {}
            }
        }
    }

    public static ApplyResult applyConfig(ThermalConfig cfg) {
        StringBuilder details = new StringBuilder();
        boolean allOk = true;

        // CRITICAL WRITE ORDER:
        // 1. Write roomage ceiling FIRST ("0 0 0 0 <khz> 4 0 0")
        // 2. Write cpu0 scaling_max_freq SECOND ("<khz>")
        String roomageVal = "0 0 0 0 " + cfg.cpuMaxKhz + " 4 0 0";
        boolean roomageOk = writeNode(SUNXI_ROOMAGE, roomageVal);
        boolean cpuMaxOk = writeNode(CPU_MAX_FREQ, String.valueOf(cfg.cpuMaxKhz));
        if (!roomageOk || !cpuMaxOk) {
            allOk = false;
            details.append("CPU write err; ");
        }

        // Governor write is best-effort because scaling_governor may be 0660 system:system
        if (cfg.governor != null && !cfg.governor.isEmpty()) {
            File govFile = new File(CPU_GOVERNOR);
            if (govFile.exists() && govFile.canWrite()) {
                writeNode(CPU_GOVERNOR, cfg.governor);
            }
        }

        // GPU frequency and tempctrl
        boolean gpuOk = writeNode(GPU_MANUAL, String.valueOf(cfg.gpuMhz));
        boolean gpuTempOk = writeNode(GPU_TEMPCTRL, cfg.gpuTempCtrl ? "1" : "0");
        if (!gpuOk || !gpuTempOk) {
            allOk = false;
            details.append("GPU write err; ");
        }

        // RAM DDR freq:
        // Locked max: raise max first, then min. Dynamic: lower min first, then set max.
        boolean ramOk;
        if (cfg.ramLocked) {
            boolean m1 = writeNode(DDR_MAX_FREQ, String.valueOf(RAM_MAX_KHZ));
            boolean m2 = writeNode(DDR_MIN_FREQ, String.valueOf(RAM_MAX_KHZ));
            ramOk = m1 && m2;
        } else {
            boolean m1 = writeNode(DDR_MIN_FREQ, String.valueOf(RAM_MIN_DYNAMIC_KHZ));
            boolean m2 = writeNode(DDR_MAX_FREQ, String.valueOf(RAM_MAX_KHZ));
            ramOk = m1 && m2;
        }
        if (!ramOk) {
            allOk = false;
            details.append("RAM write err; ");
        }

        // Thermal trip points
        int trip0 = cfg.thermalTrip0;
        int trip1 = Math.min(trip0 + 8, 100);
        boolean t0Ok = writeNode(THERMAL_TRIP_0, String.valueOf(trip0));
        boolean t1Ok = writeNode(THERMAL_TRIP_1, String.valueOf(trip1));
        if (!t0Ok || !t1Ok) {
            allOk = false;
            details.append("Thermal write err; ");
        }

        // Read back live values to verify
        int liveCpuKhz = readCpuMaxKhz();
        int liveRoomageKhz = readRoomageMaxKhz();
        int liveGpuMhz = readGpuMhz();
        int liveRamMin = readDdrMinKhz();
        int liveRamMax = readDdrMaxKhz();
        int liveTrip0 = readTrip0C();
        int liveTrip1 = readTrip1C();

        int expectedRamMin = cfg.ramLocked ? RAM_MAX_KHZ : RAM_MIN_DYNAMIC_KHZ;
        boolean verified = allOk
                && liveCpuKhz == cfg.cpuMaxKhz
                && (liveRoomageKhz == -1 || liveRoomageKhz == cfg.cpuMaxKhz)
                && liveGpuMhz == cfg.gpuMhz
                && liveRamMin == expectedRamMin
                && liveRamMax == RAM_MAX_KHZ
                && liveTrip0 == trip0
                && liveTrip1 == trip1;

        String summary = String.format(
                "CPU %d/%d MHz | GPU %d MHz | RAM %d-%d MHz | Trip %d/%d°C",
                liveCpuKhz > 0 ? liveCpuKhz / 1000 : -1,
                liveRoomageKhz > 0 ? liveRoomageKhz / 1000 : -1,
                liveGpuMhz,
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
