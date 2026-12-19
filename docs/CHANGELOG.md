# Changelog

## `v12.0.21-r2` (2026-12-19) — Global/EU `11.0.5` & CN `11.0.13` Bootloop Fix

Tested/verified against **RedMagic 10S Pro (`NX789J`)** Android 16 dumps: **`RedMagicOS 11.0.5MR1_EU`**, **`11.0.12 CN`**, and **`11.0.13MR CN`**.

- **Fixed `ro.control_privapp_permissions=enforce` bootloop on Global/EU (`11.0.4 GB` / `11.0.5MR1_EU`) and CN (`11.0.13MR`):**
  - Bundled `/system/etc/permissions/privapp-permissions-rm12gamespace.xml` covering all 4 `/system/priv-app/` gaming packages (`cn.nubia.gamelauncher`, `cn.nubia.fan`, `cn.nubia.keymapcenter`, `cn.nubia.virtualgamehandle`), adding the missing `GET_ACCOUNTS_PRIVILEGED` (and EU-missing `READ_PRIVILEGED_PHONE_STATE` / `STOP_APP_SWITCHES`) entries required by RM12 `GameSpace.apk`.
- **Upgraded LSPosed Bridge to `RM12GameSpaceBridge-v1.0.2.apk` (hotfix for `11.0.13CN` black screen):**
  - Fixed Vector LSPosed (`zygisk_vector`) `system_server` skip by matching `android` regardless of `lp.processName` (`"system"` vs `"android"`) in `Entry.shouldHandlePackage`.
  - Deoptimized `InstallPackageHelper` callers of `ScanPackageUtils.applyPolicy` (`scanPackageForInitLI`, `scanPackageNew`, `scanSystemPackageTracedLI`, `scanSystemPackageLI`, `commitReconciledScanResultLocked`) and captured `platformSigningDetails` from `applyPolicy` arg `platformPkg`.
  - Hardened `SELinuxMMAC.getSeInfo` and `isScopedRm12PermTarget` to fall back to `getAndroidPackage().getSigningDetails()` / remaining arguments so upgrades over stock `11.0.13CN` never return early on stale `PackageSetting` signing details.
  - Added KernelSU / SukiSU / SuSFS (`hybrid_mount`) **Unmount modules = OFF** setup instructions (global or per-app Custom profile without root) to `README.md`, `MainActivity.java`, and `customize.sh` to prevent split-brain black-screen crashes on `11.0.13CN`.
- **Previous `v1.0.1` Bridge changes:**
  - Added scoped `privAppAllowlistHook` on `AppIdPermissionPolicy` (`checkPrivilegedPermissionAllowlistIfNeeded`, `getPrivilegedPermissionAllowlistState`, `shouldGrantPrivilegedOrOemPermission`) and `PermissionManagerServiceImpl` (`checkPrivilegedPermissionAllowlist`, `getPrivilegedPermissionAllowlistState`) with `deoptimizeAll(...)`.
  - Replaced brittle `==` reference check in `compareSignatures` with `isPlatformSigningDetails` (`.equals()` fallback).
  - Added `filterUnavailableRm12QnnNativeLibs` / `stripUnavailableRm12QnnNativeLibs` (`libQnnHtp.so` / `libQnnSystem.so`) in `ScanPackageUtils.applyPolicy` and `SharedLibrariesImpl.collectSharedLibraryInfos`.
  - Added stock `cn.nubia.gamelauncher.gamecontrolpanel.PerformanceUtils` alongside RM12's `.utils.PerformanceUtils` for `hasGyroSenFun(String)`.

## `v12.0.21-r1` (2026-12-15) — Initial Public Standalone Release

Tested on **RedMagic 10S Pro (`NX789J`)** running **RedMagicOS `11.0.12` CN (Android 16)**.

- **Standalone Flashable Module (`RM12_GameSpace_Standalone_A16_v12.0.21-r1.zip`):**
  - Combined all **20 RM12 Pro+ (`12.0.21` / NebulaOS 3.0) gaming APKs** (`ZIP_STORED`, zero `oat/` bloat) + `PCGameHub` `arm64` native libraries into a single gaming-only module.
  - Bundled SoC-agnostic `/vendor/etc/perf/qapegameconfig.txt` (with SELinux `vendor_configs_file` context restoration) + `/system/etc/zte_power_policy.xml`, leaving `SM8750` thermal & powerhint untouched.
  - Included `/system/etc/sysconfig/hiddenapi-package-whitelist-rm12gamespace.xml` + `43` gaming-only `resetprop -n` flags (excluding `zte_feature_anti_misoperate_nubia` and non-gaming UI/lockscreen/AOD flags) + 2-bootloop auto-disable guard.
- **Open-Source LSPosed Bridge (`RM12GameSpaceBridge-v1.0.0.apk`):**
  - Scoped `85FE217EAF539FC3` platform cert & `SELinuxMMAC` `platform_app` mapping + hidden-API policy restricted strictly to the 19 RM12 gaming `/system` apps.
  - Dynamic `cubeserver.jar` (`cn.nubia.server.cube.cpuperf.S` & `MindSyncService.gpGetDispName2ValueList`) SM8750-AC Energy Cube Custom Mode frequency unlocker (`1200 MHz` GPU / `4.47 GHz` Super / `3.53 GHz` Large CPU).
  - Diablo / Custom -> Balance `832 MHz` GPU stick bounce fix (`GameStrengthenModeCtrl` / `GameStrengthenCtrl`).
  - Hardened dual shoulder-trigger `1.2s` hold-to-launch Game Space bridge (`writeTouchGameKeyModeValue` & `setConsumeTgkKey` wake guards, `ACTION_SCREEN_OFF` standby sleep, `ACTION_BOOT_COMPLETED` / `USER_PRESENT` re-arm).
  - Game Space / Game Assist compatibility (`PluginConfig` catalogue & blacklist + tile availability without touching per-plugin toggles), `sde-crtc-0/measured_fps` + KGSL GPU clock sysfs fallbacks, landscape Balance pill layout fix, and RM12 `RedMagic Moments` (`TopService$q`) type-10 fix.
