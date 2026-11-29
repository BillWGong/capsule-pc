# Engine packaging

0.1.0-alpha **ships with** QEMU 11.1.3 for arm64 and its runtime libraries. See `ENGINE_PROVENANCE.md` for versions, checksums, modifications, and licenses.

## Layout

```
native/libs/arm64-v8a/libqemu-system-x86_64.so   QEMU executable (patched sonames)
native/libs/arm64-v8a/lib*.so                   68 runtime libraries
app/src/main/assets/engine/                     SeaBIOS, VGA BIOS, keymaps
```

`build.sh` copies `native/libs/*/lib*.so` into `lib/<abi>/` inside the APK, which Android installs under `ApplicationInfo.nativeLibraryDir`.

## Required capabilities

- QEMU system emulator for x86 / x86_64 guests with TCG and MTTCG.
- VNC server over unix sockets: `-vnc unix:/path`.
- QMP over unix sockets: `-qmp unix:/path,server=on,wait=off`.
- Standard VGA (`-vga std`).
- SeaBIOS discoverable via `-L <dir>`.
- USB tablet support for absolute pointer input.

## Packaging notes

- Android 10+ only permits executing binaries from `nativeLibraryDir`; do not move the engine to app data.
- All `DT_NEEDED` libraries must either be system libraries or be packaged in the same directory with names ending in `.so`.
- The runner sets `LD_LIBRARY_PATH` to the native library directory before `exec`.
- Any engine update requires re-running the ELF dependency closure, re-patching sonames, and a real boot test.

## Licensing

QEMU is GPL-2.0. The bundled engine includes GPL/LGPL components. Source offers and exact provenance are in `ENGINE_PROVENANCE.md` and `../THIRD_PARTY.md`.

