# Reboot PC

**你的 PC，就在口袋里。**

一个独立的开源 Android PC 模拟器。产品理念受 2017—2018 年的 KANG 虚拟机启发，但不包含 KANG 的任何代码、品牌、图标或专有资源。

> **Alpha 0.1.0 真实性说明**
>
> 这个 APK 是一个可运行的 Android 应用，包含真实的虚拟机管理、磁盘与镜像处理、SmartVM 配置引擎、QEMU 集成层（进程启动、QMP 控制、VNC 显示客户端、日志解析）以及本地 VM Doctor。
>
> **本次构建没有打包 QEMU 原生引擎。** 构建环境没有 Android NDK，也没有网络，无法生成或合法获取并验证 ARM64 QEMU 二进制。Windows XP / 7 / 10 是配置预设，**不是**已验证可启动的客户机。仓库中没有任何伪造的截图、日志或启动结果。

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
| QEMU 参数构建、进程启动、日志采集 | 已实现，无引擎未验证 |
| QMP 生命周期控制（应用私有 unix socket） | 已实现，无引擎未验证 |
| RFB/VNC 3.8 显示 + 触控板/直接触控 + 键盘 | 已实现，无引擎未验证 |
| VM Doctor 本地日志诊断 | 已实现 |
| 随包 QEMU 引擎 | **本次构建未包含** |
| Windows XP / 7 / 10 启动验证 | **未验证** |
| 快照、共享目录、系统下载、DeviceDB | 未实现（见路线图） |

## 为什么做这个项目

KANG 曾让普通用户不必手写 QEMU 参数就能在手机上跑 PC。如今它的部分资源失传、服务器停运，原版应用也无法在 Android 17 上启动。Reboot PC 认真对待这个想法：现代、易用、离线可用，不依赖开发者服务器。

不需要 Root，不要求 Termux，不需要账号，无广告与跟踪，无遥测。老系统默认不联网。显示与控制通道全部是应用私有目录内的 unix socket，不监听局域网或公网。

## 技术实现

- 首选技术栈是 Kotlin + Compose，但当前构建环境没有 Gradle 依赖缓存与网络，因此 Alpha 使用 **Java 17 + 框架 View**，构建脚本只依赖 `aapt2`、`javac`、`d8`、`apksigner`。产品层不依赖这一选择。
- 引擎：QEMU x86_64 TCG（MTTCG），约定放在 `lib/arm64-v8a/libqemu-system-x86_64.so`。运行器会构建真实参数并启动；引擎缺失时会如实列出检查过的路径并拒绝伪造运行。
- 显示：QEMU `-vnc unix:...` + 内置 RFB 3.8 客户端。输入使用 VNC 指针/键盘消息与 `usb-tablet` 绝对坐标。
- 控制：QMP 位于 `filesDir/run/<vm>.qmp`，VNC 位于 `filesDir/run/<vm>.vnc`，均为 unix socket。
- 存储：应用私有目录；镜像通过 SAF 复制。不申请存储权限。

详见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) 与 [BUILD.md](BUILD.md)。

## 安装

APK：`dist/reboot-pc-0.1.0-alpha.apk`

```text
SHA-256 9631562679fc8e23bc5ed86c8c78e253016812ac3ac96629891acb1ab5564438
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

**尚未进行。** 构建环境没有可用的 ADB 设备，也没有模拟器系统镜像。APK 通过了结构验证（`aapt2 dump badging`、`dexdump`、`apksigner verify`），但尚未在实体设备上启动。这是“宣称可运行 Windows”的阻塞项，不影响管理功能的真实性。

首要测试目标是 REDMI Turbo 4 Pro（Android 17 / HyperOS 4，arm64-v8a，无 Root）。

## 路线图

1. 打包可复现的 arm64 QEMU/TCG 引擎与 SeaBIOS，端到端启动 Windows XP。
2. 在真机验证 Windows 7 与 Windows 10，验证通过后才标记为兼容。
3. 快照、共享目录、性能统计、可断点续传的开源系统下载。
4. 只接受真实测试记录的社区 DeviceDB。
5. 正式签名、可复现构建、源码分发。

## 独立性与许可证

应用代码使用 Apache-2.0。QEMU 使用 GPL-2.0，本次构建**未分发** QEMU 二进制。Material 图标路径为 Apache-2.0。详见 [THIRD_PARTY.md](THIRD_PARTY.md) 与 [LICENSE](LICENSE)。

本项目不分发 Windows 镜像、激活工具或产品密钥。请使用你合法拥有的安装介质。
