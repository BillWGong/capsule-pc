# Third-party notices

## QEMU (bundled)

- Project: https://www.qemu.org/
- Version: 11.1.3
- License: GPL-2.0
- Build used: Termux `qemu-system-x86-64-headless` 1:11.1.3 for aarch64, plus runtime libraries from the Termux package repository.
- Modifications: the QEMU executable and its bundled libraries were renamed to unversioned `lib*.so` names, and their `DT_NEEDED` / `DT_SONAME` entries were patched in place so Android's package installer can extract and load them from `nativeLibraryDir`. No QEMU source code was modified.
- Source offer: QEMU 11.1.3 source is available from https://download.qemu.org/ and https://gitlab.com/qemu-project/qemu. Termux packaging patches are available from https://github.com/termux/termux-packages. A written offer to provide the exact corresponding source on request is included in `native/ENGINE_PROVENANCE.md`.

## SeaBIOS / VGA BIOS

- SeaBIOS and `vgabios-stdvga.bin`, `kvmvapic.bin`, and QEMU keymaps are taken from the matching Termux `qemu-common` 1:11.1.3 package.
- Licenses: SeaBIOS is LGPL-3.0 (with GPL-2.0 parts); VGA BIOS is LGPL-2.1; keymaps are GPL-2.0. See the QEMU source tree `pc-bios/` for details.
- Source offer: same QEMU source URLs above.

## libc++_shared.so

- From Termux `ndk-multilib` 30, which packages the Android NDK sysroot.
- License: Apache-2.0 with LLVM exceptions.

## Other runtime libraries

The bundle includes 68 shared libraries from Termux packages (glib, gnutls, nettle, libgcrypt dependencies, curl, SDL-adjacent audio libraries, spice, etc.). Each retains its upstream license. Package names, versions, and checksums are listed in `native/ENGINE_PROVENANCE.md`. Corresponding sources are available through the Termux package repository and upstream projects.

## Material Design icon paths

- Source: Google Material icons (Apache-2.0).
- Usage: path data in `app/src/main/res/drawable/ic_*.xml`.
- Modifications: recolored at runtime; no other changes.

## Android SDK build tools

- Used at build time only (`aapt2`, `d8`, `zipalign`, `apksigner`).
- Not redistributed in the APK.

## Android framework

- Platform APIs under the Android SDK license. No AndroidX libraries are included.

## KANG

- No code, branding, icons, or proprietary resources from KANG are used. The project is inspired only by its publicly documented product concept.

## Application license

Apache-2.0. See `LICENSE`.
