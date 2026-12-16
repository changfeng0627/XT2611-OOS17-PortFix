# AVR OOS 增强 (`com.avr.oostweaks`)

面向 Motorola XT2611-1 移植 OxygenOS 17 的开源轻量级 **Modern Xposed API 102** 系统界面扩展模块（仅 ~45 KB，不触碰 `system_server` 与开机链路，支持 `autoHotReload`，可随时作为普通应用独立卸载）。

## 功能特性
- **解锁全景息屏**：补齐 `SmoothTransitionController.getDisplayPanelFeature(217, ...)` 在摩托底层缺失欧加私有 HAL 时的能力位（`0x0E`），恢复系统「息屏 → 全景息屏」入口；关闭开关并重启系统界面时自动绕过 OOS 保留判断，将 `oplus_keyguard_panoramic_aod_support` 与 `all_day_support` 干净复位回 `0`（因 XT2611-1 屏无真 1Hz LTPO，建议配合智能显示使用）。
- **连接电脑自动弹出「USB 用于」**：精准绕过氧OS 海外版 `UsbService.showUsbDialog` 的 `isExpRegion()` 区域屏蔽，保留原有防重复弹窗与安全校验。
- **锁屏充电显示实际协议与功率**：对标 XT2611-1 最高 90W 有线 TurboPower / PD（纯有线），实时读取系统协商电压电流，在锁屏充电动画中显示真实充电协议（`TurboPower PPS` / `TurboPower` / `PPS` / `USB PD` / `DCP` / `USB`）与瓦数，支持「标准 / 偏大 / 大号」三档字号。
- **Material You 莫奈动态取色设置界面**：自动跟随壁纸取色与深浅色模式；基于 `libxposed:service:102.0.0` 通过 `RemotePreferences` 实时同步配置，无需重启；右上角提供快捷菜单（重启系统界面 / 重启手机）。

## 使用方式
1. 在刷入 `AVR_PortFix` 时按 **音量+** 选择自动安装，或直接从 Releases 单独安装 `AvrOosTweaks-v2.2.0.apk`。
2. 打开 **LSPosed 管理器（API 102+）→ 模块**，启用「AVR OOS 增强」（默认作用域已声明 `com.android.systemui`），重启一次系统界面即可。
3. 在 LSPosed 模块列表中点击本模块即可进入设置界面；不想要时在系统应用管理中直接卸载即可。

### 102 迷你小窗

v2.1.0 增加迷你小窗闪放大修复，默认开启，只在 17.0.0.102 安装相应 hook。只有静止、无旋转/显示屏变化、无自身动画、缩放等于迷你比例的 CHANGE 任务才会处理。主动展开、收起及尺寸变化不属于该条件。配置未连接框架时此开关不可操作，避免写入无效的本地配置。

已通过同机“开—关—开”录像对照及再次开启后的生效日志。横竖屏、小窗拖动的自动化测试未完整通过，不据此承诺全部场景兼容。

### 从当前源码构建

build.py 只构建现有源码，不生成覆盖源码、不安装 APK、不重启系统界面。需要 JDK 21、Python 3、aapt2、framework-res.apk、R8、apksig，以及 libxposed API/service/interface 102.0.0 的 classes.jar。stubs 仅供编译，不进入 APK。沿用原 AVR 签名才能覆盖安装，密钥不随源码交付。

```powershell
python lsp_module/build.py --tools-dir E:/AGY_Cache/tools --jdk E:/Java/jdk-21 --keystore E:/AGY_Cache/tools/avr_debug.jks --work-dir E:/CodexData/RuntimeCache/avr_oos_tweaks --out AvrOosTweaks-v2.1.0.apk
python scripts/build_zip.py
```

自动化打开设置页应包含 android.intent.action.MAIN 和 de.robv.android.xposed.category.MODULE_SETTINGS，并在修改配置前确认“模块已激活”。
