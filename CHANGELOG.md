# Changelog

## 0.1.0-alpha — 2026-11-29

### Added

- Native Android app (Java 17, framework Views, Material 3 visual language).
- VM management: create, edit, delete, sparse raw disks, JSON persistence.
- Windows XP / 7 / 10 presets with minimum and recommended hardware.
- System Center with legal image guidance and unverified compatibility labels.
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
- Offline build script with 66 plain-JVM tests, aligned and signed APK.

### Not included

- QEMU native engine. No NDK and no network were available; no third-party binary was fetched.
- Verified Windows boot. All systems remain unverified.
- Snapshots, shared folders, system downloads, DeviceDB, audio, guest networking.

### Known issues

- APK has not been launched on a physical device.
- VNC unix socket support and BIOS discovery depend on the future engine build.
- Windows 10 under TCG may be unusably slow on mobile hardware.
