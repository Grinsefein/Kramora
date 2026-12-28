# AGENTS.md — Andora workflow rules

Rules for working on this repo. Read before editing.

## Repository facts

- Flutter app (`lib/`), German UI strings, English code + commit messages.
- Version lives ONLY in `pubspec.yaml` (`version:`). The About screen reads it
  via `package_info_plus` (see `settings_screen.dart` `_loadVersion`), so a bump
  in `pubspec.yaml` is all that's needed — nothing else to wire.
- Verify everything with `flutter analyze` (must be 0 issues) and
  `flutter test` (all existing suites must pass) before committing.
- Two development devices are normally connected over adb:
  `6cd758aa` (Samsung) and `RZCW12CRCDY` (Moto). They must never lag the code.

## Commit convention

Prefixes (from repo history):

- `feat:` — new user-visible feature. Use `feat(scope):` when the scope helps,
  e.g. `feat(scan):`, `feat(wifi):`.
- `fix:` — bug / edge-case fixes.
- `chore:` — build, tooling, gitignore, non-user-facing work.
- `release:` / plain `vX.Y.Z:` — release tagging commits.

Rules:

- One logical change per commit.
- A commit that ships user-visible work appends the new version to the subject,
  matching history, e.g.:
  `feat: parallel fingerprint with progress, ..., v1.7.0`
  `fix: restore release build and clear analyzer issues`
- Keep subjects concrete: what changed, not how.
- Never commit secrets, build outputs, or `build/` artifacts.

## Push to GitHub

- After committing, push `main` to GitHub in the same session — the remote
  must never lag the local repo:
  `git push origin main`
- When starting a task, first `git pull --rebase` (or merge) so local work
  builds on the latest remote state.

## Version bump rule

- Bump `pubspec.yaml` `version:` in the SAME commit that carries the work.
  Use semantic versioning `x.y.z`:
  - Increment **z** (patch) for bug fixes (e.g., `1.7.1`).
  - Increment **y** (minor) for new features (e.g., `1.8.0`).
  - Increment **x** (major) only for very big changes or breaking updates.
- After bumping, rebuild so devices report the new version (About screen reads
  it from the installed APK).

## CHANGELOG maintenance

- Update `CHANGELOG.md` in the SAME commit that carries user-visible work:
  - Add entries under the appropriate version section (Added, Changed, Fixed, Removed, Chore)
  - Follow Keep a Changelog format (https://keepachangelog.com/en/1.0.0/)
  - For unreleased features, add to the `[Unreleased]` section
  - When releasing, move entries from `[Unreleased]` to the new version section
  - Update the version comparison links at the bottom of the file
- Non-user-facing changes (chore commits) may omit CHANGELOG updates unless
  they affect project structure or developer workflow.

## GitHub Release publishing (GitHub Actions)

The CI/CD workflow in `.github/workflows/andora-android-build.yml` automatically
publishes **GitHub Releases with APKs** when you push a **version tag**.

### How to publish a release:

1. Bump `pubspec.yaml` `version:` and update `CHANGELOG.md` in the same commit.
2. Push that commit to `main`:
   ```bash
   git push origin main
   ```
3. **Create and push a version tag** (e.g., `v1.0.0`, `v1.1.0`):
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
   
   Alternatively, create the tag via GitHub UI:
   - Go to https://github.com/Grinsefein/andora/releases
   - Click "Create a new release"
   - Select "Choose a tag" → create `v1.0.0` (or next version)
   - Publish → workflow triggers automatically

### What the workflow does on tag push:

- Runs `flutter analyze` and `flutter test` (gatekeepers).
- Builds Release APKs (split per ABI, obfuscated).
- Attaches them to the GitHub Release.
- Generates release notes automatically.

### Workflow behavior by event:

- **`push` to `main`**: Builds debug + release APKs as artifacts (7–14 day retention), no release.
- **Pull requests**: Runs analysis and tests only.
- **Tag push** (pattern `v*`): Builds release APKs and publishes a GitHub Release.

## Push latest version to connected devices

After any build-producing task, refresh every connected device:

```sh
adb devices                       # list serials
adb -s <serial> install --user 0 -r build/app/outputs/flutter-apk/app-debug.apk
adb -s <serial> shell am start -n com.lateinlabs.andora/.MainActivity
```

- Run it for EVERY serial listed by `adb devices`.
- If a build flag was used (e.g. `--dart-define`), rebuild with the same flags
  before pushing.
- Never finish a task leaving a device on an older build than the repo.

## On-device debugging

- The app captures Flutter errors + Logcat into the "App-Debug-Logs" screen
  (Settings → Diagnose). Flutter exceptions also surface via
  `adb logcat -s flutter`.
- Reproduce on the device with the freshly built debug APK before assuming a
  UI bug is real; screenshots from `adb exec-out screencap -p` help confirm
  visual issues.

## Roadmap

- Move hardcoded UI strings out of the widgets and into a translation-ready
  i18n setup (intl / ARB / `flutter_localizations`, e.g. `lib/l10n/`) so the
  app can actually be translated. Today all UI text is inline German across
  `lib/ui/`, which also blocks keeping a clean string inventory.
- Update the "German UI strings" repo fact above once the migration is done.
- Netzwerktopologie via Traceroute: Hops/IPs pro Ziel sammeln und daraus eine
  übersichtliche Karte des Netzes zeichnen (Router, Switches, Endgeräte und
  ihre Verbindungen/Verzögerungen).
  - *Widget-Integration:* Implement support in the TopologyWidgetProvider to
    transition from the static card placeholder to the interactive SVG or canvas
    network topology layout once the feature is ready.
- "Bekannte Netzwerke": pro Netzwerk (BSSID/Subnetz) inkrementell Datenpunkte
  sammeln (IP, IP-Verlauf, erste/letzte Sichtung), sobald man sich verbindet.
  Geräte über mDNS-Namen, MAC-Adresse, Gerätenamen, Hostnamen oder
  Fingerprints (offene Ports / OS) über die Zeit zusammenführen.
