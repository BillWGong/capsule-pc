# Alpha scope

## Goal

A modern, offline-first Android PC emulator shell with a real engine integration path, honest compatibility reporting, and a beginner-friendly flow: choose a system, import an image, accept SmartVM, boot.

## P0 delivered

- Native Android app, arm64 devices, Android 8.0+ (API 26), target API 35.
- VM model, JSON persistence, sparse raw disks, create/edit/delete.
- Windows XP / 7 / 10 presets with minimum/recommended specs.
- ISO/IMG/QCOW2 import through SAF with SHA-256 and magic detection.
- SmartVM recommendations from real RAM, cores, storage, ABI, Android version.
- Bundled QEMU 11.1.3 arm64 engine, SeaBIOS/VGA BIOS, 68 runtime libraries.
- QEMU argv, process launch, log capture, QMP and RFB/VNC clients.
- Runner UI with trackpad/direct touch, click buttons, keyboard forwarding, console.
- Local VM Doctor from real logs.
- Chinese and English resources, light/dark themes.
- VM Passport export/import without paths or image data.
- Browser links to official system image download pages.
- Rebuildable offline APK with 66 JVM tests.

## Explicitly not delivered

- Verified Windows XP/7/10 boot. Presets are configuration only; no Windows ISO was used.
- Snapshots, shared folders, downloadable system images, DeviceDB, audio, networking.
- Verified boot of any guest OS from ISO (engine reaches SeaBIOS on real hardware).

## Acceptance

The management product is usable. QEMU/TCG starts, SeaBIOS runs, and the display/control pipeline works on a real device. Any claim of "runs Windows" is withheld until an end-to-end boot is recorded on hardware.
