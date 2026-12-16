# HyperPush

Standalone experimental LSPosed module for HyperOS 4 on Android 17 (API 37). It targets the primary Android profile and uses classic Xposed API 82. The first build targets OS4.0.3.0.XONCNXM with PowerKeeper 4.2.00. It does not require the previous module or a companion APK.

## Version 0.2.0

Install over HyperPush 0.1.0 with the same signer. Reboot to load the updated hooks. No Firebase reset is needed during an upgrade.

- **Overview** shows a snapshot of connectivity, hook loading and recent push traffic. Tap the refresh icon to rescan with root. Google receipt and broadcast totals are counted separately from hook steps.
- **Apps** lists discoverable FCM receivers and apps seen in logs. Tap an app for its history. The switch controls HyperPush wake assistance only. System notification settings remain untouched.
- **History** filters by app and event source. It combines the retained Google log and up to 160 recent hook entries, displaying up to 200 rows.
- **Settings** includes system, light and dark themes, English and Simplified Chinese, hook controls, compatibility checks and optional WeChat recovery.

The optional root controls save disabled features and excluded package names in the Android global setting `hyperpush_disabled_v2`. These are device-level settings and may be readable by other privileged apps. The hooks check them on demand at most every five seconds. Restore defaults in Settings before uninstalling to clear custom rules. Appearance preferences are local to the app.

## Try it safely

1. Install the signed APK. Keep your existing module installed for rollback and disable it in LSPosed.
2. Enable HyperPush for **System Framework** (android) and **PowerKeeper** (com.miui.powerkeeper). Reboot.
3. Open HyperPush and read diagnostics. Root is required for scans, controls and manual recovery. Check for ready entries for broadcastIntentWithFeature, checkApplicationAutoStart and checkReceiverIfRestricted. Check PowerKeeper separately. Missing methods are skipped.
4. For a stopped-app test, swipe WeChat away and check for Stopped in Apps. Ask someone to send an unmuted direct message. Compare the Google receipt time, module events and visible alert. Repeat with another FCM app before removing the previous module.
5. If delivery regresses, disable HyperPush, re-enable your old module and reboot. Keep a working LSPosed recovery method available before enabling system hooks.

## How it works

- Checks the primary profile's Play services UID, explicit destination and C2DM receive action before including stopped packages. Checks the broadcast record and receiver identity again at Xiaomi's autostart and receiver gates. This can wake apps you deliberately stopped.
- Exempts Play services from Aurogon immobility restrictions where supported. On the exact known PowerKeeper APK hash it changes the reachability argument at the framework notification boundary to avoid requesting a Google network limit. This can increase battery use on poor networks.
- No polling service, network permission, persistent root daemon or direct database edits. The dashboard reads local GCM service diagnostics and LSPosed logs on demand. LSPosed entries contain target package names and hook stages. No message bodies or token values are logged by HyperPush.
- An incoming event is a broadcast attempt. No matching receipt can also mean an expired log window. Neither the connection state nor token presence proves end-to-end delivery.

## WeChat recovery

**Skip recovery if delivery works.** Use a connection that can reach Google registration services. The opt-in root script stops WeChat and copies three legacy Firebase files into a new root-only directory under /data/local/hyperpush.*. It compares all copies before removing the originals and opening WeChat. This can invalidate the push ID. A failed launch leaves the backup in place. Keep the backup private and remove it when no longer needed. No automatic retries or chat database access.

## Build and test

Use JDK 17, Android SDK platform 35, build-tools 35.0.0, OpenSSL, Python 3 and [Xposed API 82](https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar) as a compile-only dependency. The manifest targets 37 and uses public resources available in 35.

```sh
export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
export BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
export XPOSED_JAR="$HOME/Downloads/api-82.jar"
python3 tests/recovery.py
./build.sh
```

An optional absolute PowerKeeper APK path argument checks the supported hash. The APK appears under out/. Keep the generated signing directory (~/.local/share/hyperpush-signing by default) private and backed up for updates. Self-built keys differ from the release key.

## Validation limits

The APK, signature, policy cases and synthetic recovery scenarios were checked locally. The read-only diagnostic script was checked on the target phone. Version 0.2.0 UI, control changes, live hook behavior and on-device recovery require on-device validation. Firmware updates can change private methods. This is a focused rewrite and does not replicate every legacy freeze or background-policy hook.
