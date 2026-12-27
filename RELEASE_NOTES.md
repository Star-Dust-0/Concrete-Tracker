## Concrete Tracker v2.1.0 — Authentic One UI 8 Polish

### What's Improved
- **Authentic One UI Toolbar Menu**: Moved **Settings** into the 3-dot overflow submenu directly above **About**, keeping the top bar clean and faithful to Samsung One UI guidelines.
- **Centered Empty State (`AppBarAwareYTranslator`)**: Wrapped the empty state in a `NestedScrollView` with One UI's `AppBarAwareYTranslator` so it stays perfectly centered in the visible viewport without overlapping the `+` button.
- **Smooth Collapsing Header on Swipe**: Swiping up anywhere on the empty state or mix list now smoothly collapses the expanded One UI header (both on the main screen and in Settings).
- **One UI Scroll-Aware FAB & 26dp Cards**: Upgraded to `ScrollAwareFloatingActionButton` (auto-hides while scrolling and during search) and authentic 26dp One UI rounded cards.
