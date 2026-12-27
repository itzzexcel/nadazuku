# AGENTS.md

Nadazuku is an unofficial fork of [Shizuku](https://github.com/RikkaApps/Shizuku) for Android 17 and Nothing OS 5.0. See `README.md` for what differs from Shizuku and what has been tested.

## Layout

- `manager/`: the app (Kotlin). `src/main/jni/starter.cpp` is the native starter, packaged as `libshizuku.so`.
- `server/`: the service, runs as shell or root through `app_process`. `util/PlatformCompat.java` holds the workarounds for hidden APIs that changed.
- `starter/`: starts user services. `shell/`: loader for `rish`.
- `api/`: git submodule of the upstream Shizuku-API. Do not edit it here: we can not push to it.

## Build

Clone with `--recurse-submodules`. Needs the Android SDK (platform 37) and JDK 21 or later.

```sh
./gradlew :manager:assembleDebug
./gradlew :manager:assembleRelease   # APK in out/apk/
```

- There are no automated tests. Build the release variant (R8) and check changes on a device.
- Without `signing.properties`, builds are signed with the local debug key. GitHub Actions signs `master` with the release key. An APK with one key can not update one with the other.

## Run on a device

```sh
adb install -r --user 0 out/apk/<name>.apk
adb shell 'P=$(pm path dev.itzzexcel.nadazuku | head -1 | sed s/package://); $(dirname $P)/lib/arm64/libshizuku.so'
adb shell pidof nadazuku_server
adb logcat -s ShizukuServer Service ConfigManager BinderSender
```

Restart the server after installing: updating the app does not replace the running one.

"Start" in the wireless debugging card turns on USB debugging and removes the expiry of ADB authorizations. Write down `adb_enabled`, `adb_wifi_enabled` and `adb_allowed_connection_time` (`settings get global`) before testing on someone's phone.

## Rules

- **License:** do not use `Shizuku` as the app name, `moe.shizuku.privileged.api` as application id or the original `mipmap*/ic_launcher*.png`, and do not declare any `moe.shizuku.manager.permission.*`. Do not use logos of Nothing or suggest a link with it.
- **Authorization:** decide access only from `ShizukuConfigManager`. Never trust the runtime permission `API_V23`: any app can declare it and grant it to itself.
- **Names:** the application id and `nadazuku_server` are repeated in `manager/build.gradle`, `starter.cpp`, `ServerConstants.java`, `ShizukuService.java`, `ServiceStarter.java` and `ShizukuShellLoader.java`. Change them together.
- **Keep `moe.shizuku.*` and `rikka.shizuku.*` package names and binder descriptors.** Apps that use the Shizuku API depend on them.
- **Target SDK stays at 36.** From 37 on, finding the wireless debugging port needs the `ACCESS_LOCAL_NETWORK` runtime permission.
- **Strings:** changes to the app name or shared texts go in every `manager/src/main/res/values*/strings.xml`.
- Never commit `signing.properties`, keystores or APKs.

## Android 17 pitfalls

- `IPackageManager.getInstalledPackages` returns `PackageInfoList`, and `IUserManager.getUsers` takes one parameter. Go through `PlatformCompat`.
- A missing hidden method only fails at run time, often in a `NoThrow` wrapper that hides it. Check signatures against the framework of the device.
- `FileObserver` on `/data/app` gets no events as shell (SELinux) and reports no error. `registerReceiver` with a null caller fails with `no app for null`, and `registerPackageMonitorCallback` delivered nothing when tried. `ApkChangedObservers` polls every 30 seconds instead.
- `WRITE_SECURE_SETTINGS` may not be enough for wireless debugging on builds that ask for `MANAGE_DEBUGGING`. Use `AdbSettings.tryEnableWirelessAdb`, which handles the refusal.
