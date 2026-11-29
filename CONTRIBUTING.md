# Contributing

## Ground rules

- Real behaviour only. Do not submit simulated boot screens, fabricated QEMU logs, fake progress, or compatibility claims without a device log.
- Presets are not compatibility. Windows 7/10 stay "unverified" until boot evidence exists.
- No proprietary KANG code, icons, branding, or Windows images.
- Keep guest networking off by default and control sockets local.

## Build and test

```bash
export ANDROID_HOME=/path/to/android-sdk
./build.sh
```

All tests must pass. Add a plain-JVM test for new rules, argument builders, or log patterns. UI changes should include a short description of the device/emulator used.

## Pull requests

- One concern per PR; avoid drive-by refactors.
- Explain the root cause and the verification performed.
- Include `adb logcat` or a runtime log excerpt for engine/display changes.
- For compatibility updates, include device model, SoC, Android version, RAM, guest version, and a link to the real log.

## Code style

- Java 17, 4 spaces, no wildcard imports.
- Keep Android-free logic in `smart/`, `doctor/`, `engine/QemuCommand`, `engine/VncProtocol` so it stays unit-testable.
- Never log secrets or absolute personal paths in exported documents.
