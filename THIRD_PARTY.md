# Third-party notices

## QEMU

- Project: https://www.qemu.org/
- License: GPL-2.0
- Status in 0.1.0-alpha: **not bundled**. No QEMU binary or source is distributed in this repository. The app contains an integration layer that expects a separately built engine. When the engine ships, its exact source commit, patches, and license text will be added here and in the APK notices.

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
