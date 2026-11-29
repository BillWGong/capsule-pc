# Progress / handoff

Build date: 2026-11-29 (Asia/Shanghai).

## State

- App compiles and signs: `dist/reboot-pc-0.1.0-alpha.apk`.
- APK SHA-256: `367c0fe8911e6be0d4fbede6fa94d3635a94047c6c21e14f456d82630e0a531f`.
- Tests: 66 passed, 0 failed.
- APK structural checks: `aapt2 dump badging`, `dexdump` (171 classes), `apksigner verify` (v2/v3), zero permissions.
- Real-device launch: not performed (no ADB device).
- Engine boot: not performed (no engine binary).

## Environment findings

- SDK: a local Android SDK installation (platform 35, build-tools 35.0.0); absolute path omitted.
- No NDK, no emulator/system image, no Gradle cache, DNS blocked.
- adb present but `adb devices` empty.

## Decisions

- Java 17 + framework Views, offline `build.sh`; no Gradle/AndroidX because dependencies cannot be resolved offline.
- Engine is expected as `lib/arm64-v8a/libqemu-system-x86_64.so`; Android 10+ W^X prevents exec from app data.
- Unix-socket VNC/QMP only; no network permission.
- No fake engine output, no fake Windows UI. Missing engine is a first-class state.

## Next session

1. Install NDK r26+ and build/pin QEMU x86_64 TCG for arm64-v8a, with SeaBIOS; package via `native/libs/arm64-v8a/`.
2. Run `./build.sh`, install on REDMI Turbo 4 Pro, boot Windows XP ISO, record log and screen.
3. Fix VNC unix / BIOS / CPU defaults from the real log.
4. Add snapshot and shared-folder work only after XP boots.
