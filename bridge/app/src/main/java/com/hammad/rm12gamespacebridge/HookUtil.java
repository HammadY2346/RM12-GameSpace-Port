package com.hammad.rm12gamespacebridge;

import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/** Lightweight reflection & Xposed hook helpers for RM12 GameSpace Bridge. */
final class HookUtil {
    private HookUtil() {}

    private static final String TAG = "RM12GSBridge";

    static void logI(String msg) {
        XposedBridge.log("[" + TAG + "] I " + msg);
    }

    static void logW(String msg) {
        XposedBridge.log("[" + TAG + "] W " + msg);
    }

    static void logE(String msg, Throwable t) {
        XposedBridge.log("[" + TAG + "] E " + msg + ": " + t);
    }

    static Class<?> cls(ClassLoader cl, String name) {
        return XposedHelpers.findClassIfExists(name, cl);
    }

    static Method find(Class<?> c, String name, Class<?>... params) {
        if (c == null || name == null) return null;
        Method m = XposedHelpers.findMethodExactIfExists(c, name, (Object[]) params);
        if (m != null) {
            m.setAccessible(true);
            return m;
        }
        return null;
    }

    static List<Method> findAll(Class<?> c, String name) {
        List<Method> out = new ArrayList<>();
        if (c == null || name == null) return out;
        for (Method m : c.getDeclaredMethods()) {
            if (!m.isSynthetic() && !m.isBridge() && name.equals(m.getName())) {
                m.setAccessible(true);
                out.add(m);
            }
        }
        return out;
    }

    static Method resolveAny(Class<?> c, Class<?> ret, Class<?>[] params, String... names) {
        if (c == null) return null;
        for (String name : names) {
            Method m = find(c, name, params);
            if (m != null && (ret == null || m.getReturnType() == ret)) return m;
        }
        return null;
    }

    static boolean hook(Method m, XC_MethodHook cb) {
        if (m == null || cb == null) return false;
        try {
            m.setAccessible(true);
            XposedBridge.hookMethod(m, cb);
            return true;
        } catch (Throwable t) {
            logW("hook failed " + m + ": " + t);
            return false;
        }
    }

    static int hookAll(Class<?> c, String name, XC_MethodHook cb) {
        int n = 0;
        for (Method m : findAll(c, name)) {
            if (hook(m, cb)) n++;
        }
        return n;
    }

    static boolean calledFrom(String className, String methodName) {
        for (StackTraceElement el : Thread.currentThread().getStackTrace()) {
            if (className.equals(el.getClassName()) && (methodName == null || methodName.equals(el.getMethodName()))) {
                return true;
            }
        }
        return false;
    }

    static boolean stackContains(String m1, String m2) {
        for (StackTraceElement el : Thread.currentThread().getStackTrace()) {
            String m = el.getMethodName();
            if (m1.equals(m) || (m2 != null && m2.equals(m))) return true;
        }
        return false;
    }

    static void deoptimizeAll(Class<?> c, String methodName) {
        if (c == null || methodName == null) return;
        try {
            Method deopt = XposedBridge.class.getDeclaredMethod("deoptimizeMethod", Member.class);
            deopt.setAccessible(true);
            for (Method m : c.getDeclaredMethods()) {
                if (methodName.equals(m.getName()) && !Modifier.isAbstract(m.getModifiers())) {
                    try { deopt.invoke(null, m); } catch (Throwable ignored) { }
                }
            }
        } catch (Throwable ignored) { }
    }
}
