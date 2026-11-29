# Reboot PC

**Your PC. In your pocket.**

An independent, open-source PC emulator for Android. Reboot PC is inspired by the product idea of the early KANG virtual machine (2017–2018) but shares no code, branding, icons, or proprietary assets with it.

> **Alpha 0.1.0 honesty statement**
>
> This APK is a working Android application with real VM management, real disk/image handling, a real SmartVM configuration engine, a real QEMU integration layer (process launch, QMP control, VNC display client, log parsing), and a real VM Doctor.
>
> **It does not bundle a QEMU native engine in this build.** The build environment for this alpha had no Android NDK and no network access, so an ARM64 QEMU binary could not be produced or legally fetched and verified. Windows XP/7/10 are configuration presets, **not** verified working guests. No screenshot, log, or boot result in this repository is simulated.

## What works today

| Area | Status |
| --- | --- |
| Native Android UI (framework Views, Material 3 language) | Implemented |
| Light/dark theme + Simplified Chinese/English | Implemented |
| VM data model and JSON persistence | Implemented |
| Create/edit/delete machines, sparse raw disks | Implemented |
| Windows XP / 7 / 10 presets | Implemented as presets (unverified) |
| ISO / IMG / QCOW2 import via SAF, SHA-256, format detection | Implemented |
| SmartVM host-aware recommendations with explanations | Implemented |
| VM Passport export and import (no paths, no image data) | Implemented |
| QEMU argument builder, process launch, log capture | Implemented, unverified without an engine |
| QMP lifecycle control over app-private unix socket | Implemented, unverified without an engine |
| RFB/VNC 3.8 display client + trackpad/direct touch + keyboard | Implemented, unverified without an engine |
| VM Doctor local log diagnosis | Implemented |
| Bundled QEMU engine | **Not included in this build** |
| Windows XP / 7 / 10 boot verification | **Not verified** |
| Snapshots, shared folders, system downloads, DeviceDB | Not implemented (see roadmap) |

## Why

KANG made running a PC on a phone approachable in an era when emulators required manual QEMU configuration. Its resources are now partly lost, its servers are offline, and the original app no longer starts on modern Android. Reboot PC takes the idea seriously: a modern, beginner-friendly emulator that does not depend on a developer server to keep working.

No root. No Termux requirement. No account. No ads or trackers. No telemetry. Guest networking is disabled by default. Display and control channels stay on local unix sockets inside app-private storage.

## How it is built

- Kotlin/Compose were the preferred stack, but this environment had no Gradle dependency cache and no network, so the alpha uses **Java 17 + framework Views** and a self-contained build (`aapt2`, `javac`, `d8`, `apksigner`). The product layer is independent of that choice.
- Emulator engine: QEMU x86_64 TCG (MTTCG), expected as `lib/arm64-v8a/libqemu-system-x86_64.so`. The runner builds a real argument vector and starts it; if the library is absent it reports exactly what it checked and refuses to pretend.
- Display: QEMU `-vnc unix:...` + a built-in RFB 3.8 client. Input uses the VNC pointer/key messages and `usb-tablet` absolute coordinates.
- Control: QMP at `filesDir/run/<vm>.qmp`, VNC at `filesDir/run/<vm>.vnc`. Both are unix sockets, never TCP.
- Storage: app-private files; images are copied through the Storage Access Framework. No storage permission is requested.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [BUILD.md](BUILD.md).

## Install

APK: `dist/reboot-pc-0.1.0-alpha.apk`

```text
SHA-256 b18ddd527f3fc25b81dcf12479a0ec81b106a60a9d24cb3f5f492c01bb370b3f
```

Signed with a local debug key (v2/v3). Enable installation from unknown sources. The app requests no permissions.

## Build

Prerequisites: JDK 17+, Android SDK platform 35, build-tools 35.0.0. No Gradle needed.

```bash
export ANDROID_HOME=/path/to/android-sdk
./build.sh
```

The script compiles resources, runs 66 plain-JVM tests, dexes, aligns, signs, and prints the SHA-256. A local `.buildenv` may hold `ANDROID_HOME` for convenience (gitignored).

## Verified on hardware

**Not yet.** No ADB device and no emulator system image were available in the build environment. The APK was verified structurally (`aapt2 dump badging`, `dexdump`, `apksigner verify`) but has not been launched on a physical device. This is a release blocker for claiming emulator compatibility, not for the management features.

The intended primary test target is a REDMI Turbo 4 Pro (Android 17, HyperOS 4), arm64-v8a, no root.

## Roadmap

1. Package a reproducible arm64 QEMU/TCG engine and SeaBIOS, then boot Windows XP end-to-end.
2. Verify Windows 7 and Windows 10 configurations on real hardware; only then mark them verified.
3. Snapshots, shared folders, performance counters, and resumable open-system downloads.
4. Community DeviceDB fed exclusively by real test records.
5. Stable release signing, reproducible builds, F-Droid-style source distribution.

## Independence and licenses

Reboot PC is licensed under Apache-2.0. QEMU is GPL-2.0 and is **not** distributed in this build. Material icon paths are Apache-2.0. See [THIRD_PARTY.md](THIRD_PARTY.md) and [LICENSE](LICENSE).

This project does not distribute Windows images, activation tools, or product keys. Use installation media you legally own.
