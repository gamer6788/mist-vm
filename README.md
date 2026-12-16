# Mist VM

Android-in-Android device container. Runs any APK in an isolated virtual phone with editable device identity.

## Features (v1.0.0)
- Create multiple virtual phones
- Edit device identity (brand, model, Android version, IMEI, MAC, Android ID, serial, fingerprint)
- Install any APK inside a virtual phone
- Clone a phone with fresh identity
- Built-in self-updater (pulls from GitHub Releases)

## Build
Push to `main` → GitHub Actions builds APK.
Tag `vX.Y.Z` → workflow creates a release with the APK attached.
Installed apps auto-detect updates and prompt to install.
