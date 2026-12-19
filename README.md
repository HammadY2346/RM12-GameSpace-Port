# RM12 Pro+ GameSpace Standalone Port (`v12.0.21-r2`)

**Standalone RedMagic 12 Pro+ (`RedMagicOS 12.0.21` / NebulaOS 3.0) GameSpace & Gaming Suite for the RedMagic 10S Pro (`NX789J`, RedMagicOS 11 / Android 16).**

This repository packages **only the gaming stack** from RedMagic 12 Pro+ into a single flashable KernelSU / SukiSU / Magisk module paired with a lightweight, open-source LSPosed bridge APK (`RM12 GameSpace Bridge`) — leaving your stock Launcher, SystemUI, Settings, AOD, Lockscreen, and Camera completely untouched.

---

## What's Included

1. **Standalone Flashable Module (`RM12_GameSpace_Standalone_A16_v12.0.21-r2.zip`, `1,162,255,542` B / `1108.41 MB`):**
   - **All 20 RM12 Gaming APKs** (`ZIP_STORED`, zero `oat/` bloat): `GameSpace`, `GameAssist`, `GameFloatWindow`, `GameAIAsst`, `NubiaGameNotes`, `NubiaGamepad_160`, `VirtualGameHandle`, `KeyMapCenter_magic`, `PCGameLauncher`, `StreamGame`, `XStreamGame-moonlight`, `NBFan`, `ColorFulLight`, `GamePluginTrigger`, `NetworkAcceleration`, `GameConfig`, `NubiaGameHelperModule`, `NBGameMagicVoice`, `NBHighLights_RedMagic`, and `PCGameHub` (+ 3 `arm64` `.so` libraries). See [docs/INCLUDED_APPS.md](docs/INCLUDED_APPS.md) for the complete size and path breakdown.
   - **SoC-Agnostic QAPE & Power Policy:** `/vendor/etc/perf/qapegameconfig.txt` (with automatic `u:object_r:vendor_configs_file:s0` SELinux context restoration so `QapeService` / QTI Perf HAL reads it cleanly) + `/system/etc/zte_power_policy.xml`. Zero `SM8850` thermal/powerhint files are included so your `SM8750-AC` thermals stay stock-safe.
   - **43 Verified Gaming Feature Flags + Native Privapp & Hidden-API Whitelists:** Restores all Energy Cube `Show` color-filter options, 5 `Adjust operation` sliders, AI/Super Resolution/Audio/Network plugin flags via `resetprop -n` (explicitly excluding `zte_feature_anti_misoperate_nubia` so the physical red Competitive switch works normally), `/system/etc/permissions/privapp-permissions-rm12gamespace.xml` (fixing `ro.control_privapp_permissions=enforce` bootloops on Global/EU `11.0.4`/`11.0.5` and CN `11.0.13`), plus `/system/etc/sysconfig/hiddenapi-package-whitelist-rm12gamespace.xml`.
   - **Built-in Bootloop Guard:** Automatically disables the module if 3 consecutive boots fail to complete (`sys.boot_completed=1` clears the counter).

2. **Open-Source LSPosed Bridge (`RM12GameSpaceBridge-v1.0.2.apk` under [`bridge/`](bridge/)):**
   - **Why it is required:** RM12 Pro+ gaming APKs are signed with RedMagic's `85FE217EAF539FC3` platform certificate instead of NX789J's `DB4E3AB7` key, and Android 16 drops them to `default` / `untrusted_app` SELinux context unless bridged — which breaks real-time FPS (`0 FPS`), GPU clock (`000 MHz`), and system permissions.
   - **What `RM12 GameSpace Bridge` provides (and nothing else):**
     - Scoped platform trust & `SELinuxMMAC` `platform_app` mapping restricted strictly to the 19 RM12 gaming `/system` packages signed with `85FE217EAF539FC3`
     - Hidden-API exemption for those RM12 gaming system packages
     - Dynamic `cubeserver.jar` SM8750-AC Energy Cube Custom Mode frequency unlocker (`1200 MHz` GPU, `4.47 GHz` Super / `3.53 GHz` Large CPU)
     - Diablo / Custom -> Balance `832 MHz` GPU stick bounce fix
     - Landscape `Balance` pill layout fix & full Game Space plugin compatibility unlock (without overriding per-plugin on/off toggles)
     - Real-time FPS (`sde-crtc-0/measured_fps`) and KGSL GPU clock sysfs fallbacks
     - Hardened dual shoulder-trigger `1.2s` hold-to-launch Game Space bridge (automatically sleeps triggers when screen is off)
     - RM12 `RedMagic Moments` (`TopService$q`) type-10 abnormal recording guard

---

## Requirements

- **Device & Firmware:** RedMagic 10S Pro (`NX789J`), RedMagicOS 11 (Android 16 / SDK 36) — **verified against `11.0.5MR1_EU`, `11.0.12 CN`, and `11.0.13MR CN`**.
- **Root:** KernelSU / SukiSU (recommended) or Magisk / APatch.
- **LSPosed:** Zygisk-LSPosed installed and working (for `RM12 GameSpace Bridge`).
- **Overlay Space:** At least **`1.2 GB`** free space in `modules.img` / `/data/adb/modules` overlayfs (`meta-overlayfsx` allocates `1.9 GB` total by default — ensure existing modules leave >= 1.2 GB free).

---

## Installation

1. Download **`RM12_GameSpace_Standalone_A16_v12.0.21-r2.zip`**, **`RM12GameSpaceBridge-v1.0.2.apk`**, and **`SHA256SUMS.txt`** from [GitHub Releases (`v12.0.21-r2`)](https://github.com/HammadY2346/RM12-GameSpace-Port/releases/tag/v12.0.21-r2).
2. Verify file checksums against `SHA256SUMS.txt`.
3. Install **`RM12GameSpaceBridge-v1.0.2.apk`** as a normal APK.
4. Open **LSPosed Manager → Modules → RM12 GameSpace Bridge → Enable**, and make sure all **4 scopes** are checked:
   - `System Framework` (`android`)
   - `Game Space` (`cn.nubia.gamelauncher`)
   - `Game Assist` (`cn.nubia.gameassist`)
   - `RedMagic Moments` (`cn.nubia.gamehighlights`)
5. Flash **`RM12_GameSpace_Standalone_A16_v12.0.21-r2.zip`** in **KernelSU / SukiSU / Magisk Manager**.
6. **KernelSU / SukiSU / SuSFS (`hybrid_mount`) — Prevent Black Screen:**
   - Open **KernelSU / SukiSU Manager → Settings → Unmount modules (by default) → OFF**.
   - *(Or to keep global unmount ON for banking apps)*: **Superuser → ⋮ Show system apps →** open **Game Space (`cn.nubia.gamelauncher`)**, **Game Assist (`cn.nubia.gameassist`)**, and the other RM12 gaming apps → **Custom profile → Unmount modules = OFF** (do not grant root).
   - In **SuSFS / ZygiskSU / `hybrid_mount`** settings (if they have an unmount list or hide-mounts option), make sure `cn.nubia.gamelauncher` and the RM12 gaming apps are **not** unmounted.
7. Perform a **full Restart** (`Power -> Restart`).

---

## Troubleshooting

- **Game Space opens to a black screen (crash on launch):**
  - If logcat shows `Failed to parse XML configuration from resourcelib_file_paths` in `cn.nubia.gamelauncher` or `ClassNotFoundException: PluginMemoryContentProvider` in `cn.nubia.gameassist`, KernelSU / SuSFS / `hybrid_mount` is unmounting the module overlay inside non-root app processes while `system_server` sees the RM12 APKs (split-brain mount).
  - **Fix:** Disable **Unmount modules** in KernelSU / SukiSU Manager (globally, or per-app via Custom profile for Game Space, Game Assist, and the other RM12 gaming apps without granting root), ensure SuSFS / ZygiskSU / `hybrid_mount` is not hiding/unmounting them, and **Restart**.

---

## Uninstall / Recovery

- To remove cleanly: disable or remove **RM12 GameSpace Standalone Suite** in KernelSU/Magisk Manager, uninstall `RM12 GameSpace Bridge`, and **Restart**. The `uninstall.sh` script clears `/data/system/package_cache/*` so your stock NX789J Game Space immediately returns cleanly.
- If a boot fails 3 times in a row, the built-in bootloop guard automatically creates `$MODDIR/disable` and reboots safely back to stock.

---

## Repository Layout

- [`module/`](module/) — Module scripts (`customize.sh`, `post-fs-data.sh`, `service.sh`, `uninstall.sh`), QAPE/Power policy configs, and hidden-API whitelist XML.
- [`scripts/build_module.py`](scripts/build_module.py) — Reproducible module ZIP builder & verifier (`ZIP_STORED` APKs, LF check, `oat/` check).
- [`bridge/`](bridge/) — Full Gradle source & Robolectric unit tests for `RM12 GameSpace Bridge`.
- [`.github/workflows/build-bridge.yml`](.github/workflows/build-bridge.yml) — GitHub Actions CI building and unit-testing `RM12GameSpaceBridge-v1.0.2.apk`.
- [`docs/INCLUDED_APPS.md`](docs/INCLUDED_APPS.md) · [`docs/CHANGELOG.md`](docs/CHANGELOG.md)

## Credits & Disclaimer

- Porting, reverse-engineering, module packaging, and LSPosed Bridge by **Hammad Yasin ([HammadY2346](https://github.com/HammadY2346))**.
- Scripts, configs, docs, and `bridge/` Java code are licensed under MIT ([LICENSE](LICENSE)). Original ZTE / Nubia / RedMagic APKs and libraries remain the property of their respective owners. Provided as-is; keep a backup before modifying system modules.
