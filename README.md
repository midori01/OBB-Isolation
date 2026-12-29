# OBB Isolation

[![Build and release](https://github.com/midori01/OBB-Isolation/actions/workflows/build.yml/badge.svg)](https://github.com/midori01/OBB-Isolation/actions/workflows/build.yml)

An LSPosed module that separates permission to install APKs from the installer
storage view that exposes other applications' `Android/obb` directories.

Android can grant an application an installer storage view when the user allows
it to install unknown apps. OBB Isolation returns that application to the normal
storage view while preserving its APK installation authorization.

## Install

1. Download the signed APK from [Releases](https://github.com/midori01/OBB-Isolation/releases).
2. Install the APK and enable **OBB Isolation** in LSPosed.
3. Verify the fixed **System Framework** scope, then reboot.

The scope is static: LSPosed cannot add or select other applications. The module
can still be enabled or disabled as a whole.

The module applies to ordinary applications across users. Individual apps do not
need to be added to its LSPosed scope. To undo the policy, disable the module and
reboot.

Android 12 or newer and an LSPosed build implementing modern Xposed API 102 are
required. Older legacy-only frameworks are not supported. Runtime compatibility
also depends on the ROM exposing the expected storage-service methods and LSPosed supporting them.
Verified on a Pixel 10 Pro Fold running Android 17 with LSPosed 2.2.1.
Other ROMs and Android versions have not been verified.

## Behavior

- Ordinary apps retain permission to request APK installation and self-updates.
- That permission no longer grants access to other applications' OBB directories.
- Apps holding the privileged `android.permission.INSTALL_PACKAGES` permission
  retain their installer storage view.
- System, isolated, and SDK sandbox UIDs are left unchanged.
- Root operations and unrelated mount modes are left unchanged.

Third-party file managers or game installers that write OBB files for other apps
lose that access through their ordinary application identity. Operations actually
performed as root remain outside this policy. Granting an app root access does not
make every operation in that app run as root.

The module does not remove directories, revoke the install app-op, or modify
application detection results. It is not a general filesystem isolation system:
other special access paths and additional privileges are outside its scope.

## Implementation

The module declares `staticScope=true` in `META-INF/xposed/module.prop` and lists
only `system` in `META-INF/xposed/scope.list`. It uses the modern API 102 module
entry and system-server lifecycle callback, with no legacy entry.

The module runs in `system_server` and hooks
`StorageManagerService.getMountModeInternal(int, String)`. When Android returns
`MOUNT_MODE_EXTERNAL_INSTALLER` for an ordinary app without privileged installation
permission, it substitutes `MOUNT_MODE_EXTERNAL_DEFAULT`. On ROMs that merge this
method into its caller, such as One UI 7, it hooks
`StorageManagerInternalImpl.getExternalStorageMountMode(int, String)` instead.

Mount-mode constants are read at runtime. The local storage-service caller is
deoptimized to prevent ART inlining from bypassing the hook. Both process startup
and MediaProvider use this storage decision. Unsupported method layouts preserve
the original behavior and produce an LSPosed error log.

## Build

Requirements: Bash, JDK 17 or newer, Python 3, zip, Android SDK Platform 34 or newer,
and Android SDK Build Tools. CI uses Platform 34 and Build Tools 35.0.0. The module
uses public SDK types at compile time and resolves internal services at runtime.
The target SDK version remains declared separately in `AndroidManifest.xml`.

On Linux with the Android SDK installed:

```sh
export ANDROID_HOME=/path/to/android-sdk
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-34" "build-tools;35.0.0"
export OBB_BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
bash build.sh debug
```

In Termux, install native versions of `aapt2`, `d8`, `zipalign`, and `apksigner`,
keep them on `PATH`, and leave `OBB_BUILD_TOOLS` unset. Point `OBB_ANDROID_JAR` at an
SDK `android.jar` if it is not at `$ANDROID_HOME/platforms/android-34/android.jar`
(or `$HOME/android-sdk/platforms/android-34/android.jar`). Do not run the Linux
SDK's native build-tool executables directly on Android.

Outputs are written to `dist/`. `bash build.sh unsigned` produces only the aligned
unsigned APK. Every build runs the UID and mount-policy tests first. The pinned
libxposed API 102.0.0 is downloaded from Maven Central, verified against its SHA-256
digest, and used only at compile time. It is not packaged in the APK. A build check
verifies the packaged static scope, entry superclass, and absence of API classes.
Android SDK binaries are not distributed in this repository.

For release signing, export `OBB_KEYSTORE`, `OBB_KEY_ALIAS`, `OBB_STORE_PASSWORD`,
and `OBB_KEY_PASSWORD`, then run `bash build.sh release`. Never commit a signing
keystore. Debug builds use a separate local debug key and cannot replace an
installed official release without uninstalling it first.

## GitHub Actions and releases

Pushes to `main`, pull requests, and manual workflow runs compile the module,
execute policy tests, and upload a debug APK with a SHA-256 checksum. These builds
have no access to the release signing secrets.

A pushed `v*` tag also signs the APK and publishes a GitHub Release with the APK
and its checksum. The tag must exactly match `v` plus the manifest's
`android:versionName`. Release signing does not fall back to a debug key.

Configure these repository Actions secrets before publishing a tag:

| Secret | Value |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded release keystore |
| `RELEASE_KEY_ALIAS` | Signing key alias |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_PASSWORD` | Signing key password |

To publish a version, update `versionName` and increment `versionCode` in
`AndroidManifest.xml`, update `CHANGELOG.md`, commit the changes, then push the
commit and matching tag:

```sh
git push origin main
git tag v1.1.1
git push origin v1.1.1
```

Official releases retain the original signing identity, including compatibility
with the locally installed 1.0.0 build.

## Validation

The policy tests cover ordinary and secondary-user apps, privileged installers,
system/isolated/SDK-sandbox UIDs, invalid UIDs, and unrelated mount modes.

With the 1.0.x legacy entry, after reboot on the tested Pixel, the module loaded,
the installation app-op remained allowed, and Duck Detector no longer had the `ext_obb_rw` group. The
previously detected application's data and OBB directories still existed, and
the detector no longer reported it with directory-deletion automation disabled.
End-to-end installation of an in-app update has not yet been verified. Version
1.1.0 retains the policy but uses the modern module lifecycle; the new entry must
be verified again after reboot.

To verify your device, keep the test directories present and disable any cleanup
automation. Check directory access, the app's own storage, and installation of a
downloaded APK. LSPosed logs include `OBB Isolation` with `enabled` and, when first
applied, `restricted installer storage`.

## License

[MIT](LICENSE).
