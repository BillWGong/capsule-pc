# Architecture

## Layers

```
UI (framework Views, Material 3 styling)
  MainActivity / CreateVmActivity / VmDetailActivity / RunnerActivity
  screens/HomeScreen, SystemsScreen, SettingsScreen
Data
  Vm (plain Java), VmStore (JSON), Prefs, LogStore
Intelligence
  SmartVm (host probe) -> SmvRules (pure rules) -> Recommendation
  VmDoctor (pure log rules) -> Diagnosis
Engine
  EngineManager (locate + ABI) -> QemuCommand (pure argv builder)
  Process launch -> QMP (unix socket) + VNC (unix socket, RFB 3.8)
  LogStore output -> VmDoctor -> Runner console
Product
  SystemCatalog presets, ImageImporter (SAF copy + SHA-256), Passport (JSON)
```

## Runtime flow

1. `RunnerActivity` probes for `libqemu-system-x86_64.so` in `nativeLibraryDir`, then in app-private `engine/`.
2. If absent, it writes the real checked paths and ABI to `vms/<id>/qemu.log`, shows the missing-engine panel, and never fabricates a boot.
3. If present, it builds a QEMU argv with `QemuCommand`, starts the process in the VM directory, and captures stdout/stderr.
4. QMP is tried at `filesDir/run/<id>.qmp`; the RFB client connects to `filesDir/run/<id>.vnc`.
5. Frames are decoded as raw 32-bit BGRA or CopyRect into an `ARGB_8888` bitmap. Touch events become VNC pointer messages; the hardware keyboard becomes X11 keysyms.
6. On exit, the exit code is persisted and the local VM Doctor scans the real log.

QEMU display/control sockets never use TCP. Guest networking is `-net none`.

## Key decisions

- **Aggressive honesty over demo value.** No bundled engine means the runner must refuse to boot. Presets are labeled unverified.
- **Separate process for the engine.** QEMU is executed as a child process, not linked into the app. It keeps crashes contained and avoids JNI lifecycle bugs.
- **Unix sockets instead of localhost TCP.** No `INTERNET` permission is needed; nothing is exposed to other apps.
- **Sparse raw disks first.** `RandomAccessFile.setLength(diskBytes)` creates a real sparse disk without `qemu-img`. QCOW2 media is attached read-only; the blank raw disk remains the write target.
- **No database dependency.** A small JSON store keeps the alpha buildable offline and easy to audit.
- **Framework Views, no AndroidX.** Chosen only because the build environment had no dependency cache. The UI layer is isolated and can migrate to Compose later.

## Known risks / unverified areas

- QEMU builds vary in `-vnc unix:` support; the integration was not exercised against a real binary.
- SeaBIOS location and VGA memory defaults differ per QEMU build.
- 32-bit Windows XP under TCG on ARM64 is slow; performance is unknown.
- VNC keyboard mapping covers ASCII, modifiers, arrows, F1–F12, and common keys. IMEs and non-Latin input are out of scope for the alpha.
- No snapshot or shared-folder support yet.
