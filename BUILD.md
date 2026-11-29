# Building Reboot PC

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
dist/reboot-pc-0.1.0-alpha.apk
```

The debug keystore is generated at `.keystore/debug.jks` on first build and is gitignored. **Do not use it for public releases.**

## Tests

Tests cover:

- SmartVM allocation rules on high-end, low-memory, and low-storage hosts;
- QEMU argument construction for ISO and QCOW2 media, unix display/control sockets, and disabled networking;
- VM Doctor matching for real QEMU error strings and clean logs;
- RFB pixel format, pointer, key, and framebuffer request framing;
- formatting helpers.

They are deterministic and do not require an Android device. They do **not** prove that QEMU boots a guest.

## Packaging the engine (next milestone)

The runner expects an executable QEMU x86_64 system emulator at:

```
lib/arm64-v8a/libqemu-system-x86_64.so
```

In the APK this is loaded from `ApplicationInfo.nativeLibraryDir`. Android 10+ forbids executing binaries from writable app data, so the engine must be packaged as a native library from the start.

Contract used by the app:

- QEMU system x86_64 binary with TCG and MTTCG support;
- SeaBIOS available through `-L <filesDir>/engine` or built-in;
- VNC server supporting unix sockets (`-vnc unix:path`);
- QMP over unix sockets (`-qmp unix:path,server=on,wait=off`);
- standard VGA device;
- no KVM expectation. This is pure software emulation.

`native/README.md` records the integration contract. A reproducible engine build (NDK + pinned QEMU source + license notices) is the next milestone. It was **not** built for 0.1.0-alpha because the build environment had neither an NDK nor network access, and downloading unverified third-party binaries would violate the project's security rules.

## Reproducibility notes

- `aapt2`, `d8`, `zipalign`, `apksigner` versions are pinned to build-tools 35.0.0 when present.
- Java sources target 17.
- The APK is signed with a locally generated debug key; the key is not part of the repository.
- Future releases will pin the engine source commit and publish its SHA-256.
