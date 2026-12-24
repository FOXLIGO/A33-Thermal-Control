# Thermal Control (`com.a33.thermalcontrol`)

Ultra-lightweight native Android 5.1.1 (API 22) thermal, CPU, GPU, and DDR RAM controller built specifically for the **Allwinner A33** tablet (`AL-AX3-751S_V1.5`, 1024×600 @ 120 dpi, 512 MB RAM, Custom Kernel V5, SELinux Permissive, `0666` writable sysfs nodes).

## Highlights
- **Zero bloat:** Pure Java + standard Android framework Views only (no AndroidX, Compose, or WebView). Tiny APK and minimal RAM footprint.
- **No root popups:** Direct Java `FileOutputStream` / `BufferedReader` I/O on writable `0666` sysfs nodes.
- **Live Telemetry (1.5s refresh while foregrounded):**
  - SoC temperature with color badge (`<65°C` Cool / `65–82°C` Warm / `>=83°C` Hot)
  - CPU current/max MHz, GPU MHz, RAM MHz, Free RAM + ZRAM used
- **3 One-Tap Profiles:**
  - **Reading / Cool:** CPU `816 MHz`, GPU `240 MHz`, RAM Dynamic (`168–456 MHz`), Trip0 `65°C` / Trip1 `73°C`
  - **Balanced:** CPU `1200 MHz`, GPU `384 MHz`, RAM Dynamic (`168–456 MHz`), Trip0 `75°C` / Trip1 `83°C`
  - **Max Gaming:** CPU `1344 MHz`, GPU `408 MHz`, RAM Locked (`456 MHz`), Trip0 `88°C` / Trip1 `96°C`
- **Custom Control Panel:**
  - CPU Max MHz (`648`, `816`, `1008`, `1200`, `1344`) — writes `sunxi-budget-cooling/roomage` **first**, then `cpu0/cpufreq/scaling_max_freq`
  - GPU Max MHz (`144`, `240`, `384`, `408`) + GPU Temp Control toggle (`tempctrl`)
  - RAM Mode toggle: Dynamic (`168–456 MHz`) vs Locked Max (`456 MHz`)
  - Thermal Throttle SeekBar (`55°C`–`95°C`, `trip1 = min(trip0 + 8, 100)`) + hardware-protected `110°C` shutdown badge
  - **Apply Now** with live sysfs readback verification
  - **Apply on Boot** (`SharedPreferences` + `BOOT_COMPLETED` receiver)

## Building
GitHub Actions (`.github/workflows/build-apk.yml`) compiles and zipaligns the unsigned release APK directly using the Android SDK build tools (`aapt2`, `javac --release 8`, `d8`, `zipalign`) — zero Gradle or external dependency downloads required.

Sign locally with your own release keystore:
```bash
jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 \
  -keystore your-release.jks ThermalControl-v1.0-unsigned.apk your-alias
```
*(Release keystores are excluded from git via `.gitignore`.)*
