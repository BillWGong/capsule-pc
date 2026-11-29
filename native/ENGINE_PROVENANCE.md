# Engine provenance (0.1.0-alpha)

## Artifact

`native/libs/arm64-v8a/libqemu-system-x86_64.so`

- QEMU 11.1.3, Termux aarch64 build.
- Package: `qemu-system-x86-64-headless_1:11.1.3_aarch64.deb`
- Mirror: https://mirrors.tuna.tsinghua.edu.cn/termux/apt/termux-main/pool/main/q/qemu-system-x86-64-headless/
- Package SHA-256 (from Termux index): `c4aadeecb11f6869e41f40bccd3e9d05a95e03104daaffc1cf38058048164b0e`
- Interpreter: `/system/bin/linker64`; TCG/MTTCG enabled; VNC and QMP available.

## BIOS and data

From `qemu-common_1:11.1.3_aarch64.deb` (same repository, SHA-256 `4ec342d50d07a591911ec30e35b0edf61d0bc111a42fd881e53448123f807356`):

- `bios-256k.bin`, `bios.bin`
- `vgabios-stdvga.bin`
- `kvmvapic.bin`
- `keymaps/*` (34 layouts)

These are packaged under `app/src/main/assets/engine/` and extracted to `filesDir/engine` at runtime.

## Runtime libraries

- 68 arm64 libraries resolved by recursively walking ELF `DT_NEEDED` from the QEMU executable until closure. All are packaged in `native/libs/arm64-v8a/`.
- `libc++_shared.so` from `ndk-multilib_30_all.deb` (Termux package, 72,884,540 bytes).
- Sources: Termux `termux-main` repository. To reproduce, resolve dependencies from the package index, extract `data.tar.xz`, and verify the ELF closure. Package versions are pinned to the Termux index snapshot used on 2026-11-29.

## Modifications

- Versioned sonames (for example `libglib-2.0.so.0`, `libbz2.so.1.0`, `libssl.so.3`) were renamed to unversioned `lib*.so` files.
- `DT_NEEDED` and `DT_SONAME` strings were patched in place (shorter names plus NUL padding) so Android's installer extracts them and the linker resolves them from `nativeLibraryDir`.
- `libz.so.1` was mapped to the system `libz.so`.
- No QEMU source code, BIOS code, or library code was modified.

## Licenses and source offer

- QEMU: GPL-2.0. Source: https://download.qemu.org/qemu-11.1.3.tar.xz and https://gitlab.com/qemu-project/qemu.
- SeaBIOS/VGA BIOS/keymaps: LGPL-3.0 / LGPL-2.1 / GPL-2.0 as documented in QEMU's `pc-bios`.
- libc++: Apache-2.0 with LLVM exceptions.
- Other libraries retain their upstream licenses; see the Termux package metadata for each package.

Written offer: the maintainers will provide the complete corresponding source for the bundled GPL/LGPL components on request, and will publish the exact source archive with the first public release. Third-party binaries are unmodified except for the ELF name patches described above.

## Verification

- ELF closure verification: 0 unresolved libraries (excluding Android system libc/libm/libdl/liblog/libandroid/libz).
- Real device: REDMI Turbo 4 Pro, Android 17, arm64-v8a. QEMU starts, QMP connects, VNC connects at 720x400, SeaBIOS displays `No bootable device` for a blank disk.
