# 旧版 README（留档）

> 这份是 2026-12 之前那个阶段的 README，描述的是 1.x 的展示项目（只有六张海岸照片、零网络、I-01…I-28 交互对照表），和现在的 5.3 已经不是同一个东西。原封不动搬到这里留个记号，新的说明看仓库根目录的 `README.md`。

---

# Seaside

A presentation-grade Android showcase: six bundled coastal photographs, English only,
zero permissions, zero networking, and motion treated as the product.

Kotlin · Jetpack Compose · Material 3 · one Activity · one saveable state holder.

---

## Build

```bash
./gradlew :app:assembleDebug
./gradlew :app:installDebug        # adb device required
./gradlew :app:assembleRelease     # R8 + resource shrinking
```

Requirements: JDK 17, Android SDK Platform 34 (matches the SDK installed on this machine),
Build-Tools 34.0.0. `local.properties` points at the SDK.

`compileSdk` / `targetSdk` are **34** rather than 36 because this machine only has
`platforms;android-34`. Moving to 36 is a two-line change in `app/build.gradle.kts`
after `sdkmanager "platforms;android-36" "build-tools;36.0.0"`; no source change is needed.

## Build status (verified on device)

Built with Gradle 8.11.1 + JDK 17, installed on a Xiaomi Mi 6 (SDK 35).

| Build | Result | Size |
|---|---|---|
| `:app:assembleDebug` | BUILD SUCCESSFUL | 17.2 MB (`app-debug.apk`) |
| `:app:assembleRelease` | BUILD SUCCESSFUL, R8 + shrinkResources | 2.2 MB (`app-release-unsigned.apk`, re-signed with the debug key for the device run) |

Cold start (`am start -W`, release, median of 4): **443 ms**.
Scroll frame times (`dumpsys gfxinfo framestats`, release): median **15 ms**, P90 **30 ms**, janky **2.8 %**.
Manifest permissions: none. The only `uses-permission` in the merged manifest is
`<package>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, which AndroidX declares itself —
a self-scoped, signature-level permission, not a user-visible one.

## Screen inventory

| Surface | File | What it is |
|---|---|---|
| Overview | `ui/overview/OverviewScreen.kt` | Launch destination: hero stack, tagline, mode switch, filter rail, sticky section header, card list, settings cluster, credit |
| Gallery | `ui/overview/GalleryGrid.kt` | Two-column staggered grid of the same six photographs, swapped by the mode switch |
| Detail | `ui/detail/ShoreDetailScreen.kt` | Full-surface overlay: photo continues from the tapped card into a collapsing hero, metrics, Save/Share, previous/next, back reverses the morph |
| Detail sheet | `ui/components/DetailSheet.kt` | Modal bottom sheet opened from a card's overflow dot; drag follows the finger |
| Share sheet | `ui/components/ShareSheet.kt` | Six fake destinations; the sheet closes before the snackbar appears |
| About dialog | `ui/components/AboutDialog.kt` | Top-bar overflow entry |
| Postcard dialog | `ui/components/PostcardDialog.kt` | Mock composer: live counter, recolouring frames, a Send that refuses |

## Design system

- `ui/theme/Color.kt` — the only place raw `Color(0x…)` values exist, light and dark.
- `ui/theme/Type.kt` — one family (platform sans-serif), the exact scale from the spec.
- `ui/theme/Tokens.kt` — photo pipeline: one pre-allocated `ColorFilter` (92% saturation, +4% contrast), one scrim brush.
- `ui/theme/Shape.kt` — radii and the 4…56 dp spacing scale.
- `ui/motion/Motion.kt` — duration tokens (100/150/240/400/560/800 ms), three easing curves, three spring specs, and a `Motion` object that multiplies every duration by the user's intensity, clamps to 80…720 ms, and collapses to a 100 ms fade when the system animator scale is 0.

## Interaction map (I-01 … I-28)

Every row below has a live implementation in this project.

| ID | Where |
|---|---|
| I-01 · I-02 · I-03 · I-04 | `HeroStack.kt` — tap neighbours, drag with 0.85 resistance and 24 dp snap threshold, long-press scales to 1.03 and shows a snackbar, dots jump with a spring |
| I-05 | `ModeSwitch.kt` — spring thumb, crossfading labels; the content swap is a 240/150 ms crossfade in `SeasideApp.kt` |
| I-06 · I-07 | `FilterChipRail.kt` — single-select, re-select deselects to All shores, long-press shows a self-dismissing count popup |
| I-08 | Overview sticky header text button → `Showing all six shores.` |
| I-09 · I-20 | Card tap → detail overlay morph; back reverses the same geometry |
| I-10 · I-11 · I-12 | `ShoreCard.kt` — long-press saves with `LongPress` haptic, heart pops, snackbar with a working Undo; a swipe over 40% slides out and springs back with a rejected wobble |
| I-13 · I-14 | `SettingsCluster.kt` — the switch really gates every haptic call; the five-stop slider really rescales every duration, with a ticking haptic per stop and a wave icon bobbing at the chosen amplitude |
| I-15 | `GalleryGrid.kt` — tile tap → the same detail morph |
| I-16 · I-17 | `ShoreDetailScreen.kt` — Save morphs label + icon with a bounce; Share opens the sheet |
| I-18 | detail hero — `translationY = -scroll * 0.5`, scale to 1.08, top-bar title alpha driven by one fraction |
| I-19 | detail previous/next buttons wrap around the list, cross-slide + fade |
| I-21 | `SeasideApp.kt` — `ExtendedFloatingActionButton` collapses past 120 px of scroll |
| I-22 · I-23 · I-24 | `PostcardDialog.kt` |
| I-25 | top-bar overflow → About |
| I-26 | `Theme.kt` — 320 ms crossfade of background, surface, surfaceVariant, primary |
| I-27 · I-28 | `SeasideState` saver + one-overlay gate with a 250 ms debounce |

## Adaptive behaviour

- Hero height: `min(380 dp, 0.46 × screen)`; 320 dp under 360 dp width.
- Detail hero: `min(440 dp, 0.62 × screen)`.
- Font scale 2.0: typography is sp-based, cards are fixed-height by spec (236 dp) and the type block ellipsizes rather than clipping.
- Reduced motion: `LocalMotionDurationScale` is read in `Theme.kt`; with animations off every spec becomes a 100 ms fade and all ambient motion stops.

## Known deviations from the brief (each deliberate)

1. **No `SharedTransitionLayout`.** The card → detail transform is implemented with a `graphicsLayer` morph driven by one `Animatable` progress: the hero photo starts at the card's measured bounds (scale = card width / hero width, translation to the card centre) and lands at 1.0 / 0.0. It is continuous and reversible, and it is deterministic (no shared-key collisions between the card list and the grid).
2. **Navigation is a hand-rolled state stack** (`SeasideState` + a detail overlay), which Section 7.1 explicitly allows. Predictive back is honoured through `BackHandler`, which plays the reverse morph instead of a default slide.
3. **Mode switch** crossfades the two surfaces (240 ms in / 150 ms out) instead of morphing three photos between a list and a grid; the photographs remain the same objects on both surfaces, but a per-photo shared-bounds path would require the shared-transition API above.
4. **`compileSdk 34`** per the SDK available locally (see Build).
5. **No bundled Inter.** The spec allows system default `FontFamily.SansSerif` rather than shipping a font binary; the app uses one family everywhere.
6. **Images use `painterResource`, not Coil.** All six photographs are bundled `drawable-nodpi` resources, so there is literally no image loader and no networking library in the dependency graph (acceptance item 49).

## Assets

Six photographs generated for this demo (northern-Atlantic cliffs, wet sand, long horizon, foam,
heavy surf, blue-hour lighthouse), WebP quality 82, 1200 × 1600, **0.97 MB total**:

`app/src/main/res/drawable-nodpi/shore_01.webp … shore_06.webp`

Launcher icon is a layered adaptive icon: gradient **background**, wave-mark **foreground**,
and a **monochrome** layer for themed icons (`mipmap-anydpi-v26`, `mipmap-anydpi-v33`).
All three layers are 108 dp vectors with the artwork inside the 66 dp safe zone, so the launcher's
circle / squircle / rounded-square masks never clip the sun or the foam.

## Benchmarks

`benchmark/` is a `com.android.test` module with `StartupBenchmark` (cold start, 10 iterations)
and `ScrollBenchmark` (fling the card list, 10 iterations), plus `BaselineProfileGenerator`.
A hand-authored `app/src/main/baseline-prof.txt` ships so AGP applies a profile immediately;
run `:benchmark:generateBaselineProfile` on a device to replace it with a recorded one.

Note: the hand-written profile must use plain class rules (`Landroidx/…;`) — AGP's profile
parser rejects the `HSPL` flag prefix that the ART compiler accepts in other inputs.

Measured numbers on the test device are recorded in `DEMO.md`.
