# Capsule PC.

**Your PC. In your pocket.**

An independent, open-source PC emulator for Android. Capsule PC is inspired by the product idea of the early KANG virtual machine (2017–2018) but shares no code, branding, icons, or proprietary assets with it.

The first alpha was developed under the internal codename **Project Reboot**. To preserve existing test machines, this build keeps the package id `dev.projectreboot.pc`; a migration to the `capsulepc` namespace is planned before the public release.

> **Alpha 0.1.0 status**
>
> This APK bundles a real QEMU 11.1.3 arm64 engine (Termux build) with SeaBIOS, VGA BIOS, and QEMU keymaps. On a REDMI Turbo 4 Pro (Android 17, arm64) the app launched, created a sparse virtual disk, started QEMU/TCG, connected QMP and the built-in VNC client, and reached SeaBIOS. A blank disk correctly reported `No bootable device`. The first real guest OS boot is also verified: **TinyCore Linux 15.0** boots from an imported ISO on the same device.
>
> **Windows XP / 7 / 10 boot is not verified yet.** No Windows installation ISO was used in this session. The presets are configuration only. No screenshot, log, or boot result in this repository is simulated.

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
| QEMU argument builder, process launch, log capture | Verified on device |
| QMP lifecycle control over app-private unix socket | Verified on device |
| RFB/VNC 3.8 display client + trackpad/direct touch + keyboard | Verified on device (SeaBIOS 720×400) |
| VM Doctor local log diagnosis | Implemented |
| Bundled QEMU engine (11.1.3, arm64) | **Included** |
| SeaBIOS boot + QMP/VNC display on a real device | Verified on REDMI Turbo 4 Pro |
| Real guest OS boot from an imported ISO | **Verified: TinyCore Linux 15.0** |
| Browser links to official image download pages | Implemented |
| Windows XP / 7 / 10 boot verification | **Not verified** |
| Snapshots, shared folders, system downloads, DeviceDB | Not implemented (see roadmap) |

## Why

KANG made running a PC on a phone approachable in an era when emulators required manual QEMU configuration. Its resources are now partly lost, its servers are offline, and the original app no longer starts on modern Android. Capsule PC takes the idea seriously: a modern, beginner-friendly emulator that does not depend on a developer server to keep working.

No root. No Termux requirement. No account. No ads or trackers. No telemetry. Guest networking is disabled by default. Display and control channels stay on local unix sockets inside app-private storage.

## How it is built

- Kotlin/Compose were the preferred stack, but this environment had no Gradle dependency cache and no network, so the alpha uses **Java 17 + framework Views** and a self-contained build (`aapt2`, `javac`, `d8`, `apksigner`). The product layer is independent of that choice.
- Emulator engine: QEMU 11.1.3 x86_64 TCG (MTTCG), built for arm64 by the Termux project and bundled as `lib/arm64-v8a/libqemu-system-x86_64.so` together with its 68 runtime dependencies. SeaBIOS, VGA BIOS, and keymaps are extracted from assets on first use. See `native/ENGINE_PROVENANCE.md` for versions, checksums, modifications, and license/source offers.
- Display: QEMU `-vnc unix:...` + a built-in RFB 3.8 client. Input uses the VNC pointer/key messages and `usb-tablet` absolute coordinates.
- Control: QMP at `filesDir/run/<vm>.qmp`, VNC at `filesDir/run/<vm>.vnc`. Both are unix sockets, never TCP.
- Storage: app-private files; images are copied through the Storage Access Framework. No storage permission is requested. Virtual disks are sparse, so a 4 GB disk can be created with roughly 256 MB free; guest writes consume space as they happen.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [BUILD.md](BUILD.md).

## Install

**[Download the alpha APK](https://github.com/BillWGong/capsule-pc/releases/tag/v0.1.0-alpha)** (arm64, Android 8.0+)

Local build output: `dist/capsule-pc-0.1.0-alpha.apk`

```text
SHA-256 4492905f949c845ccadc66a8dc7ae35eb2e459f4904f9cf0e1aeb042a916ebf6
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

Tested on a REDMI Turbo 4 Pro (25053RT47C, Android 17 / SDK 37, arm64-v8a, 12 GB free storage, no root):

- APK installs and launches; no permissions requested.
- VM creation writes a real sparse raw disk and persists configuration.
- QEMU 11.1.3 starts from the APK native library directory, loads SeaBIOS and the VGA ROM, opens QMP and VNC unix sockets.
- The built-in VNC client connects and renders SeaBIOS at 720×400; the runner status shows running.
- Blank disk output: `Boot failed: not a bootable disk` / `No bootable device.` (expected).
- **TinyCore Linux 15.0** boots successfully from an ISO imported through the app (project-owner test).
- Engine exit and log capture work; VM Doctor reads the real log.

Not yet verified: booting Windows XP/7/10. That requires a Windows ISO you legally own. The System Center links to official download pages for free systems (FreeDOS, ReactOS, Alpine, KolibriOS) and Windows evaluation media.

## Roadmap

1. Boot Windows XP end-to-end with a legally owned ISO and publish the real log and screen recording.
2. Verify Windows 7 and Windows 10 configurations on real hardware; only then mark them verified.
3. Snapshots, shared folders, performance counters, and resumable open-system downloads.
4. Community DeviceDB fed exclusively by real test records.
5. Stable release signing, reproducible builds, F-Droid-style source distribution.

## Independence and licenses

Capsule PC is licensed under Apache-2.0. The bundle includes QEMU 11.1.3 (GPL-2.0) and its runtime libraries from the Termux project; corresponding source and license information are listed in [THIRD_PARTY.md](THIRD_PARTY.md) and [native/ENGINE_PROVENANCE.md](native/ENGINE_PROVENANCE.md). Material icon paths are Apache-2.0.

This project does not distribute Windows images, activation tools, or product keys. Use installation media you legally own.
