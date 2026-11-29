# Progress / handoff

Build date: 2026-11-29 (Asia/Shanghai).

## State

- App compiles and signs: `dist/reboot-pc-0.1.0-alpha.apk` (22 MB with engine).
- APK SHA-256: `1000e8119a54989669f02af59d3796d6c9471281fb381a4e889d69c3a0150445`.
- Tests: 66 passed, 0 failed.
- Real device (REDMI Turbo 4 Pro, Android 17, arm64): install, launch, VM creation, QEMU 11.1.3 + SeaBIOS, QMP and VNC connected, display 720x400, blank disk reports "No bootable device". No crash.
- Guest OS boot: **TinyCore Linux 15.0 boots successfully** from an imported ISO (project-owner test).
- Windows XP / 7 / 10: configurations only, unverified.

## Engine

- QEMU 11.1.3 from Termux (Tsinghua mirror), 68 dependency libraries resolved by ELF closure.
- `libc++_shared.so` from Termux ndk-multilib 30.
- BIOS + VGA ROM + keymaps from the matching qemu-common 11.1.3 package.
- SONAME/DT_NEEDED patched to unversioned names for Android APK extraction; `LD_LIBRARY_PATH` set to nativeLibraryDir.
- Provenance and source offers: `native/ENGINE_PROVENANCE.md`.

## Decisions

- Java 17 + framework Views, offline `build.sh`; no Gradle/AndroidX because dependencies cannot be resolved offline.
- Engine is packaged as `lib/arm64-v8a/libqemu-system-x86_64.so`; Android 10+ W^X prevents exec from app data.
- Unix-socket VNC/QMP only; no network permission.
- Sparse disks require only 256 MB free at creation; guest writes consume space later.
- No fake engine output, no fake Windows UI. Missing engine remains a first-class state.

## Next session

1. Import a legally owned Windows XP ISO and boot it end-to-end; record log and screen.
2. Fix any VNC/input issues found on hardware.
3. Verify Windows 7 / 10 only after real boots.
4. Add snapshot and shared-folder work.
5. Add TinyCore Linux to the in-app image recommendations with its verified status.
