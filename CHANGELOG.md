# Changelog

## 1.0.1

- Publish the module with English-only resources and documentation.
- Add portable SDK/Termux builds, policy tests, and APK alignment.
- Add GitHub Actions builds and signed tag-based releases with checksums.
- Preserve the storage policy and signing identity verified in 1.0.0.

## 1.0.0

- Separate ordinary apps' APK installation authorization from installer OBB access.
- Preserve privileged installers, system UIDs, and unrelated storage modes.
- Support application UIDs across users.
- Verify isolation after reboot on a Pixel 10 Pro Fold running Android 17.
