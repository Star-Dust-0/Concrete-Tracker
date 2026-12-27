## Concrete Tracker v2.1.1 — Crash Fix & R8 Size Optimization

### What's Fixed & Improved
- **Fixed Startup Crash**: Removed invalid `app:layout_behavior="@null"` attribute on `ScrollAwareFloatingActionButton` inside `ToolbarLayout`'s `CoordinatorLayout` that caused a startup crash in `v2.1.0`.
- **R8 Code & Resource Shrinking**: Enabled full R8 minification (`isMinifyEnabled = true`), resource shrinking (`isShrinkResources = true`), and excluded unused Camera/MLKit transitive libraries — significantly reducing the APK size while keeping all One UI 8 features intact.
- **Authentic One UI 8 UX**: Includes the overflow submenu (Settings above About), centered empty state (`AppBarAwareYTranslator`), and smooth swipe-to-collapse header.
