# Prebot A-to-Z Project Plan

## 1. Goal

Deliver one Android app that lets a user:

- run OpenCode locally on a supported Android phone;
- control an OpenCode server on a computer from the phone;
- switch between local and paired servers without changing apps;
- use chat, sessions, streaming events, files/artifacts, approvals, GitHub, skills, phone tools, and model providers where the selected server supports them;
- diagnose connection/runtime failures without losing chats or projects.

## 2. Important interpretation

“Combine both apps” does **not** mean copying the whole OpenCode desktop/web application into Android. OpenCode is a server/agent runtime with its own packages. cl0udly-mobile already provides the Android UI, OpenCode REST/SSE client, QR pairing, and an optional on-device runtime. We will reuse those boundaries and keep OpenCode versioned as an external binary dependency.

## 3. Product modes

| Mode | Server location | Phone behavior | Main use |
|---|---|---|---|
| Local | Android phone | Starts/stops OpenCode through Ubuntu/proot | Code without a computer |
| Paired | Computer/server | REST + SSE client over LAN or trusted network | Control a powerful remote workspace |
| Switch | Either | One device selector and shared chat UI | Move between workspaces |

## 4. Delivery phases

### Phase 0 — Baseline and legal inventory

- Freeze upstream commits and record them in `docs/`.
- Preserve MIT notices and all third-party notices.
- Verify architecture against the exact checked-out code.
- Define supported Android versions and ABI behavior.

Exit criteria: a reproducible source baseline and no unknown copied binary/license.

### Phase 1 — Build the unmodified mobile baseline

- Build debug APK from `upstream/cl0udly-mobile`.
- Install on an arm64 Android 8+ test device/emulator where possible.
- Verify local runtime installation, OpenCode startup, chat, streaming, stop/restart, and app relaunch.
- Verify remote device add, QR/deep link, password, SSE reconnect, and device switching.

Exit criteria: upstream app works before integration changes.

### Phase 2 — Create the Prebot integration branch

- Copy/fork the mobile app source into the project-owned app tree.
- Keep source provenance comments for reused files.
- Rename product/package identifiers only after the baseline build is green.
- Add an upstream version manifest and update procedure.

Exit criteria: Prebot builds with identical behavior to the baseline.

### Phase 3 — Normalize the two modes

- Make local and remote server state explicit in one device/session model.
- Ensure the same chat screens work for both modes.
- Keep local-only actions visibly disabled for remote devices.
- Add connection status, server version, active directory, and last-error diagnostics.

Exit criteria: switching modes does not mix directories, credentials, sessions, or events.

### Phase 4 — Hardening

- Test process death, airplane mode, network changes, server restart, partial downloads, and corrupted runtime files.
- Validate password storage and redaction in logs/reports.
- Add backup/restore tests for local data.
- Add UI tests for pairing, approval prompts, session switching, and artifact opening.

Exit criteria: failure recovery is documented and tested.

### Phase 5 — Release

- Add a project-owned signing key and CI secrets.
- Build arm64 local APK and armv7 remote-only APK if still required.
- Publish licenses, privacy/security notes, supported OpenCode version, checksums, and rollback instructions.
- Decide distribution channel; the current proot/target SDK constraints may prevent normal Play distribution.

Exit criteria: a third-party developer can build the same APK from a clean checkout.

## 5. Acceptance criteria

- Local mode installs the pinned OpenCode binary with checksum verification.
- Local mode starts OpenCode through the foreground service and survives ordinary backgrounding.
- Remote mode accepts a QR/deep-link connection and manual URL/password fallback.
- REST requests and SSE events use the active device only.
- Credentials are not printed in logs, crash reports, screenshots, or share intents.
- A remote device cannot accidentally execute a local-only phone operation.
- A local device cannot accidentally show a remote computer path as a local file.
- Switching devices preserves separate current directories and session lists.
- Every upstream version change has a changelog entry, test result, and rollback version.
- The documentation is updated with every behavior or build change.

## 6. Explicit non-goals for MVP

- Rewriting OpenCode in Kotlin.
- Embedding the OpenCode desktop UI.
- Building a cloud relay service.
- Supporting arbitrary Android ABIs for local execution.
- Treating an internet-exposed OpenCode server as safe without TLS/authentication hardening.

## 7. Risks and mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| OpenCode API changes | Chat/pairing breaks | Pin tested version; contract tests; staged upgrades |
| Android kills proot/server | Long jobs stop | Foreground service, recovery state, resume UX |
| LAN address changes | Remote mode disconnects | QR/manual reconnect and clear diagnostics |
| Shell/code execution is powerful | Data loss/security | Explicit approvals, trusted-device warning, no public exposure |
| Large rootfs/binary download | Poor first-run UX | Progress, checksum, retry, free-space check |
| Target SDK/proot conflict | Store distribution issue | Document APK distribution and evaluate future runtime redesign |

## 8. Developer handoff requirement

Every implementation PR must update: affected module map, configuration values, user-visible behavior, tests, known limitations, upgrade notes, and license/provenance notes.

