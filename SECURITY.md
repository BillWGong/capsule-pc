# Security

## Model

- No account, no telemetry, no ads, no network permission.
- No storage permission: images enter through the Storage Access Framework and are copied into app-private storage.
- QEMU is a child process. Its display (VNC) and control (QMP) endpoints are unix sockets in `filesDir/run`, never TCP, never exposed to the LAN.
- Guest networking is disabled (`-net none`) by default, especially for old Windows guests.
- Passport files exclude filesystem paths, personal files, and image bytes.
- The app never executes binaries from writable app data. An engine must be packaged as a native library.

## Engine risk

A future engine build executes a large GPL-2.0 codebase with access to app-private VM files. Treat engine upgrades as security-sensitive: pin commits, verify checksums, review patches, and publish the source used for each release.

## Reporting

Open a private security advisory on the repository (or contact the maintainer listed in the release notes). Do not open a public issue for exploitable problems. Include steps, affected version, and device details.

## Supported versions

Only the latest alpha is supported until a stable release exists.
