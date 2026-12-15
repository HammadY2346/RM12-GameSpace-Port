# Changelog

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
