# Nadazuku

An unofficial fork of [Shizuku](https://github.com/RikkaApps/Shizuku) by RikkaApps that works on Android 17 and Nothing OS 5.0. It is not affiliated with RikkaApps or Nothing.

Apps that use the Shizuku API connect to it without changes, unless they look for the official app by its package name. Do not run it together with the official app: both would send their service to the same apps.

## Changes from Shizuku

- **Android 17**
  - Apps are listed again, and running apps get the service when it starts (`IPackageManager.getInstalledPackages` now returns `PackageInfoList`).
  - Users other than the main one are seen again (`IUserManager.getUsers` lost two parameters).
  - No crash when starting through wireless debugging on builds that only let system apps turn it on (`MANAGE_DEBUGGING`). You have to turn it on by hand there. Nothing OS 5.0 still allows it.
  - The service stops within 30 seconds after the app is uninstalled. SELinux no longer lets it watch the folder of the app, so it looks from time to time.
- **Nothing OS**: requests from apps in DualApps or the private space are shown in the main user instead of being denied.
- **Authorization** is only kept by the service (`/data/user_de/0/com.android.shell/nadazuku.json`). Shizuku also trusts the runtime permission `moe.shizuku.manager.permission.API_V23`, but a fork must not declare that permission, so any app could declare it and grant itself access.
- **Start on boot** waits up to 15 seconds for wireless debugging instead of 3, so the service can start before the first unlock.
- Own name, icon, application id (`dev.itzzexcel.nadazuku`) and signature permission, as the license of Shizuku requires.
- Gradle 9.9, AGP 9.5, Kotlin 2.5, compile SDK 37, NDK 28.2 and the current Shizuku-API. The target SDK stays at 36: from 37 on, finding the wireless debugging port needs one more runtime permission.

## Status

Tested on a Nothing Phone (3) with Nothing OS 5.0 (Android 17): start through adb and wireless debugging, pairing, permission requests (also from DualApps and the private space), user services, start on boot through wireless debugging, and updating or uninstalling the app.

Known issue: `rish` always returns exit code 0.

The rest of this file is the README of Shizuku.

---

# Shizuku

## Background

When developing apps that requires root, the most common method is to run some commands in the su shell. For example, there is an app that uses the `pm enable/disable` command to enable/disable components.

This method has very big disadvantages:

1. **Extremely slow** (Multiple process creation)
2. Needs to process texts (**Super unreliable**)
3. The possibility is limited to available commands
4. Even if ADB has sufficient permissions, the app requires root privileges to run

Shizuku uses a completely different way. See detailed description below.

## User guide & Download

<https://shizuku.rikka.app/>

## How does Shizuku work?

First, we need to talk about how app use system APIs. For example, if the app wants to get installed apps, we all know we should use `PackageManager#getInstalledPackages()`. This is actually an interprocess communication (IPC) process of the app process and system server process, just the Android framework did the inner works for us.

Android uses `binder` to do this type of IPC. `Binder` allows the server-side to learn the uid and pid of the client-side, so that the system server can check if the app has the permission to do the operation.

Usually, if there is a "manager" (e.g., `PackageManager`) for apps to use, there should be a "service" (e.g., `PackageManagerService`) in the system server process. We can simply think if the app holds the `binder` of the "service", it can communicate with the "service". The app process will receive binders of system services on start.

Shizuku guides users to run a process, Shizuku server, with root or ADB first. When the app starts, the `binder` to Shizuku server will also be sent to the app.

The most important feature Shizuku provides is something like be a middle man to receive requests from the app, sent them to the system server, and send back the results. You can see the `transactRemote` method in `rikka.shizuku.server.ShizukuService` class, and `moe.shizuku.api.ShizukuBinderWrapper` class for the detail.

So, we reached our goal, to use system APIs with higher permission. And to the app, it is almost identical to the use of system APIs directly.

## Developer guide

### API & sample

https://github.com/RikkaApps/Shizuku-API

### Migrating from pre-v11

> Existing applications still works, of course.

https://github.com/RikkaApps/Shizuku-API#migration-guide-for-existing-applications-use-shizuku-pre-v11

### Attention

1. ADB permissions are limited

   ADB has limited permissions and different on various system versions. You can see permissions granted to ADB [here](https://github.com/aosp-mirror/platform_frameworks_base/blob/master/packages/Shell/AndroidManifest.xml).

   Before calling the API, you can use `ShizukuService#getUid` to check if Shizuku is running user ADB, or use `ShizukuService#checkPermission` to check if the server has sufficient permissions.

2. Hidden API limitation from Android 9

   As of Android 9, the usage of the hidden APIs is limited for normal apps. Please use other methods (such as <https://github.com/LSPosed/AndroidHiddenApiBypass>).

3. Android 8.0 & ADB

   At present, the way Shizuku service gets the app process is to combine `IActivityManager#registerProcessObserver` and `IActivityManager#registerUidObserver` (26+) to ensure that the app process will be sent when the app starts. However, on API 26, ADB lacks permissions to use `registerUidObserver`, so if you need to use Shizuku in a process that might not be started by an Activity, it is recommended to trigger the send binder by starting a transparent activity.

4. Direct use of `transactRemote` requires attention

   * The API may be different under different Android versions, please be sure to check it carefully. Also, the `android.app.IActivityManager` has the aidl form in API 26 and later, and `android.app.IActivityManager$Stub` exists only on API 26.

   * `SystemServiceHelper.getTransactionCode` may not get the correct transaction code, such as `android.content.pm.IPackageManager$Stub.TRANSACTION_getInstalledPackages` does not exist on API 25 and there is `android.content.pm.IPackageManager$Stub.TRANSACTION_getInstalledPackages_47` (this situation has been dealt with, but it is not excluded that there may be other circumstances). This problem is not encountered with the `ShizukuBinderWrapper` method.

## Developing Shizuku itself

### Build

- Clone with `git clone --recurse-submodules`
- Run gradle task `:manager:assembleDebug` or `:manager:assembleRelease`

The `:manager:assembleDebug` task generates a debuggable server. You can attach a debugger to `nadazuku_server` to debug the server. Be aware that, in Android Studio, "Run/Debug configurations" - "Always install with package manager" should be checked, so that the server will use the latest code.

## License

All code files in this project are licensed under Apache 2.0

Under Apache 2.0 section 6, specifically:

* You are **FORBIDDEN** to use `manager/src/main/res/mipmap*/ic_launcher*.png` image files, unless for displaying Shizuku itself.

* You are **FORBIDDEN** to use `Shizuku` as app name or use `moe.shizuku.privileged.api` as application id or declare `moe.shizuku.manager.permission.*` permission.
