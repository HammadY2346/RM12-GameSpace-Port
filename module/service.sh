#!/system/bin/sh
MODDIR="${0%/*}"
COUNT_FILE="$MODDIR/.boot_count"
WAITED=0
while [ "$WAITED" -lt 90 ]; do
  [ "$(getprop sys.boot_completed 2>/dev/null)" = "1" ] && break
  sleep 1
  WAITED=$((WAITED + 1))
done
if [ "$(getprop sys.boot_completed 2>/dev/null)" = "1" ]; then
  rm -f "$COUNT_FILE"
  sync
fi
