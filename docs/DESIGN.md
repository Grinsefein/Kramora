# Andora — Design Guidelines (Material 3 Expressive)

This is the style bible for the app. Read it before touching any UI. It defines
the color system, typography, shapes, components and motion used across Andora,
grounded in `lib/ui/theme/app_theme.dart` and the components in `lib/ui/`.

Everything here is Material 3 Expressive (M3E). The reference implementation is
`AppTheme`; the loading indicator is the official one from the
`material3_expressive_loading_indicator` package.

---

## 1. Principles

1. **Expressive beats neutral.** Smooth shapes, bold type, visible elevation,
   generous motion. This is not a "quiet" enterprise UI.
2. **Color meaning is stable.** Primary = interactive/active, Secondary =
   navigation/network meta, Tertiary = info/pro, Error = danger & detection
   (attacks, rogue devices, diagnose/log entries). Never swap these roles for
   decoration.
3. **Dark first.** The dark theme is the reference; light is a derived
   counterpart, not a redesign.
4. **System colors adapt.** On Android 12+ the wallpaper `Monet` palette
   replaces the hard-coded tones at runtime (`DynamicColorBuilder` in
   `main.dart`). Components must never assume exact hues — derive everything
   from `Theme.of(context).colorScheme`.
5. **One motion per interaction.** Entrance animations chain; they never stack
   competing spins, bounces and slides in the same frame.

---

## 2. Color system

### 2.1 Semantic roles (do not repurpose)

| Role | Meaning | Notes |
| --- | --- | --- |
| `primary` | Active/energetic (cyan) | Scan runs, active tabs, FAB, primary buttons |
| `primaryContainer` | Selected background | SegmentedButton selected, nav indicator |
| `secondary` | Violet — meta/network | Tools, network-interface settings, logs |
| `tertiary` | Amber — info/alt | About, data-source screens |
| `error` | Red — danger & detection | Attacks, rogue devices, diagnose/log entries |
| `surfaceContainer{Low,High,Highest}` | Elevated surfaces | Cards sit on `Low`, sheets/controls on `High` |

### 2.2 Reference palettes (static fallback)

Dark:
- background `#0C0F17`, surface `#141926`,
  containerLow `#192030`, containerHigh `#222B40`, containerHighest `#2C3752`
- primary cyan `#00E5FF` (on: black), secondary purple `#9D4EDD`,
  tertiary amber `#FFB703`, error `#FF5252`

Light:
- background `#F6F8FC`, surface `#FFFFFF`,
  containerLow `#EEF2F9`, containerHigh `#E2E8F4`, containerHighest `#D6DFEF`
- primary teal `#00687A`, secondary `#7B2CBF`, tertiary `#D97706`

On Android 12+ these are superseded by the user's wallpaper palette
(`DynamicColorBuilder`). Components must read colors from the scheme, never
construct a hardcoded tone for theming.

### 2.3 Semantic accent constants

Extra expressive accents live in `AppTheme` for *icons and badges only*:
`expressiveCyan`, `expressivePurple`, `expressiveAmber`, `expressiveGreen`
(`#00E676` — online/ok), `expressiveRed`, `expressiveBlue`. Use them for
status bullets (online/offline, rogue/known) and only via alpha-tinted
containers (e.g. `color.withValues(alpha: 0.12)` on the tile icon box).

---

## 3. Typography

Fonts (via `google_fonts`): **Plus Jakarta Sans** for display/headline/logo,
**Outfit** for everything else.

- `displayLarge` — Jakarta Sans, w900, `-1.5` tracking. Only for full-screen
  numbers and the app wordmark.
- `headlineLarge/Medium` — Jakarta Sans, w800/bold, `-0.5` tracking. Screen
  headers.
- `titleLarge/Medium` — Outfit, w700/w600. Section/hero/task titles.
- `bodyLarge` — Outfit w500.
- `bodyMedium` — Outfit w500, muted (`#94A3B8` dark / `#475569` light). Default
  helper/secondary text.
- **Eyebrow labels** (screen section headers, e.g. `EINSTELLUNGEN`, `SCAN`,
  `AUSGABE`): 11px, w900, `1.2` tracking, `onSurfaceVariant`.
  Match `_SectionHeader` in `settings_screen.dart` and `_sectionHeader()`.
- **Small stats** (subtitles, badges, terminal): 11–13px; terminal is
  `monospace` 11.5px with 1.3 height.

Rules: no font < 10px; no font > 28px except the wordmark. Strong weights
(w700–w900) are the norm for interactive titles; never make interactive text
light (`w300–w400`).

---

## 4. Shape

The asymmetric M3E "expressive" corner language:

- **Cards & dialogs**: `BorderRadius.only(topLeft:32, topRight:32,
  bottomLeft:32, bottomRight:10)` — the signature "three round, one shallow"
  corner.
- **FAB**: `BorderRadius.only(topLeft:24, topRight:24, bottomLeft:24,
  bottomRight:8)`.
- **Bottom sheets**: top corners `32`, square bottom; `BottomSheetThemeData`.
- **Buttons**: Elevated/Outlined = `StadiumBorder()` (pill); `FilledButton`
  = 20. Icon buttons (actions) use `RoundedRectangleBorder` 20 with Size(56,56)
  for the primary action.
- **Inputs & SearchBar**: 24; SegmentedButton container 20; chips 16.
- **Tabs/segmented containers**: the tab bar lives in a 32-pill container with
  a pill indicator (see Diagnostics `TabBar`).

Do: reuse the asymmetric card corner for hero surfaces. Don't apply
asymmetric shapes to small chips/controls — they stay rounded-16.

---

## 5. Elevation & surfaces

Use the `surfaceContainer*` ladder instead of painting shadows/black overlays:

- Base: `background`, `surface` on Scaffold.
- Cards/navbars: sit on `surfaceContainer` tones. Cards = `surfaceContainerLow`
  at `0.8` alpha with a 1px `outline`-derived border (`alpha: 0.3`), radius 20,
  `elevation: 0`. (See `_SettingsTile`, device `Card`s.)
- Overlays/controls (tab container, dropdowns, capture options): on
  `surfaceContainerHigh`, `alpha 0.5`, border `outline alpha 0.1`, radius 20.
- Never paint arbitrary `Colors.black26` over surfaces on a dark background.

---

## 6. Motion

M3E is *expressive*: motion should be visible but purposeful.

### 6.1 Route transitions
Fade-forwards everywhere (`FadeForwardsPageTransitionsBuilder`). Don't add
your own slide/fadepage transitions.

### 6.2 Entrance choreography

Settings/scan list items enter with `flutter_animate`:

```dart
.animate()
 .fadeIn(delay: 40.ms, duration: 300.ms, curve: Curves.easeOutCubic)
 .slideY(begin: 0.08, curve: Curves.easeOutCubic)
```

- Stagger the delay per item (40…260 ms) — later in the list = later.
- Duration 300ms, `easeOutCubic`. Never exceed 400ms on entrance fades.

### 6.3 Loading indicator

Use `ExpressiveLoadingIndicator` (the M3E morphing outline polygon) for:

- scan-in-progress (trailer `_ScanLoadingTrailer`),
- trailing per-scan row indicator,
- pull-to-refresh (see `animated_pull_refresh.dart`).

Sizes: trailer 44×44 (outlined), row indicator 20×20 (outlined). Never
substitute a plain `CircularProgressIndicator` for *scan/refresh progress*.

### 6.4 Interaction feedback

- Haptics via `_triggerHaptic()` (light impact) on scan/tool start/stop.
- Stream live progress as text status labels (e.g. `scanStatusLabel`) instead
  of an extra spinning animation.

### 6.5 Terminal / log output

`DiagnosticTerminal` renders output in the fixed dark `#0F172A` terminal tint
(for light theme) / `#080C14` (dark) with syntax-tinted lines:
error / `Zeitüberschreitung` / `100% loss` → `#EF4444`; success / records / `ms`
→ `#10B981`; default → `#38BDF8` (see `diagnostic_terminal.dart`). Keep this
chrome internal — it must not follow the surface ladder.

---

## 7. Do / Don't

| Do | Don't |
| --- | --- |
| Read every color from `colorScheme` | Hardcode `Color(0xFF…)` as fills/borders in screens |
| Use the M3E morphing loader for scans & refresh | `CircularProgressIndicator` for scanning states |
| Stagger list animations 40–320ms, easeOutCubic | Long 1s+ intro animations |
| Use `surfaceContainer*` ladder for cards/sheets | Stack transparent dark overlays |
| Keep danger red, success green | Repurpose red for "info" states |
| Pill buttons for primary/outlined actions | Mixed radiuses inside one button group |

---

## 8. Tokens cheat sheet (app_theme.dart)

| Token | Dark | Light | Use |
| --- | --- | --- | --- |
| background | `0C0F17` | `F6F8FC` | Scaffold BG |
| surface | `141926` | `FFFFFF` | cards, nav |
| surfaceContainerLow | `192030` | `EEF2F9` | cards, tiles |
| surfaceContainerHigh | `222B40` | `E2E8F4` | controls, overlays |
| surfaceContainerHighest | `2C3752` | `D6DFEF` | nested surfaces |
| outline | `2B3854` | `CBD5E1` | borders |
| primaryAccent | `00E5FF` cyan | `00687A` teal | primary/CTA |
| secondaryAccent | `9D4EDD` violet | `7B2CBF` | meta/network |
| tertiaryAccent | `FFB703` amber | `D97706` | info/pro |
| error | `FF5252` | `FF5252` | danger/attacks |
| Card corner | 32 32 32 10 | same | card/dialog shape |
| Button shape | pill (Stadium) | pill | primary/outlined |
| Input/Search radius | 24 | 24 | fields, search bar |
| Segmented radius | 20 | 20 | segmented controls |
| Chip radius | 16 | 16 | chips |