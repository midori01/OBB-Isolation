# Changelog

## 1.1.1

- Support One UI 7, which merges `getMountModeInternal` into its caller.

## 1.1.0

- Fix the scope to System Framework; other apps cannot be selected.
- Migrate module loading and hooking to modern Xposed API 102, now required.
- Keep the existing storage restriction policy and official signing identity.
- Verify static scope metadata and compile-only API exclusion during builds.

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
