# Ghost Touch Blocker

An Android utility built with Kotlin and Jetpack Compose that automatically detects malfunctioning touchscreen ghost-touch coordinates using a 15-second hands-off DBSCAN scan and blocks them with a precision foreground overlay service.

## Known Limitations

- **System UI / Status Bar Cannot Be Covered:** For security reasons, Android restricts `TYPE_APPLICATION_OVERLAY` windows from sitting above the system status bar, notification shade, lock screen, or sensitive system permission dialogs (tapjacking protection). If a ghost touch lands inside the status bar itself, the OS will still see it.
- **Hardware Events Still Occur:** The defective replacement digitizer still emits touch events at the hardware/kernel level. Ghost Touch Blocker intercepts and swallows those `MotionEvent`s at the WindowManager layer before they reach underlying apps.
- **Small Dead Zone for Real Fingers:** Any legitimate finger tap directly inside a blocked square (`2 × radius` px) will also be swallowed while the blocker is active. Keep the safety radius tight (around `80–110 px`) or temporarily toggle the shield off from the persistent notification ("Stop Blocker") if you need to tap a button directly under the hotspot.
- **OEM Background Restrictions (MIUI / HyperOS):** Xiaomi/MIUI aggressively terminates background services unless **Autostart**, **Display pop-up windows while running in the background**, **No restrictions** battery mode, and **Lock in Recents** are all configured.

## Build & Install Instructions

### Option A: Android Studio
1. Open this project folder in **Android Studio (Ladybug or newer)** with JDK 17+.
2. Wait for Gradle Sync to finish.
3. Connect your Android phone with **USB Debugging** enabled (on MIUI also enable **Install via USB** and **USB debugging (Security settings)** under Developer Options).
4. Select your device in the toolbar and click **Run (`▶`)**, or build an APK via **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### Option B: Command Line & `adb install`
```bash
# 1. Build the debug APK
./gradlew :app:assembleDebug

# 2. Verify your device is connected
adb devices

# 3. Install (or upgrade in place) onto the connected phone
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Verification & Pointer Location Test Checklist

1. **Complete Onboarding:** Launch *Ghost Touch Blocker* and grant each permission in order:
   - Display over other apps
   - Notifications (Android 13+)
   - Ignore battery optimizations
   - On Xiaomi/MIUI: Autostart, Background Pop-ups, and Lock in Recents.
2. **Run Calibration:** Tap **Auto-Detect Ghost Touches** and leave the phone untouched for 15 seconds. Confirm the detected cluster matches your ghost-touch hotspot (or add the default `x=150, y=327, r=100` zone if the screen happened to stay quiet), adjust the radius slider if desired, and tap **Save & Apply Zones**.
3. **Verify Exact Alignment with Pointer Location:**
   - Open Android **Settings → Developer options → Pointer location** and turn it ON.
   - Return to *Ghost Touch Blocker*, ensure the **Shield** master switch is ON, and enable **Debug Red Overlay** and **Live Touch Test Mode**.
   - Observe the translucent red square with its white center crosshair: verify that the ghost-touch crosshair shown by *Pointer location* (e.g., `X: 150, Y: 327`) lands cleanly inside the red overlay square.
   - Verify the **Live Touch Test Mode** counter increments each time a ghost touch (or test tap inside the red box) is swallowed.
4. **Switch to Transparent Mode & Confirm Real-World Blocking:**
   - Turn **Debug Red Overlay** OFF (the overlay disappears live without restarting the service).
   - Turn **Pointer location** OFF and open an app that was previously triggered by ghost touches (such as the launcher, browser, or messaging app).
   - Confirm the invisible shield stays active in the notification shade and underlying apps no longer react to phantom touches at the blocked coordinate.
5. **Verify Rotation & Reboot Survival:**
   - Rotate the phone to landscape (with **Auto-Map in Landscape** enabled) and turn **Debug Red Overlay** ON briefly to confirm the red box stays over the same physical spot on the glass.
   - Enable **Start on Boot**, reboot the phone, unlock it, and confirm the *Ghost Touch Blocker Active* notification reappears automatically.
