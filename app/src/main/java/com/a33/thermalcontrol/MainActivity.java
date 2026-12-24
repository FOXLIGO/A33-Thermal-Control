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
    private static final long TELEMETRY_INTERVAL_MS = 1500L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ThermalConfig config;
    private boolean updatingUi = false;

    // Telemetry views
    private TextView tvTempValue;
    private TextView tvTempBadge;
    private TextView tvCpuValue;
    private TextView tvGpuValue;
    private TextView tvRamValue;
    private TextView tvMemValue;

    // Profile cards
    private View cardCool;
    private View cardBalanced;
    private View cardGaming;

    // CPU & GPU chips
    private Button[] cpuButtons;
    private Button[] gpuButtons;

    // RAM toggle buttons
    private Button btnRamDynamic;
    private Button btnRamLocked;

    // Switches & thermal seekbar
    private Switch switchGpuTempCtrl;
    private SeekBar seekThermal;
    private TextView tvThermalLabel;
    private TextView tvCriticalBadge;
    private Switch switchBoot;

    // Apply & status
    private Button btnApply;
    private TextView tvStatusBanner;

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
        super.onPause();
        handler.removeCallbacks(telemetryTick);
    }

    private void bindViews() {
        tvTempValue = (TextView) findViewById(R.id.tv_temp_value);
        tvTempBadge = (TextView) findViewById(R.id.tv_temp_badge);
        tvCpuValue = (TextView) findViewById(R.id.tv_cpu_value);
        tvGpuValue = (TextView) findViewById(R.id.tv_gpu_value);
        tvRamValue = (TextView) findViewById(R.id.tv_ram_value);
        tvMemValue = (TextView) findViewById(R.id.tv_mem_value);

        cardCool = findViewById(R.id.card_profile_cool);
        cardBalanced = findViewById(R.id.card_profile_balanced);
        cardGaming = findViewById(R.id.card_profile_gaming);

        cpuButtons = new Button[] {
                (Button) findViewById(R.id.btn_cpu_648),
                (Button) findViewById(R.id.btn_cpu_816),
                (Button) findViewById(R.id.btn_cpu_1008),
                (Button) findViewById(R.id.btn_cpu_1200),
                (Button) findViewById(R.id.btn_cpu_1344)
        };

        gpuButtons = new Button[] {
                (Button) findViewById(R.id.btn_gpu_144),
                (Button) findViewById(R.id.btn_gpu_240),
                (Button) findViewById(R.id.btn_gpu_384),
                (Button) findViewById(R.id.btn_gpu_408)
        };

        btnRamDynamic = (Button) findViewById(R.id.btn_ram_dynamic);
        btnRamLocked = (Button) findViewById(R.id.btn_ram_locked);

        switchGpuTempCtrl = (Switch) findViewById(R.id.switch_gpu_tempctrl);
        seekThermal = (SeekBar) findViewById(R.id.seek_thermal);
        tvThermalLabel = (TextView) findViewById(R.id.tv_thermal_value);
        tvCriticalBadge = (TextView) findViewById(R.id.tv_critical_badge);
        switchBoot = (Switch) findViewById(R.id.switch_boot);

        btnApply = (Button) findViewById(R.id.btn_apply);
        tvStatusBanner = (TextView) findViewById(R.id.tv_status_banner);

        seekThermal.setMax(ThermalConfig.THERMAL_MAX - ThermalConfig.THERMAL_MIN);
    }

    private void wireListeners() {
        cardCool.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config = ThermalConfig.profileCool(config.applyOnBoot, config.gpuTempCtrl);
                syncControlsFromConfig();
                applyAndReport("Reading / Cool");
            }
        });

        cardBalanced.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config = ThermalConfig.profileBalanced(config.applyOnBoot, config.gpuTempCtrl);
                syncControlsFromConfig();
                applyAndReport("Balanced");
            }
        });

        cardGaming.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config = ThermalConfig.profileGaming(config.applyOnBoot, config.gpuTempCtrl);
                syncControlsFromConfig();
                applyAndReport("Max Gaming");
            }
        });

        for (int i = 0; i < cpuButtons.length; i++) {
            final int khz = ThermalConfig.CPU_OPTIONS_KHZ[i];
            cpuButtons[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    config.cpuMaxKhz = khz;
                    config.activeProfile = ThermalConfig.detectProfile(config);
                    syncControlsFromConfig();
                }
            });
        }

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

        btnRamDynamic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config.ramLocked = false;
                config.activeProfile = ThermalConfig.detectProfile(config);
                syncControlsFromConfig();
            }
        });

        btnRamLocked.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config.ramLocked = true;
                config.activeProfile = ThermalConfig.detectProfile(config);
                syncControlsFromConfig();
            }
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
                int t1 = Math.min(t0 + 8, 100);
                tvThermalLabel.setText("Trip0: " + t0 + "°C  •  Trip1: " + t1 + "°C");
                if (fromUser && !updatingUi) {
                    config.thermalTrip0 = t0;
                    config.activeProfile = ThermalConfig.detectProfile(config);
                    updateProfileHighlights();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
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
    }

    private void syncControlsFromConfig() {
        updatingUi = true;
        updateProfileHighlights();

        for (int i = 0; i < cpuButtons.length; i++) {
            boolean selected = ThermalConfig.CPU_OPTIONS_KHZ[i] == config.cpuMaxKhz;
            cpuButtons[i].setBackgroundResource(
                    selected ? R.drawable.bg_chip_active_cyan : R.drawable.bg_chip_idle);
            cpuButtons[i].setTextColor(selected ? 0xFF22D3EE : 0xFFCBD5E1);
        }

        for (int i = 0; i < gpuButtons.length; i++) {
            boolean selected = ThermalConfig.GPU_OPTIONS_MHZ[i] == config.gpuMhz;
            gpuButtons[i].setBackgroundResource(
                    selected ? R.drawable.bg_chip_active_orange : R.drawable.bg_chip_idle);
            gpuButtons[i].setTextColor(selected ? 0xFFF97316 : 0xFFCBD5E1);
        }

        btnRamDynamic.setBackgroundResource(
                !config.ramLocked ? R.drawable.bg_chip_active_cyan : R.drawable.bg_chip_idle);
        btnRamDynamic.setTextColor(!config.ramLocked ? 0xFF22D3EE : 0xFFCBD5E1);

        btnRamLocked.setBackgroundResource(
                config.ramLocked ? R.drawable.bg_chip_active_orange : R.drawable.bg_chip_idle);
        btnRamLocked.setTextColor(config.ramLocked ? 0xFFF97316 : 0xFFCBD5E1);

        switchGpuTempCtrl.setChecked(config.gpuTempCtrl);

        int clamped = Math.max(ThermalConfig.THERMAL_MIN, Math.min(ThermalConfig.THERMAL_MAX, config.thermalTrip0));
        seekThermal.setProgress(clamped - ThermalConfig.THERMAL_MIN);
        int t1 = Math.min(clamped + 8, 100);
        tvThermalLabel.setText("Trip0: " + clamped + "°C  •  Trip1: " + t1 + "°C");

        switchBoot.setChecked(config.applyOnBoot);
        updatingUi = false;
    }

    private void updateProfileHighlights() {
        String p = config.activeProfile;
        cardCool.setBackgroundResource(
                ThermalConfig.PROFILE_COOL.equals(p) ? R.drawable.bg_chip_active_cyan : R.drawable.bg_card);
        cardBalanced.setBackgroundResource(
                ThermalConfig.PROFILE_BALANCED.equals(p) ? R.drawable.bg_chip_active_cyan : R.drawable.bg_card);
        cardGaming.setBackgroundResource(
                ThermalConfig.PROFILE_GAMING.equals(p) ? R.drawable.bg_chip_active_orange : R.drawable.bg_card);
    }

    private void applyAndReport(String label) {
        SysfsHelper.ApplyResult res = SysfsHelper.applyConfig(config);
        config.save(this);
        updateTelemetry();

        tvStatusBanner.setText("[" + label + "] " + res.message);
        tvStatusBanner.setTextColor(res.verified ? 0xFF10B981 : 0xFFF59E0B);

        Toast.makeText(
                this,
                res.verified ? label + " applied & verified" : label + " partial apply — check banner",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void updateTelemetry() {
        int tempC = SysfsHelper.readTempC();
        int cpuCur = SysfsHelper.readCpuCurKhz();
        int cpuMax = SysfsHelper.readCpuMaxKhz();
        int gpuMhz = SysfsHelper.readGpuMhz();
        int ramCur = SysfsHelper.readDdrCurKhz();
        int freeRamMb = SysfsHelper.readFreeRamMb();
        int zramUsedMb = SysfsHelper.readZramUsedMb();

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

        String cpuCurStr = cpuCur > 0 ? String.valueOf(cpuCur / 1000) : "—";
        String cpuMaxStr = cpuMax > 0 ? String.valueOf(cpuMax / 1000) : "—";
        tvCpuValue.setText(cpuCurStr + " / " + cpuMaxStr + " MHz");

        tvGpuValue.setText(gpuMhz > 0 ? gpuMhz + " MHz" : "— MHz");
        tvRamValue.setText(ramCur > 0 ? (ramCur / 1000) + " MHz" : "— MHz");

        String freeStr = freeRamMb >= 0 ? freeRamMb + " MB" : "—";
        String zramStr = zramUsedMb >= 0 ? zramUsedMb + " MB" : "—";
        tvMemValue.setText(freeStr + " free • ZRAM " + zramStr);
    }
}
