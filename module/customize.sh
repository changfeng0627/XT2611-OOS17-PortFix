SKIPUNZIP=0
ui_print "- Installing AVR Port Fix v1.3.0 (XT2611-1 / OOS 17)..."
# Remove standalone test MotoDolby module if previously installed
if [ -d /data/adb/modules/moto_dolby_xt2611 ]; then
  touch /data/adb/modules/moto_dolby_xt2611/remove
  ui_print "- Marked standalone moto_dolby_xt2611 for removal (merged into AVR Port Fix)"
fi
rm -rf /data/adb/modules_update/moto_dolby_xt2611 2>/dev/null
set_perm_recursive "$MODPATH" 0 0 0755 0644
set_perm "$MODPATH/post-fs-data.sh" 0 0 0755
set_perm "$MODPATH/service.sh" 0 0 0755
set_perm "$MODPATH/usbvol.sh" 0 0 0755
set_perm "$MODPATH/uninstall.sh" 0 0 0755

# 可选安装「AVR OOS 增强」LSPosed 模块（独立 App，可随时自行卸载）
CFG_DIR=/data/adb/avr_portfix
CFG="$CFG_DIR/config.conf"
mkdir -p "$CFG_DIR" 2>/dev/null
[ -f "$CFG" ] || cp "$MODPATH/config.default.conf" "$CFG" 2>/dev/null

if [ -f "$MODPATH/oos_tweaks/AvrOosTweaks.apk" ]; then
  ui_print ""
  ui_print "============================================"
  ui_print "是否安装「AVR OOS 增强」LSPosed 模块？"
  ui_print "  · 连接电脑自动弹出「USB 用于」选择框"
  ui_print "  · 锁屏充电显示实际协议与功率（带独立设置界面）"
  ui_print "  · 作为普通应用安装，日后可随时自行卸载"
  ui_print "--------------------------------------------"
  ui_print "  [音量+] 安装（默认，5 秒后自动确认）"
  ui_print "  [音量-] 跳过"
  ui_print "============================================"

  CHOICE=1
  if command -v timeout >/dev/null 2>&1; then
    KEY_EVT=$(timeout 5 getevent -lc 1 2>/dev/null | grep -E "KEY_VOLUME(UP|DOWN)" | head -n 1)
    case "$KEY_EVT" in
      *KEY_VOLUMEDOWN*) CHOICE=0 ;;
      *) CHOICE=1 ;;
    esac
  fi

  grep -v "^INSTALL_OOS_TWEAKS=" "$CFG" > "$CFG.tmp" 2>/dev/null && mv "$CFG.tmp" "$CFG"
  echo "INSTALL_OOS_TWEAKS=$CHOICE" >> "$CFG"
  rm -f "$CFG_DIR/.oos_tweaks.sha256" 2>/dev/null
  if [ "$CHOICE" = "1" ]; then
    ui_print "- 已选择：开机后自动安装「AVR OOS 增强」（安装后在 LSPosed 勾选系统界面即可）"
  else
    ui_print "- 已选择：跳过安装「AVR OOS 增强」"
  fi
fi

ui_print "- Done! Reboot to apply."
