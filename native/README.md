# Engine integration contract

0.1.0-alpha ships **without** an engine. This directory is the packaging point for a future, reproducible build.

## Expected artifact

```
native/libs/arm64-v8a/libqemu-system-x86_64.so
```

`build.sh` copies `native/libs/*/lib*.so` into the APK. Android installs it under `ApplicationInfo.nativeLibraryDir`, which is the only location from which Android 10+ permits executing a bundled binary.

## Required capabilities

- QEMU system emulator for x86 / x86_64 guests with TCG and MTTCG.
- VNC server that accepts unix sockets: `-vnc unix:/path`.
- QMP over unix sockets: `-qmp unix:/path,server=on,wait=off`.
- Standard VGA (`-vga std`).
- SeaBIOS discoverable via `-L <dir>` or built in.
- USB tablet support for absolute pointer input.

## App side

`EngineManager` checks:

1. `nativeLibraryDir/libqemu-system-x86_64.so`
2. `filesDir/engine/libqemu-system-x86_64.so`
3. `filesDir/engine/qemu-system-x86_64`

Only an existing executable is accepted. If none exists, the runner writes the real paths and ABI to the VM log and refuses to boot. Never add a placeholder binary.

## Licensing

QEMU is GPL-2.0. A distributed engine requires the corresponding source and license notice. Record the pinned commit, patches, and build flags in `THIRD_PARTY.md`.
