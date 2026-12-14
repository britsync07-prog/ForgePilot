# Implementation Status

Date: 2026-12-14

## Completed

- Pulled OpenCode into `upstream/opencode` at commit `a87193b3`.
- Pulled cl0udly-mobile into `upstream/cl0udly-mobile` at commit `2876df8`.
- Inspected licenses, Android build configuration, runtime, API, SSE, device, and QR pairing boundaries.
- Added the A-to-Z plan, architecture decisions, integration matrix, and developer handoff guide.
- Copied the Android implementation into `app/` and branded it as ForgePilot.
- Changed the Android namespace/application ID to `com.prebot.forgepilot`.
- Changed the pairing scheme to `forgepilot://connect`.
- Updated app-owned user-facing branding and helper tooling.
- Created and pushed the public GitHub repository: `britsync07-prog/ForgePilot`.
- Added GitHub Actions verification for JDK 21, Android API 36, unit tests, and debug APK packaging.
- Verified the workflow successfully at run `49114547417`; the uploaded debug APK was 17,766,750 bytes.
- Added OpenCode official remote pairing support: QR JSON `{code, urls}`, one-use `/auth/connect/{code}` redemption, and per-device session-token authentication.
- Replaced the old helper's generated LAN password server with `opencode pair --remote`.
- Verified the pairing changes in CI run `49240857822`: unit tests, Kotlin compilation, debug APK build, and artifact upload all passed.

## Not yet started

- No device install/smoke test has been completed.
- No release signing or distribution configuration exists.

## Current limitations

- The local Windows host still has no working JDK 21, so the APK was built on GitHub Actions rather than locally.
- Screenshot tests require a graphical/Robolectric environment and are not the headless CI gate; non-visual tests pass.
- No physical Android device install or QR pairing test has been performed from this workspace.

## Next action

Install the verified debug APK from the GitHub Actions artifact on an Android device, then smoke-test local and remote modes from `docs/PROJECT_PLAN.md`.
