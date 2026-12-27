## Concrete Tracker v2.1.3 — Release-key signing

### What Changed
- **Signed with the release key**: the published APK is now signed with the app's own release key (`CN=Morphe`) instead of the Android debug key, so Android treats it as a normal update of the same app.
- **Signature checked before publishing**: the release workflow reads the certificate out of the built APK and stops unless the signer is `Morphe` and the certificate SHA-256 fingerprint is `0a8b609561f299eaba4518c57e558d506e3991bd0ac551cc167716241adad55f`.
- **SHA-256 checksum file**: every release now ships `Concrete-Tracker-v<version>.apk.sha256` next to the APK.
- No app code changed in this release.

### Installing over 2.0.0 – 2.1.2
Those builds were published with the debug key, so Android refuses this one as an update ("App not installed"). Uninstall the old build once, then install 2.1.3. Samples live in a local database on the phone: share or copy the report you need before uninstalling.

## Concrete Tracker v2.1.2 — R8 Compatibility Fix for One UI 8 & SESL8

### What's Fixed
- **Fixed R8 Release Startup Crash**: Added full R8/ProGuard keep rules for Samsung SESL8 reflection (`androidx.reflect.**`, `sesl*`/`sem*` members, `CoordinatorLayout.Behavior`, `ViewModel`/`AndroidViewModel`, `ListenableWorker`) and `res/raw/keep.xml` so R8 resource shrinking never strips dynamically loaded One UI resources.
- **Rock-Solid Main Screen**: Simplified `MainActivity` to use standard `FloatingActionButton` with smooth scroll-hide behavior and direct `AppBarLayout.OnOffsetChangedListener` empty-state centering.
- **Small R8 APK Size**: Keeps full R8 code minification and resource shrinking enabled.
