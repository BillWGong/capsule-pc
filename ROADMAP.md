# Roadmap

## 0.2 — Engine bring-up

- Reproducible arm64-v8a QEMU/TCG build, pinned source commit, GPL notices.
- SeaBIOS packaging and verified BIOS discovery.
- Windows XP boot on a physical arm64 device; publish the real log and screen recording.
- Fix display/input issues found on hardware.

## 0.3 — Usability

- Snapshots and restore.
- Shared folder through a QEMU virtio-9p or FAT image (opt-in, off by default).
- Performance overlay: guest resolution, frame rate, host memory.
- Better soft keyboard (modifier row, sticky Ctrl/Alt).

## 0.4 — Systems

- Verified Windows 7 and Windows 10 configurations, only after real tests.
- Freely redistributable Linux image with checksum and one-tap setup.
- Resumable downloads with signature/checksum verification.

## 0.5 — Community

- DeviceDB fed by pull requests containing real test records.
- Compatibility matrix with evidence links.
- Reproducible release builds and stable signing.

## Non-goals

- Running Windows applications without a full guest OS.
- Claiming KVM acceleration for x86 guests on ARM phones.
- Redistributing proprietary system images or activation tools.
