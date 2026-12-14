# Audit A — will it run?

Scope: source and repository/artifact audit for v0.1.1. Gradle and Android SDK were not available here, so no build was run. The published v0.1.1 APK facts supplied for this audit (arm64 contains the four native libraries; armv7 contains none; `cacert.pem` is present) are treated as artifact evidence.

## P0 (app does not work, or data is lost)

None found in the audited paths.

## P1 (degraded / broken for a subset of users or devices)

- A previously marked-ready install with an incomplete rootfs skips Setup and presents a non-working local shell.
  `app/src/main/java/com/prebot/forgepilot/runtime/RuntimeController.kt:41-43`, `RuntimePaths.kt:23-25`, `RuntimeController.kt:301-306`
  Evidence: `state` becomes `Stopped` when `prefs.runtimeReady && paths.opencodeBin.exists()`, but `rootfsReady` also requires `etc/os-release` and `.oc-configured`; `startServer()` rejects only `NotInstalled`/installing/failed states and then starts proot. A rootfs deleted or left half-configured while the binary remains can therefore reach Shell and fail only on start.
  fix: initialize the ready state only when `runtimeReady`, `rootfsReady`, and the OpenCode binary all hold; otherwise enter `NotInstalled`/repair and make the repair action visible.

- Brain installation failures are swallowed, so a successful-looking local setup can run without the ForgePilot agent plugin and without telling the user.
  `app/src/main/java/com/prebot/forgepilot/data/Brain.kt:20-29,31-40`
  Evidence: both asset copy and settings write are wrapped in bare `runCatching`; the exception is discarded while `OcApp.kt:101` calls `Brain.install()` on every startup.
  fix: return/surface the failure during setup or show a repair warning before declaring the local runtime usable.

- DNS/rootfs configuration failures are converted to silent no-ops, leaving local OpenCode unable to resolve downloads or provider hosts with no actionable setup error.
  `app/src/main/java/com/prebot/forgepilot/runtime/Dns.kt:19-35,42-46`
  Evidence: active-network lookup falls back to an empty list and both `resolv.conf` read/write failures are discarded; `RuntimeController.kt:150` calls this during `configureRootfs()`.
  fix: make configuration write failures fail setup, and record the selected DNS/failure in the setup error; retain the fallback only for missing network metadata.

- The in-app ForgePilot updater cannot update an install signed by the new release key; the release workflow explicitly requires uninstalling first, which loses local data.
  `.github/workflows/release.yml:148`, `app/src/main/java/com/prebot/forgepilot/data/Updater.kt:163-211`
  Evidence: release notes say “Uninstall ForgePilot first” because the release is signed with a new key; `PackageInstaller` performs a normal update install and reports Android's signature failure, while the only documented workaround is uninstall.
  fix: publish with the same signing key, or add a migration path that preserves/export-restores data before directing users to the replacement package.

- APK discovery is inconsistent: the normal GitHub API accepts any non-armv7 `.apk`, but the rate-limit fallback constructs one exact filename; a release without `ForgePilot-mobile-<tag>.apk` is either invisible or downloads a guaranteed 404.
  `app/src/main/java/com/prebot/forgepilot/data/Updater.kt:81-101,108-126`
  Evidence: API mode selects `n.endsWith(".apk") && !n.contains("-armv7")`; Atom mode hardcodes `ForgePilot-mobile-$tag.apk`.
  fix: require and validate the exact arm64 asset name in both paths, and report “release has no arm64 APK” before offering Install.

## P2 (quality / maintainability)

- Localization is not complete, and malformed or missing translation files silently degrade to English.
  `app/src/main/java/com/prebot/forgepilot/data/I18n.kt:25-40`
  Evidence: rows without a tab are ignored, invalid regex patterns are ignored, and missing/unreadable files become empty lists; `tools/i18n_check.py` reports 155 missing texts for both `pt` and `ru` (including some intentional non-UI strings).
  fix: make the release check distinguish ignored agent text from UI text, fail CI on malformed translation rows, and surface a missing language asset as a packaging error.

- Critical-path error handling hides several failures or reduces them to misleading state changes.
  `RuntimeController.kt:182,198,204,218,227,232,255,266,281,314,335`; `EventHub.kt:49-53,70-91`; `OpenCodeApi.kt:78,83,98,102-115,125,139`; `Storage.kt:35-39,74-80`; `TarExtractor.kt:118`
  Evidence: process cleanup/stream readers/proc inspection/health polling are repeatedly `runCatching`-discarded; malformed API JSON becomes `null`; invalid SSE JSON is dropped; DNS and storage writes/measurement ignore exceptions; directory chmod errors are ignored. Some are intentionally best-effort, but failures during setup, health/readiness, API response parsing, DNS writing, and event-stream establishment are not user-actionable.
  fix: surface setup/configuration and malformed-health/API errors in the relevant state/toast; keep only cleanup, telemetry, and per-event drops best-effort, with a logged count for dropped events.

- The OpenCode self-updater depends on a live GitHub release asset digest and has no fallback when the digest is absent; the initial bundled version is pinned but later versions are not predeclared.
  `app/src/main/java/com/prebot/forgepilot/runtime/OcUpdater.kt:122-132`
  Evidence: it requires exact `opencode-linux-arm64.tar.gz` and a GitHub `digest`, then downloads the returned URL; a release lacking either is silently excluded from candidates.
  fix: expose “no compatible signed asset” as a visible update result and maintain a signed/versioned compatibility manifest rather than silently treating the release as nonexistent.

### Runtime dependency matrix

| Dependency read at runtime | Source | Git / v0.1.1 APK / SHA-pinned | Failure effect |
|---|---|---|---|
| `brain/cl0udly-brain.js` | `app/src/main/assets`; copied by `Brain.install()` | In git; packaged by the default assets source; no independent pin | Plugin absent; agent behavior degrades silently because copy failure is swallowed. |
| `i18n/pt.tsv`, `pt.patterns.tsv`, `ru.tsv`, `ru.patterns.tsv` | `app/src/main/assets`; loaded by `I18n` | In git; packaged as assets; no hash pin | Missing/malformed rows fall back to English or skip a pattern. |
| `cacert.pem` | `app/src/main/assets`; copied to rootfs certificate paths | In git and explicitly un-ignored; present in v0.1.1 APK; no SHA pin | HTTPS/TLS inside Ubuntu fails or trusts no public CA. |
| `chess/*.png`, `chess/LICENSE.txt` | `app/src/main/assets` | In git; packaged as assets; no SHA pin | Chess board pieces/license-backed feature cannot render/read its assets. |
| `libproot.so` | `app/src/main/jniLibs/arm64-v8a` | In git; present in arm64 v0.1.1 APK; no SHA pin | Local mode cannot launch proot. |
| `libproot-loader.so` | same jniLibs directory; `PROOT_LOADER` | In git; present in arm64 APK; no SHA pin | proot loader startup fails. |
| `libtalloc.so` -> `filesDir/lib/libtalloc.so.2` | jniLibs plus `RuntimeController.install()` copy | In git; present in arm64 APK; copied at setup; no SHA pin | native dependency lookup can fail and proot/OpenCode cannot start. |
| `libandroid-shmem.so` | `app/src/main/jniLibs/arm64-v8a` native dependency | In git; present in arm64 APK; no SHA pin | proot native stack may fail to load. |
| Ubuntu base tarball | fixed Ubuntu URL in `RuntimeController.kt:32` | downloaded; SHA-256 pinned at `RuntimeController.kt:33` | no rootfs; local setup fails. |
| OpenCode 1.19.4 tarball | GitHub release URL from `ocUrl()` | downloaded; SHA-256 pinned for initial 1.19.4 at `RuntimeController.kt:35-38` | no executable; local setup fails. |
| Later OpenCode tarballs | GitHub Releases API in `OcUpdater.kt:123` | URL and digest supplied by API; digest required, not a static pin | update is omitted if asset/digest is missing; API outage blocks checking. |
| ForgePilot release API / Atom feed | `api.github.com/.../ForgePilot/releases`, fallback `github.com/.../releases.atom` | external; no SHA pin | in-app update discovery fails; fallback naming issue above. |
| Remote QR/tunnel URL | OpenCode `pair --remote` output; tunnel provider is external to this app | not in git/APK; session URL/token are runtime-generated; no app SHA pin | remote pairing fails if tunnel/URL/code expires or is unavailable. |
| LAN/manual bridge URL | user/QR input normalized by `Devices`/`ConnectLink`; local phone bridge is `127.0.0.1:PORT` | runtime external/user input; no SHA pin | remote computer connection or phone-tool bridge fails; local mode is unaffected. |

### Native inventory

The LOCAL path references `libproot.so` and `libproot-loader.so` through `RuntimePaths`/`ProotCommand`, copies `libtalloc.so` to `libtalloc.so.2`, and ships/loads `libandroid-shmem.so` as part of the native stack. All four exist under `app/src/main/jniLibs/arm64-v8a`; `jniLibs.useLegacyPackaging = true` is enabled at `app/build.gradle.kts:66-70`, and the supplied v0.1.1 arm64 APK inspection confirms all four. The armv7 build intentionally has none, and LOCAL is gated off there.

### Requested question results

1. **32-bit flow: cleared.** `OcApp.kt:81-84` marks login seen and keeps the welcome; `Onboarding.kt:101-115,351-361` selects the computer path; `Root.kt:133-138,367` reaches Shell after onboarding; `Root.kt:484-516` sends the banner tap to `route:code`; `CodeScreen.kt:256-304` offers QR scan and manual LAN address/password, and `ConnectLink` accepts the QR/deep-link. No dead end found.
2. **64-bit partial install: real problem, but not permanently wedged.** `RuntimeController.kt:63-73` re-downloads/re-extracts whenever `rootfsReady` is false, so failed configure, missing marker, or missing OS file is recoverable by Try again; missing OpenCode is reinstalled. The exception is the ready-flag edge at `RuntimeController.kt:41-43`, reported as P1 above. Settings still exposes Reset/Reinstall at `MoreScreens.kt:198-219,258-263`, so uninstall is not the only recovery.
3. **Native files: cleared for the shipped arm64 path.** Four files are present in source and, per supplied v0.1.1 APK inspection, in the arm64 APK; armv7 is intentionally connect-only.
4. **Dependency coverage: findings are the unpinned assets/APIs and external availability recorded in the matrix.** Rootfs/OpenCode first-install downloads are SHA-pinned; GitHub update/APK discovery, QR tunnel, and LAN endpoints are not app-pinned.
5. **Swallowed failures: real P2/P1 quality issue.** The report lists the relevant catches and identifies setup/configuration, health/API parsing, DNS, and event-stream failures that should surface; cleanup and best-effort telemetry may remain quiet.
6. **Brain/i18n: mixed.** `node --check app/src/main/assets/brain/cl0udly-brain.js` passed; i18n loading is deliberately tolerant but the release checker reports 155 missing texts per language, so completeness is not cleared. Missing files/rows degrade to English rather than crash; malformed patterns are skipped.
7. **Updater: real problems.** Exact filename handling differs between API and Atom fallback, and the new release key prevents an installed old build from being updated in place. OpenCode self-update correctly requires an exact asset plus GitHub digest and excludes otherwise.

## Cleared

- 32-bit armv7 onboarding reaches `CodeScreen` with QR/manual connect: `Onboarding.kt:114` -> `Root.kt:212`/`Root.kt:410` -> `CodeScreen.kt:256-304`.
- arm64 LOCAL native inventory is complete: all four required `.so` files are in `app/src/main/jniLibs/arm64-v8a`, and the supplied v0.1.1 arm64 APK contains them.
- `cacert.pem` packaging is cleared: it is tracked and un-ignored at `.gitignore:19-21`, read at `RuntimeController.kt:156-159`, and supplied artifact inspection confirms it is in v0.1.1.
- `cl0udly-brain.js` is syntactically well-formed: Node syntax check passed; missing-asset behavior is degraded, not an app crash.
- Normal partial-rootfs retry is not permanently wedged: `RuntimeController.kt:63-73` deletes and rebuilds an unready rootfs, while `SetupScreen.kt:114-119` invokes `install()` on Try again.
