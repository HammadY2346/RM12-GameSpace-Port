package com.hammad.rm12gamespacebridge;

import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;

/** cn.nubia.gamehighlights — RM12 TopService$q abnormal-handling type-10 guard. */
final class GameHighlightsBridge {
    private GameHighlightsBridge() {}

    static Class<?> resolveCallbackClass(ClassLoader cl) {
        Class<?> topQ = XposedHelpers.findClassIfExists("cn.nubia.gamehighlights.Service.TopService$q", cl);
        for (String name : new String[]{
                "cn.nubia.gamehighlights.Activity.MainActivity$h$a",
                "cn.nubia.gamehighlights.Activity.MainActivity$g$a"}) {
            Class<?> cand = XposedHelpers.findClassIfExists(name, cl);
            if (cand != null && (topQ == null || topQ.isAssignableFrom(cand))) return cand;
        }
        if (topQ != null) {
            for (char ch = 'a'; ch <= 'z'; ch++) {
                Class<?> cand = XposedHelpers.findClassIfExists(
                        "cn.nubia.gamehighlights.Activity.MainActivity$" + ch + "$a", cl);
                if (cand != null && topQ.isAssignableFrom(cand)) return cand;
            }
        }
        return HookUtil.cls(cl, "cn.nubia.gamehighlights.Activity.MainActivity$h$a");
    }

    static void install(ClassLoader cl) {
        Class<?> cb = resolveCallbackClass(cl);
        if (cb == null) return;
        int n = 0;
        for (Method m : cb.getDeclaredMethods()) {
            Class<?>[] pt = m.getParameterTypes();
            if (pt.length == 1 && pt[0] == int.class && m.getReturnType() == void.class) {
                if (HookUtil.hook(m, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam p) {
                        if (Integer.valueOf(10).equals(p.args[0])) {
                            p.setResult(null);
                            HookUtil.logI("GameHighlights: ignored abnormal-handling type 10");
                        }
                    }
                })) {
                    n++;
                }
            }
        }
        HookUtil.logI("GameHighlightsBridge ready (" + n + " callback hook(s))");
    }
}
