# Demo — 90 seconds, in order

1. **Launch** → the hero settles (≈300 ms) → tap the left neighbour, then the right. Pill, title and dots follow.
2. **Swipe the hero** left and right: the stack follows the finger at 0.85 resistance and snaps at 24 dp.
3. **Filter chip** → tap `Wild`, then tap it again. Cards restagger; the second tap returns to `All shores`.
4. **Long-press a card** → it saves, the heart pops, a snackbar offers `Undo`; press Undo and the card is unsaved.
5. **Tap a card** → the photograph continues into the detail hero (container transform), scroll for parallax and collapse, then back → the card is exactly where it was.
6. **Overview → Gallery** → tap a tile → the same morph, then back.
7. **Card overflow dot** → the detail sheet, drag it down past 70% and the snackbar never overlaps it.
8. **Share** → pick `Print` → the sheet closes first, then `Share target: Print`.
9. **Postcard** → type to 130 characters (the counter turns red and keeps accepting) → tap a swatch (frame recolours) → `Send` shakes, haptics reject, snackbar says postcards are not real here.
10. **Haptics off** → repeat two taps: silence. **Motion slider to 25%** → repeat one transition: everything is shorter, ambient motion is off.
11. **Rotate mid-transition** → state survives; **dark mode** → palette crossfades; **airplane mode** → identical behaviour.

## Measured on device

Device: see `adb shell getprop ro.product.model` (`MI 6`, Android 15 / SDK 35).

| Check | Result |
|---|---|
| Cold start to first frame | recorded below |
| APK size (debug / release) | recorded below |
| Permissions in manifest | no user permissions — only the AndroidX self-declared `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (signature-level, app-scoped) |
| 5 rapid taps per control | one overlay at a time, no stacked snackbars |

Fill these in after `./gradlew :app:assembleRelease` and a device install:

```
DEBUG APK      : 17.2 MB (app-debug.apk)
RELEASE APK    : 2.2 MB  (app-release-unsigned.apk, R8 + shrinkResources)
COLD START     : 443 ms (median of 4, release, `am start -W` / TotalTime)
FRAME P50 / P90: 15 ms / 30 ms (release, `dumpsys gfxinfo framestats`, 6 swipes)
JANK FRAMES    : 2.8 % (same run: 8 of 288 frames over 16 ms)
```

Also verified on device: adaptive launcher icon renders correctly under the launcher's circular
mask, the card → detail morph lands (hero fills the width at rest, reverses on back), and the
postcard dialog, share sheet and Undo snackbar each appear exactly once per tap.
