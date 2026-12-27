## Concrete Tracker v2.1.2 — R8 Compatibility Fix for One UI 8 & SESL8

### What's Fixed
- **Fixed R8 Release Startup Crash**: Added full R8/ProGuard keep rules for Samsung SESL8 reflection (`androidx.reflect.**`, `sesl*`/`sem*` members, `CoordinatorLayout.Behavior`, `ViewModel`/`AndroidViewModel`, `ListenableWorker`) and `res/raw/keep.xml` so R8 resource shrinking never strips dynamically loaded One UI resources.
- **Rock-Solid Main Screen**: Simplified `MainActivity` to use standard `FloatingActionButton` with smooth scroll-hide behavior and direct `AppBarLayout.OnOffsetChangedListener` empty-state centering.
- **Small R8 APK Size**: Keeps full R8 code minification and resource shrinking enabled.
