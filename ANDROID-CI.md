# Android release APKs

The release workflow builds three Android Rust core artifacts and the other native targets first. Android APK packaging and the iOS FAT library job then run in parallel. The APK job downloads the three existing native artifacts into the app's jniLibs directories; it never rebuilds Rust.

A successful main release publishes RoVS-arm64-v8a.apk, RoVS-armeabi-v7a.apk, RoVS-x86_64.apk and RoVS-universal.apk together with all existing core and server assets. The APK job verifies the native ELF architecture, checks the exact core bytes in each APK, verifies APK signatures, and rejects incomplete packages.

Configure the repository Actions secrets KEYSTORE_BASE64 (base64 of the existing release keystore), KEYSTORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD. Use the same release key for every version to retain update compatibility. Missing signing configuration stops the release instead of silently publishing a debug-signed stable app. PRs build separately identified debug APKs and do not publish stable releases. No private key is checked in; the runner's temporary copy is removed after use.
