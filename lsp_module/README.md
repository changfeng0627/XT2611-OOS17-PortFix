# AVR OOS 增强 (`com.avr.oostweaks`)

面向 Motorola XT2611-1 移植 OxygenOS 17 的开源轻量级 **Modern Xposed API 102** 系统界面扩展模块（仅 ~45 KB，不触碰 `system_server` 与开机链路，支持 `autoHotReload`，可随时作为普通应用独立卸载）。

## 功能特性
- **连接电脑自动弹出「USB 用于」**：精准绕过氧OS 海外版 `UsbService.showUsbDialog` 的 `isExpRegion()` 区域屏蔽，保留原有防重复弹窗与安全校验。
- **锁屏充电显示实际协议与功率**：对标 XT2611-1 最高 90W 有线 TurboPower / PD（纯有线），实时读取系统协商电压电流，在锁屏充电动画中显示真实充电协议（`TurboPower PPS` / `TurboPower` / `PPS` / `USB PD` / `DCP` / `USB`）与瓦数，支持「标准 / 偏大 / 大号」三档字号。
- **Material You 莫奈动态取色设置界面**：自动跟随壁纸取色与深浅色模式；基于 `libxposed:service:102.0.0` 通过 `RemotePreferences` 实时同步配置，无需重启；右上角提供快捷菜单（重启系统界面 / 重启手机）。

## 使用方式
1. 在刷入 `AVR_PortFix` 时按 **音量+** 选择自动安装，或直接从 Releases 单独安装 `AvrOosTweaks-v2.0.0.apk`。
2. 打开 **LSPosed 管理器（API 102+）→ 模块**，启用「AVR OOS 增强」（默认作用域已声明 `com.android.systemui`），重启一次系统界面即可。
3. 在 LSPosed 模块列表中点击本模块即可进入设置界面；不想要时在系统应用管理中直接卸载即可。
