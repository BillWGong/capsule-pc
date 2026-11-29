# Capsule PC / 胶囊电脑

**你的 PC，就在口袋里。**

一个独立的开源 Android PC 模拟器。产品理念受 2017—2018 年的 KANG 虚拟机启发，但不包含 KANG 的任何代码、品牌、图标或专有资源。

首个 Alpha 的开发代号是 Project Reboot。为避免影响已有测试虚拟机，本版 package 仍为 `dev.projectreboot.pc`；正式公开发布前会迁移到 `capsulepc` 命名空间。

> **Alpha 0.1.0 状态**
>
> 这个 APK 已内置真实的 QEMU 11.1.3 arm64 引擎（Termux 构建），包含 SeaBIOS、VGA BIOS 与 QEMU 键位表。在 REDMI Turbo 4 Pro（Android 17，arm64）上，应用成功启动、创建稀疏虚拟磁盘、启动 QEMU/TCG、连接 QMP 和内置 VNC 客户端，并进入 SeaBIOS。空磁盘正确提示 `No bootable device`。首个真实客户机系统启动也已验证：**TinyCore Linux 15.0** 可以从导入的 ISO 成功启动。
>
> **Windows XP / 7 / 10 的启动尚未验证。** 本次没有使用 Windows 安装 ISO。系统预设只是配置，不代表已兼容。仓库中没有任何伪造的截图、日志或启动结果。

## 已实现

| 能力 | 状态 |
| --- | --- |
| 原生 Android 界面（框架 View，Material 3 风格） | 已实现 |
| 浅色/深色、简体中文/英文 | 已实现 |
| 虚拟机数据模型与 JSON 持久化 | 已实现 |
| 创建/编辑/删除虚拟机，稀疏 raw 磁盘 | 已实现 |
| Windows XP / 7 / 10 预设 | 已实现（未验证） |
| ISO / IMG / QCOW2 通过 SAF 导入、SHA-256、格式识别 | 已实现 |
| SmartVM 基于真实设备资源的可解释推荐 | 已实现 |
| 配置护照导出/导入（不含路径与镜像） | 已实现 |
| QEMU 参数构建、进程启动、日志采集 | 已在真机验证 |
| QMP 生命周期控制（应用私有 unix socket） | 已在真机验证 |
| RFB/VNC 3.8 显示 + 触控板/直接触控 + 键盘 | 已在真机验证（SeaBIOS 720×400） |
| VM Doctor 本地日志诊断 | 已实现 |
| 内置 QEMU 引擎（11.1.3，arm64） | **已包含** |
| 真机 SeaBIOS 启动 + QMP/VNC 显示 | 已在 REDMI Turbo 4 Pro 验证 |
| 导入 ISO 启动真实客户机系统 | **已验证：TinyCore Linux 15.0** |
| 浏览器官方镜像下载入口 | 已实现 |
| Windows XP / 7 / 10 启动验证 | **未验证** |
| 快照、共享目录、系统下载、DeviceDB | 未实现（见路线图） |

## 为什么做这个项目

KANG 曾让普通用户不必手写 QEMU 参数就能在手机上跑 PC。如今它的部分资源失传、服务器停运，原版应用也无法在 Android 17 上启动。Capsule PC 认真对待这个想法：现代、易用、离线可用，不依赖开发者服务器。

不需要 Root，不要求 Termux，不需要账号，无广告与跟踪，无遥测。老系统默认不联网。显示与控制通道全部是应用私有目录内的 unix socket，不监听局域网或公网。

## 技术实现

- 首选技术栈是 Kotlin + Compose，但当前构建环境没有 Gradle 依赖缓存与网络，因此 Alpha 使用 **Java 17 + 框架 View**，构建脚本只依赖 `aapt2`、`javac`、`d8`、`apksigner`。产品层不依赖这一选择。
- 引擎：QEMU 11.1.3 x86_64 TCG（MTTCG），由 Termux 项目构建，随 APK 打包为 `lib/arm64-v8a/libqemu-system-x86_64.so`，并包含 68 个运行时依赖。SeaBIOS、VGA BIOS 与键位表在首次使用时从 assets 解压。版本、校验和、修改内容与许可证见 `native/ENGINE_PROVENANCE.md`。
- 显示：QEMU `-vnc unix:...` + 内置 RFB 3.8 客户端。输入使用 VNC 指针/键盘消息与 `usb-tablet` 绝对坐标。
- 控制：QMP 位于 `filesDir/run/<vm>.qmp`，VNC 位于 `filesDir/run/<vm>.vnc`，均为 unix socket。
- 存储：应用私有目录；镜像通过 SAF 复制。不申请存储权限。虚拟磁盘为稀疏文件，因此 4 GB 磁盘只需约 256 MB 空闲即可创建，客户机写入时再实际占用空间。

详见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) 与 [BUILD.md](BUILD.md)。

## 安装

**[下载 Alpha APK](https://github.com/BillWGong/capsule-pc/releases/tag/v0.1.0-alpha)**（arm64，Android 8.0+）

本地构建输出：`dist/capsule-pc-0.1.0-alpha.apk`

```text
SHA-256 4492905f949c845ccadc66a8dc7ae35eb2e459f4904f9cf0e1aeb042a916ebf6
```

使用本地调试密钥签名（v2/v3），安装时需允许未知来源。应用不申请任何权限。

## 构建

需要 JDK 17+、Android SDK platform 35、build-tools 35.0.0，不需要 Gradle。

```bash
export ANDROID_HOME=/path/to/android-sdk
./build.sh
```

脚本依次编译资源、运行 66 个纯 JVM 测试、dex、对齐、签名，并输出 SHA-256。可以在 `.buildenv` 中配置 `ANDROID_HOME`（已被 gitignore）。

## 真机验证

在 REDMI Turbo 4 Pro（25053RT47C，Android 17 / SDK 37，arm64-v8a，清理后 12 GB 空闲，无 Root）上实测：

- APK 可安装、可启动，未申请任何权限。
- 创建虚拟机时真实写入稀疏 raw 磁盘，配置可持久化。
- QEMU 11.1.3 从 APK 原生库目录启动，成功加载 SeaBIOS 与 VGA ROM，打开 QMP 与 VNC unix socket。
- 内置 VNC 客户端连接成功，渲染 720×400 的 SeaBIOS 画面，运行状态显示“运行中”。
- 空磁盘输出：`Boot failed: not a bootable disk` / `No bootable device.`（符合预期）。
- **TinyCore Linux 15.0** 通过应用导入 ISO 后成功启动（项目所有者实测）。
- 引擎退出码与日志采集正常，VM Doctor 读取真实日志。

尚未验证：Windows XP / 7 / 10 的启动。需要使用你合法拥有的 Windows ISO。系统中心已提供 FreeDOS、ReactOS、Alpine、KolibriOS 与 Windows 评估版的官方下载页。

## 路线图

1. 使用合法拥有的 ISO 端到端启动 Windows XP，并公开真实日志与录屏。
2. 在真机验证 Windows 7 与 Windows 10，通过后才标记兼容。
3. 快照、共享目录、性能统计、可断点续传的开源系统下载。
4. 只接受真实测试记录的社区 DeviceDB。
5. 正式签名、可复现构建、源码分发。

## 独立性与许可证

应用代码使用 Apache-2.0。APK 包含 QEMU 11.1.3（GPL-2.0）及来自 Termux 项目的运行时库；对应源码与许可证信息见 [THIRD_PARTY.md](THIRD_PARTY.md) 与 [native/ENGINE_PROVENANCE.md](native/ENGINE_PROVENANCE.md)。Material 图标路径为 Apache-2.0。

本项目不分发 Windows 镜像、激活工具或产品密钥。请使用你合法拥有的安装介质。
