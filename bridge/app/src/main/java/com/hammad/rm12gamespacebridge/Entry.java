package com.hammad.rm12gamespacebridge;

import java.util.HashSet;
import java.util.Set;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** LSPosed entry point for RM12 GameSpace Bridge. */
public final class Entry implements IXposedHookLoadPackage {

    private static final String SELF_PKG = "com.hammad.rm12gamespacebridge";
    private static final Set<String> LOADED = new HashSet<>();

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        final String pkg = lp.packageName;
        if (pkg == null) return;
        boolean main = pkg.equals(lp.processName);
        boolean allProcs = pkg.startsWith("cn.nubia.game");
        if (!main && !allProcs) return;

        final String key = pkg + "|" + lp.processName;
        synchronized (LOADED) {
            if (!LOADED.add(key)) return;
        }

        try {
            if (SELF_PKG.equals(pkg)) {
                XposedHelpers.findAndHookMethod(
                        SELF_PKG + ".ModuleStatus", lp.classLoader, "isActive",
                        XC_MethodReplacement.returnConstant(true));
                return;
            }
            if ("android".equals(pkg)) {
                FrameworkBridge.install(lp.classLoader);
            } else if ("cn.nubia.gamelauncher".equals(pkg)) {
                GameLauncherBridge.install(lp.classLoader);
            } else if ("cn.nubia.gameassist".equals(pkg)) {
                GameAssistBridge.install(lp.classLoader);
            } else if ("cn.nubia.gamehighlights".equals(pkg)) {
                GameHighlightsBridge.install(lp.classLoader);
            }
        } catch (Throwable t) {
            HookUtil.logE("handleLoadPackage crash in " + key, t);
        }
    }
}
