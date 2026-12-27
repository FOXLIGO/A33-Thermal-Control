package com.a33.thermalcontrol;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final long TELEMETRY_INTERVAL_MS = 2000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final StringBuilder sb = new StringBuilder(96);
    private final int[] memStats = new int[2];
    private final int[] zramStats = new int[2];

    private int[] cpuFreqsKhz;
    private ThermalConfig config;
    private boolean updatingUi = false;

    // Telemetry views
    private TextView tvTempValue;
    private TextView tvTempBadge;
    private TextView tvCpuValue;
    private TextView tvGpuValue;
    private TextView tvRamValue;
    private TextView tvMemValue;

    // Battery views
    private TextView tvBatCap;
    private TextView tvBatVolt;
    private TextView tvBatDetails;
    private Button btnBoostCharge;

    // Profile cards (2x2 Grid)
    private View cardCool;
    private View cardBalanced;
    private View cardGaming;
    private View cardExtreme;

    // CPU Min/Max SeekBars
    private TextView tvCpuRangeLabel;
    private SeekBar seekCpuMin;
    private SeekBar seekCpuMax;

    // GPU chips (144, 252, 384, 408, 456, 504)
    private Button[] gpuButtons;

    // RAM Min/Max SeekBars
    private TextView tvRamRangeLabel;
    private SeekBar seekRamMin;
    private SeekBar seekRamMax;

    // Switches & thermal seekbar
    private Switch switchGpuTempCtrl;
    private SeekBar seekThermal;
    private TextView tvThermalLabel;
    private TextView tvCriticalBadge;
    private Switch switchBoot;

    // Apply & status
    private Button btnApply;
    private TextView tvStatusBanner;

    // Display Eye-Care & Snappy Touch views (v1.3.0)
    private Switch switchSnappyTouch;
    private Button btnDispStock;
    private Button btnDispSoft;
    private Button btnDispEyeCare;
    private Button btnDispNight;
    private TextView tvRgbR;
    private TextView tvRgbG;
    private TextView tvRgbB;
    private SeekBar seekRgbR;
    private SeekBar seekRgbG;
    private SeekBar seekRgbB;
    private TextView tvLcdBl;
    private SeekBar seekLcdBl;

    private final Runnable telemetryTick = new Runnable() {
        @Override
        public void run() {
            updateTelemetry();
            handler.postDelayed(this, TELEMETRY_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        cpuFreqsKhz = SysfsHelper.readAvailableCpuFreqsKhz();
        bindViews();
        config = ThermalConfig.readFromLiveSysfs(this);
        syncControlsFromConfig();
        wireListeners();
        updateTelemetry();

        int trip2 = SysfsHelper.readTrip2C();
        if (trip2 > 0) {
            tvCriticalBadge.setText("Critical Shutdown: " + trip2 + "°C (Hardware Protected)");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(telemetryTick);
        handler.post(telemetryTick);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(telemetryTick);
        super.onPause();
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(telemetryTick);
        super.onStop();
    }

    private void bindViews() {
        tvTempValue = (TextView) findViewById(R.id.tv_temp_value);
        tvTempBadge = (TextView) findViewById(R.id.tv_temp_badge);
        tvCpuValue = (TextView) findViewById(R.id.tv_cpu_value);
        tvGpuValue = (TextView) findViewById(R.id.tv_gpu_value);
        tvRamValue = (TextView) findViewById(R.id.tv_ram_value);
        tvMemValue = (TextView) findViewById(R.id.tv_mem_value);

        tvBatCap = (TextView) findViewById(R.id.tv_bat_cap);
        tvBatVolt = (TextView) findViewById(R.id.tv_bat_volt);
        tvBatDetails = (TextView) findViewById(R.id.tv_bat_details);
        btnBoostCharge = (Button) findViewById(R.id.btn_boost_charge);

        cardCool = findViewById(R.id.card_profile_cool);
        cardBalanced = findViewById(R.id.card_profile_balanced);
        cardGaming = findViewById(R.id.card_profile_gaming);
        cardExtreme = findViewById(R.id.card_profile_extreme);

        tvCpuRangeLabel = (TextView) findViewById(R.id.tv_cpu_range_label);
        seekCpuMin = (SeekBar) findViewById(R.id.seek_cpu_min);
        seekCpuMax = (SeekBar) findViewById(R.id.seek_cpu_max);
        seekCpuMin.setMax(cpuFreqsKhz.length - 1);
        seekCpuMax.setMax(cpuFreqsKhz.length - 1);

        gpuButtons = new Button[] {
                (Button) findViewById(R.id.btn_gpu_144),
                (Button) findViewById(R.id.btn_gpu_252),
                (Button) findViewById(R.id.btn_gpu_384),
                (Button) findViewById(R.id.btn_gpu_408),
                (Button) findViewById(R.id.btn_gpu_456),
                (Button) findViewById(R.id.btn_gpu_504)
        };

        tvRamRangeLabel = (TextView) findViewById(R.id.tv_ram_range_label);
        seekRamMin = (SeekBar) findViewById(R.id.seek_ram_min);
        seekRamMax = (SeekBar) findViewById(R.id.seek_ram_max);
        seekRamMin.setMax(ThermalConfig.RAM_OPTIONS_KHZ.length - 1);
        seekRamMax.setMax(ThermalConfig.RAM_OPTIONS_KHZ.length - 1);

        switchGpuTempCtrl = (Switch) findViewById(R.id.switch_gpu_tempctrl);
        seekThermal = (SeekBar) findViewById(R.id.seek_thermal);
        tvThermalLabel = (TextView) findViewById(R.id.tv_thermal_value);
        tvCriticalBadge = (TextView) findViewById(R.id.tv_critical_badge);
        switchBoot = (Switch) findViewById(R.id.switch_boot);

        btnApply = (Button) findViewById(R.id.btn_apply);
        tvStatusBanner = (TextView) findViewById(R.id.tv_status_banner);

        switchSnappyTouch = (Switch) findViewById(R.id.switch_snappy_touch);
        btnDispStock = (Button) findViewById(R.id.btn_disp_stock);
        btnDispSoft = (Button) findViewById(R.id.btn_disp_soft);
        btnDispEyeCare = (Button) findViewById(R.id.btn_disp_eyecare);
        btnDispNight = (Button) findViewById(R.id.btn_disp_night);
        tvRgbR = (TextView) findViewById(R.id.tv_rgb_r);
        tvRgbG = (TextView) findViewById(R.id.tv_rgb_g);
        tvRgbB = (TextView) findViewById(R.id.tv_rgb_b);
        seekRgbR = (SeekBar) findViewById(R.id.seek_rgb_r);
        seekRgbG = (SeekBar) findViewById(R.id.seek_rgb_g);
        seekRgbB = (SeekBar) findViewById(R.id.seek_rgb_b);
        tvLcdBl = (TextView) findViewById(R.id.tv_lcdbl_val);
        seekLcdBl = (SeekBar) findViewById(R.id.seek_lcdbl);

        seekRgbR.setMax(50);
        seekRgbG.setMax(50);
        seekRgbB.setMax(50);
        seekLcdBl.setMax(250); // 5..255

        seekThermal.setMax(ThermalConfig.THERMAL_MAX - ThermalConfig.THERMAL_MIN);
    }

    private void wireListeners() {
        btnBoostCharge.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config.boostCharge900 = true;
                config.save(MainActivity.this);
                boolean ok = SysfsHelper.boostCharge900mA();
                updateTelemetry();
                int liveMa = SysfsHelper.readChgLimitMa();
                tvStatusBanner.setText(ok
                        ? "Boost Charge set: chgintmicrocur = 900000 (live: " + liveMa + " mA)"
                        : "Failed to write chgintmicrocur");
                tvStatusBanner.setTextColor(ok ? 0xFF10B981 : 0xFFEF4444);
                Toast.makeText(MainActivity.this,
                        ok ? "Charge limit: " + liveMa + " mA" : "Boost Charge failed",
                        Toast.LENGTH_SHORT).show();
            }
        });

        cardCool.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config = ThermalConfig.profileCool(config.applyOnBoot, config.gpuTempCtrl, config.boostCharge900);
                syncControlsFromConfig();
                applyAndReport("Reading / Cool");
            }
        });

        cardBalanced.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config = ThermalConfig.profileBalanced(config.applyOnBoot, config.gpuTempCtrl, config.boostCharge900);
                syncControlsFromConfig();
                applyAndReport("Balanced");
            }
        });

        cardGaming.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config = ThermalConfig.profileGaming(config.applyOnBoot, config.gpuTempCtrl, config.boostCharge900);
                syncControlsFromConfig();
                applyAndReport("Max Gaming");
            }
        });

        cardExtreme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config = ThermalConfig.profileExtreme(config.applyOnBoot, config.gpuTempCtrl, config.boostCharge900);
                syncControlsFromConfig();
                applyAndReport("Extreme 1.5G");
            }
        });

        seekCpuMin.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingUi) return;
                int minVal = cpuFreqsKhz[progress];
                if (minVal > config.cpuMaxKhz) {
                    config.cpuMaxKhz = minVal;
                    updatingUi = true;
                    seekCpuMax.setProgress(progress);
                    updatingUi = false;
                }
                config.cpuMinKhz = minVal;
                config.activeProfile = ThermalConfig.detectProfile(config);
                updateCpuRangeLabel();
                updateProfileHighlights();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        seekCpuMax.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingUi) return;
                int maxVal = cpuFreqsKhz[progress];
                if (maxVal < config.cpuMinKhz) {
                    config.cpuMinKhz = maxVal;
                    updatingUi = true;
                    seekCpuMin.setProgress(progress);
                    updatingUi = false;
                }
                config.cpuMaxKhz = maxVal;
                config.activeProfile = ThermalConfig.detectProfile(config);
                updateCpuRangeLabel();
                updateProfileHighlights();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        for (int i = 0; i < gpuButtons.length; i++) {
            final int mhz = ThermalConfig.GPU_OPTIONS_MHZ[i];
            gpuButtons[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    config.gpuMhz = mhz;
                    config.activeProfile = ThermalConfig.detectProfile(config);
                    syncControlsFromConfig();
                }
            });
        }

        seekRamMin.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingUi) return;
                int minVal = ThermalConfig.RAM_OPTIONS_KHZ[progress];
                if (minVal > config.ramMaxKhz) {
                    config.ramMaxKhz = minVal;
                    updatingUi = true;
                    seekRamMax.setProgress(progress);
                    updatingUi = false;
                }
                config.ramMinKhz = minVal;
                config.activeProfile = ThermalConfig.detectProfile(config);
                updateRamRangeLabel();
                updateProfileHighlights();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        seekRamMax.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingUi) return;
                int maxVal = ThermalConfig.RAM_OPTIONS_KHZ[progress];
                if (maxVal < config.ramMinKhz) {
                    config.ramMinKhz = maxVal;
                    updatingUi = true;
                    seekRamMin.setProgress(progress);
                    updatingUi = false;
                }
                config.ramMaxKhz = maxVal;
                config.activeProfile = ThermalConfig.detectProfile(config);
                updateRamRangeLabel();
                updateProfileHighlights();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        switchGpuTempCtrl.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (updatingUi) return;
                config.gpuTempCtrl = isChecked;
            }
        });

        seekThermal.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int t0 = ThermalConfig.THERMAL_MIN + progress;
                int t1 = ThermalConfig.computeTrip1(t0);
                tvThermalLabel.setText("Trip0: " + t0 + "°C  •  Trip1: " + t1 + "°C");
                if (fromUser && !updatingUi) {
                    config.thermalTrip0 = t0;
                    config.thermalTrip1 = t1;
                    config.activeProfile = ThermalConfig.detectProfile(config);
                    updateProfileHighlights();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        switchBoot.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (updatingUi) return;
                config.applyOnBoot = isChecked;
                config.save(MainActivity.this);
                tvStatusBanner.setText(isChecked
                        ? "Apply on Boot ENABLED (settings saved)"
                        : "Apply on Boot disabled");
            }
        });

        btnApply.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyAndReport("Custom");
            }
        });

        switchSnappyTouch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (updatingUi) return;
                config.snappyTouch = isChecked;
                config.save(MainActivity.this);
                boolean ok = SysfsHelper.applySnappyTouch(isChecked);
                tvStatusBanner.setText(isChecked
                        ? (ok ? "Snappy Touch Boost ENABLED (hispeed 1008 MHz)" : "Snappy Touch saved (interactive node unavailable)")
                        : "Snappy Touch restored to balanced defaults");
                tvStatusBanner.setTextColor(ok ? 0xFF22D3EE : 0xFFF59E0B);
            }
        });

        btnDispStock.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyDisplayPreset(100, 100, 100, "Stock"); }
        });
        btnDispSoft.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyDisplayPreset(100, 95, 86, "Soft"); }
        });
        btnDispEyeCare.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyDisplayPreset(100, 92, 78, "Eye-Care"); }
        });
        btnDispNight.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyDisplayPreset(100, 84, 62, "Night"); }
        });

        SeekBar.OnSeekBarChangeListener rgbListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingUi) return;
                config.displayR = 50 + seekRgbR.getProgress();
                config.displayG = 50 + seekRgbG.getProgress();
                config.displayB = 50 + seekRgbB.getProgress();
                config.eyeCareEnabled = (config.displayR < 100 || config.displayG < 100 || config.displayB < 100);
                updateRgbUi();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (updatingUi) return;
                config.save(MainActivity.this);
                applyColorMatrixAsync(config.displayR, config.displayG, config.displayB, "Custom RGB");
            }
        };
        seekRgbR.setOnSeekBarChangeListener(rgbListener);
        seekRgbG.setOnSeekBarChangeListener(rgbListener);
        seekRgbB.setOnSeekBarChangeListener(rgbListener);

        seekLcdBl.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = 5 + progress;
                tvLcdBl.setText("Backlight: " + val);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (updatingUi) return;
                int val = 5 + seekBar.getProgress();
                SysfsHelper.writeLcdBacklight(val);
            }
        });
    }

    private void applyDisplayPreset(int r, int g, int b, String label) {
        config.displayR = r;
        config.displayG = g;
        config.displayB = b;
        config.eyeCareEnabled = (r < 100 || g < 100 || b < 100);
        config.save(this);
        updatingUi = true;
        seekRgbR.setProgress(r - 50);
        seekRgbG.setProgress(g - 50);
        seekRgbB.setProgress(b - 50);
        updateRgbUi();
        updatingUi = false;
        applyColorMatrixAsync(r, g, b, label);
    }

    private void applyColorMatrixAsync(final int r, final int g, final int b, final String label) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean ok = SysfsHelper.applyDisplayColorMatrix(r, g, b);
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        tvStatusBanner.setText(ok
                                ? "[Display: " + label + "] R " + r + "% • G " + g + "% • B " + b + "%"
                                : "[Display: " + label + "] Root call failed (check su)");
                        tvStatusBanner.setTextColor(ok ? 0xFF22D3EE : 0xFFF59E0B);
                    }
                });
            }
        }, "sf-color").start();
    }

    private void updateRgbUi() {
        tvRgbR.setText("R: " + config.displayR + "%");
        tvRgbG.setText("G: " + config.displayG + "%");
        tvRgbB.setText("B: " + config.displayB + "%");
        styleDispChip(btnDispStock, config.displayR == 100 && config.displayG == 100 && config.displayB == 100);
        styleDispChip(btnDispSoft, config.displayR == 100 && config.displayG == 95 && config.displayB == 86);
        styleDispChip(btnDispEyeCare, config.displayR == 100 && config.displayG == 92 && config.displayB == 78);
        styleDispChip(btnDispNight, config.displayR == 100 && config.displayG == 84 && config.displayB == 62);
    }

    private void styleDispChip(Button btn, boolean active) {
        btn.setBackgroundResource(active ? R.drawable.bg_chip_active_orange : R.drawable.bg_chip_idle);
        btn.setTextColor(active ? 0xFFF97316 : 0xFFCBD5E1);
    }

    private void syncControlsFromConfig() {
        updatingUi = true;
        config.clamp();
        updateProfileHighlights();

        seekCpuMin.setProgress(nearestIndex(cpuFreqsKhz, config.cpuMinKhz));
        seekCpuMax.setProgress(nearestIndex(cpuFreqsKhz, config.cpuMaxKhz));
        updateCpuRangeLabel();

        for (int i = 0; i < gpuButtons.length; i++) {
            boolean selected = ThermalConfig.GPU_OPTIONS_MHZ[i] == config.gpuMhz;
            gpuButtons[i].setBackgroundResource(
                    selected ? R.drawable.bg_chip_active_orange : R.drawable.bg_chip_idle);
            gpuButtons[i].setTextColor(selected ? 0xFFF97316 : 0xFFCBD5E1);
        }

        seekRamMin.setProgress(nearestIndex(ThermalConfig.RAM_OPTIONS_KHZ, config.ramMinKhz));
        seekRamMax.setProgress(nearestIndex(ThermalConfig.RAM_OPTIONS_KHZ, config.ramMaxKhz));
        updateRamRangeLabel();

        switchGpuTempCtrl.setChecked(config.gpuTempCtrl);

        int clamped = Math.max(ThermalConfig.THERMAL_MIN, Math.min(ThermalConfig.THERMAL_MAX, config.thermalTrip0));
        seekThermal.setProgress(clamped - ThermalConfig.THERMAL_MIN);
        int t1 = Math.min(ThermalConfig.TRIP1_MAX, Math.max(clamped + 2, config.thermalTrip1));
        tvThermalLabel.setText("Trip0: " + clamped + "°C  •  Trip1: " + t1 + "°C");

        switchBoot.setChecked(config.applyOnBoot);

        switchSnappyTouch.setChecked(config.snappyTouch);
        seekRgbR.setProgress(config.displayR - 50);
        seekRgbG.setProgress(config.displayG - 50);
        seekRgbB.setProgress(config.displayB - 50);
        updateRgbUi();

        int bl = SysfsHelper.readLcdBacklight();
        if (bl >= 5 && bl <= 255) {
            seekLcdBl.setProgress(bl - 5);
            tvLcdBl.setText("Backlight: " + bl);
        } else {
            tvLcdBl.setText("Backlight: --");
        }
        updatingUi = false;
    }

    private void updateCpuRangeLabel() {
        tvCpuRangeLabel.setText((config.cpuMinKhz / 1000) + " – " + (config.cpuMaxKhz / 1000) + " MHz");
    }

    private void updateRamRangeLabel() {
        tvRamRangeLabel.setText((config.ramMinKhz / 1000) + " – " + (config.ramMaxKhz / 1000) + " MHz");
    }

    private static int nearestIndex(int[] arr, int target) {
        int best = 0;
        int bestDiff = Math.abs(arr[0] - target);
        for (int i = 1; i < arr.length; i++) {
            int d = Math.abs(arr[i] - target);
            if (d < bestDiff) {
                bestDiff = d;
                best = i;
            }
        }
        return best;
    }

    private void updateProfileHighlights() {
        String p = config.activeProfile;
        cardCool.setBackgroundResource(
                ThermalConfig.PROFILE_COOL.equals(p) ? R.drawable.bg_chip_active_cyan : R.drawable.bg_card);
        cardBalanced.setBackgroundResource(
                ThermalConfig.PROFILE_BALANCED.equals(p) ? R.drawable.bg_chip_active_cyan : R.drawable.bg_card);
        cardGaming.setBackgroundResource(
                ThermalConfig.PROFILE_GAMING.equals(p) ? R.drawable.bg_chip_active_orange : R.drawable.bg_card);
        cardExtreme.setBackgroundResource(
                ThermalConfig.PROFILE_EXTREME.equals(p) ? R.drawable.bg_chip_active_red : R.drawable.bg_card);
    }

    private void applyAndReport(String label) {
        config.userSavedProfile = true;
        SysfsHelper.ApplyResult res = SysfsHelper.applyConfig(config);
        config.save(this);
        updateTelemetry();

        tvStatusBanner.setText("[" + label + "] " + res.message);
        tvStatusBanner.setTextColor(res.verified ? 0xFF10B981 : 0xFFF59E0B);

        Toast.makeText(
                this,
                res.verified ? label + " saved & verified" : label + " partial apply — check banner",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void updateTelemetry() {
        int tempC = SysfsHelper.readTempC();
        int cpuCur = SysfsHelper.readCpuCurKhz();
        int cpuMax = SysfsHelper.readCpuMaxKhz();
        int gpuMhz = SysfsHelper.readGpuMhz();
        int ramCur = SysfsHelper.readDdrCurKhz();

        SysfsHelper.readMemStatsMb(memStats);
        SysfsHelper.readZramStatsMb(zramStats);

        if (tempC >= 0) {
            tvTempValue.setText(tempC + "°C");
            if (tempC < 65) {
                tvTempBadge.setText("COOL");
                tvTempBadge.setTextColor(0xFF10B981);
                tvTempValue.setTextColor(0xFF10B981);
            } else if (tempC <= 82) {
                tvTempBadge.setText("WARM");
                tvTempBadge.setTextColor(0xFFF59E0B);
                tvTempValue.setTextColor(0xFFF59E0B);
            } else {
                tvTempBadge.setText("HOT");
                tvTempBadge.setTextColor(0xFFEF4444);
                tvTempValue.setTextColor(0xFFEF4444);
            }
        } else {
            tvTempValue.setText("—°C");
            tvTempBadge.setText("N/A");
            tvTempBadge.setTextColor(0xFF94A3B8);
        }

        sb.setLength(0);
        sb.append(cpuCur > 0 ? cpuCur / 1000 : "—")
          .append(" / ")
          .append(cpuMax > 0 ? cpuMax / 1000 : "—")
          .append(" MHz");
        tvCpuValue.setText(sb.toString());

        int gpuMv = SysfsHelper.readGpuVoltageMv();
        sb.setLength(0);
        if (gpuMhz > 0) {
            sb.append(gpuMhz).append(" MHz");
            if (gpuMv > 0) {
                sb.append(" @ ").append(gpuMv).append("mV");
            }
        } else {
            sb.append("— MHz");
        }
        tvGpuValue.setText(sb.toString());
        tvRamValue.setText(ramCur > 0 ? (ramCur / 1000) + " MHz" : "— MHz");

        sb.setLength(0);
        sb.append(memStats[0] >= 0 ? memStats[0] : "—")
          .append('/')
          .append(memStats[1] >= 0 ? memStats[1] : "—")
          .append(" MB • ZRAM ")
          .append(zramStats[0] >= 0 ? zramStats[0] : "—")
          .append('/')
          .append(zramStats[1] >= 0 ? zramStats[1] : "—")
          .append(" MB");
        tvMemValue.setText(sb.toString());

        int batCap = SysfsHelper.readBatteryCapacity();
        int batMv = SysfsHelper.readBatteryVoltageMv();
        int batMa = SysfsHelper.readBatteryCurrentMa();
        String batStatus = SysfsHelper.readBatteryStatus();
        int batTemp = SysfsHelper.readBatteryTempC();
        int chgLimitMa = SysfsHelper.readChgLimitMa();

        tvBatCap.setText(batCap >= 0 ? batCap + "%" : "--%");
        if (batMv > 0) {
            int whole = batMv / 1000;
            int frac = (batMv % 1000) / 10;
            sb.setLength(0);
            sb.append(whole).append('.');
            if (frac < 10) sb.append('0');
            sb.append(frac).append('V');
            tvBatVolt.setText(sb.toString());
            if (batMv < 3400) {
                tvBatVolt.setTextColor(0xFFEF4444);
            } else if (batMv < 3500) {
                tvBatVolt.setTextColor(0xFFF59E0B);
            } else {
                tvBatVolt.setTextColor(0xFF22D3EE);
            }
        } else {
            tvBatVolt.setText("-.--V");
            tvBatVolt.setTextColor(0xFF94A3B8);
        }

        sb.setLength(0);
        if (batMa != Integer.MIN_VALUE) {
            if (batMa > 0) sb.append('+');
            sb.append(batMa).append(" mA");
        } else {
            sb.append("— mA");
        }
        sb.append(" • ").append(batStatus)
          .append(" • ").append(batTemp >= 0 ? batTemp + "°C" : "—°C")
          .append(" • Limit: ").append(chgLimitMa >= 0 ? chgLimitMa + " mA" : "—");
        tvBatDetails.setText(sb.toString());
    }
}
