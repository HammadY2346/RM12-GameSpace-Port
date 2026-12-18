package com.hammad.rm12gamespacebridge;

import android.content.ContentResolver;
import android.content.Context;

import java.io.BufferedReader;
import java.io.FileReader;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;

/** cn.nubia.gamelauncher — Game Space Energy Cube flags, blacklist & GPU sysfs fallback. */
final class GameLauncherBridge {
    private GameLauncherBridge() {}

    private static final Set<String> SAFE_ENERGY_CUBE_FLAGS = new HashSet<>(Arrays.asList(
            "ZTE_FEATURE_GAME_SPACE_DISPLAY_ENH",
            "ZTE_FEATURE_GAME_SPACE_COLOR_ENH",
            "ZTE_FEATURE_GAME_SPACE_TP_SEN",
            "ZTE_FEATURE_GAME_SPACE_TP_FOLLOW",
            "ZTE_FEATURE_GAME_SPACE_TP_MICROSENSITIVE",
            "ZTE_FEATURE_GAME_SPACE_TP_GYROSEN",
            "ZTE_FEATURE_GAME_SPACE_TP_PROTECTOPEN",
            "ZTE_FEATURE_GAME_AUTO_RECORD",
            "ZTE_FEATURE_GAME_RANDOM_RECORD",
            "ZTE_FEATURE_GAME_HIGH_LIGHTS",
            "ZTE_FEATURE_GAME_SPACE_HIGHLIGHTS",
            "ZTE_FEATURE_GAME_SPACE_GPU",
            "ZTE_FEATURE_SUPPORT_MIPMAP_LOD",
            "ZTE_FEATURE_GAME_SPACE_SOUND_ADJ",
            "ZTE_FEATURE_GAME_SPACE_WIFI_LATENCY",
            "ZTE_FEATURE_GAME_SPACE_NET_LIM",
            "ZTE_FEATURE_GAME_SPACE_CHANGE_NET",
            "ZTE_FEATURE_GAME_SPACE_OPERATION_ENH",
            "ZTE_FEATURE_ZPERF_CUBE_GPSETTING_ENABLED"
    ));

    static void install(ClassLoader cl) {
        Class<?> tgk = HookUtil.cls(cl, "cn.nubia.tgk.TgkHelper");
        if (tgk != null) {
            Method disable = HookUtil.find(tgk, "disableTgkFunction", String.class);
            if (disable != null) {
                HookUtil.hook(disable, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        p.setResult(false);
                    }
                });
            }
            Method disOpt = HookUtil.find(tgk, "getTgkDisableOpt", ContentResolver.class, String.class);
            if (disOpt != null && disOpt.getReturnType() == int.class) {
                HookUtil.hook(disOpt, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        p.setResult(0);
                    }
                });
            }
        }

        Class<?> pc = HookUtil.cls(cl, "cn.nubia.gamelauncher.gamecontrolpanel.config.PluginConfig");
        if (pc != null) {
            HookUtil.hookAll(pc, "getBlackList", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    Class<?> ret = p.method instanceof Method ? ((Method) p.method).getReturnType() : null;
                    Object empty = emptyBlacklistForType(ret);
                    if (empty != null) p.setResult(empty);
                }
            });
            GameAssistBridge.hookPluginConfig(pc, "GameLauncher", false);
        }

        installEnergyCubeAndGpu(cl);
        HookUtil.logI("GameLauncherBridge ready");
    }

    static Object emptyBlacklistForType(Class<?> ret) {
        if (ret == String.class) return "";
        if (ret == String[].class) return new String[0];
        if (ret != null && List.class.isAssignableFrom(ret)) return new ArrayList<String>();
        if (ret != null && Set.class.isAssignableFrom(ret)) return new HashSet<String>();
        return null;
    }

    private static void installEnergyCubeAndGpu(ClassLoader cl) {
        XC_MethodHook flagHook = new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (p.args != null && p.args.length > 0 && p.args[0] instanceof String
                        && SAFE_ENERGY_CUBE_FLAGS.contains(p.args[0])) {
                    p.setResult(Boolean.TRUE);
                }
            }
        };
        for (String clsName : new String[]{
                "cn.nubia.common.util.FeatureUtil",
                "cn.nubia.gamelauncher.gamecontrolpanel.utils.ControlPanelFeatureHelper"
        }) {
            Class<?> c = XposedHelpers.findClassIfExists(clsName, cl);
            if (c != null) HookUtil.hook(HookUtil.find(c, "getBoolean", String.class, boolean.class), flagHook);
        }

        for (String perfClsName : new String[]{
                "cn.nubia.gamelauncher.gamecontrolpanel.utils.PerformanceUtils",
                "cn.nubia.gamelauncher.gamecontrolpanel.PerformanceUtils"
        }) {
            Class<?> perfUtils = XposedHelpers.findClassIfExists(perfClsName, cl);
            if (perfUtils != null) {
                HookUtil.hook(HookUtil.find(perfUtils, "hasGyroSenFun", String.class), new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        p.setResult(Boolean.TRUE);
                    }
                });
            }
        }

        Class<?> pcv = XposedHelpers.findClassIfExists("cn.nubia.gamelauncher.gamecontrolpanel.PerformanceCircleView", cl);
        if (pcv != null) {
            final Method cur = HookUtil.find(pcv, "getCurrentGPUNodeValue");
            if (cur != null) {
                HookUtil.hook(cur, new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        if (isNegativeNum(p.getResult())) {
                            float hz = readGpuHz(false);
                            if (hz > 0f) p.setResult(adaptNum(hz, cur.getReturnType()));
                        }
                    }
                });
            }
            final Method max = HookUtil.find(pcv, "getMaxGPUNodeValue");
            if (max != null) {
                HookUtil.hook(max, new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        if (isNegativeNum(p.getResult())) {
                            float hz = readGpuHz(true);
                            if (hz > 0f) p.setResult(adaptNum(hz, max.getReturnType()));
                        }
                    }
                });
            }
        }
    }

    static boolean isNegativeNum(Object res) {
        return res instanceof Number && ((Number) res).floatValue() < 0f;
    }

    static Object adaptNum(float val, Class<?> retType) {
        if (retType == int.class || retType == Integer.class) return Math.round(val);
        if (retType == long.class || retType == Long.class) return (long) Math.round(val);
        return val;
    }

    static float readGpuHz(boolean max) {
        if (!max) {
            float mhz = readSysFloat("/sys/class/kgsl/kgsl-3d0/clock_mhz");
            if (mhz > 0f) return mhz * 1_000_000f;
        }
        return readSysFloat(max
                ? "/sys/class/kgsl/kgsl-3d0/devfreq/max_freq"
                : "/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq");
    }

    private static float readSysFloat(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line = br.readLine();
            if (line == null) return -1f;
            return Float.parseFloat(line.trim());
        } catch (Throwable ignored) {
            return -1f;
        }
    }
}
