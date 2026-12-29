## MixTracker v2.2.3 - authentic One UI 8 colours & stability polish

### One UI 8 Design
- **Authentic One UI 8 bottom sheet colours.** Removed the forced `backgroundTintList` override on the Add / Edit Concrete Mix sheet so `SemBottomSheetDialogFragment` renders the native One UI 8 surface, blur, and theme colours cleanly on every Samsung and Android device.
- **Unified One UI 8 tokens across the app.** Aligned the app theme, sheet dividers (`?seslDialogDivderColor`), form inputs, quick-date chips (with native ripple feedback), spinners, and status colours directly with `tribalfs/oneui-design` (`oui_des_*` and `sesl_*`) tokens.
- **Improved card action touch targets.** Enlarged share, edit, and delete buttons on batch cards to `44dp`.

### Stability & Functionality
- **Preserved tab & filter state.** Active section tab (`Samples` / `Date calculator`), filter tab, and pending notification highlight survive activity recreation.
- **Fixed FAB visibility on Date Calculator.** Exiting search mode when switching to the Date Calculator no longer shows the `+` button over the calculator.
- **Midnight status badge refresh.** Batch cards now rebind automatically when the date rolls over past midnight so `Today!`, `Tomorrow`, and countdown pills stay accurate.
- **Reliable notification rescheduling.** Rescheduling after settings changes now runs on the application scope so navigating back immediately cannot cancel it; `BootReceiver` is also hardened with `SupervisorJob` and exception handling.
- **Safer in-app updates.** Prevented overlapping update checks in `AboutActivity`, guarded post-download UI against destroyed activity state, and added cancellation checks with partial APK cleanup in `AppUpdateManager`.

## MixTracker v2.2.2 - the sheet surface is fixed

### Fixed
- **The add / edit sheet has one solid colour on every device.** The sheet surface is pinned to the values measured from the approved screenshots: `#252528` in dark mode and `#FCFCFF` in light mode. It no longer comes from the device's One UI theme colours, and nothing translucent shows through it, so the sheet looks the same on any phone.

No other changes: the sheet structure, the form and the enter / exit animation are exactly as in 2.2.1.

## MixTracker v2.2.1 - One UI 8 sheet, fixed rough edges

### The add / edit sheet, rebuilt on the One UI 8 library
- **The sheet is the library's own now.** It extends the One UI design library's `SemBottomSheetDialogFragment` and uses its layout pieces: the drag handle, the sheet title style, the header divider, the transparent `Cancel | Save` bar, the library's text field and spinner styles, and its enter/exit motion. The hand-written animation and the custom sheet theme are gone.
- **The form scrolls inside the sheet** while the title and the two actions stay where they are.
- **The chosen pouring date survives rotation**, and the sheet still saves afterwards.

### Date calculator and empty state
- **Swiping up inside the Date calculator** collapses the header the same way the samples list does, and the form keeps what you typed when the screen is recreated.
- **The empty state is text only**, with no launcher icon, and it stays centred while the header expands and collapses.

### Fixed
- **Notification settings now reschedule with the value you just picked.** The reminder rebuild ran before the new switch value was saved, so it worked from the old one.
- **Tapping a crushing reminder opens that mix.** The notification already carried the mix id; the app now reads it, switches to the samples list, clears the filter and opens the sheet.
- **Search mode ends when you move to the Date calculator**, and the search action disappears from the toolbar; coming back to the samples list brings the + button back.
- **The Today / Upcoming filters no longer go stale** if the app stays open past midnight.
- **The update download dialog can't leak its window**, and the app asks for the install permission when it is missing instead of failing silently.
- **Turning the 56-day schedule on refreshes the rows**, not the whole list.

## MixTracker v2.2.0 - new name, new package

### Changed
- **The app is now MixTracker.** The name on the home screen, in the About screen and in the repository.
- **New package name, `com.stardust.mixtracker`.** Android treats this as a different app, so 2.2.0 does not install over an older version. Uninstall the old app first: anything saved inside it is removed with it.

### One UI add / edit sheet
- **The Cancel / Save bar matches One UI.** The two actions are plain text on the sheet surface, full width, with a thin divider above the bar and a thin divider between the two actions. Save is One UI blue, Cancel uses the primary text colour.
- **Values use the primary text colour** and labels stay secondary, with no blue anywhere except the primary action.
- **The sheet opens and closes with the One UI bottom sheet motion.**

## Concrete Tracker v2.1.5 — One UI sheet, Date calculator tab

### New
- **Date calculator tab.** A second tab next to the samples list: pick a reference date, type a number of days (or tap 7 / 28 / 56), and the target date appears immediately. A second mode, *Days In Between*, shows the gap between two dates.
- The section switcher uses the One UI library's own segmented control (`FloatingActionBar`), with the sliding pill; the calculator's two modes use the One UI sub-tab style.
- **New app icon.** The concrete cube with the calendar badge, used exactly as supplied. It ships as an adaptive icon on Android 8+ (background and foreground layers) with the plain PNG below that.

### One UI fixes to the add / edit sheet
- **Today / Yesterday now show the selection.** The chosen quick date is drawn as a filled One UI blue pill with white text, and it follows the date picker: pick today and *Today* lights up, pick yesterday and *Yesterday* does, pick any other date and neither is filled.
- **Cancel / Save match One UI.** The two filled buttons are gone. The sheet now has a floating rounded action bar with an equal-width *Cancel* and *Save*, a thin divider between them, and the primary action in One UI blue.
- **Sheet colours follow One UI.** Fields are the One UI form pattern: a small secondary label, the value, and a thin divider underneath, on the One UI sheet surface, in both light and dark mode.
- **Sheet motion is the library's own.** The sheet uses the One UI bottom sheet theme and its enter/exit animation, and dragging it down dismisses it with the same motion.

### Notes
- The sheet is still the same `SemBottomSheetDialogFragment` from the One UI design library, so it inherits the library's sheet surface, corner radius and scrim.
- No data or database changes: existing samples and reminders are untouched.

## Concrete Tracker v2.1.4 — Startup crash fixed

### What's Fixed
- **The app opens again.** 2.1.0 – 2.1.3 crashed the moment they launched: the main screen died while it was still being built, before anything was drawn.
- **Why:** the empty-state `NestedScrollView` carried `android:nestedScrollingEnabled="true"` in `activity_main.xml`. The framework applies that attribute from inside the `View` constructor, so it called `setNestedScrollingEnabled()` before `NestedScrollView`'s own constructor body had created its nested-scrolling helper. The One UI `NestedScrollView` reads that helper field directly, so the call threw `NullPointerException` and took the activity down. It was never an R8 or minification problem; it failed the same way in any build type.
- **The fix:** the attribute is gone from the layout, and nested scrolling is switched on in code once the view exists (`MainActivity.setupEmptyStateTranslation`).
- **Release builds are now smoke-tested:** a new workflow, `Emulator smoke (release APK)`, builds the R8 release APK, installs it on an Android emulator, launches it, and fails unless `MainActivity` is the resumed activity with the main screen laid out. It runs on every push to `main`.

No feature changes in this release.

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
