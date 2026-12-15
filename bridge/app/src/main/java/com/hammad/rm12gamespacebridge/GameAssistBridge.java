package com.hammad.rm12gamespacebridge;

import android.content.Context;
import android.os.BaseBundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.RelativeLayout;

import java.io.BufferedReader;
import java.io.FileReader;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;

/** cn.nubia.gameassist — RM12 plugin compatibility, FPS/GPU fallbacks, Balance pill alignment. */
final class GameAssistBridge {
    private GameAssistBridge() {}

    private static final String PLUGIN_CONFIG = "cn.nubia.gameassist.plugin.config.PluginConfig";

    private static final Set<String> SAFE_RM12_ASSIST_FLAGS = new HashSet<>(Arrays.asList(
            "ZTE_FEATURE_GAME_DISPLAY_FILTER_EFFECT",
            "ZTE_FEATURE_KEYMAP_SENSITIVITY_WHEEL_DISC",
            "ZTE_FEATURE_GAMEASSIST_AUDIO_EQUALIZER",
            "ZTE_FEATURE_GAME_DTS_EQ_FLOAT",
            "ZTE_FEATURE_GAME_SOUND_PROBE",
            "ZTE_FEATURE_GAMEASSIST_PLUGIN_BIABLO",
            "ZTE_FEATURE_ZPERF_CUBE_GPSETTING_ENABLED",
            "ZTE_FEATURE_SUPPORT_CHARGE_SEPARATION",
            "ZTE_FEATURE_GAME_RANDOM_RECORD",
            "ZTE_FEATURE_GAMEASSIST_PLUGIN_DATA_PANEL",
            "ZTE_FEATURE_GAMEASSIST_PLUGIN_CARD_ASSIST",
            "ZTE_FEATURE_GAME_PLUGIN_COUNTER",
            "ZTE_FEATURE_GAMEASSIST_PLUGIN_MODE_CARD",
            "ZTE_FEATURE_GAMEASSIST_PLUGIN_FIXEDLOOK",
            "ZTE_FEATURE_GAMEASSIST_PLUGIN_SORT",
            "ZTE_FEATURE_GAMEASSIST_PLUGIN_4D_VIBRATE",
            "ZTE_FEATURE_GAMEASSIST_PLUGIN_CHAT_ASSIST",
            "ZTE_FEATURE_GAMEASSIST_PLUGIN_AI_TRIGGER",
            "ZTE_FEATURE_GAME_ONE_KEY_LINK",
            "ZTE_FEATURE_GAME_REPORT"
    ));

    private static final Pattern JSON_KEY = Pattern.compile("\"([A-Za-z0-9_]+)\"\\s*:");
    private static final Pattern ID_RE = Pattern.compile("[a-z][a-z0-9_]{2,39}");
    private static final Set<String> NOT_IDS = new HashSet<>(Arrays.asList(
            "true", "false", "null", "none", "default", "enabled", "disabled", "enable", "disable",
            "plugin", "plugins", "success", "failure", "error", "unknown", "visible", "hidden",
            "on", "off", "all", "version", "code", "msg", "message", "status", "data", "list",
            "items", "item", "name", "type", "key", "value", "values", "pkg", "pkgs", "package",
            "packages", "packagename", "package_name", "app", "apps", "game", "games", "config",
            "configs", "whitelist", "white_list", "blacklist", "black_list", "support", "supported",
            "unsupported", "available", "unavailable", "show", "hide", "open", "close", "state",
            "mode", "level", "index", "count", "size", "time", "date", "android", "system",
            "nubia", "zte"));
    private static final String[] NON_ID_PREFIXES = {
            "ro_", "sys_", "persist_", "debug_", "com_", "cn_", "android_", "http",
            "is_", "has_", "can_", "should_", "pref_", "sp_", "key_", "cfg_"};

    private static final Set<String> TILE_SUPPORT_METHODS = new HashSet<>(Arrays.asList(
            "isAvailable", "isSupport", "isSupported", "isSupportGame", "isGameSupport",
            "isSupportApp", "isAppSupport", "isSupportPkg", "isPkgSupport", "isSupportPackage",
            "isSupportCurrentGame", "isCurrentGameSupport", "isSupportedGame", "isGameSupported",
            "isPluginSupport", "isSupportPlugin", "isPluginAvailable", "isInWhiteList", "isWhiteList",
            "isCanShow", "isNeedShow", "isShowInPanel"));

    private static final Set<String> TILE_BLOCK_METHODS = new HashSet<>(Arrays.asList(
            "isBlackList", "isInBlackList", "isBlackPackage", "isBlackGame",
            "isUnsupport", "isUnsupported", "isNotSupport", "isUnsupportGame", "isUnsupportedGame", "isNotSupportGame"));

    private static final Set<String> CTRL_SUPPORT_METHODS = new HashSet<>(Arrays.asList(
            "isSupportGame", "isGameSupport", "isSupportPkg", "isPkgSupport", "isSupportPackage",
            "isSupportApp", "isAppSupport", "isSupportCurrentGame", "isCurrentGameSupport",
            "isSupportedGame", "isGameSupported", "isPluginSupport", "isSupportPlugin",
            "isInWhiteList", "isWhiteList", "isInWhitePackage", "checkGameSupport",
            "isPackageCanUseMacro", "canUseMacro", "isMacroEnable", "isMacroSupport", "isSupportMacro"));

    private static final Set<String> CTRL_BLOCK_METHODS = new HashSet<>(Arrays.asList(
            "isBlackList", "isInBlackList", "isBlackPackage", "isBlackPackageName", "isBlackGame",
            "isUnsupportGame", "isUnsupportedGame", "isNotSupportGame"));

    static void install(ClassLoader cl) {
        zteFeatureFlags(cl);
        unfreezePlugins(cl);
        perfMonitors(cl);
        fixBalanceButtonAlignment(cl);
        HookUtil.logI("GameAssistBridge ready");
    }

    private static void zteFeatureFlags(ClassLoader cl) {
        Class<?> zw = XposedHelpers.findClassIfExists("com.zte.shared.wrapper.ZteFeatureWrapper", cl);
        if (zw == null) return;
        HookUtil.hook(HookUtil.find(zw, "getBoolean", String.class, boolean.class), new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (p.args != null && p.args.length > 0 && p.args[0] instanceof String
                        && SAFE_RM12_ASSIST_FLAGS.contains(p.args[0])) {
                    p.setResult(Boolean.TRUE);
                }
            }
        });
    }

    private static void unfreezePlugins(ClassLoader cl) {
        Class<?> pc = HookUtil.cls(cl, PLUGIN_CONFIG);
        if (pc != null) hookPluginConfig(pc, "GameAssist", true);
        hookTileAvailability(cl);
        hookPluginControllers(cl);

        XC_MethodHook bundleHook = new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                Object k = p.args[0];
                if ("isBlack".equals(k) || "isBlackPackage".equals(k) || "isBlackPackageName".equals(k)) {
                    p.setResult(false);
                } else if ("isPackageEnable".equals(k) || "isSupport".equals(k) || "is_support".equals(k)
                        || "isSupportGame".equals(k) || "isGameSupport".equals(k)
                        || "is_support_game".equals(k) || "is_game_support".equals(k)
                        || "isAvailable".equals(k) || "is_available".equals(k)) {
                    p.setResult(true);
                }
            }
        };
        HookUtil.hook(HookUtil.find(BaseBundle.class, "getBoolean", String.class), bundleHook);
        HookUtil.hook(HookUtil.find(BaseBundle.class, "getBoolean", String.class, boolean.class), bundleHook);
    }

    static List<String> withAllPlugins(List<?> current, Class<?> config, Object instance) {
        List<String> out = new ArrayList<>(current == null ? 16 : current.size() + 16);
        if (current != null) {
            for (Object item : current) {
                if (item == null) continue;
                String value = String.valueOf(item);
                if (!out.contains(value)) out.add(value);
            }
        }
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        ids.add("sound_effect");
        if (config != null) {
            for (Class<?> c = config; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field field : c.getDeclaredFields()) {
                    if (field.isSynthetic()) continue;
                    boolean isStatic = Modifier.isStatic(field.getModifiers());
                    if (!isStatic && instance == null) continue;
                    String name = field.getName().toLowerCase(Locale.ROOT);
                    if (name.contains("black") || name.contains("forbid") || name.contains("block")) continue;
                    boolean namedCatalogue = name.contains("plugin") || name.contains("catalog")
                            || name.contains("feature") || name.endsWith("_ids") || name.endsWith("ids");
                    try {
                        field.setAccessible(true);
                        Object val = field.get(isStatic ? null : instance);
                        collect(val, ids, namedCatalogue, 0);
                    } catch (Throwable ignored) { }
                }
            }
        }
        int before = out.size();
        for (String id : ids) if (!out.contains(id)) out.add(id);
        return out.size() == before ? null : out;
    }

    private static void collect(Object value, LinkedHashSet<String> ids, boolean allowScalar, int depth) {
        if (value == null || depth > 4) return;
        if (value instanceof String) {
            String s = ((String) value).trim();
            if (s.isEmpty() || s.contains(".")) return;
            Matcher m = JSON_KEY.matcher(s);
            boolean found = false;
            while (m.find()) {
                found = true;
                addId(m.group(1), ids);
            }
            if (allowScalar && !found) addId(s, ids);
            return;
        }
        if (value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            if (map.isEmpty() || map.size() > 512) return;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                collect(e.getKey(), ids, true, depth + 1);
                Object v = e.getValue();
                if (v instanceof String && ((String) v).contains(":")) collect(v, ids, false, depth + 1);
                else if (v instanceof Map || v instanceof Collection || (v != null && v.getClass().isArray())) {
                    collect(v, ids, true, depth + 1);
                }
            }
            return;
        }
        if (value instanceof Collection) {
            Collection<?> col = (Collection<?>) value;
            if (col.isEmpty() || col.size() > 512) return;
            int dots = 0, strings = 0;
            for (Object it : col) {
                if (it instanceof String) {
                    strings++;
                    if (((String) it).contains(".")) dots++;
                }
            }
            if (strings > 0 && dots * 2 >= strings) return;
            for (Object it : col) collect(it, ids, true, depth + 1);
            return;
        }
        if (value.getClass().isArray() && !value.getClass().getComponentType().isPrimitive()) {
            int len = Array.getLength(value);
            if (len == 0 || len > 512) return;
            int dots = 0, strings = 0;
            for (int i = 0; i < len; i++) {
                Object it = Array.get(value, i);
                if (it instanceof String) {
                    strings++;
                    if (((String) it).contains(".")) dots++;
                }
            }
            if (strings > 0 && dots * 2 >= strings) return;
            for (int i = 0; i < len; i++) collect(Array.get(value, i), ids, true, depth + 1);
        }
    }

    private static void addId(String value, LinkedHashSet<String> ids) {
        if (value == null) return;
        String id = value.trim().toLowerCase(Locale.ROOT);
        if (!ID_RE.matcher(id).matches() || NOT_IDS.contains(id)) return;
        for (String p : NON_ID_PREFIXES) if (id.startsWith(p)) return;
        ids.add(id);
    }

    static void hookPluginConfig(final Class<?> pc, final String tag, boolean useSigFallbacks) {
        if (pc == null) return;
        Set<Method> hooked = new HashSet<>();

        // Per-game eligibility (never touch QSTile.isAppEnable / f0 toggle state)
        if (useSigFallbacks) {
            Method two = HookUtil.resolveAny(pc, boolean.class, new Class<?>[]{Context.class, String.class}, "isPluginEnable", "k");
            if (two != null && hooked.add(two)) {
                HookUtil.hook(two, returnConst(Boolean.TRUE));
            }
            Method four = HookUtil.find(pc, "isPluginEnable", Context.class, String.class, String.class, boolean.class);
            if (four != null && hooked.add(four)) {
                HookUtil.hook(four, returnConst(Boolean.TRUE));
            } else {
                Method three = HookUtil.resolveAny(pc, boolean.class, new Class<?>[]{Context.class, String.class, String.class}, "isPluginEnable", "l");
                if (three != null && hooked.add(three)) {
                    HookUtil.hook(three, returnConst(Boolean.TRUE));
                }
            }
        } else {
            for (Method m : HookUtil.findAll(pc, "isPluginEnable")) {
                if (m.getReturnType() == boolean.class && hooked.add(m)) {
                    HookUtil.hook(m, returnConst(Boolean.TRUE));
                }
            }
        }

        Method cat = useSigFallbacks
                ? HookUtil.resolveAny(pc, List.class, new Class<?>[]{Context.class}, "getPluginList", "getPlugins", "g", "f")
                : HookUtil.resolveAny(pc, List.class, new Class<?>[]{Context.class}, "getPluginList", "getPlugins");
        if (cat == null) cat = HookUtil.resolveAny(pc, List.class, new Class<?>[0], "getPluginList", "getPlugins");
        if (cat == null) cat = HookUtil.resolveAny(pc, List.class, new Class<?>[]{Context.class, String.class}, "getPluginList", "getPlugins");
        if (cat != null && hooked.add(cat)) {
            HookUtil.hook(cat, new XC_MethodHook() {
                private boolean logged;
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    Object res = p.getResult();
                    if (!(res instanceof List)) return;
                    List<?> current = (List<?>) res;
                    List<String> expanded = withAllPlugins(current, pc, p.thisObject);
                    if (expanded == null) return;
                    p.setResult(expanded);
                    if (!logged) {
                        logged = true;
                        HookUtil.logI(tag + ": plugin catalogue expanded " + current.size() + " -> " + expanded.size());
                    }
                }
            });
        }

        for (Method m : pc.getDeclaredMethods()) {
            if (m.isSynthetic() || m.isBridge() || hooked.contains(m)) continue;
            String low = m.getName().toLowerCase(Locale.ROOT);
            Class<?> ret = m.getReturnType();
            if (low.contains("blacklist") || low.contains("blackpackage") || low.contains("disablelist")
                    || low.contains("unsupportlist")) {
                if (ret == String[].class && hooked.add(m)) HookUtil.hook(m, returnConst(new String[0]));
                else if (ret == String.class && hooked.add(m)) HookUtil.hook(m, returnConst(""));
                else if (List.class.isAssignableFrom(ret) && hooked.add(m)) {
                    HookUtil.hook(m, new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam p) { p.setResult(new ArrayList<String>()); }
                    });
                } else if (Set.class.isAssignableFrom(ret) && hooked.add(m)) {
                    HookUtil.hook(m, new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam p) { p.setResult(new HashSet<String>()); }
                    });
                }
                continue;
            }
            if (ret != boolean.class) continue;
            if (low.startsWith("isblack") || low.startsWith("isinblack")
                    || low.startsWith("isunsupport") || low.startsWith("isnotsupport") || low.startsWith("isforbid")) {
                if (hooked.add(m)) HookUtil.hook(m, returnConst(Boolean.FALSE));
            } else if (low.startsWith("issupport") || low.startsWith("ispluginsupport")
                    || low.startsWith("isgamesupport") || low.startsWith("isavailable")
                    || low.startsWith("ispluginavailable") || low.startsWith("isinwhite")
                    || low.startsWith("iswhite") || low.startsWith("canshow")
                    || low.startsWith("isallow") || low.startsWith("isshow")) {
                if (hooked.add(m)) HookUtil.hook(m, returnConst(Boolean.TRUE));
            }
        }
    }

    private static XC_MethodHook returnConst(final Object val) {
        return new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) { p.setResult(val); }
        };
    }

    private static void hookTileAvailability(ClassLoader cl) {
        Class<?> base = HookUtil.cls(cl, "cn.nubia.gameassist.common.QSTile");
        if (base == null) return;
        List<Class<?>> tiles = new ArrayList<>();
        tiles.add(base);
        for (String name : dexClasses(cl)) {
            if (!(name.startsWith("cn.nubia.gameassist.plugin.tiles.")
                    || name.startsWith("cn.nubia.gameassist.dessert.tiles."))) continue;
            Class<?> c = XposedHelpers.findClassIfExists(name, cl);
            if (c != null && c != base && base.isAssignableFrom(c)) tiles.add(c);
        }
        XC_MethodHook allowHook = new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (Boolean.FALSE.equals(p.getResult())) p.setResult(true);
            }
        };
        XC_MethodHook unblockHook = new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (Boolean.TRUE.equals(p.getResult())) p.setResult(false);
            }
        };
        for (Class<?> c : tiles) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.isSynthetic() || m.isBridge() || m.getReturnType() != boolean.class) continue;
                String name = m.getName();
                if (name.length() < 4) continue; // never hook obfuscated toggle methods like f0
                if (TILE_SUPPORT_METHODS.contains(name)) HookUtil.hook(m, allowHook);
                else if (TILE_BLOCK_METHODS.contains(name)) HookUtil.hook(m, unblockHook);
            }
        }
    }

    private static void hookPluginControllers(ClassLoader cl) {
        XC_MethodHook allowHook = new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (Boolean.FALSE.equals(p.getResult())) p.setResult(true);
            }
        };
        XC_MethodHook unblockHook = new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (Boolean.TRUE.equals(p.getResult())) p.setResult(false);
            }
        };
        for (String name : dexClasses(cl)) {
            if (!(name.startsWith("cn.nubia.plugin.")
                    || name.startsWith("cn.nubia.gameassist.plugin.")
                    || name.startsWith("cn.nubia.gamehelper."))) continue;
            if (name.startsWith("cn.nubia.gameassist.plugin.tiles.") || PLUGIN_CONFIG.equals(name)) continue;
            if (name.contains("$")) continue;
            Class<?> c = XposedHelpers.findClassIfExists(name, cl);
            if (c == null || c.isInterface() || c.isAnnotation()) continue;
            for (Method m : c.getDeclaredMethods()) {
                if (m.isSynthetic() || m.isBridge() || m.getReturnType() != boolean.class) continue;
                String mn = m.getName();
                if (mn.length() < 8) continue;
                if (CTRL_SUPPORT_METHODS.contains(mn)) HookUtil.hook(m, allowHook);
                else if (CTRL_BLOCK_METHODS.contains(mn)) HookUtil.hook(m, unblockHook);
            }
        }
    }

    @SuppressWarnings("deprecation")
    private static List<String> dexClasses(ClassLoader cl) {
        List<String> out = new ArrayList<>();
        try {
            Object pathList = XposedHelpers.getObjectField(cl, "pathList");
            Object[] elements = (Object[]) XposedHelpers.getObjectField(pathList, "dexElements");
            for (Object el : elements) {
                Object df = XposedHelpers.getObjectField(el, "dexFile");
                if (!(df instanceof dalvik.system.DexFile)) continue;
                java.util.Enumeration<String> en = ((dalvik.system.DexFile) df).entries();
                while (en.hasMoreElements()) out.add(en.nextElement());
            }
        } catch (Throwable t) {
            HookUtil.logW("dexClasses failed: " + t);
        }
        return out;
    }

    private static volatile long fpsSessionSeq;
    private static volatile boolean nativeFpsDelivered;
    private static final ThreadLocal<Boolean> INJECTING_FPS = new ThreadLocal<>();
    private static final Pattern FPS_NUM_RE = Pattern.compile("(\\d+(?:\\.\\d+)?)");

    private static void perfMonitors(ClassLoader cl) {
        Class<?> pmfw = XposedHelpers.findClassIfExists(
                "cn.nubia.gameassist.dessert.policy.performancemonitor.PerformanceMonitorFloatingWindow", cl);
        if (pmfw != null) {
            final Method showM = HookUtil.find(pmfw, "E", String.class);
            final Method hideM = HookUtil.find(pmfw, "removeFloatView");
            final Method setFpsM = HookUtil.find(pmfw, "X", String.class);
            if (showM != null && hideM != null && setFpsM != null) {
                final Handler uiHandler = Looper.getMainLooper() != null ? new Handler(Looper.getMainLooper()) : null;
                HookUtil.hook(setFpsM, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        if (Boolean.TRUE.equals(INJECTING_FPS.get())) return;
                        if (p.args != null && p.args.length > 0 && p.args[0] instanceof String) {
                            if (parsePositiveFloat((String) p.args[0]) > 0f) nativeFpsDelivered = true;
                        }
                    }
                });
                HookUtil.hook(hideM, new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        fpsSessionSeq++;
                        nativeFpsDelivered = false;
                    }
                });
                HookUtil.hook(showM, new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        final Object self = p.thisObject;
                        final long seq = ++fpsSessionSeq;
                        nativeFpsDelivered = false;
                        if (uiHandler == null) return;
                        Thread t = new Thread(() -> {
                            try {
                                Thread.sleep(2500L);
                                while (fpsSessionSeq == seq && !nativeFpsDelivered) {
                                    final String fps = readMeasuredFps();
                                    if (fps != null) {
                                        uiHandler.post(() -> {
                                            if (fpsSessionSeq != seq || nativeFpsDelivered) return;
                                            INJECTING_FPS.set(Boolean.TRUE);
                                            try { setFpsM.invoke(self, fps); }
                                            catch (Throwable ignored) { }
                                            finally { INJECTING_FPS.remove(); }
                                        });
                                    }
                                    Thread.sleep(1000L);
                                }
                            } catch (InterruptedException ignored) {
                            } catch (Throwable err) {
                                HookUtil.logE("GameAssist fps fallback", err);
                            }
                        }, "RM12GS-FpsFallback");
                        t.setDaemon(true);
                        t.start();
                    }
                });
            }
        }

        Class<?> gpuMon = XposedHelpers.findClassIfExists("cn.nubia.gameassist.performance.monitor.GpuMonitor", cl);
        if (gpuMon != null) {
            final Method cur = HookUtil.find(gpuMon, "readCurrentValueNode");
            if (cur != null) {
                HookUtil.hook(cur, new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        if (GameLauncherBridge.isNegativeNum(p.getResult())) {
                            float hz = GameLauncherBridge.readGpuHz(false);
                            if (hz > 0f) p.setResult(GameLauncherBridge.adaptNum(hz, cur.getReturnType()));
                        }
                    }
                });
            }
            final Method max = HookUtil.find(gpuMon, "readMaxValueNode");
            if (max != null) {
                HookUtil.hook(max, new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        if (GameLauncherBridge.isNegativeNum(p.getResult())) {
                            float hz = GameLauncherBridge.readGpuHz(true);
                            if (hz > 0f) p.setResult(GameLauncherBridge.adaptNum(hz, max.getReturnType()));
                        }
                    }
                });
            }
        }
    }

    static String readMeasuredFps() {
        try (BufferedReader br = new BufferedReader(new FileReader("/sys/class/drm/sde-crtc-0/measured_fps"))) {
            String line = br.readLine();
            float v = parsePositiveFloat(line);
            if (v > 0f) return String.valueOf(Math.round(v));
        } catch (Throwable ignored) { }
        return null;
    }

    private static float parsePositiveFloat(String s) {
        if (s == null) return -1f;
        Matcher m = FPS_NUM_RE.matcher(s);
        if (!m.find()) return -1f;
        try { return Float.parseFloat(m.group(1)); }
        catch (Throwable ignored) { return -1f; }
    }

    static boolean fixBalanceLayoutParams(RelativeLayout.LayoutParams lp, int mirrorPx) {
        if (lp == null || lp.leftMargin != 0) return false;
        lp.leftMargin = mirrorPx;
        lp.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
        if (lp.getRule(RelativeLayout.BELOW) != 0) {
            lp.removeRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
            lp.bottomMargin = 0;
        }
        return true;
    }

    private static void fixBalanceButtonAlignment(ClassLoader cl) {
        Class<?> pvc = HookUtil.cls(cl, "cn.nubia.gameassist.performance.PerformanceViewController");
        if (pvc == null) return;
        HookUtil.hookAll(pvc, "initView", new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                try {
                    View perf = null;
                    if (p.args != null && p.args.length > 0 && p.args[0] instanceof View) {
                        perf = (View) p.args[0];
                    } else {
                        try {
                            Object g = XposedHelpers.getObjectField(p.thisObject, "g");
                            if (g instanceof View) perf = (View) g;
                        } catch (Throwable ignored) { }
                    }
                    if (perf == null) return;
                    String pkg = perf.getContext().getPackageName();
                    int perfId = perf.getResources().getIdentifier("game_assist_performance_effect", "id", pkg);
                    if (perfId != 0 && perf.getId() != perfId) {
                        View found = perf.findViewById(perfId);
                        if (found != null) perf = found;
                    }
                    if (perf.getClass().getName().endsWith("RotationFrameLayout")) return;
                    if (!(perf.getLayoutParams() instanceof RelativeLayout.LayoutParams)) return;
                    RelativeLayout.LayoutParams lp = (RelativeLayout.LayoutParams) perf.getLayoutParams();
                    int mirror = 0;
                    int medId = perf.getResources().getIdentifier("game_assist_meditation_mode", "id", pkg);
                    View root = perf.getRootView();
                    if (medId != 0 && root != null) {
                        View med = root.findViewById(medId);
                        if (med != null && med.getLayoutParams() instanceof RelativeLayout.LayoutParams) {
                            int rm = ((RelativeLayout.LayoutParams) med.getLayoutParams()).rightMargin;
                            if (rm > 0) mirror = rm;
                        }
                    }
                    if (mirror <= 0) mirror = Math.round(67f * perf.getResources().getDisplayMetrics().density);
                    if (fixBalanceLayoutParams(lp, mirror)) {
                        perf.setLayoutParams(lp);
                        perf.requestLayout();
                    }
                } catch (Throwable t) {
                    HookUtil.logW("fixBalanceButtonAlignment: " + t);
                }
            }
        });
    }
}
