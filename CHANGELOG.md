# Changelog

## 0.1.0-alpha — 2026-11-29

### Changed

- Renamed the product from the internal codename Project Reboot / Reboot PC to **Capsule PC / 胶囊电脑**. The alpha package id remains `dev.projectreboot.pc` to preserve existing VM data; a package migration is planned before the public release.
- Passport exports now use the `capsule-passport/1` schema; imports still accept the legacy `reboot-passport/1` documents.

### Added

- Bundled QEMU 11.1.3 arm64 engine with 68 runtime libraries, SeaBIOS, VGA BIOS, and keymaps.
- Native Android app (Java 17, framework Views, Material 3 visual language).
- VM management: create, edit, delete, sparse raw disks, JSON persistence.
- Windows XP / 7 / 10 presets with minimum and recommended hardware.
- System Center with legal image guidance and browser links to official download pages (FreeDOS, ReactOS, Windows evaluation, Alpine, KolibriOS).
- SAF import for ISO / IMG / QCOW2 with SHA-256 and format detection.
- SmartVM host-aware configuration with explanations and warnings.
- QEMU integration layer: engine probing, argv builder, child process, log capture.
- QMP client over app-private unix socket.
- Built-in RFB/VNC 3.8 display client, trackpad/direct touch, click/wheel, keyboard and text input.
- VM Doctor: on-device log diagnosis with Chinese/English explanations.
- Runtime log export through SAF for real bug reports.
- VM Passport export/import, no filesystem paths or image data.
- Simplified Chinese and English, light and dark themes. English is the default
  resource; Simplified Chinese is selected by locale or the in-app setting.
- Tablet/foldable content width limit and safe-area handling.
- Sparse-disk creation with a 256 MB minimum free-space requirement.
- Offline build script with 66 plain-JVM tests, aligned and signed APK.

### Verified

- REDMI Turbo 4 Pro (Android 17, arm64-v8a): install, launch, VM creation, QEMU/TCG start, SeaBIOS 720x400 over VNC, QMP connection, blank-disk "No bootable device".
- First real guest OS boot: **TinyCore Linux 15.0** boots from an ISO imported through the app (project-owner test).

### Not included

- Verified Windows boot. Windows XP / 7 / 10 remain unverified; no Windows ISO was used.
- Snapshots, shared folders, system downloads, DeviceDB, audio, guest networking.

### Known issues

- Windows XP / 7 / 10 ISO boot is not yet verified.
- Windows 10 under TCG may be unusably slow on mobile hardware.
- The engine bundle increases the APK to about 22 MB; installed size is larger.
- QEMU and its library set are pinned to Termux 11.1.3; updates require re-verifying the ELF closure and boot.
