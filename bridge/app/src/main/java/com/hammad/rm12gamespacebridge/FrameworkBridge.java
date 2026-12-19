package com.hammad.rm12gamespacebridge;

import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.KeyEvent;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * {@code android} (system_server) bridges required to run the RedMagic 12 Pro+ (12.0.21)
 * GameSpace Suite standalone on RedMagic 10S Pro (NX789J / RedMagicOS 11 / A16):
 * <ol>
 *   <li>Scoped RM12 gaming key trust &amp; SELinux {@code platform_app} mapping</li>
 *   <li>Hidden-API policy exemption for RM12 gaming system apps</li>
 *   <li>Dynamic {@code cubeserver.jar} SM8750-AC Energy Cube Custom Mode frequency unlocker</li>
 *   <li>Diablo / Custom -&gt; Balance 832 MHz GPU stick bounce fix</li>
 *   <li>Hardened dual shoulder-trigger hold-to-launch Game Space bridge</li>
 * </ol>
 */
final class FrameworkBridge {
    private FrameworkBridge() {}

    static final String RM12_CERT_PREFIX = "85FE217EAF539FC3";
    static final Set<String> RM12_GAMING_PKGS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "cn.nubia.gamelauncher",
            "cn.nubia.gameassist",
            "cn.zte.gamefloat",
            "cn.zte.gameaiasst",
            "cn.nubia.gamenotes",
            "cn.nubia.gamepad",
            "cn.nubia.virtualgamehandle",
            "cn.nubia.keymapcenter",
            "com.zte.pcgame",
            "com.zte.streamgame",
            "com.limelight",
            "cn.nubia.fan",
            "cn.nubia.colorfullight",
            "com.zte.game.plugintrigger",
            "cn.nubia.game.networkacceleration",
            "com.zte.gameconfig",
            "cn.nubia.gamehelpmodule",
            "cn.nubia.game.magicvoice",
            "cn.nubia.gamehighlights"
    )));

    private static volatile Context sysCtx;
    private static volatile Object platformSigningDetails;
    private static final Map<Integer, Boolean> certHashCache = new ConcurrentHashMap<>();
    private static final AtomicBoolean cubeSHooked = new AtomicBoolean();
    private static final AtomicBoolean cubeDispLogged = new AtomicBoolean();
    private static final Map<Object, Object> shoulderCtrlByGmc = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<String> loggedKeys = Collections.synchronizedSet(new HashSet<>());
    private static volatile boolean shoulderScreenOff;
    private static volatile Context shoulderCtx;

    static void install(ClassLoader cl) {
        captureSystemContext(cl);
        installScopedRm12GamingTrust(cl);
        installCubeApexAndServiceHook(cl);
        installCubeSm8750AcUnlocker(cl);
        installPerfModeGpuReset(cl);
        installShoulderKeyLaunchBridge(cl);
        HookUtil.logI("FrameworkBridge ready");
    }

    private static void captureSystemContext(ClassLoader cl) {
        Class<?> at = HookUtil.cls(cl, "android.app.ActivityThread");
        if (at == null) return;
        HookUtil.hook(HookUtil.find(at, "systemMain"), new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (p.getResult() == null) return;
                try {
                    Object sc = XposedHelpers.callMethod(p.getResult(), "getSystemContext");
                    if (sc instanceof Context) sysCtx = (Context) sc;
                } catch (Throwable ignored) { }
            }
        });
    }

    private static Context context() {
        if (sysCtx != null) return sysCtx;
        try {
            Object at = XposedHelpers.callStaticMethod(Class.forName("android.app.ActivityThread"), "currentActivityThread");
            Object sc = at == null ? null : XposedHelpers.callMethod(at, "getSystemContext");
            if (sc instanceof Context) sysCtx = (Context) sc;
        } catch (Throwable ignored) { }
        return sysCtx;
    }

    // ---- 1. Scoped RM12 gaming signature, SELinux platform_app & hidden-API trust ----

    static boolean isPlatformSigningDetails(Object candidate, Object platform) {
        if (candidate == null || platform == null) return false;
        if (candidate == platform) return true;
        try {
            return candidate.equals(platform);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isScopedRm12PermTarget(Object[] args) {
        if (args == null) return false;
        for (Object a : args) {
            if (a == null) continue;
            try {
                String pkgName = (String) XposedHelpers.callMethod(a, "getPackageName");
                boolean sys = false;
                boolean hasMeta = false;
                try {
                    sys = (Boolean) XposedHelpers.callMethod(a, "isSystem");
                    hasMeta = true;
                } catch (Throwable ignored) { }
                if (!sys) {
                    try {
                        Object androidPkg = XposedHelpers.callMethod(a, "getAndroidPackage");
                        hasMeta = true;
                        if (androidPkg != null) sys = isSystemParsedPkg(androidPkg, 0);
                    } catch (Throwable ignored) { }
                }
                Object sd = null;
                try {
                    sd = XposedHelpers.callMethod(a, "getSigningDetails");
                    hasMeta = true;
                } catch (Throwable ignored) { }
                if (!hasMeta) continue;
                if (pkgName != null && RM12_GAMING_PKGS.contains(pkgName) && sys) {
                    if (isRm12SigningDetails(sd)) return true;
                    try {
                        Object androidPkg = XposedHelpers.callMethod(a, "getAndroidPackage");
                        if (androidPkg != null) {
                            Object pkgSd = XposedHelpers.callMethod(androidPkg, "getSigningDetails");
                            if (isRm12SigningDetails(pkgSd)) return true;
                        }
                    } catch (Throwable ignored) { }
                    return false;
                }
                return false;
            } catch (Throwable ignored) { }
        }
        return false;
    }

    private static boolean isSystemAppInfo(ApplicationInfo ai) {
        return ai != null && (ai.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
    }

    private static boolean isRm12GamingSystemApp(ApplicationInfo ai) {
        return isSystemAppInfo(ai) && ai.packageName != null && RM12_GAMING_PKGS.contains(ai.packageName);
    }

    private static boolean isSystemParsedPkg(Object parsedPkg, int parseFlags) {
        if ((parseFlags & 0x10) != 0 || (parseFlags & 0x10000) != 0) return true;
        try {
            if (Boolean.TRUE.equals(XposedHelpers.callMethod(parsedPkg, "isSystem"))) return true;
        } catch (Throwable ignored) { }
        try {
            String path = (String) XposedHelpers.callMethod(parsedPkg, "getPath");
            if (path != null && (path.startsWith("/system/") || path.startsWith("/system_ext/") || path.startsWith("/product/"))) {
                return true;
            }
        } catch (Throwable ignored) { }
        return false;
    }

    private static boolean isRm12SigningDetails(Object sd) {
        if (sd == null) return false;
        try {
            Object[] sigs = null;
            try { sigs = (Object[]) XposedHelpers.callMethod(sd, "getSignatures"); } catch (Throwable ignored) { }
            if (sigs == null) {
                try { sigs = (Object[]) XposedHelpers.getObjectField(sd, "mSignatures"); } catch (Throwable ignored) { }
            }
            if (sigs == null || sigs.length == 0) {
                try { sigs = (Object[]) XposedHelpers.callMethod(sd, "getPastSigningCertificates"); } catch (Throwable ignored) { }
            }
            if (sigs == null) return false;
            MessageDigest md = null;
            for (Object sig : sigs) {
                if (sig == null) continue;
                byte[] raw = (byte[]) XposedHelpers.callMethod(sig, "toByteArray");
                if (raw == null || raw.length == 0) continue;
                int key = Arrays.hashCode(raw);
                Boolean cached = certHashCache.get(key);
                if (cached != null) {
                    if (cached) return true;
                    continue;
                }
                if (md == null) md = MessageDigest.getInstance("SHA-256");
                byte[] digest = md.digest(raw);
                StringBuilder hex = new StringBuilder(16);
                for (int i = 0; i < 8 && i < digest.length; i++) {
                    hex.append(String.format(Locale.US, "%02X", digest[i] & 0xFF));
                }
                boolean match = RM12_CERT_PREFIX.equals(hex.toString());
                certHashCache.put(key, match);
                if (match) return true;
            }
        } catch (Throwable ignored) { }
        return false;
    }

    private static void installScopedRm12GamingTrust(ClassLoader cl) {
        Class<?> pmsu = HookUtil.cls(cl, "com.android.server.pm.PackageManagerServiceUtils");
        Class<?> reconcile = HookUtil.cls(cl, "com.android.server.pm.ReconcilePackageUtils");
        Class<?> signingDetailsCls = HookUtil.cls(cl, "android.content.pm.SigningDetails");
        Class<?> scanPkgUtils = HookUtil.cls(cl, "com.android.server.pm.ScanPackageUtils");

        HookUtil.deoptimizeAll(pmsu, "verifySignatures");
        HookUtil.deoptimizeAll(pmsu, "canJoinSharedUserId");
        HookUtil.deoptimizeAll(reconcile, "reconcilePackages");
        HookUtil.deoptimizeAll(scanPkgUtils, "scanPackageOnly");
        HookUtil.deoptimizeAll(scanPkgUtils, "applyPolicy");
        HookUtil.deoptimizeAll(XposedHelpers.findClassIfExists("com.android.server.pm.InitAppsHelper", cl), "initSystemApps");
        Class<?> iph = XposedHelpers.findClassIfExists("com.android.server.pm.InstallPackageHelper", cl);
        HookUtil.deoptimizeAll(iph, "scanPackageForInitLI");
        HookUtil.deoptimizeAll(iph, "scanPackageNew");
        HookUtil.deoptimizeAll(iph, "scanSystemPackageTracedLI");
        HookUtil.deoptimizeAll(iph, "scanSystemPackageLI");
        HookUtil.deoptimizeAll(iph, "commitReconciledScanResultLocked");

        if (signingDetailsCls != null) {
            XC_MethodHook scopedCapHook = new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args == null || p.args.length < 2 || !(p.args[1] instanceof Integer)) return;
                    int flags = (Integer) p.args[1];
                    if (flags == 4 || flags == 16) return;
                    if (isRm12SigningDetails(p.thisObject) || isRm12SigningDetails(p.args[0])) {
                        p.setResult(Boolean.TRUE);
                    }
                }
            };
            HookUtil.hookAll(signingDetailsCls, "checkCapability", scopedCapHook);
            HookUtil.hookAll(signingDetailsCls, "checkCapabilityRecover", scopedCapHook);
        }

        Class<?> aiCls = HookUtil.cls(cl, "android.content.pm.ApplicationInfo");
        if (aiCls != null) {
            HookUtil.hookAll(aiCls, "isPackageWhitelistedForHiddenApis", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.thisObject instanceof ApplicationInfo && isRm12GamingSystemApp((ApplicationInfo) p.thisObject)) {
                        p.setResult(Boolean.TRUE);
                    }
                }
            });
            HookUtil.hookAll(aiCls, "getHiddenApiEnforcementPolicy", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.thisObject instanceof ApplicationInfo && isRm12GamingSystemApp((ApplicationInfo) p.thisObject)) {
                        p.setResult(0);
                    }
                }
            });
            HookUtil.hookAll(aiCls, "usesNonSdkApi", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.thisObject instanceof ApplicationInfo && isRm12GamingSystemApp((ApplicationInfo) p.thisObject)) {
                        p.setResult(Boolean.TRUE);
                    }
                }
            });
            if (XposedHelpers.findMethodExactIfExists(aiCls, "isZtePackageWhitelistedForHiddenApis") != null) {
                HookUtil.hookAll(aiCls, "isZtePackageWhitelistedForHiddenApis", new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        if (p.thisObject instanceof ApplicationInfo && isRm12GamingSystemApp((ApplicationInfo) p.thisObject)) {
                            p.setResult(Boolean.TRUE);
                        }
                    }
                });
            }
        }

        if (scanPkgUtils != null) {
            HookUtil.hookAll(scanPkgUtils, "applyPolicy", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (p.args == null) return;
                    Object parsedPkg = null;
                    int parseFlags = 0;
                    for (Object a : p.args) {
                        if (a instanceof Integer && parseFlags == 0) parseFlags = (Integer) a;
                        else if (a != null && parsedPkg == null) {
                            try {
                                XposedHelpers.callMethod(a, "getPackageName");
                                parsedPkg = a;
                            } catch (Throwable ignored) { }
                        }
                    }
                    if (parsedPkg == null) return;
                    if (platformSigningDetails == null && p.args.length >= 3 && p.args[2] != null) {
                        try {
                            Object platSd = XposedHelpers.callMethod(p.args[2], "getSigningDetails");
                            if (platSd != null) platformSigningDetails = platSd;
                        } catch (Throwable ignored) { }
                    }
                    try {
                        String pkgName = (String) XposedHelpers.callMethod(parsedPkg, "getPackageName");
                        Object sd = XposedHelpers.callMethod(parsedPkg, "getSigningDetails");
                        if ("android".equals(pkgName) && sd != null) {
                            platformSigningDetails = sd;
                            return;
                        }
                        if (RM12_GAMING_PKGS.contains(pkgName) && isSystemParsedPkg(parsedPkg, parseFlags) && isRm12SigningDetails(sd)) {
                            XposedHelpers.callMethod(parsedPkg, "setSignedWithPlatformKey", true);
                            try { XposedHelpers.callMethod(parsedPkg, "setNonSdkApiRequested", true); } catch (Throwable ignored) { }
                            stripUnavailableRm12QnnNativeLibs(parsedPkg, pkgName);
                            HookUtil.logI("applyPolicy trusted RM12 gaming app: " + pkgName);
                        }
                    } catch (Throwable t) {
                        HookUtil.logE("applyPolicy", t);
                    }
                }
            });
        }

        XC_MethodHook permHook = new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (Boolean.TRUE.equals(p.getResult())) return;
                if (isScopedRm12PermTarget(p.args)) p.setResult(Boolean.TRUE);
            }
        };
        XC_MethodHook privAppAllowlistHook = new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (isScopedRm12PermTarget(p.args)) p.setResult(Boolean.TRUE);
            }
        };
        Class<?> appIdPolicy = HookUtil.cls(cl, "com.android.server.permission.access.permission.AppIdPermissionPolicy");
        if (appIdPolicy != null) {
            HookUtil.deoptimizeAll(appIdPolicy, "checkPrivilegedPermissionAllowlistIfNeeded");
            HookUtil.deoptimizeAll(appIdPolicy, "getPrivilegedPermissionAllowlistState");
            HookUtil.deoptimizeAll(appIdPolicy, "shouldGrantPrivilegedOrOemPermission");
            HookUtil.hookAll(appIdPolicy, "shouldGrantPermissionBySignature", permHook);
            if (!HookUtil.findAll(appIdPolicy, "checkPrivilegedPermissionAllowlistIfNeeded").isEmpty()) {
                HookUtil.hookAll(appIdPolicy, "checkPrivilegedPermissionAllowlistIfNeeded", privAppAllowlistHook);
            }
            if (!HookUtil.findAll(appIdPolicy, "getPrivilegedPermissionAllowlistState").isEmpty()) {
                HookUtil.hookAll(appIdPolicy, "getPrivilegedPermissionAllowlistState", privAppAllowlistHook);
            }
            if (!HookUtil.findAll(appIdPolicy, "shouldGrantPrivilegedOrOemPermission").isEmpty()) {
                HookUtil.hookAll(appIdPolicy, "shouldGrantPrivilegedOrOemPermission", permHook);
            }
        }
        Class<?> permMgrImpl = HookUtil.cls(cl, "com.android.server.pm.permission.PermissionManagerServiceImpl");
        if (permMgrImpl != null) {
            HookUtil.deoptimizeAll(permMgrImpl, "checkPrivilegedPermissionAllowlist");
            HookUtil.deoptimizeAll(permMgrImpl, "getPrivilegedPermissionAllowlistState");
            HookUtil.hookAll(permMgrImpl, "shouldGrantPermissionBySignature", permHook);
            if (!HookUtil.findAll(permMgrImpl, "checkPrivilegedPermissionAllowlist").isEmpty()) {
                HookUtil.hookAll(permMgrImpl, "checkPrivilegedPermissionAllowlist", privAppAllowlistHook);
            }
            if (!HookUtil.findAll(permMgrImpl, "getPrivilegedPermissionAllowlistState").isEmpty()) {
                HookUtil.hookAll(permMgrImpl, "getPrivilegedPermissionAllowlistState", privAppAllowlistHook);
            }
        }

        if (pmsu != null) {
            HookUtil.hookAll(pmsu, "compareSignatures", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (p.args == null || p.args.length < 2) return;
                    Object res = p.getResult();
                    if (!(res instanceof Integer) || (Integer) res == 0) return;
                    Object plat = platformSigningDetails;
                    if (plat == null) return;
                    Object a = p.args[0], b = p.args[1];
                    if ((isPlatformSigningDetails(a, plat) && isRm12SigningDetails(b))
                            || (isPlatformSigningDetails(b, plat) && isRm12SigningDetails(a))) {
                        p.setResult(0);
                    }
                }
            });
        }

        Class<?> mmac = HookUtil.cls(cl, "com.android.server.pm.SELinuxMMAC");
        if (mmac != null) {
            HookUtil.deoptimizeAll(mmac, "getSeInfo");
            HookUtil.hookAll(mmac, "getSeInfo", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (p.args == null) return;
                    Object res = p.getResult();
                    if (!(res instanceof String)) return;
                    String seInfo = (String) res;
                    if (!seInfo.startsWith("default")) return;
                    boolean matchedPkg = false;
                    boolean sys = false;
                    boolean rm12 = false;
                    for (Object a : p.args) {
                        if (a == null) continue;
                        String pkgName;
                        try {
                            Object rawName = XposedHelpers.callMethod(a, "getPackageName");
                            if (!(rawName instanceof String)) continue;
                            pkgName = (String) rawName;
                        } catch (Throwable ignored) {
                            continue;
                        }
                        if (!RM12_GAMING_PKGS.contains(pkgName)) return;
                        matchedPkg = true;
                        if (isSystemParsedPkg(a, 0)) sys = true;
                        try {
                            Object sd = XposedHelpers.callMethod(a, "getSigningDetails");
                            if (isRm12SigningDetails(sd)) rm12 = true;
                        } catch (Throwable ignored) { }
                        if (!rm12) {
                            try {
                                Object androidPkg = XposedHelpers.callMethod(a, "getAndroidPackage");
                                if (androidPkg != null) {
                                    if (isSystemParsedPkg(androidPkg, 0)) sys = true;
                                    Object pkgSd = XposedHelpers.callMethod(androidPkg, "getSigningDetails");
                                    if (isRm12SigningDetails(pkgSd)) rm12 = true;
                                }
                            } catch (Throwable ignored) { }
                        }
                    }
                    if (matchedPkg && sys && rm12) {
                        p.setResult("platform" + seInfo.substring("default".length()));
                    }
                }
            });
        }

        Class<?> sharedLibsCls = HookUtil.cls(cl, "com.android.server.pm.SharedLibrariesImpl");
        if (sharedLibsCls != null) {
            HookUtil.deoptimizeAll(sharedLibsCls, "collectSharedLibraryInfos");
            HookUtil.hookAll(sharedLibsCls, "collectSharedLibraryInfos", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args == null || p.args.length < 1 || p.args[0] == null) return;
                    Object pkg = p.args[0];
                    if (pkg instanceof List) return;
                    String pkgName;
                    try {
                        Object rawName = XposedHelpers.callMethod(pkg, "getPackageName");
                        if (!(rawName instanceof String)) return;
                        pkgName = (String) rawName;
                    } catch (Throwable ignored) {
                        return;
                    }
                    if (!RM12_GAMING_PKGS.contains(pkgName) || !isSystemParsedPkg(pkg, 0)) return;
                    try {
                        Object sd = XposedHelpers.callMethod(pkg, "getSigningDetails");
                        if (isRm12SigningDetails(sd)) {
                            stripUnavailableRm12QnnNativeLibs(pkg, pkgName);
                        }
                    } catch (Throwable ignored) { }
                }
            });
        }
    }

    /** Filters out RM12 QNN libs absent from stock vendor public.libraries.txt; returns null if unchanged. */
    static List<String> filterUnavailableRm12QnnNativeLibs(List<String> libs) {
        if (libs == null || libs.isEmpty()) return null;
        List<String> filtered = new ArrayList<>(libs.size());
        boolean removed = false;
        for (String lib : libs) {
            if ("libQnnHtp.so".equals(lib) || "libQnnSystem.so".equals(lib)) {
                removed = true;
            } else {
                filtered.add(lib);
            }
        }
        if (!removed) return null;
        return filtered.isEmpty() ? Collections.emptyList() : filtered;
    }

    private static void stripUnavailableRm12QnnNativeLibs(Object parsedPkg, String pkgName) {
        if (parsedPkg == null) return;
        try {
            Object raw;
            try {
                raw = XposedHelpers.getObjectField(parsedPkg, "usesNativeLibraries");
            } catch (Throwable ignored) {
                raw = XposedHelpers.callMethod(parsedPkg, "getUsesNativeLibraries");
            }
            if (!(raw instanceof List)) return;
            List<?> rawList = (List<?>) raw;
            if (rawList.isEmpty()) return;
            List<String> cur = new ArrayList<>(rawList.size());
            for (Object item : rawList) {
                if (item instanceof String) cur.add((String) item);
            }
            List<String> filtered = filterUnavailableRm12QnnNativeLibs(cur);
            if (filtered != null) {
                XposedHelpers.setObjectField(parsedPkg, "usesNativeLibraries", filtered);
                HookUtil.logI("stripped unavailable RM12 QNN uses-native-library from " + pkgName + " -> " + filtered);
            }
        } catch (Throwable t) {
            HookUtil.logE("stripRm12QnnNativeLibs " + pkgName, t);
        }
    }

    // ---- 2. Dynamic cubeserver.jar SM8750-AC Energy Cube Custom Mode frequency unlocker ----

    private static final int FREQ_FMT_INT = 0;
    private static final int FREQ_FMT_K = 1;
    private static final int FREQ_FMT_MHZ = 2;
    private static final int FREQ_FMT_GHZ = 3;

    private static int detectFreqFormat(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.endsWith("ghz")) return FREQ_FMT_GHZ;
        if (lower.endsWith("mhz")) return FREQ_FMT_MHZ;
        if (lower.endsWith("k")) return FREQ_FMT_K;
        if (raw.contains(".")) {
            try {
                if (Double.parseDouble(raw) < 20.0) return FREQ_FMT_GHZ;
            } catch (NumberFormatException ignored) { }
        }
        return FREQ_FMT_INT;
    }

    private static String extractSuffix(String raw, String targetLower) {
        String lower = raw.toLowerCase(Locale.ROOT);
        int idx = lower.lastIndexOf(targetLower);
        return idx >= 0 ? raw.substring(idx) : "";
    }

    private static int parseFreqToken(String raw, int fmt) {
        try {
            if (fmt == FREQ_FMT_GHZ) {
                double g = Double.parseDouble(raw.replaceAll("(?i)ghz$", "").trim());
                return g > 0 ? (int) Math.round(g * 1_000_000.0) : -1;
            }
            if (fmt == FREQ_FMT_MHZ) {
                int v = (int) Math.round(Double.parseDouble(raw.replaceAll("(?i)mhz$", "").trim()));
                return v > 0 ? v : -1;
            }
            if (fmt == FREQ_FMT_K) {
                int v = Integer.parseInt(raw.replaceAll("(?i)k$", "").trim());
                return v > 0 ? v * 1000 : -1;
            }
            int v = Integer.parseInt(raw);
            return v > 0 ? v : -1;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static String formatFreqToken(int val, int fmt, String suffix) {
        if (fmt == FREQ_FMT_GHZ) return String.format(Locale.US, "%.2f", val / 1_000_000.0) + suffix;
        if (fmt == FREQ_FMT_MHZ) return val + suffix;
        if (fmt == FREQ_FMT_K) return (val % 1000 == 0) ? ((val / 1000) + suffix) : String.valueOf(val);
        return String.valueOf(val);
    }

    static List<String> mergeHardwareFreqList(List<String> existing, int[] hwVals, boolean hwIsKhz) {
        if (existing == null || existing.isEmpty() || hwVals == null || hwVals.length == 0) return existing;
        int maxExisting = 0, firstParsed = -1, lastParsed = -1;
        int detectedFmt = FREQ_FMT_INT;
        String detectedSuffix = "";
        Map<Integer, String> existingExact = new HashMap<>();
        TreeSet<Integer> merged = new TreeSet<>();
        for (String s : existing) {
            if (s == null) continue;
            String trimmed = s.trim();
            if (trimmed.isEmpty()) continue;
            int fmt = detectFreqFormat(trimmed);
            int val = parseFreqToken(trimmed, fmt);
            if (val > 0) {
                if (firstParsed < 0) {
                    firstParsed = val;
                    detectedFmt = fmt;
                    if (fmt == FREQ_FMT_K) detectedSuffix = extractSuffix(trimmed, "k");
                    else if (fmt == FREQ_FMT_MHZ) detectedSuffix = extractSuffix(trimmed, "mhz");
                    else if (fmt == FREQ_FMT_GHZ) detectedSuffix = extractSuffix(trimmed, "ghz");
                }
                lastParsed = val;
                if (val > maxExisting) maxExisting = val;
                existingExact.putIfAbsent(val, trimmed);
                merged.add(val);
            }
        }
        if (firstParsed < 0) return existing;
        boolean wantKhz = detectedFmt == FREQ_FMT_GHZ || detectedFmt == FREQ_FMT_K || maxExisting >= 10000;
        boolean descending = firstParsed > lastParsed;
        for (int v : hwVals) {
            if (v <= 0) continue;
            int mapped = hwIsKhz ? (wantKhz ? v : (v / 1000)) : (wantKhz ? (v * 1000) : v);
            if (mapped > 0) merged.add(mapped);
        }
        List<String> out = new ArrayList<>(merged.size());
        Iterable<Integer> iter = descending ? merged.descendingSet() : merged;
        for (Integer val : iter) {
            String exact = existingExact.get(val);
            out.add(exact != null ? exact : formatFreqToken(val, detectedFmt, detectedSuffix));
        }
        return out;
    }

    private static int[] readSysfsIntList(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append(' ');
            String[] parts = sb.toString().trim().split("\\s+");
            List<Integer> vals = new ArrayList<>(parts.length);
            for (String part : parts) {
                if (part.isEmpty()) continue;
                try {
                    int v = Integer.parseInt(part);
                    if (v > 0) vals.add(v);
                } catch (NumberFormatException ignored) { }
            }
            if (vals.isEmpty()) return null;
            int[] out = new int[vals.size()];
            for (int i = 0; i < vals.size(); i++) out[i] = vals.get(i);
            return out;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean mergeCubeKey(Map<String, List<String>> map, String key, int[] hwVals, boolean hwIsKhz) {
        if (!map.containsKey(key) || hwVals == null || hwVals.length == 0) return false;
        List<String> cur = map.get(key);
        List<String> next = mergeHardwareFreqList(cur, hwVals, hwIsKhz);
        if (next != null && !next.equals(cur)) {
            map.put(key, next);
            return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static void syncCubeGpDispMap(Map<?, ?> rawMap) {
        if (rawMap == null || rawMap.isEmpty()) return;
        Map<String, List<String>> map = (Map<String, List<String>>) rawMap;
        boolean changed = false;
        int[] gpuVals = readSysfsIntList("/sys/class/kgsl/kgsl-3d0/freq_table_mhz");
        if (gpuVals != null) {
            for (String k : new ArrayList<>(map.keySet())) {
                if (k != null && k.contains("gpu_freq")) changed |= mergeCubeKey(map, k, gpuVals, false);
            }
        }
        int[] priVals = readSysfsIntList("/sys/devices/system/cpu/cpufreq/policy6/scaling_available_frequencies");
        if (priVals != null) {
            changed |= mergeCubeKey(map, "cpu_freq_pri", priVals, true);
            changed |= mergeCubeKey(map, "hispeed_freq_pri", priVals, true);
            changed |= mergeCubeKey(map, "cpu_freq_pl_pri", priVals, true);
        }
        int[] goldVals = readSysfsIntList("/sys/devices/system/cpu/cpufreq/policy0/scaling_available_frequencies");
        if (goldVals != null) {
            changed |= mergeCubeKey(map, "cpu_freq_gold", goldVals, true);
            changed |= mergeCubeKey(map, "hispeed_freq_gold", goldVals, true);
            changed |= mergeCubeKey(map, "cpu_freq_pl_gold", goldVals, true);
            if (!(new File("/sys/devices/system/cpu/cpufreq/policy4").exists())) {
                changed |= mergeCubeKey(map, "cpu_freq_big", goldVals, true);
                changed |= mergeCubeKey(map, "hispeed_freq_big", goldVals, true);
                changed |= mergeCubeKey(map, "cpu_freq_pl_big", goldVals, true);
            }
        }
        if (cubeDispLogged.compareAndSet(false, true) || changed) {
            HookUtil.logI("Energy Cube SM8750-AC freq map synced (gpu=" + map.get("gpu_freq") + ")");
        }
    }

    private static void hookCubeSClass(final Class<?> targetS) {
        if (targetS == null || !cubeSHooked.compareAndSet(false, true)) return;
        if (!HookUtil.findAll(targetS, "c0").isEmpty()) {
            HookUtil.hookAll(targetS, "c0", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        Object b1 = XposedHelpers.getStaticObjectField(targetS, "B1");
                        if (b1 instanceof Map) syncCubeGpDispMap((Map<?, ?>) b1);
                    } catch (Throwable t) { HookUtil.logE("Cube c0 sync", t); }
                }
            });
        }
        if (!HookUtil.findAll(targetS, "Q").isEmpty()) {
            HookUtil.hookAll(targetS, "Q", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        if (p.getResult() instanceof Map) syncCubeGpDispMap((Map<?, ?>) p.getResult());
                    } catch (Throwable t) { HookUtil.logE("Cube Q sync", t); }
                }
            });
        }
        try {
            Object b1 = XposedHelpers.getStaticObjectField(targetS, "B1");
            if (b1 instanceof Map && !((Map<?, ?>) b1).isEmpty()) syncCubeGpDispMap((Map<?, ?>) b1);
        } catch (Throwable ignored) { }
    }

    private static void installCubeApexAndServiceHook(ClassLoader cl) {
        Class<?> ssm = HookUtil.cls(cl, "com.android.server.SystemServiceManager");
        if (ssm == null) return;
        HookUtil.hook(HookUtil.find(ssm, "loadClassFromLoader", String.class, ClassLoader.class), new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (p.args == null || p.args.length < 2 || !(p.args[1] instanceof ClassLoader)) return;
                if ("cn.nubia.server.cube.CubeService".equals(String.valueOf(p.args[0]))) {
                    try {
                        Class<?> cubeS = ((ClassLoader) p.args[1]).loadClass("cn.nubia.server.cube.cpuperf.S");
                        hookCubeSClass(cubeS);
                        HookUtil.logI("Cube apex hooked cn.nubia.server.cube.cpuperf.S");
                    } catch (Throwable t) {
                        HookUtil.logW("Cube apex load failed: " + t);
                    }
                }
            }
        });
    }

    private static void installCubeSm8750AcUnlocker(ClassLoader cl) {
        Class<?> cubeS = XposedHelpers.findClassIfExists("cn.nubia.server.cube.cpuperf.S", cl);
        if (cubeS == null) cubeS = XposedHelpers.findClassIfExists("cn.nubia.server.cube.cpuperf.S", ClassLoader.getSystemClassLoader());
        if (cubeS != null) hookCubeSClass(cubeS);

        Class<?> msvc = XposedHelpers.findClassIfExists("com.android.server.am.MindSyncService", cl);
        if (msvc != null) {
            for (int i = 1; i <= 12; i++) {
                Class<?> stub = XposedHelpers.findClassIfExists("com.android.server.am.MindSyncService$" + i, cl);
                if (stub == null) continue;
                Method gp = HookUtil.find(stub, "gpGetDispName2ValueList");
                if (gp != null) {
                    HookUtil.hook(gp, new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam p) {
                            try {
                                if (p.getResult() instanceof Map) syncCubeGpDispMap((Map<?, ?>) p.getResult());
                            } catch (Throwable t) { HookUtil.logE("MindSync gpGetDispName2ValueList", t); }
                        }
                    });
                    break;
                }
            }
        }
    }

    // ---- 3. Diablo / Custom -> Balance 832 MHz GPU stick bounce fix ----

    static boolean shouldBounceBalanceReset(int prevMode, int inputMode) {
        return (prevMode == 4 || prevMode == 5) && inputMode == 2;
    }

    private static void installPerfModeGpuReset(ClassLoader cl) {
        for (String name : new String[]{
                "com.android.server.redmagic.game.GameStrengthenModeCtrl",
                "com.android.server.redmagic.game.GameStrengthenCtrl"}) {
            Class<?> cls = XposedHelpers.findClassIfExists(name, cl);
            if (cls == null) continue;
            Method setLock = XposedHelpers.findMethodExactIfExists(cls, "setPerformanceModeLock", int.class);
            if (setLock == null) continue;
            setLock.setAccessible(true);
            final Map<Object, AtomicInteger> seqMap = new WeakHashMap<>();
            final ThreadLocal<Boolean> inSettleReplay = new ThreadLocal<>();
            HookUtil.hook(setLock, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (Boolean.TRUE.equals(inSettleReplay.get())) return;
                    if (p.thisObject == null || p.args == null || p.args.length == 0 || !(p.args[0] instanceof Integer)) return;
                    final AtomicInteger seqGen;
                    synchronized (seqMap) {
                        AtomicInteger cur = seqMap.get(p.thisObject);
                        if (cur == null) {
                            cur = new AtomicInteger();
                            seqMap.put(p.thisObject, cur);
                        }
                        seqGen = cur;
                    }
                    final int mySeq = seqGen.incrementAndGet();
                    int inputMode = (Integer) p.args[0];
                    try {
                        int prevMode = XposedHelpers.getIntField(p.thisObject, "mPerformanceMode");
                        if (!shouldBounceBalanceReset(prevMode, inputMode)) return;
                        try {
                            Object curPkg = XposedHelpers.getObjectField(p.thisObject, "mCurrentPackageName");
                            if (curPkg instanceof String && Boolean.TRUE.equals(XposedHelpers.callMethod(p.thisObject, "isOpenChickenModeApp", curPkg))) {
                                return;
                            }
                        } catch (Throwable ignored) { }
                        try {
                            Object mirrorPkg = XposedHelpers.getObjectField(p.thisObject, "mMirrorCurrentPackageName");
                            if (mirrorPkg instanceof String && Boolean.TRUE.equals(XposedHelpers.callMethod(p.thisObject, "isOpenChickenModeApp", mirrorPkg))) {
                                return;
                            }
                        } catch (Throwable ignored) { }
                        Object ctxObj = XposedHelpers.getObjectField(p.thisObject, "mContext");
                        if (!(ctxObj instanceof Context)) return;
                        Context mContext = (Context) ctxObj;
                        Handler handler = null;
                        try {
                            Object hObj = XposedHelpers.getObjectField(p.thisObject, "mHandler");
                            if (hObj instanceof Handler) handler = (Handler) hObj;
                        } catch (Throwable ignored) { }
                        if (handler == null) handler = new Handler(Looper.getMainLooper());
                        ContentResolver cr = mContext.getContentResolver();
                        Settings.Global.putInt(cr, "game_chicken_mode_switch", 0);
                        Settings.Global.putInt(cr, "performance_mode_value", 1);
                        XposedHelpers.setIntField(p.thisObject, "mPerformanceMode", 1);
                        final Object self = p.thisObject;
                        handler.postDelayed(() -> {
                            if (seqGen.get() != mySeq) return;
                            inSettleReplay.set(Boolean.TRUE);
                            try {
                                XposedHelpers.callMethod(self, "setPerformanceModeLock", 2);
                            } catch (Throwable t) {
                                HookUtil.logE("Balance GPU reset replay", t);
                            } finally {
                                inSettleReplay.remove();
                            }
                        }, 280L);
                        p.setResult(null);
                    } catch (Throwable t) {
                        HookUtil.logE("PerfMode GPU reset", t);
                    }
                }
            });
        }
    }

    // ---- 4. Hardened dual shoulder-trigger hold-to-launch Game Space bridge ----

    static boolean isShoulderLaunchFeatureOn(String propVal) {
        return propVal != null && "true".equalsIgnoreCase(propVal.trim());
    }

    static boolean shouldKeepShoulderAwake(boolean featureOn, int settingVal, boolean screenInteractive, boolean keyguardLocked) {
        return featureOn && settingVal == 1 && screenInteractive && !keyguardLocked;
    }

    static boolean shouldKeepShoulderAwake(boolean featureOn, int settingVal, boolean screenInteractive, boolean keyguardLocked, boolean screenOffFlag) {
        return !screenOffFlag && shouldKeepShoulderAwake(featureOn, settingVal, screenInteractive, keyguardLocked);
    }

    static boolean shouldRewriteTgkModeWrite(int mode, int keyCode, boolean keepAwake) {
        return keepAwake && mode == 2 && (keyCode == 137 || keyCode == 138);
    }

    private static String sysProp(String key) {
        try {
            return (String) Class.forName("android.os.SystemProperties").getMethod("get", String.class, String.class).invoke(null, key, "");
        } catch (Throwable t) {
            return "";
        }
    }

    private static boolean isShoulderLaunchActiveNow(Context ctx) {
        if (ctx == null) ctx = shoulderCtx != null ? shoulderCtx : context();
        if (ctx == null) return false;
        boolean feat = isShoulderLaunchFeatureOn(sysProp("ro.vendor.feature.zte_feature_shoulder_key_launch_gamespace"));
        if (!feat) return false;
        int settingVal = 1;
        try {
            settingVal = Settings.Global.getInt(ctx.getContentResolver(), "shoulder_key_launch_gamespace", 1);
        } catch (Throwable ignored) { }
        boolean interactive = false;
        boolean locked = true;
        try {
            PowerManager pm = ctx.getSystemService(PowerManager.class);
            KeyguardManager km = ctx.getSystemService(KeyguardManager.class);
            interactive = pm != null && pm.isInteractive();
            locked = km == null || km.isKeyguardLocked();
        } catch (Throwable ignored) { }
        return shouldKeepShoulderAwake(feat, settingVal, interactive, locked, shoulderScreenOff);
    }

    private static void installShoulderKeyLaunchBridge(ClassLoader cl) {
        Class<?> tgkCls = XposedHelpers.findClassIfExists("com.android.server.redmagic.game.touchgamekey.InputManagerServiceExtTgk", cl);
        if (tgkCls != null) {
            Method writeMode = XposedHelpers.findMethodExactIfExists(tgkCls, "writeTouchGameKeyModeValue", int.class, int.class);
            if (writeMode != null) {
                HookUtil.hook(writeMode, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        if (p.args != null && p.args.length >= 2 && p.args[0] instanceof Integer && p.args[1] instanceof Integer) {
                            if (shouldRewriteTgkModeWrite((Integer) p.args[0], (Integer) p.args[1], isShoulderLaunchActiveNow(null))) {
                                p.args[0] = 1;
                            }
                        }
                    }
                });
            }
            XC_MethodHook tgkKeepAwake = new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args == null || p.args.length == 0 || !Boolean.FALSE.equals(p.args[0])) return;
                    try {
                        Object ctxObj = XposedHelpers.getObjectField(p.thisObject, "mContext");
                        if (ctxObj instanceof Context && isShoulderLaunchActiveNow((Context) ctxObj)) {
                            try { XposedHelpers.setBooleanField(p.thisObject, "mTgkDriveEnabled", false); } catch (Throwable ignored) { }
                            p.args[0] = Boolean.TRUE;
                        }
                    } catch (Throwable ignored) { }
                }
            };
            if (!HookUtil.findAll(tgkCls, "enableTgkDrive").isEmpty()) HookUtil.hookAll(tgkCls, "enableTgkDrive", tgkKeepAwake);
            if (!HookUtil.findAll(tgkCls, "enableLeftTgkDrive").isEmpty()) HookUtil.hookAll(tgkCls, "enableLeftTgkDrive", tgkKeepAwake);
        }

        Class<?> imsCls = XposedHelpers.findClassIfExists("com.android.server.input.InputManagerService", cl);
        if (imsCls != null && !HookUtil.findAll(imsCls, "setConsumeTgkKey").isEmpty()) {
            HookUtil.hookAll(imsCls, "setConsumeTgkKey", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args != null && p.args.length >= 1 && Boolean.TRUE.equals(p.args[0]) && isShoulderLaunchActiveNow(null)) {
                        p.args[0] = Boolean.FALSE;
                    }
                }
            });
        }

        Class<?> gmcCls = XposedHelpers.findClassIfExists("com.android.server.redmagic.game.GameModeController", cl);
        Class<?> gmcBaseCls = XposedHelpers.findClassIfExists("com.android.server.redmagic.game.GameModeControllerBase", cl);
        final Class<?> shoulderCls = XposedHelpers.findClassIfExists("com.android.server.redmagic.game.GameShoulderKeysCtrl", cl);
        if (gmcCls == null || gmcBaseCls == null || shoulderCls == null) return;

        XposedBridge.hookAllConstructors(gmcCls, new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (!isShoulderLaunchFeatureOn(sysProp("ro.vendor.feature.zte_feature_shoulder_key_launch_gamespace"))) return;
                if (p.thisObject == null || shoulderCtrlByGmc.containsKey(p.thisObject)) return;
                try {
                    Object ctxObj = XposedHelpers.getObjectField(p.thisObject, "mContext");
                    Object hObj = XposedHelpers.getObjectField(p.thisObject, "mHandler");
                    if (!(ctxObj instanceof Context) || !(hObj instanceof Handler)) return;
                    final Context ctx = (Context) ctxObj;
                    shoulderCtx = ctx;
                    final Handler handler = (Handler) hObj;
                    final Object ctrl = XposedHelpers.newInstance(shoulderCls, ctx, handler);
                    shoulderCtrlByGmc.put(p.thisObject, ctrl);

                    IntentFilter filter = new IntentFilter();
                    filter.addAction(Intent.ACTION_SCREEN_OFF);
                    filter.addAction(Intent.ACTION_SCREEN_ON);
                    filter.addAction(Intent.ACTION_USER_PRESENT);
                    filter.addAction(Intent.ACTION_BOOT_COMPLETED);
                    ctx.registerReceiver(new BroadcastReceiver() {
                        @Override public void onReceive(Context c, Intent intent) {
                            String act = intent == null ? null : intent.getAction();
                            try {
                                if (Intent.ACTION_SCREEN_OFF.equals(act)) {
                                    shoulderScreenOff = true;
                                    XposedHelpers.callMethod(ctrl, "sendEnableShoulderMsg", Boolean.FALSE);
                                } else if (Intent.ACTION_USER_PRESENT.equals(act)) {
                                    shoulderScreenOff = false;
                                    XposedHelpers.callMethod(ctrl, "sendEnableShoulderMsg", Boolean.TRUE);
                                } else if (Intent.ACTION_SCREEN_ON.equals(act) || Intent.ACTION_BOOT_COMPLETED.equals(act)) {
                                    PowerManager pm = c.getSystemService(PowerManager.class);
                                    KeyguardManager km = c.getSystemService(KeyguardManager.class);
                                    if (pm != null && pm.isInteractive() && km != null && !km.isKeyguardLocked()) {
                                        shoulderScreenOff = false;
                                        XposedHelpers.callMethod(ctrl, "sendEnableShoulderMsg", Boolean.TRUE);
                                    }
                                }
                            } catch (Throwable t) { HookUtil.logE("shoulder receiver", t); }
                        }
                    }, filter, Context.RECEIVER_EXPORTED);

                    Runnable enableIfUnlocked = () -> {
                        try {
                            PowerManager pm = ctx.getSystemService(PowerManager.class);
                            KeyguardManager km = ctx.getSystemService(KeyguardManager.class);
                            if (pm != null && pm.isInteractive() && km != null && !km.isKeyguardLocked()) {
                                shoulderScreenOff = false;
                                XposedHelpers.callMethod(ctrl, "sendEnableShoulderMsg", Boolean.TRUE);
                            }
                        } catch (Throwable t) { HookUtil.logE("shoulder init enable", t); }
                    };
                    handler.postDelayed(enableIfUnlocked, 5000L);
                    handler.postDelayed(enableIfUnlocked, 15000L);
                    handler.postDelayed(enableIfUnlocked, 30000L);
                    HookUtil.logI("GameShoulderKeysCtrl bridged onto GameModeController");
                } catch (Throwable t) {
                    HookUtil.logE("GameShoulderKeysCtrl bridge init", t);
                }
            }
        });

        if (!HookUtil.findAll(gmcCls, "updateGameMode").isEmpty()) {
            HookUtil.hookAll(gmcCls, "updateGameMode", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    final Object ctrl = shoulderCtrlByGmc.get(p.thisObject);
                    if (ctrl == null) return;
                    try {
                        boolean running = false;
                        try { running = XposedHelpers.getBooleanField(p.thisObject, "mIsRunning"); } catch (Throwable ignored) { }
                        if (running) return;
                        Object ctxObj = XposedHelpers.getObjectField(p.thisObject, "mContext");
                        Object hObj = XposedHelpers.getObjectField(p.thisObject, "mHandler");
                        if (ctxObj instanceof Context && hObj instanceof Handler && isShoulderLaunchActiveNow((Context) ctxObj)) {
                            ((Handler) hObj).postDelayed(() -> {
                                try { XposedHelpers.callMethod(ctrl, "sendEnableShoulderMsg", Boolean.TRUE); } catch (Throwable ignored) { }
                            }, 250L);
                        }
                    } catch (Throwable t) { HookUtil.logE("shoulder updateGameMode", t); }
                }
            });
        }

        if (!HookUtil.findAll(shoulderCls, "isHomeApp").isEmpty()) {
            HookUtil.hookAll(shoulderCls, "isHomeApp", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (Boolean.TRUE.equals(p.getResult())) return;
                    try {
                        Object ctxObj = XposedHelpers.getObjectField(p.thisObject, "mContext");
                        if (ctxObj instanceof Context && isShoulderLaunchActiveNow((Context) ctxObj)) {
                            p.setResult(Boolean.TRUE);
                        }
                    } catch (Throwable ignored) { }
                }
            });
        }

        if (!HookUtil.findAll(shoulderCls, "sendLaunchMsg").isEmpty()) {
            HookUtil.hookAll(shoulderCls, "sendLaunchMsg", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    try {
                        Object whObj = XposedHelpers.getObjectField(p.thisObject, "mWorkerHandler");
                        if (whObj instanceof Handler) {
                            Handler wh = (Handler) whObj;
                            if (!wh.hasMessages(1)) {
                                wh.sendEmptyMessageDelayed(1, 1200L);
                            }
                            p.setResult(null);
                        }
                    } catch (Throwable ignored) { }
                }
            });
        }

        Method intercept = XposedHelpers.findMethodExactIfExists(
                gmcBaseCls, "interceptKeyBeforeQueueing", KeyEvent.class, int.class, boolean.class);
        if (intercept != null) {
            HookUtil.hook(intercept, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    Object ctrl = shoulderCtrlByGmc.get(p.thisObject);
                    if (ctrl == null || p.args == null || p.args.length < 3) return;
                    try {
                        if (p.args[0] instanceof KeyEvent) {
                            KeyEvent ev = (KeyEvent) p.args[0];
                            int kc = ev.getKeyCode();
                            if ((kc == 137 || kc == 138) && loggedKeys.add("shoulder_key:" + kc + ":" + ev.getAction())) {
                                HookUtil.logI("shoulder key intercepted keyCode=" + kc + " action=" + ev.getAction());
                            }
                        }
                        XposedHelpers.callMethod(ctrl, "interceptShoulder", p.args[0], p.args[1], p.args[2]);
                    } catch (Throwable t) {
                        HookUtil.logE("shoulder interceptKeyBeforeQueueing", t);
                    }
                }
            });
        }

        if (!HookUtil.findAll(gmcCls, "noteResumedActivity").isEmpty()) {
            HookUtil.hookAll(gmcCls, "noteResumedActivity", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    Object ctrl = shoulderCtrlByGmc.get(p.thisObject);
                    if (ctrl == null || p.args == null || p.args.length < 5) return;
                    try {
                        String pkg = null;
                        try {
                            Object fs = XposedHelpers.getObjectField(p.thisObject, "mResumingFullScreenPackage");
                            if (fs instanceof String) pkg = (String) fs;
                        } catch (Throwable ignored) { }
                        if (pkg == null && p.args[1] instanceof String) pkg = (String) p.args[1];
                        String act = p.args[2] instanceof String ? (String) p.args[2] : null;
                        int mode = p.args[4] instanceof Integer ? (Integer) p.args[4] : 0;
                        XposedHelpers.callMethod(ctrl, "noteResumingActivity", pkg, act, mode);
                    } catch (Throwable t) {
                        HookUtil.logE("shoulder noteResumedActivity", t);
                    }
                }
            });
        }
    }
}
