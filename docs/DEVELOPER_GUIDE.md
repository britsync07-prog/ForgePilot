# Developer Guide

## Current repository layout

```text
upstream/opencode/          reference OpenCode source snapshot
upstream/cl0udly-mobile/   reference Android source snapshot
docs/                       project plan and integration documentation
```

The current workspace is documentation/baseline stage. The implementation tree will be introduced only after the upstream baseline is verified.

## Prerequisites

- Windows, macOS, or Linux development host.
- JDK 21 for the Android build.
- Android SDK and an Android 8+ arm64 device for local mode.
- Android Studio or Gradle command-line tools.
- Network access for first-run rootfs/OpenCode downloads.

## Baseline build

From `upstream/cl0udly-mobile`:

```text
./gradlew :app:assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug
```

The baseline currently targets SDK 28 intentionally because its proot runtime executes binaries from app data. Verify the exact upstream build configuration before changing target SDK or distribution channel.

## Debug checklist

1. Confirm selected device: local or remote.
2. Check runtime state and last runtime log.
3. Check API base URL without printing the password.
4. Check server version compatibility.
5. Check `/global/event` SSE connectivity.
6. Check active directory and whether it is local or remote.
7. Reproduce with a clean session before deleting data.

## OpenCode remote pairing

Run `sh tools/connect-qr.sh` on the computer. It delegates to OpenCode's official `opencode pair --remote` command. OpenCode prints a QR payload with a tunnel URL and a five-minute, one-use pairing code. ForgePilot redeems the code at `/auth/connect/{code}` and stores the returned session token in `Device.token`.

The legacy `forgepilot://connect` URL with an address and password is still accepted for manual/LAN connections. Do not put an OpenCode server password into an official pairing QR.

The GitHub verification workflow runs the non-visual unit tests and the debug APK build. The Compose screenshot tests (`ComposerShotsTest` and `TopBarShotsTest`) need a local graphical/Robolectric environment and are not used as the CI gate because they time out on the headless runner.

## Common failures

| Symptom | First checks |
|---|---|
| Local install fails | Free space, ABI, HTTPS download, checksum, runtime log |
| Server starts then stops | Foreground service, process log, Android battery restrictions |
| QR pairing fails | Same network, URL/port, password, server health endpoint |
| Chat loads but does not stream | SSE endpoint, network change, reconnect log |
| Remote files cannot open | Remote path handling; do not treat computer paths as phone paths |
| Build cannot run proot | JDK/SDK versions, ABI, native library extraction settings |

## Change discipline

- Do not edit `upstream/` snapshots.
- Prefer small, reviewable commits.
- Add or update tests with behavior changes.
- Update docs in the same commit as the code change.
- Never commit API keys, passwords, signing keys, downloaded rootfs archives, or generated release artifacts.

## Release checklist

- [ ] Version and OpenCode compatibility recorded.
- [ ] Clean build succeeds.
- [ ] Local and remote smoke tests pass.
- [ ] Process death/network recovery tested.
- [ ] Licenses and notices included.
- [ ] APK signed with release key.
- [ ] SHA-256 checksum published.
- [ ] Known limitations and rollback version documented.
- [ ] Install and upgrade instructions tested by another developer.
