# Seaside Showcase — v1.2 shell patch

## Round 2 shell (N-1 … N-7)

- **N-1** Screens no longer cut: Overview ⇄ Gallery is one `AnimatedContent` transition, 400 ms (`Dur.EMPHASIZED`), one curve (`Ease.Emphasized`), matched 10 %-width slides in and out, equal-duration cross-fade. The 60 ms enter delay, the enter `scaleIn(1.02)` and the mismatched exit curve that made the swap read as two events are gone. Predictive-back preview on Gallery reuses the same layer (`scale 1→0.92`, `tx 0→24dp`, radius 0→16dp).
- **N-2** Card corner radius is applied once, inside the hero layer (`top 24→0`, `bottom 28→0` as the morph fraction runs), `clip = true` on the same `graphicsLayer`; the outer `.clip()` that left a square frame behind the rounded photo is removed.
- **N-3** Detail top bar: `windowInsetsPadding(WindowInsets.statusBars)` + a 56 dp row + a 48 dp `IconButton`, so the back target sits below the status bar and presses with its own 0.92 spring.
- **N-4** No window bar colour is ever set. `enableEdgeToEdge(SystemBarStyle.auto(TRANSPARENT, TRANSPARENT))`, `setDecorFitsSystemWindows(false)`, and the two contrast-enforcement flags cleared on `onResume` (API ≥ 29). `themes.xml` carries no `statusBarColor` / `navigationBarColor`; grep = 0 hits. Bars stay transparent after leaving the card.
- **N-5** Sheet drag is one `Animatable<Float, AnimationVector1D>` in px: `snapTo` while dragging (1:1), `animateDecay(exponentialDecay(0.9))` above 400 px/s, then `Springs.smooth()` to the nearest stop (35 % threshold). The handle is now driven *by the fraction* (24→40 dp, 0.40→0.85 alpha) and no longer swallows the drag with a child `clickable`.
- **N-6** Motion audit: the only new animation is the skeleton shimmer, a single gradient sweep at 1200 ms, no blur, no per-frame allocation of bitmaps; all other motion reuses the existing `Dur` / `Ease` / `Springs` tokens.
- **N-7** Predictive back is wired through one helper (`Animatable.predictiveBackHandler`): preview and commit write the same Animatable, so the release frame cannot snap back. Coverage: Gallery→Overview, detail card, detail sheet, share sheet, postcard.

## Round 2b — device feedback

- **Back during the card morph** no longer drops to the launcher. While `interactive == false` a plain `BackHandler` reverses the same `progress` Animatable to 0 and closes; while `closing == true` a second `BackHandler` swallows the event so nothing reaches the system inside the 240 ms exit window. Verified on device b2448ae: tapped a card, pressed back 260 ms into the morph — `mCurrentFocus` stayed `com.seaside.showcase/.MainActivity`, pid unchanged.
- **Undo snackbar never dismissed itself.** Material3 defaults an action snackbar to `SnackbarDuration.Indefinite`; the root host now always passes `SnackbarDuration.Short` (and gives non-action toasts a dismiss action). Nothing can pin the banner any more.
- **Gallery switch felt disconnected.** Replaced the asymmetric enter (60 ms fade delay + 1.02 scale) with a symmetric 400 ms cross-fade and equal 10 %-width slides; the entering screen no longer scales, so the two screens move as one sheet.
- **Cold start placeholder.** New `ui/shell/Skeleton.kt`: 44 dp segment row, hero block at the real `heroHeight`, title/meta lines, two 88 dp thumbnail rows — same geometry as the overview — filled with a 1200 ms shimmer sweep, held 1250 ms, then cross-faded out over `Dur.BASE`. State is `rememberSaveable`, so a rotation never replays it and only a process start shows it.

## Performance (measured, not claimed)

- Debug build: `assembleDebug` clean, exit 0.
- Install + cold start on MI 6 (SD 835, 1080×1920, 60 Hz, Android 15): placeholder visible at +0.7 s, overview complete at +2.7 s (includes first-frame JIT warm-up; steady-state launches land at ~1.5 s).

## Regression

- Screens, tokens, fixtures and file layout untouched; only the shell changed.
- Screenshots: `_shots_v12/shot_card_mid_open.png`, `shot_detail.png`, `shot_overview_to_gallery.png`.
