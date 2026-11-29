# Building Capsule PC

## Requirements

- JDK 17 or newer (the alpha was built with Temurin 21).
- Android SDK with:
  - `platforms/android-35/android.jar`
  - `build-tools/35.0.0` (`aapt2`, `d8`, `zipalign`, `apksigner`)
- macOS or Linux. Windows users can use WSL; the shell script is bash 3.2 compatible.

No Gradle, AndroidX, Kotlin compiler, or network connection is required.

## Build

```bash
export ANDROID_HOME="$HOME/Library/Android/sdk"
./build.sh
```

If you prefer a local setting file:

```bash
printf 'export ANDROID_HOME="%s"\n' "$HOME/Library/Android/sdk" > .buildenv
./build.sh
```

`.buildenv` is gitignored.

The script:

1. compiles resources with `aapt2 compile` and links them against `android.jar`;
2. generates `R.java` and compiles all Java sources with `javac --release source 17`;
3. compiles and runs the plain-JVM test harness (`app/src/test/.../TestMain.java`);
4. dexes with `d8 --min-api 26`;
5. packages `classes.dex`, aligns with `zipalign`, signs with `apksigner`;
6. prints the APK path and SHA-256.

Output:

```
dist/capsule-pc-0.1.0-alpha.apk
```

The alpha package id is `dev.projectreboot.pc` (historical codename) so existing test machines survive reinstallation. A package migration to the `capsulepc` namespace is planned for the public release.

The debug keystore is generated at `.keystore/debug.jks` on first build and is gitignored. **Do not use it for public releases.**

## Tests

Tests cover:

- SmartVM allocation rules on high-end, low-memory, and low-storage hosts;
- QEMU argument construction for ISO and QCOW2 media, unix display/control sockets, and disabled networking;
- VM Doctor matching for real QEMU error strings and clean logs;
- RFB pixel format, pointer, key, and framebuffer request framing;
- formatting helpers.

They are deterministic and do not require an Android device. They do **not** prove that a guest OS boots.

## Bundled engine

`native/libs/arm64-v8a/` contains QEMU 11.1.3 built by the Termux project for aarch64 and its 68 runtime libraries, plus `libc++_shared.so` from the Termux NDK package. `build.sh` copies these into `lib/arm64-v8a/` in the APK. Android installs them under `ApplicationInfo.nativeLibraryDir`, the only location from which Android 10+ permits executing a bundled binary.

`app/src/main/assets/engine/` contains the matching SeaBIOS (`bios-256k.bin`, `bios.bin`), VGA BIOS, `kvmvapic.bin`, and QEMU keymaps. `EngineAssets` extracts them to `filesDir/engine`; the runner passes that path via `-L`.

The runner sets `LD_LIBRARY_PATH` to the native library directory so the linker can resolve the bundled dependencies. QEMU opens its VNC and QMP endpoints on unix sockets in `filesDir/run`.

See `native/ENGINE_PROVENANCE.md` for exact package versions, SHA-256 values, the SONAME patch applied at packaging time, and GPL source offers.

## Reproducibility notes

- `aapt2`, `d8`, `zipalign`, `apksigner` versions are pinned to build-tools 35.0.0 when present.
- Java sources target 17.
- The APK is signed with a locally generated debug key; the key is not part of the repository.
- Engine packages are pinned to Termux QEMU 11.1.3 / ndk-multilib 30. Rebuilding with different Termux versions requires re-running the ELF dependency closure and SONAME patch, and re-verifying boot.
- Future releases will publish the engine's SHA-256 and corresponding source archive alongside the APK.
