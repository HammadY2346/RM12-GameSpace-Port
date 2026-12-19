# Included APKs, Native Libraries & Configs (`v12.0.21-r2`)

- **Flashable Module ZIP:** `RM12_GameSpace_Standalone_A16_v12.0.21-r2.zip`
- **ZIP Size:** `1,162,255,686` bytes (`1108.41 MB`, ~`1123.05 MB` uncompressed)
- **ZIP SHA-256:** `b6b2e44a6ea10aea4e50d48e38593e5ea17b582ecc7f8d203cbf5a4a2754e936`
- **Packaged APKs:** `20` (`ZIP_STORED`, zero `oat/` bloat) + `13` `arm64` native libraries for PCGameHub

## 1. Gaming APKs (`20` apps)

| # | Install Path | APK Size | Source Module Group |
| :---: | :--- | :---: | :--- |
| 1 | `/system/priv-app/GameSpace/GameSpace.apk` | `225.68 MB` (`236,644,715` B) | Core Suite (RM12) |
| 2 | `/system/app/GameAssist/GameAssist.apk` | `125.48 MB` (`131,580,085` B) | Core Suite (RM12) |
| 3 | `/system/app/GameFloatWindow/GameFloatWindow.apk` | `194.54 MB` (`203,992,354` B) | Core Suite (RM12) |
| 4 | `/system/app/GameAIAsst/GameAIAsst.apk` | `22.23 MB` (`23,306,428` B) | Core Suite (RM12) |
| 5 | `/system/app/NubiaGameNotes/NubiaGameNotes.apk` | `37.49 MB` (`39,308,406` B) | Core Suite (RM12) |
| 6 | `/system/app/NubiaGamepad_160/NubiaGamepad_160.apk` | `83.37 MB` (`87,419,495` B) | Core Suite (RM12) |
| 7 | `/system/priv-app/VirtualGameHandle/VirtualGameHandle.apk` | `44.95 MB` (`47,136,783` B) | Core Suite (RM12) |
| 8 | `/system/priv-app/KeyMapCenter_magic/KeyMapCenter_magic.apk` | `23.22 MB` (`24,351,722` B) | Core Suite (RM12) |
| 9 | `/system/app/PCGameLauncher/PCGameLauncher.apk` | `21.45 MB` (`22,487,674` B) | Core Suite (RM12) |
| 10 | `/system/app/StreamGame/StreamGame.apk` | `48.81 MB` (`51,177,952` B) | Core Suite (RM12) |
| 11 | `/system/app/XStreamGame-moonlight/XStreamGame-moonlight.apk` | `14.41 MB` (`15,110,777` B) | Core Suite (RM12) |
| 12 | `/system/priv-app/NBFan/NBFan.apk` | `26.02 MB` (`27,281,279` B) | Core Suite (RM12) |
| 13 | `/system/app/ColorFulLight/ColorFulLight.apk` | `26.76 MB` (`28,060,968` B) | Core Suite (RM12) |
| 14 | `/system/app/GamePluginTrigger/GamePluginTrigger.apk` | `26.48 MB` (`27,769,740` B) | Core Suite (RM12) |
| 15 | `/system/app/NetworkAcceleration/NetworkAcceleration.apk` | `23.03 MB` (`24,148,157` B) | Core Suite (RM12) |
| 16 | `/system/app/GameConfig/GameConfig.apk` | `19.86 MB` (`20,825,500` B) | Extra Companions |
| 17 | `/system/app/NubiaGameHelperModule/NubiaGameHelperModule.apk` | `34.90 MB` (`36,594,268` B) | Extra Companions |
| 18 | `/system/app/NBGameMagicVoice/NBGameMagicVoice.apk` | `30.92 MB` (`32,419,715` B) | Extra Companions |
| 19 | `/system/app/NBHighLights_RedMagic/NBHighLights_RedMagic.apk` | `27.23 MB` (`28,554,119` B) | Extra Companions |
| 20 | `/system/app/PCGameHub/PCGameHub.apk` | `40.93 MB` (`42,918,834` B) | PCGameHub |

## 2. PCGameHub Native Libraries (`arm64`)

| Library Path | Size |
| :--- | :---: |
| `/system/app/PCGameHub/lib/arm64/libandroidx.graphics.path.so` | `0.01 MB` (`10,096` B) |
| `/system/app/PCGameHub/lib/arm64/libdatastore_shared_counter.so` | `0.01 MB` (`10,360` B) |
| `/system/app/PCGameHub/lib/arm64/libfntvcrash.so` | `0.05 MB` (`57,592` B) |
| `/system/app/PCGameHub/lib/arm64/libgpuinfo.so` | `0.33 MB` (`341,944` B) |
| `/system/app/PCGameHub/lib/arm64/libjnidispatch.so` | `0.17 MB` (`176,520` B) |
| `/system/app/PCGameHub/lib/arm64/libmmkv.so` | `0.70 MB` (`731,088` B) |
| `/system/app/PCGameHub/lib/arm64/libpns-2.14.17-LogOnlineStandardCuumRelease_alijtca_plus.so` | `0.48 MB` (`499,328` B) |
| `/system/app/PCGameHub/lib/arm64/libsqliteJni.so` | `1.22 MB` (`1,281,456` B) |
| `/system/app/PCGameHub/lib/arm64/libsteamkit_core.so` | `15.32 MB` (`16,059,528` B) |
| `/system/app/PCGameHub/lib/arm64/libvfs.so` | `0.93 MB` (`974,080` B) |
| `/system/app/PCGameHub/lib/arm64/libwinemu.so` | `0.63 MB` (`658,816` B) |
| `/system/app/PCGameHub/lib/arm64/libxserver.so` | `4.86 MB` (`5,092,808` B) |
| `/system/app/PCGameHub/lib/arm64/libzstd-jni-1.5.7-11.so` | `0.58 MB` (`603,960` B) |

## 3. System / Vendor Configs & Feature Bridge

- `/vendor/etc/perf/qapegameconfig.txt` — SoC-agnostic RM12 QAPE game config table (SELinux `u:object_r:vendor_configs_file:s0` restored in `customize.sh` & `post-fs-data.sh`; NO `SM8850` thermal/powerhint files).
- `/system/etc/zte_power_policy.xml` — RM12 alarm & heartbeat gaming power policies.
- `/system/etc/permissions/privapp-permissions-rm12gamespace.xml` — Native privileged permission allowlist for all 4 bundled `/system/priv-app/` gaming APKs (`cn.nubia.gamelauncher`, `cn.nubia.fan`, `cn.nubia.keymapcenter`, `cn.nubia.virtualgamehandle`), fixing `ro.control_privapp_permissions=enforce` bootloops on RedMagicOS `11.0.5 EU`, `11.0.4 GB`, and `11.0.13 CN`.
- `/system/etc/sysconfig/hiddenapi-package-whitelist-rm12gamespace.xml` — Native hidden-API exemption for all `20` gaming packages.
- `post-fs-data.sh` — `43` verified-safe `ro.vendor.feature.*` gaming flags via `resetprop -n` (explicitly excludes `zte_feature_anti_misoperate_nubia` and non-gaming UI/lockscreen/AOD flags) + automatic **2-bootloop auto-disable guard** (`>= 3` incomplete boots).
