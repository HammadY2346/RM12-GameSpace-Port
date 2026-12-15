package com.hammad.rm12gamespacebridge;

/** Hooked by Entry to return {@code true} when active in LSPosed. */
public final class ModuleStatus {
    private ModuleStatus() {}

    public static boolean isActive() {
        return false;
    }
}
