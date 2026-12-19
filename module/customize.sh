#!/system/bin/sh
ui_print "=================================================="
ui_print " RM12 Pro+ GameSpace Standalone Suite (v12.0.21-r2)"
ui_print " Author: Hammad Yasin (HammadY2346)"
ui_print " Target: RedMagic 10S Pro (NX789J / RedMagicOS 11.0.5 EU / 11.0.12-11.0.13 CN)"
ui_print "=================================================="
ui_print "- 20 RM12 gaming APKs + PCGameHub native libs"
ui_print "- SoC-agnostic QAPE & power policy (NO SM8850 thermal)"
ui_print "- 43 gaming feature flags + privapp-permissions & hidden-API whitelists"
rm -f "$MODPATH/.boot_count"
rm -rf /data/system/package_cache/* 2>/dev/null
set_perm_recursive "$MODPATH" 0 0 0755 0644
for s in "$MODPATH/post-fs-data.sh" "$MODPATH/service.sh" "$MODPATH/uninstall.sh"; do
  [ -f "$s" ] && set_perm "$s" 0 0 0755
done
chcon u:object_r:vendor_file:s0 "$MODPATH/vendor" "$MODPATH/vendor/etc" 2>/dev/null
chcon u:object_r:vendor_configs_file:s0 "$MODPATH/vendor/etc/perf" "$MODPATH/vendor/etc/perf/qapegameconfig.txt" 2>/dev/null
ui_print "- Restored vendor_configs_file SELinux label on qapegameconfig.txt."
ui_print "- IMPORTANT: Install & enable RM12 GameSpace Bridge in LSPosed"
ui_print "  (tick System Framework, Game Space, Game Assist, RedMagic Moments)"
ui_print "  and ensure ~1.2 GB free space in modules.img / overlayfs."
ui_print "- IMPORTANT (prevents black screen): In KernelSU / SukiSU Manager,"
ui_print "  set 'Unmount modules (by default)' OFF — or per-app Custom profile"
ui_print "  Unmount modules=OFF for Game Space, Game Assist & RM12 gaming apps"
ui_print "  (and exclude them from SuSFS / hybrid_mount unmount lists)."
ui_print "- Done! 2-bootloop auto-disable guard active."
