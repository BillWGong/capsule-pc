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
- [x] 66 JVM tests, APK signing and structural verification.

## Next

- [ ] Build and pin an arm64 QEMU/TCG + SeaBIOS engine; package as `libqemu-system-x86_64.so`.
- [ ] Boot Windows XP on a physical arm64 device; attach evidence to docs.
- [ ] Validate QEMU `-vnc unix:` behaviour and BIOS discovery.
- [ ] Real-device smoke test (REDMI Turbo 4 Pro target).
- [ ] Snapshots, shared folders, performance counters.
- [ ] Verify Windows 7 and Windows 10 before marking compatible.
- [ ] Community DeviceDB with real records only.

## Blocked

- Engine build: no NDK, no network. Unblock by installing NDK r26+ and fetching pinned QEMU source.
- Boot verification: no ADB device or emulator image available.
