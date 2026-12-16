# XT2611-1 (moto edge 70 Max / Y70 新一代) 移植 OxygenOS 17 综合修复模块

## v1.3.4：内置 `AVR OOS 增强 v2.2.0` 解锁全景息屏

内置 `AvrOosTweaks v2.2.0`（Modern Xposed API 102）新增独立开关**「解锁全景息屏」**（默认开启）：在 `SystemUI` 的 `SmoothTransitionController.getDisplayPanelFeature(217, ...)` 补齐欧加私有屏幕能力位（`0x0E`），恢复系统「设置 → 壁纸与个性化 → 息屏 → 全景息屏」入口，并在关闭开关重启系统界面时自动将 `oplus_keyguard_panoramic_aod_support` / `all_day_support` 复位回 `0`（因 XT2611-1 无真 1Hz LTPO，建议配合智能显示）。下载 [v1.3.4 Release](https://github.com/changfeng0627/XT2611-OOS17-PortFix/releases/tag/v1.3.4)。

## v1.3.3：修复自带文档打开 DOCX / PDF / 表格闪退（`/data/preapps-lib` 原生库自愈）

在 `post-fs-data.sh` 新增 `/my_stock/del-app/*` 原生库自愈逻辑：开机自动预建 `/data/preapps-lib/`、提取全部含 `arm64-v8a` 原生库的可卸载自带应用 `.so` 至 `/data/preapps-lib/<App>/lib/arm64/` 并恢复官方 `apk_data_file` SELinux 标签（配合全局戳缓存，日常重启仅耗时 ~64 ms）。彻底修复自带文档（`OplusDocumentsReader`）打开 Word/PDF/Excel 因找不到 `libefont.so`、`libjniPdfium.so` 闪退，并一并补齐便签、录音、识图、翻译等全部 `/my_stock/del-app/` 应用缺失的原生库。下载 [v1.3.3 Release](https://github.com/changfeng0627/XT2611-OOS17-PortFix/releases/tag/v1.3.3)。

## v1.3.2：102 迷你小窗闪放大修复

内置 AVR OOS 增强 v2.1.0（Modern Xposed API 102）。在 17.0.0.102 上，修复迷你小窗被无关的应用启动和最近任务动画纳入目标后瞬间放大的问题：保留原缩放、位置和裁剪，并排除静止迷你任务的无关动画目标。开关位于 LSPosed → AVR OOS 增强 →「修复切换应用时小窗闪放大」，默认开启、即时生效。

修复仅针对 102；不修改系统 APK 或 system_server。203 的相关变更条件与本次复现不完全相符，此版为针对 102 的独立修复，并非直接移植 203。下载 [v1.3.2 Release](https://github.com/changfeng0627/XT2611-OOS17-PortFix/releases/tag/v1.3.2)。应用切换和最近任务已完成同机开关对照验证；横屏、拖动及长期稳定性尚未完整验证。


适用于 Motorola XT2611-1 (`avr`) 移植 OxygenOS 17 的开源综合修复模块与 Material Design 3 动态取色 WebUI 控制台。

## 适用环境

- **机型**：Motorola XT2611-1 (`avr`，moto edge 70 Max / 联想拯救者 Y70 新一代)
- **适配移植包**：[Goubata/AVR-OxygenOS-Port](https://github.com/Goubata/AVR-OxygenOS-Port)（OxygenOS 17 `CPH2747_17.0.0.102` / Android 17 + 摩托原厂内核）
- **Root 方案**：通用支持 KernelSU / KernelSU Next / APatch / Magisk

## 下载文件位置（GitHub Releases）

成品刷机包与补丁版摩托相机 APK（约 338 MB）均托管在本仓库的 **[Releases (v1.3.4)](https://github.com/changfeng0627/XT2611-OOS17-PortFix/releases/tag/v1.3.4)** 页面中：

1. **[AVR_PortFix-v1.3.4.zip](https://github.com/changfeng0627/XT2611-OOS17-PortFix/releases/download/v1.3.4/AVR_PortFix-v1.3.4.zip)**
   综合核心修复模块，内置 21 项移植修复（含 10 项常驻底层修复 + 11 项 WebUI 可调开关）与 Material Design 3 动态取色实时巡检控制台，免刷额外修改版 `system.img`。
2. **[MotCamera5-patched-signed.apk](https://github.com/changfeng0627/XT2611-OOS17-PortFix/releases/download/v1.3.0/MotCamera5-patched-signed.apk)**
   补丁版摩托原厂相机（位于本仓库 **Releases → v1.3.0 → Assets**），配合模块自动注入原厂离线后处理引擎，恢复暗光多帧降噪与 HDR 算法。

## 安装步骤

1. **刷入模块**
   - 在 KernelSU / KernelSU Next / APatch / Magisk 中直接刷入 `AVR_PortFix-v1.3.4.zip` 并重启。
   - **WebUI 说明**：KSU / KSU Next / APatch 在模块列表点击「打开」即可进入 MD3 控制台；Magisk 用户默认全功能生效，如需图形化开关可额外安装 KsuWebUI 独立版打开。
2. **安装补丁相机（恢复多帧算法）**
   - 前往本仓库 [Releases (v1.3.0)](https://github.com/changfeng0627/XT2611-OOS17-PortFix/releases/tag/v1.3.0) 下载 `MotCamera5-patched-signed.apk`。
   - 如已内置不同签名的摩托相机，先通过 LSPosed 开启核心破解（CorePatch）或卸载原版，再安装 `MotCamera5-patched-signed.apk`，装完重启一次（或在 WebUI 里重新开关一次「摩托相机多帧降噪」）即可生效。
3. **可选：国行游戏助手增强**
   - 模块已移除欧盟阉割标记 `com.games.euex`；可配合国行版游戏助手与 LuckyTool（LSPosed 勾选游戏助手作用域）解锁更多功能。

## 内置 19 项修复（11 项 WebUI 可调开关 + 8 项常驻底层修复）

所有无需用户取舍的纯底层 Bug 修复（共 8 项）均在开机早期/后台自动常驻生效，不占用界面；WebUI 精简保留 **11 项**按个人偏好或排障需要可调的独立开关，配置持久化保存在 `/data/adb/avr_portfix/config.conf`。

### 一、WebUI 可调开关（11 项）

#### 显示与刷新率
- **全局固定 144Hz**：默认关闭，开启后锁定全局 144Hz，关闭恢复自适应。
- **真 2K QHD+ 密度校准 (634 DPI)**：校准 634 物理/默认密度与 5 档缩放，真 2K 下既能用精致小 UI，又让下拉控制中心和锁屏无留白（自定义 DPI 用户可关）。

#### 相机与音频
- **摩托原厂杜比全景声 (DAX3)**：集成并修补原厂 `daxService` 与杜比全景声应用，直驱底层 `vendor.dolby.dms` 硬件杜比引擎与 6 套扬声器调音；已适配氧OS 原生卡片分组（位于「设置 → 声音与振动 → 音效 → 杜比全景声」）、桌面图标与控制中心快捷开关，无需手动设置 KSU 卸载模块，并自动屏蔽缺失遥测库导致的凌晨后台崩溃。
- **摩托相机多帧降噪与离线 ISP 算法**：补齐原厂 `libenginepostproc.moto.so` 与 AIDL 客户端及 SELinux 权限，修复暗光满屏噪点与 `RAW_HDR` 回退。
- **前摄自动关闭美颜（防预览冻结）**：自动保持前摄美颜关闭，避免 Meishe 渲染失败导致前置预览冻结。
- **游戏音频去 primary FAST 修复**：修复部分游戏破音或无声（音游追求极限低延迟时可按需关闭测试）。
- **USB-C DAC 硬件音量映射守护**：无外设零唤醒低功耗休眠；插入 USB-C 小尾巴时自动同步系统媒体音量到 UAC 硬件增益。

#### 后台、内存与网络
- **后台留存优化（原生墓碑 + LMKD）**：启用 Android 原生 cgroup 墓碑冻结、解除幽灵进程限制并放宽 16GB 杀后台水位（自用第三方后台管理/调度模块时可关）。
- **真实内存拓展 (F2FS Pinned Swap)**：通过 `nandswap_tool` 在摩托内核上真实挂载 4/8/12GB F2FS Pinned Swapfile。
- **国行 5G 状态栏信号格数校准**：将国际版过严的 5G 阈值 (`-65dBm`) 校准为国行标准 (`-98dBm`)，修复强信号仅显示 1~3 格。
- **百度网络定位与逆地理编码**：内置国行百度网络定位组件，修复室内、天气及第三方 App 定位失败。

### 二、自动常驻底层修复（8 项，无需开关）

- **待机异常耗电修复**：彻底停掉因缺失 `libhmbirdm.so` 每 5 秒无限崩溃重启的 `oplusHmbirdBpfManager`；禁用每 3 秒向摩托 `AudioFlinger` 报错重试的欧加 `AudioxService` 空转服务；USB-C DAC 守护改为无外设零唤醒低功耗模式；关闭高通 IMS 冗余 ADB/QXDM/Debug 日志刷屏；持久化原生 cgroup 墓碑冻结。
- **电池用量与亮屏/息屏时长统计修复**：在早期启动修正 `/data/oplus`、`/data/oplus/os`、`/data/oplus/os/battery` 的 SELinux 上下文与目录权限，恢复「电池 → 电量使用情况」亮屏/息屏活动时长与应用耗电量排行。
- **真实电池健康度同步**：读取摩托内核硬件 `state_of_health` 同步到「设置 → 电池健康」页面。
- **144Hz 极速高刷档位自愈**：内置 144Hz 刷新率与 VRR 配置，设置内直接支持 120 / 144Hz 切换，重启不掉档。
- **相机扩展 ANR 修复**：跳过缺失的 `sendextcamcmd` 等待，修复微信扫一扫与第三方调用卡死。
- **Google 智能镜头指向修正**：修正 OEM 相机包名指向 Moto 相机，恢复智能镜头拉起。
- **国行游戏助手去 EUEX 限制**：移除欧盟阉割标记，保留其他 GMS 与海外特性。
- **OTA 后台防崩溃**：补齐禁用所有后台自启广播、服务及遥测 Provider 彻底消除偶发崩溃，保留关于本机顶部系统版本卡片。

## 仓库结构与自行打包

```text
.
├── module/                  # Root 模块完整源码（脚本、配置、WebUI、杜比与定位组件）
│   ├── module.prop
│   ├── customize.sh
│   ├── post-fs-data.sh
│   ├── service.sh
│   ├── usbvol.sh
│   ├── sepolicy.rule
│   └── webroot/             # Material Design 3 动态取色 WebUI
└── scripts/
    └── build_zip.py         # 一键打包脚本
```

本地重新打包模块：

```bash
python scripts/build_zip.py
```

## 更新日志

- **v1.3.4**
  - **内置 LSPosed 模块 `AvrOosTweaks` 升级至 v2.2.0（解锁全景息屏）**：新增独立开关「解锁全景息屏」（默认开启），在 `SmoothTransitionController.getDisplayPanelFeature(217, ...)` 补齐欧加私有屏幕能力位（`0x0E`）恢复系统全景息屏入口，并在关闭开关重启系统界面时自动复位 `oplus_keyguard_panoramic_aod_support` 与 `all_day_support` 为 `0`；完整保留 v2.1.0 全部功能与热重载支持。
- **v1.3.3**
  - **修复自带文档打开 DOCX / PDF / 表格闪退（`/data/preapps-lib` 原生库自愈）**：在 `post-fs-data.sh` 新增第 8 项开机自愈逻辑，自动创建 `/data/preapps-lib/`、提取全部 `/my_stock/del-app/*` 含 `arm64-v8a` `.so` 的 9 个自带应用（共 120 个 `.so`）并恢复官方 `u:object_r:apk_data_file:s0` SELinux 标签；支持 `.avr_stamp` 缓存加速（冷运行 ~1 秒、日常重启 ~64 ms），彻底修复文档（`libefont.so` / `libjniPdfium.so`）、便签、录音、识图、翻译的 `UnsatisfiedLinkError` 闪退。
  - **完整继承 v1.3.2 全部改动**：保留 `AvrOosTweaks v2.1.0`（Modern Xposed API 102，含 102 迷你小窗闪放大修复与热重载支持）及 `lsp_module` 独立构建脚本与 stubs。
- **v1.3.2**
  - **修复 102 迷你小窗闪放大**：内置 `AvrOosTweaks v2.1.0`（Modern Xposed API 102），在 `Transitions.setupStartState` 保留未变化迷你小窗的原缩放、位置与裁剪并排除无关转场目标，补齐 `onHotReloading`/`onHotReloaded` 热重载生命周期与 `lsp_module/build.py` 开源构建。
- **v1.3.1**
  - **系统默认字体软链接自愈**：在 `post-fs-data.sh` 自动检测并补全 `/data/format_unclear/font/` 下 5 个 `OplusOSUI-*.ttf` 软链接及 `oem_font_data_file` SELinux 上下文，彻底修复因 `/system/fonts/SysFont-*.ttf` 死链导致的支付宝小程序/H5（UC 内核 / BirdNest）大片文字空白问题。
  - **内置 LSPosed 模块 `AvrOosTweaks` 升级至 v2.0.0（Modern Xposed API 102）**：全面移除即将淘汰的 Legacy Xposed API，改用 `io.github.libxposed:api:102.0.0` + `service:102.0.0`、`META-INF/xposed/` 规范与 `RemotePreferences` 实时同步（支持 `autoHotReload`）。
  - **减少 ART 日志刷屏**：关闭 OOS 17 主线 ART 上无意义的 `OplusGcSupressionHelper` 日志刷屏。
- **v1.3.0**
  - **恢复摩托原厂杜比视界（Dolby Vision）**：提取并挂载 XT2611-1 原厂 `dolby_vision.cfg`（`SW_5.0`）及显示特性配置，恢复系统级杜比视界解码与播放支持。
  - **修复浮窗/小窗切换应用时疯狂抽搐抖动**：移除氧OS 误启用的平板全景工作站特性（`oplus.software.wms.panorama_work_station`），彻底消除小窗缩放抽搐。
  - **内置并开源 `AVR OOS 增强`（`AvrOosTweaks v1.0.1`）LSPosed 扩展模块**（源码位于 `lsp_module/`）：
    - 支持「连接电脑自动弹出 USB 用于」与「锁屏充电显示实际协议及 90W 真实瓦数（三档字号可调）」独立实时开关；
    - 采用 Material You 莫奈动态取色界面，右上角内置快捷重启系统界面/手机菜单；
    - 刷入 `avr_portfix` 时通过音量键询问是否安装，日后可作为普通应用随时独立卸载，绝不强制重装。
- **v1.2.3**
  - **彻底根除杜比全景声快捷开关与凌晨后台崩溃**：直接在 `MotoDolbyDax3.apk` 的 `classes.dex` 层 NOP 移除全部 `Checkin` 调度与上报调用点（替代早先组件禁用方式），控制中心快捷开关与每日零点均零崩溃；同时在 `service.sh` 中新增 `SHA-256` 自动覆盖更新检查与旧组件/任务清理逻辑。
- **v1.2.2**
  - **彻底停掉每 5 秒崩溃重启的待机杀手 (`oplusHmbirdBpfManager`)**：因摩托内核缺失欧加 `libhmbirdm.so`，原厂服务每 5 秒拉起崩溃并触发 `flags_health_check`，通过 `sys.oplus.hmbird.manager.enable=0` 彻底停止，大幅降低 `failed_freeze` 与休眠延迟打断。
  - **消除杜比全景声每日凌晨后台崩溃**：禁用 `MotoDolbyDax3` 调用缺失摩托遥测库的 `CheckinSchedulerService` 与 `CheckinDateTimeChangeReceiver`，完全不影响音效与界面。
  - **补齐根除 `com.oplus.ota` 漏网后台崩溃**：补全禁用 `UserCenterOperateReceiver`、`OtaBRPluginService`、`CompatibilityService` 及 `DrsChannel*`/`StandaloneTrackProvider` 等 6 个后台组件，保留「关于本机」顶部系统版本卡片。
  - **静默高通 IMS 调试日志刷屏**：关闭 `persist(.vendor).ims` 调试/ADB/QXDM 日志开关并将日志级别设为 0，减少后台 IO 与唤醒。
- **v1.2.1**
  - **待机异常耗电修复**：自动禁用每 3 秒报错空转的欧加 `AudioxService` 音效服务；重写 USB-C DAC 守护为无外设零 Binder IPC / 零唤醒低功耗模式；持久化原生 cgroup 墓碑冻结。
  - **电池用量与亮屏/息屏时长统计修复**：在 `post-fs-data.sh`（早于 `system_server` 启动）预建 `/data/oplus/os/battery/oplus_battery_stats/` 子目录并执行 `restorecon` 修正 SELinux 标签，解决 `OStatsManager` 无法落盘 `.bin` 导致亮屏时长 0 分钟与耗电量排行为空的问题。
  - **WebUI 控制台精简**：将 8 项「无需开关、关了即出 Bug」的纯底层修复移入后台常驻生效，WebUI 由 19 项精简至 11 项有实际取舍意义的开关。
- **v1.1.0**
  - 新增并集成摩托原厂真杜比全景声（`DAX3`），直驱 `vendor.dolby.dms` 硬件杜比引擎与 6 套扬声器调音。
  - 修复「设置 → 声音与振动」中杜比全景声入口位置错位与卡片贴边问题，完美嵌入原生「音效」分组卡片内。
  - MD3 WebUI 升级至 `v1.1.0`，新增杜比全景声即时开关与引擎挂载状态巡检；补齐 Magisk `META-INF` 通用安装脚本。
- **v1.0.0**
  - 首个公开综合修复版本（内置 16 项核心修复与 MD3 动态取色 WebUI）。

## 致谢

- 移植底包：[Goubata/AVR-OxygenOS-Port](https://github.com/Goubata/AVR-OxygenOS-Port)
- 开源协议：[MIT License](LICENSE)
