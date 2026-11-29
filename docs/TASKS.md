# Tasks

## Done

- [x] Environment audit (SDK 35, build-tools 35, JDK 21, no NDK, no network, no device).
- [x] Offline APK pipeline (aapt2 / javac / d8 / zipalign / apksigner).
- [x] VM data model, store, sparse disk creation, deletion.
- [x] System presets and system center.
- [x] SAF image import, SHA-256, ISO/QCOW2 magic detection.
- [x] SmartVM rules with explanations and warnings.
- [x] QEMU argv builder, engine probing, process/log integration.
- [x] QMP client and VNC 3.8 client + touch/keyboard input.
- [x] Runner screen with honest missing-engine state and real console.
- [x] VM Doctor rules.
- [x] Passport export/import.
- [x] Chinese/English, light/dark, Material 3 visual language.
- [x] QEMU 11.1.3 arm64 engine packaging with 68 libraries, SeaBIOS, VGA BIOS and keymaps.
- [x] Real-device install, launch, VM creation, QEMU start, QMP/VNC connection, SeaBIOS 720x400.
- [x] Real guest OS boot: TinyCore Linux 15.0 from an imported ISO.
- [x] 66 JVM tests, APK signing and structural verification.
- [x] Browser links to official system image downloads.

## Next

- [ ] Import a legally owned Windows XP ISO and boot it end-to-end; publish real evidence.
- [ ] Validate QEMU input, VNC resizing and performance on hardware.
- [ ] Verify Windows 7 and Windows 10 before marking compatible.
- [ ] Snapshots, shared folders, performance counters.
- [ ] Add TinyCore Linux to the in-app image recommendations.
- [ ] Community DeviceDB with real records only.

## Blocked

- Windows boot verification: no Windows installation ISO was used; presets remain unverified.
