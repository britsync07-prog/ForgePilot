# ForgePilot

ForgePilot is a single Android app with two operating modes:

1. **On-phone mode** — run an OpenCode server on the Android device through the existing cl0udly-mobile runtime.
2. **Paired-computer mode** — connect to and control an OpenCode server running on a computer, using the existing QR/device flow.

The Android implementation is copied from the upstream cl0udly-mobile baseline into `app/`, then branded as ForgePilot. OpenCode remains an upstream runtime dependency.

Read [the project plan](docs/PROJECT_PLAN.md) first, then [the developer guide](docs/DEVELOPER_GUIDE.md).

## Upstream snapshots

| Project | Local path | Snapshot | License |
|---|---|---:|---|
| OpenCode | `upstream/opencode` | `a87193b3` | MIT |
| cl0udly-mobile | `upstream/cl0udly-mobile` | `2876df8` | MIT |

These are reference copies. Do not edit them directly. The integration branch will be created from the mobile app once the implementation phase is approved.

## Documentation map

- `docs/PROJECT_PLAN.md` — requirements, milestones, acceptance criteria, and A-to-Z delivery plan.
- `docs/ARCHITECTURE.md` — runtime, remote pairing, data flows, security boundaries, and decisions.
- `docs/INTEGRATION_MATRIX.md` — what is reused from each upstream project and what must not be duplicated.
- `docs/DEVELOPER_GUIDE.md` — setup, build, test, debugging, update, release, and troubleshooting instructions.

## Build

JDK 21 is required. From the repository root:

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-21"
.\gradlew :app:assembleDebug --no-daemon
```

The debug APK will be written to `app/build/outputs/apk/debug/`.

## Remote pairing

Run `sh tools/connect-qr.sh` on the computer hosting OpenCode, then scan the displayed QR in ForgePilot. This uses OpenCode's `pair --remote` tunnel, one-use pairing code, and session token. The computer must remain online.

### What is verified, and what still needs a phone

Parsing, URL normalization, and the confirmation state are unit-tested in CI.
The live flow—scan -> redeem -> GET /global/health -> SSE reconnect -> revoke—
requires a real phone plus a real computer and is not covered by CI.
