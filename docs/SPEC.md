# Alpha scope

## Goal

A modern, offline-first Android PC emulator shell with a real engine integration path, honest compatibility reporting, and a beginner-friendly flow: choose a system, import an image, accept SmartVM, boot.

## P0 delivered

- Native Android app, arm64 devices, Android 8.0+ (API 26), target API 35.
- VM model, JSON persistence, sparse raw disks, create/edit/delete.
- Windows XP / 7 / 10 presets with minimum/recommended specs.
- ISO/IMG/QCOW2 import through SAF with SHA-256 and magic detection.
- SmartVM recommendations from real RAM, cores, storage, ABI, Android version.
- QEMU argv, process launch, log capture, QMP and RFB/VNC clients.
- Runner UI with trackpad/direct touch, click buttons, keyboard forwarding, console.
- Local VM Doctor from real logs.
- Chinese and English resources, light/dark themes.
- VM Passport export/import without paths or image data.
- Rebuildable offline APK with 66 JVM tests.

## Explicitly not delivered

- A bundled QEMU binary. The environment had no NDK and no network. No third-party binary was downloaded.
- A verified Windows XP/7/10 boot. Presets are configuration only.
- Snapshots, shared folders, downloadable system images, DeviceDB, audio, networking.
- Real-device testing. No device was connected.

## Acceptance

The management product is usable. The runner is complete enough to execute a packaged engine but remains untested without one. Any claim of "runs Windows" is withheld until an end-to-end boot is recorded on hardware.
