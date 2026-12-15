#!/system/bin/sh
MODDIR="${0%/*}"
COUNT_FILE="$MODDIR/.boot_count"
COUNT=0
[ -f "$COUNT_FILE" ] && COUNT="$(cat "$COUNT_FILE" 2>/dev/null | tr -dc '0-9')"
[ -z "$COUNT" ] && COUNT=0
COUNT=$((COUNT + 1))
echo "$COUNT" > "$COUNT_FILE"
sync
if [ "$COUNT" -ge 3 ]; then
  touch "$MODDIR/disable"
  rm -f "$COUNT_FILE"
  sync
  /system/bin/reboot
fi

chcon u:object_r:vendor_file:s0 "$MODDIR/vendor" "$MODDIR/vendor/etc" 2>/dev/null
chcon u:object_r:vendor_configs_file:s0 "$MODDIR/vendor/etc/perf" "$MODDIR/vendor/etc/perf/qapegameconfig.txt" 2>/dev/null
chcon u:object_r:vendor_configs_file:s0 /vendor/etc/perf/qapegameconfig.txt 2>/dev/null

RESETPROP="/data/adb/ksu/bin/resetprop"
[ -x "$RESETPROP" ] || RESETPROP="$(command -v resetprop 2>/dev/null)"
if [ -n "$RESETPROP" ] && [ -x "$RESETPROP" ]; then
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_display_enh true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_color_enh true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_tp_sen true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_tp_follow true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_tp_microsensitive true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_tp_gyrosen true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_tp_protectopen true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_gpu true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_high_light_atmosphere true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_highlights true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_operation_enh true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_sound_adj true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_call_window true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_change_net true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_net_lim true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_wifi_latency true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_play_handle true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_play_mirror true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_play_mouse true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_game_recommend true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_space_top_game true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_planet_plugin_library true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_planet_video_preview true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_auto_record true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_random_record true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_high_lights true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_config_update true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_agent_space true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_ai_evaluation true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_auto_update true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_function_recommend true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_report true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_game_voice_assist_v2 true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_gameassist_network_acceleration true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_gameassist_audio_equalizer true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_minigame_enabled true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_pc_game_support_touch_gamekey true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_redmagic_touch_gamekey_support_shortcut true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_action_down_prestart true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_shoulder_key_launch_gamespace true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_use_gpu_driver_update true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_tp_game_partition true
  "$RESETPROP" -n ro.vendor.feature.zte_feature_zperf_cube_gpsetting_enabled true
fi
